package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentBankItem
import com.example.data.PaymentSettings
import com.example.data.PaywallTarget
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.data.V4Strings
import com.example.ui.screens.rememberBase64Bitmap

/**
 * Minimal WalletTopUpSheet:
 * Shows only the user's current balance and a single primary "Толуктоо" button
 * that navigates straight to the Admin/Support chat where the guided
 * transfer flow ("Которуу" → amount → bank → QR → receipt) runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTopUpSheet(
    balanceKgs: Long,
    paymentBanks: List<PaymentBankItem>,
    paymentSettings: PaymentSettings,
    myRequests: List<TopUpRequestItem>,
    isSubmitting: Boolean,
    onSubmitDynamicRequest: (
        bankItem: PaymentBankItem?,
        amountKgs: Int,
        senderPhone: String,
        receiptUri: Uri?,
        note: String
    ) -> Unit,
    onOpenSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val v4 = LocalV4Strings.current
    val hasPendingRequest = remember(myRequests) { myRequests.any { it.status == TopUpStatus.PENDING } }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = w.walletBalanceLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
                    Icon(Icons.Outlined.Close, contentDescription = s.close)
                }
            }

            // Current Balance Banner
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = w.walletBalanceLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$balanceKgs ${w.walletCurrency}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            if (hasPendingRequest) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HourglassTop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = v4.walletTopUpFlowChecking,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onOpenSupport()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wallet_go_to_support_topup_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SupportAgent,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = v4.walletTopUpActionBtn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasePaywallSheet(
    target: PaywallTarget,
    balanceKgs: Long,
    isPurchasing: Boolean,
    onBuy: () -> Unit,
    onOpenTopUp: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val bmp by rememberBase64Bitmap(target.coverThumbBase64)
    val canAfford = balanceKgs >= target.priceKgs

    ModalBottomSheet(
        onDismissRequest = { if (!isPurchasing) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Text(w.paywallTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = { if (!isPurchasing) onDismiss() }) {
                    Icon(Icons.Outlined.Close, contentDescription = s.close)
                }
            }
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().height(170.dp)) {
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                    val decoded = bmp
                    if (decoded != null && !decoded.isRecycled) {
                        Image(bitmap = decoded.asImageBitmap(), contentDescription = target.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.8f))))
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(target.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        PillBadge(text = "${target.priceKgs} ${w.walletCurrency}", containerColor = Color(0xFFD4AF37), contentColor = Color(0xFF1A1405))
                    }
                }
            }
            if (target.previewText.isNotBlank()) {
                Text(target.previewText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(w.walletBalanceLabel, style = MaterialTheme.typography.bodyMedium)
                    Text("$balanceKgs ${w.walletCurrency}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = if (canAfford) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
            if (canAfford) {
                Button(
                    onClick = onBuy,
                    enabled = !isPurchasing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("paywall_buy_button")
                ) {
                    if (isPurchasing) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text(w.paywallBuyBtn(target.priceKgs), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onOpenTopUp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("paywall_topup_button")
                ) {
                    Text(w.walletTopUpBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private const val MBANK_PACKAGE = "com.maanavan.mb_kyrgyzstan"

internal fun sanitizeQrFileName(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_').ifBlank { "bank" }
}

private fun writeShareableQrPng(context: Context, bitmap: Bitmap): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(dir, "bank_qr.png")
        FileOutputStream(file).use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

private fun buildQrShareIntent(uri: Uri, targetPackage: String? = null): Intent {
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("bank_qr", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (!targetPackage.isNullOrBlank()) {
            setPackage(targetPackage)
        }
    }
}

internal fun copyBankAccountQuietly(context: Context, accountNumber: String) {
    val clean = accountNumber.trim()
    if (clean.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("bank_account", clean))
}

internal fun shareQrBitmap(
    context: Context,
    bank: PaymentBankItem,
    qrBitmap: Bitmap,
    v4: V4Strings
) {
    copyBankAccountQuietly(context, bank.accountNumber)
    val qrUri = writeShareableQrPng(context, qrBitmap) ?: run {
        Toast.makeText(context, v4.qrSaveFailedToast, Toast.LENGTH_SHORT).show()
        return
    }
    val chooser = Intent.createChooser(buildQrShareIntent(qrUri), v4.transferShareTitle).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(chooser)
    }.onFailure {
        Toast.makeText(context, v4.qrSaveFailedToast, Toast.LENGTH_SHORT).show()
    }
}

internal fun transferViaBankApp(
    context: Context,
    bank: PaymentBankItem,
    qrBitmap: Bitmap?,
    v4: V4Strings
) {
    copyBankAccountQuietly(context, bank.accountNumber)
    val savedToGallery = if (qrBitmap != null && !qrBitmap.isRecycled) {
        saveQrBitmapToGallery(
            context = context,
            bitmap = qrBitmap,
            fileName = "QR_${sanitizeQrFileName(bank.name)}_${System.currentTimeMillis()}"
        )
    } else false

    val qrUri = if (qrBitmap != null && !qrBitmap.isRecycled) {
        writeShareableQrPng(context, qrBitmap)
    } else null

    val pm = context.packageManager

    // 1. Try handing the QR PNG directly to MBank if it accepts ACTION_SEND for image/png
    if (qrUri != null) {
        val directShareIntent = buildQrShareIntent(qrUri, targetPackage = MBANK_PACKAGE)
        if (directShareIntent.resolveActivity(pm) != null) {
            val started = runCatching {
                context.startActivity(directShareIntent)
            }.isSuccess
            if (started) {
                Toast.makeText(
                    context,
                    if (savedToGallery) v4.transferQrSavedMbankToast else v4.transferOpenedMbankToast,
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }
    }

    // 2. Otherwise launch MBank directly (QR is already saved at the top of Gallery + number copied)
    val launchMbank = pm.getLaunchIntentForPackage(MBANK_PACKAGE)
    if (launchMbank != null) {
        launchMbank.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val started = runCatching {
            context.startActivity(launchMbank)
        }.isSuccess
        if (started) {
            Toast.makeText(
                context,
                if (savedToGallery) v4.transferQrSavedMbankToast else v4.transferOpenedMbankToast,
                Toast.LENGTH_LONG
            ).show()
            return
        }
    }

    // 3. If MBank isn't installed, open the system Share sheet for the QR so user can pick any banking app
    if (qrUri != null) {
        val chooser = Intent.createChooser(buildQrShareIntent(qrUri), v4.transferShareTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (runCatching { context.startActivity(chooser) }.isSuccess) {
            return
        }
    }

    // 4. Final fallback: open MBank in Play Store
    val storeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$MBANK_PACKAGE"))
    val webStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$MBANK_PACKAGE"))
    if (runCatching { context.startActivity(storeIntent) }.isFailure &&
        runCatching { context.startActivity(webStoreIntent) }.isFailure
    ) {
        Toast.makeText(context, v4.transferNoAppToast, Toast.LENGTH_SHORT).show()
    }
}

internal fun saveQrBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
    return runCatching {
        val nowMs = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.DATE_ADDED, nowMs / 1000L)
            put(MediaStore.Images.Media.DATE_TAKEN, nowMs)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ChempionMen")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}
