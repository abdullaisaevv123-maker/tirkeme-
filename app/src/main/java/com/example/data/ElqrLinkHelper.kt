package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes real Kyrgyzstan ELQR payment URLs directly from admin-uploaded bank QR images,
 * safely injects the user's chosen payment amount (auto-matching the original QR's exact
 * checksum algorithm so we never corrupt a payload), and rewrites the deep-link prefix
 * to open MBank / O!Bank / Bakai / MegaPay / DemirBank directly to the QR payment screen.
 */
object ElqrLinkHelper {

    private val decodedCache = ConcurrentHashMap<String, String>()
    private const val MAX_QR_DOWNLOAD_BYTES = 4 * 1024 * 1024 // 4 MB safety cap

    private enum class ChecksumAlgo {
        SHA256_WITH_6304,
        SHA256_WITHOUT_6304,
        CRC16_WITH_6304,
        UNKNOWN
    }

    /**
     * Returns the official deep-link prefix for the selected Kyrgyz bank app.
     */
    fun bankDeepLinkPrefix(bankName: String): String {
        val n = bankName.lowercase()
        return when {
            n.contains("mbank") || n.contains("мбанк") || n.contains("m-bank") -> "https://app.mbank.kg/qr/#"
            n.contains("o!bank") || n.contains("о!банк") || n.contains("обанк") || n.contains("o! банк") || n.contains("o!деньги") -> "https://api.dengi.o.kg/#"
            n.contains("bakai") || n.contains("бакай") -> "https://bakai.app/#"
            n.contains("megapay") || n.contains("мегапей") || n.contains("мегапэй") -> "https://megapay.kg/get#"
            n.contains("demir") || n.contains("демир") -> "https://retail.demirbank.kg/#"
            else -> "https://pay.payqr.kg/#"
        }
    }

    /**
     * Decodes QR text from a bank's stored QR image (tries high-res HTTPS image first,
     * then falls back to local base64 thumbnail). Cached in memory per bank.
     */
    suspend fun decodeBankQrPayload(bank: PaymentBankItem): String? = withContext(Dispatchers.IO) {
        val cacheKey = "${bank.id}|${bank.qrImageUrl}|${bank.qrThumbBase64.hashCode()}"
        decodedCache[cacheKey]?.let { return@withContext it }

        // 1. High-resolution uploaded QR URL (sharpest decode accuracy)
        if (bank.qrImageUrl.startsWith("https://")) {
            val hiRes = downloadBitmapSafe(bank.qrImageUrl)
            if (hiRes != null) {
                val decoded = decodeQrFromBitmap(hiRes)
                hiRes.recycle()
                if (!decoded.isNullOrBlank()) {
                    decodedCache[cacheKey] = decoded
                    return@withContext decoded
                }
            }
        }

        // 2. Fallback to embedded base64 QR thumbnail
        if (bank.qrThumbBase64.isNotBlank()) {
            val bmp = decodeBase64Bitmap(bank.qrThumbBase64)
            if (bmp != null) {
                val decoded = decodeQrFromBitmap(bmp)
                bmp.recycle()
                if (!decoded.isNullOrBlank()) {
                    decodedCache[cacheKey] = decoded
                    return@withContext decoded
                }
            }
        }

        null
    }

    /**
     * Builds prioritized deep-link URLs to launch straight into the bank's QR payment confirmation screen:
     *  - First: bank-specific deep-link prefix with chosen amount injected (ONLY when checksum algorithm
     *    was mathematically verified against the original QR code!).
     *  - Second: bank-specific deep-link prefix with the exact original untouched ELQR payload.
     *  - Third: exact original decoded URL as stored inside the QR image.
     */
    fun buildPaymentDeepLinks(
        rawDecodedQr: String,
        targetBankName: String,
        amountKgs: Int,
        orderCode: String = ""
    ): List<String> {
        val clean = rawDecodedQr.trim()
        if (clean.isEmpty()) return emptyList()

        // Extract ELQR EMVCo payload (after '#' or raw starting with 000201)
        val payload = when {
            clean.contains("#0002") -> clean.substringAfter('#').trim()
            clean.startsWith("0002") -> clean
            else -> null
        }

        if (payload == null) {
            return if (clean.startsWith("https://") || clean.startsWith("http://")) {
                listOf(clean)
            } else {
                emptyList()
            }
        }

        val results = LinkedHashSet<String>()
        val targetPrefix = bankDeepLinkPrefix(targetBankName)
        val universalPrefix = "https://pay.payqr.kg/#"

        val safeOrderCode = sanitizeOrderCode(orderCode)

        // Try safely injecting amount + order code (Tag 62/08 purpose) when checksum algorithm is verified
        val withAmountAndCode = if (amountKgs > 0 && safeOrderCode.isNotEmpty()) {
            injectAmountIfChecksumVerified(payload, amountKgs, safeOrderCode)
        } else null
        if (withAmountAndCode != null) {
            results.add(targetPrefix + withAmountAndCode)
            if (targetPrefix != universalPrefix) {
                results.add(universalPrefix + withAmountAndCode)
            }
        }

        // Amount-only fallback in case a strict bank rejects Tag 62 mutation
        val withAmount = if (amountKgs > 0) injectAmountIfChecksumVerified(payload, amountKgs, "") else null
        if (withAmount != null) {
            results.add(targetPrefix + withAmount)
            if (targetPrefix != universalPrefix) {
                results.add(universalPrefix + withAmount)
            }
        }

        // Fallback to exact untouched original payload with bank-specific prefix
        results.add(targetPrefix + payload)

        // Fallback to exact original decoded URL if it was a web link
        if (clean.startsWith("https://") || clean.startsWith("http://")) {
            results.add(clean)
        }

        // Universal PayQR router as final fallback
        results.add(universalPrefix + payload)

        return results.toList()
    }

    private fun sanitizeOrderCode(raw: String): String {
        return raw.trim()
            .removePrefix("#")
            .uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }
            .take(25)
    }

    private fun injectAmountIfChecksumVerified(
        payload: String,
        amountKgs: Int,
        orderCode: String
    ): String? {
        val fields = parseTlv(payload) ?: return null
        val origChecksumEntry = fields.lastOrNull { it.first == "63" } ?: return null
        val origChecksum = origChecksumEntry.second.uppercase()
        if (origChecksum.length != 4) return null

        val idx63 = payload.lastIndexOf("6304")
        if (idx63 < 0 || idx63 + 8 != payload.length) return null

        val bodyWithout6304 = payload.substring(0, idx63)
        val bodyWith6304 = payload.substring(0, idx63 + 4)

        val algo = when {
            sha256Last4(bodyWith6304) == origChecksum -> ChecksumAlgo.SHA256_WITH_6304
            sha256Last4(bodyWithout6304) == origChecksum -> ChecksumAlgo.SHA256_WITHOUT_6304
            crc16Ccitt(bodyWith6304) == origChecksum -> ChecksumAlgo.CRC16_WITH_6304
            else -> ChecksumAlgo.UNKNOWN
        }
        if (algo == ChecksumAlgo.UNKNOWN) return null

        // Match original Tag 54 style (decimal "100.00" vs integer tyiyn "10000")
        val existing54 = fields.firstOrNull { it.first == "54" }?.second
        val amountValue = if (existing54 != null && existing54.contains('.')) {
            "%d.00".format(amountKgs)
        } else {
            // NBKR ELQR default: integer tyiyn (1 KGS = 100 tyiyn)
            (amountKgs.toLong() * 100L).toString()
        }
        if (amountValue.length > 13) return null

        val updatedFields = mutableListOf<Pair<String, String>>()
        var inserted54 = false
        var inserted62 = orderCode.isEmpty()
        for ((tag, value) in fields) {
            if (tag == "63") continue
            if (tag == "01" && value == "11") {
                // Keep initiation method as dynamic (12) when injecting an exact amount
                updatedFields.add("01" to "12")
            } else if (tag == "54") {
                updatedFields.add("54" to amountValue)
                inserted54 = true
            } else if (tag == "62" && orderCode.isNotEmpty()) {
                val updated62 = upsertPurposeInTag62(value, orderCode)
                if (updated62 != null && updated62.length <= 99) {
                    updatedFields.add("62" to updated62)
                    inserted62 = true
                } else {
                    updatedFields.add(tag to value)
                    inserted62 = true
                }
            } else {
                val tagNum = tag.toIntOrNull()
                if (!inserted54 && tagNum != null && tagNum > 54) {
                    updatedFields.add("54" to amountValue)
                    inserted54 = true
                }
                if (!inserted62 && tagNum != null && tagNum > 62) {
                    val tag62Val = "08%02d%s".format(orderCode.length, orderCode)
                    updatedFields.add("62" to tag62Val)
                    inserted62 = true
                }
                updatedFields.add(tag to value)
            }
        }
        if (!inserted54) {
            updatedFields.add("54" to amountValue)
        }
        if (!inserted62 && orderCode.isNotEmpty()) {
            val tag62Val = "08%02d%s".format(orderCode.length, orderCode)
            updatedFields.add("62" to tag62Val)
        }

        val sb = StringBuilder()
        for ((tag, value) in updatedFields) {
            sb.append(tag)
            sb.append("%02d".format(value.length))
            sb.append(value)
        }
        val newBodyWithout6304 = sb.toString()
        val newBodyWith6304 = newBodyWithout6304 + "6304"

        val newChecksum = when (algo) {
            ChecksumAlgo.SHA256_WITH_6304 -> sha256Last4(newBodyWith6304)
            ChecksumAlgo.SHA256_WITHOUT_6304 -> sha256Last4(newBodyWithout6304)
            ChecksumAlgo.CRC16_WITH_6304 -> crc16Ccitt(newBodyWith6304)
            ChecksumAlgo.UNKNOWN -> return null
        }

        return newBodyWith6304 + newChecksum
    }

    private fun upsertPurposeInTag62(existingValue: String, orderCode: String): String? {
        val subFields = parseTlv(existingValue) ?: return null
        val updated = mutableListOf<Pair<String, String>>()
        var replaced = false
        for ((subTag, subVal) in subFields) {
            if (subTag == "08") {
                val combined = if (subVal.contains(orderCode)) subVal else orderCode
                updated.add("08" to combined.take(25))
                replaced = true
            } else {
                updated.add(subTag to subVal)
            }
        }
        if (!replaced) {
            updated.add("08" to orderCode.take(25))
        }
        val sb = StringBuilder()
        for ((subTag, subVal) in updated) {
            sb.append(subTag)
            sb.append("%02d".format(subVal.length))
            sb.append(subVal)
        }
        return sb.toString()
    }

    private fun parseTlv(data: String): List<Pair<String, String>>? {
        val result = mutableListOf<Pair<String, String>>()
        var i = 0
        while (i + 4 <= data.length) {
            val tag = data.substring(i, i + 2)
            val lenStr = data.substring(i + 2, i + 4)
            val len = lenStr.toIntOrNull() ?: return null
            if (len < 0 || i + 4 + len > data.length) return null
            val value = data.substring(i + 4, i + 4 + len)
            result.add(tag to value)
            i += 4 + len
        }
        return if (i == data.length && result.isNotEmpty()) result else null
    }

    private fun sha256Last4(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02X".format(it) }
        return hex.takeLast(4)
    }

    private fun crc16Ccitt(input: String): String {
        var crc = 0xFFFF
        val bytes = input.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return "%04X".format(crc and 0xFFFF)
    }

    private fun decodeQrFromBitmap(src: Bitmap): String? {
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        val reader = MultiFormatReader().apply { setHints(hints) }

        val candidates = listOf(src, scaleUpIfSmall(src))
        for (bmp in candidates) {
            val w = bmp.width
            val h = bmp.height
            if (w <= 0 || h <= 0) continue
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val attempts = listOf(
                BinaryBitmap(HybridBinarizer(source)),
                BinaryBitmap(GlobalHistogramBinarizer(source))
            )
            for (binary in attempts) {
                val text = runCatching { reader.decode(binary).text }.getOrNull()
                if (!text.isNullOrBlank()) {
                    if (bmp !== src) bmp.recycle()
                    return text
                }
                reader.reset()
            }
            if (bmp !== src) bmp.recycle()
        }
        return null
    }

    private fun scaleUpIfSmall(bmp: Bitmap): Bitmap {
        val minSide = minOf(bmp.width, bmp.height)
        return if (minSide in 1..420) {
            val factor = (640f / minSide).coerceIn(1.5f, 3f)
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * factor).toInt(),
                (bmp.height * factor).toInt(),
                false
            )
        } else {
            bmp
        }
    }

    private fun decodeBase64Bitmap(raw: String): Bitmap? = runCatching {
        val clean = if (raw.contains(',')) raw.substringAfter(',') else raw
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    private fun downloadBitmapSafe(urlStr: String): Bitmap? {
        if (!urlStr.startsWith("https://")) return null
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                if (conn.contentLength > MAX_QR_DOWNLOAD_BYTES) return@runCatching null
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                conn.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_QR_DOWNLOAD_BYTES) return@runCatching null
                        out.write(buf, 0, read)
                    }
                }
                val bytes = out.toByteArray()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
