package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentBankItem
import com.example.data.PaymentSettings
import com.example.data.PaywallTarget
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.ui.screens.rememberBase64Bitmap

/**
 * Upgraded V2 WalletTopUpSheet:
 * - Dynamic bank selector from Admin-managed `paymentBanks`
 * - Large crisp QR code image for selected bank + copyable account number
 * - Exact message under QR: "Ушуга акча которсоңуз, балансыңызды колдоо кызматы толуктап коёт."
 * - Optional/flexible transfer amount + required receipt screenshot upload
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
    val sp = LocalSupportStrings.current
    val v2 = LocalV2Strings.current
    val v4 = LocalV4Strings.current
    val context = LocalContext.current
    val hasPendingRequest = remember(myRequests) { myRequests.any { it.status == TopUpStatus.PENDING } }

    var selectedBankId by remember(paymentBanks) {
        mutableStateOf(paymentBanks.firstOrNull()?.id.orEmpty())
    }
    val selectedBank = paymentBanks.find { it.id == selectedBankId } ?: paymentBanks.firstOrNull()

    var amountText by remember { mutableStateOf("") }
    var senderPhone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) receiptUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(w.topUpTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(w.topUpSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
                    Icon(Icons.Outlined.Close, contentDescription = s.close)
                }
            }

            // Balance Banner
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(w.walletBalanceLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        Text("$balanceKgs ${w.walletCurrency}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            if (hasPendingRequest) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.HourglassTop, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(sp.receiptSentBannerTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text(sp.receiptSentBannerBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        OutlinedButton(
                            onClick = { onDismiss(); onOpenSupport() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Outlined.SupportAgent, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(sp.receiptGoToSupportBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Dynamic Bank Selector
            if (paymentBanks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        v2.walletNoBanksTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Text(v2.walletChooseBank, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(paymentBanks, key = { it.id }) { bank ->
                        FilterChip(
                            selected = selectedBank?.id == bank.id,
                            onClick = { selectedBankId = bank.id },
                            label = { Text(bank.name, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                selectedBank?.let { bank ->
                    val qrBmp by rememberBase64Bitmap(bank.qrThumbBase64)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                bank.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val decodedQr = qrBmp
                            if (decodedQr != null && !decodedQr.isRecycled) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Image(
                                        bitmap = decodedQr.asImageBitmap(),
                                        contentDescription = "${bank.name} QR",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(210.dp)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val saved = saveQrBitmapToGallery(
                                            context = context,
                                            bitmap = decodedQr,
                                            fileName = "QR_${bank.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}"
                                        )
                                        Toast.makeText(
                                            context,
                                            if (saved) v4.qrSavedToast else v4.qrSaveFailedToast,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("wallet_save_qr_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = v4.qrSaveBtn,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(v4.qrSaveBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (bank.accountNumber.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(bank.accountNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (bank.recipientName.isNotBlank()) {
                                            Text(bank.recipientName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("bank_account", bank.accountNumber))
                                        Toast.makeText(context, w.topUpCopiedToast, Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = w.topUpCopyBtn)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = v2.walletQrSupportHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!hasPendingRequest) {
                HorizontalDivider()
                Text(v2.walletUploadReceiptTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
                    label = { Text(v2.walletOptionalAmountHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = senderPhone,
                    onValueChange = { senderPhone = it.take(40) },
                    label = { Text(w.topUpSenderPhoneLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("topup_pick_receipt_btn")
                ) {
                    Icon(Icons.Outlined.Image, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (receiptUri != null) w.topUpReceiptAttached else w.topUpAttachReceiptBtn, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onSubmitDynamicRequest(
                            selectedBank,
                            amountText.toIntOrNull() ?: 0,
                            senderPhone.trim(),
                            receiptUri,
                            note.trim()
                        )
                    },
                    enabled = !isSubmitting && receiptUri != null && selectedBank != null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("topup_submit_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.ReceiptLong, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(v2.walletSendReceiptBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Recent requests list
            if (myRequests.isNotEmpty()) {
                HorizontalDivider()
                Text(w.topUpHistoryTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                myRequests.take(5).forEach { req ->
                    val statusColor = when (req.status) {
                        TopUpStatus.PENDING -> MaterialTheme.colorScheme.secondary
                        TopUpStatus.APPROVED -> MaterialTheme.colorScheme.primary
                        TopUpStatus.REJECTED -> MaterialTheme.colorScheme.error
                    }
                    val statusText = when (req.status) {
                        TopUpStatus.PENDING -> w.topUpStatusPending
                        TopUpStatus.APPROVED -> w.topUpStatusApproved
                        TopUpStatus.REJECTED -> w.topUpStatusRejected
                    }
                    val shownAmount = if (req.approvedAmountKgs > 0) req.approvedAmountKgs else req.amountKgs
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "${req.bankName.ifBlank { req.bank.label }} • ${if (shownAmount > 0) "$shownAmount ${w.walletCurrency}" else "—"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            PillBadge(
                                text = statusText,
                                containerColor = statusColor.copy(alpha = 0.14f),
                                contentColor = statusColor
                            )
                        }
                    }
                }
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

private fun saveQrBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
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
