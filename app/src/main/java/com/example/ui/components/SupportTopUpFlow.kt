package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalSupportStrings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentBankItem
import com.example.ui.screens.rememberBase64Bitmap

enum class ChatTopUpStep {
    IDLE,
    ASK_AMOUNT,
    ASK_BANK,
    SHOW_QR
}

data class ChatTopUpFlowState(
    val step: ChatTopUpStep = ChatTopUpStep.IDLE,
    val amountKgs: Int = 0,
    val selectedBank: PaymentBankItem? = null
)

private val QUICK_AMOUNTS_KGS = listOf(100, 200, 500, 1000)

/**
 * Renders the guided in-chat top-up prompts inside SupportChatScreen:
 *   1. "Канча сом?" (with quick-pick chips + numeric input in chat bar)
 *   2. "Кайсы банкка?" (renders Admin-managed paymentBanks)
 *   3. Bank QR card with "Которуп чекти жөнөтүңүз", MBank launcher, and "Чекти жөнөтүү".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportTopUpFlowBubbles(
    flowState: ChatTopUpFlowState,
    paymentBanks: List<PaymentBankItem>,
    isSubmittingTopUp: Boolean,
    onSelectAmount: (Int) -> Unit,
    onSelectBank: (PaymentBankItem) -> Unit,
    onSubmitReceiptUri: (Uri) -> Unit,
    onCancelFlow: () -> Unit
) {
    if (flowState.step == ChatTopUpStep.IDLE) return

    val sp = LocalSupportStrings.current
    val v4 = LocalV4Strings.current
    val w = LocalWalletStrings.current
    val context = LocalContext.current

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSubmitReceiptUri(uri)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Step 1 prompt: "Канча сом?"
        GuidedPromptBubble(roleLabel = sp.supportRoleAdmin) {
            Text(
                text = v4.chatFlowAskAmount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (flowState.step == ChatTopUpStep.ASK_AMOUNT) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_AMOUNTS_KGS.forEach { amt ->
                        FilledTonalButton(
                            onClick = { onSelectAmount(amt) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("support_flow_amount_$amt")
                        ) {
                            Text("$amt ${w.walletCurrency}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                TextButton(
                    onClick = onCancelFlow,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(v4.chatFlowCancelBtn)
                }
            }
        }

        // Step 2: User's chosen amount + "Кайсы банкка?"
        if (flowState.step == ChatTopUpStep.ASK_BANK || flowState.step == ChatTopUpStep.SHOW_QR) {
            GuidedUserBubble(
                roleLabel = sp.supportRoleUser,
                text = "${flowState.amountKgs} ${w.walletCurrency}"
            )
            GuidedPromptBubble(roleLabel = sp.supportRoleAdmin) {
                Text(
                    text = v4.chatFlowAskBank,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (flowState.step == ChatTopUpStep.ASK_BANK) {
                    if (paymentBanks.isEmpty()) {
                        Text(
                            text = v4.chatFlowNoBanks,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            paymentBanks.forEach { bank ->
                                OutlinedButton(
                                    onClick = { onSelectBank(bank) },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .testTag("support_flow_bank_${bank.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BankLogoBadge(bankName = bank.name, size = 40.dp)
                                        Text(
                                            text = bank.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = onCancelFlow,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(v4.chatFlowCancelBtn)
                    }
                }
            }
        }

        // Step 3: Selected bank + QR card + "Которуп чекти жөнөтүңүз"
        val selectedBank = flowState.selectedBank
        if (flowState.step == ChatTopUpStep.SHOW_QR && selectedBank != null) {
            GuidedUserBubble(
                roleLabel = sp.supportRoleUser,
                text = selectedBank.name
            )
            val qrBmp by rememberBase64Bitmap(selectedBank.qrThumbBase64)
            val decodedQr = qrBmp?.takeIf { !it.isRecycled }

            GuidedPromptBubble(roleLabel = sp.supportRoleAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BankLogoBadge(bankName = selectedBank.name, size = 36.dp)
                        Text(
                            text = selectedBank.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PillBadge(
                        text = "${flowState.amountKgs} ${w.walletCurrency}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (decodedQr != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Image(
                            bitmap = decodedQr.asImageBitmap(),
                            contentDescription = "${selectedBank.name} QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(200.dp)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }

                if (selectedBank.accountNumber.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedBank.accountNumber,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedBank.recipientName.isNotBlank()) {
                                Text(
                                    selectedBank.recipientName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = {
                            copyBankAccountQuietly(context, selectedBank.accountNumber)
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
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = v4.chatFlowTransferAndSendReceipt,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Бул бирдиктүү QR код Кыргызстандын бардык банктарына жарайт • Чекти «Chempion Men» тиркемесине бөлүшүңүз",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        transferViaBankApp(
                            context = context,
                            bank = selectedBank,
                            qrBitmap = decodedQr,
                            v4 = v4,
                            amountKgs = flowState.amountKgs
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("support_flow_open_bank_btn")
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = v4.chatFlowOpenBankBtn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (decodedQr != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val saved = saveQrBitmapToGallery(
                                    context = context,
                                    bitmap = decodedQr,
                                    fileName = "QR_${sanitizeQrFileName(selectedBank.name)}_${System.currentTimeMillis()}"
                                )
                                Toast.makeText(
                                    context,
                                    if (saved) v4.qrSavedToast else v4.qrSaveFailedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = v4.qrSaveBtn, modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                shareQrBitmap(
                                    context = context,
                                    bank = selectedBank,
                                    qrBitmap = decodedQr,
                                    v4 = v4
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = v4.transferShareBtn, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Button(
                    onClick = {
                        receiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSubmittingTopUp,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("support_flow_send_receipt_btn")
                ) {
                    if (isSubmittingTopUp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(v4.chatFlowSendReceiptBtn, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onCancelFlow,
                    enabled = !isSubmittingTopUp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .height(48.dp)
                ) {
                    Text(v4.chatFlowCancelBtn)
                }
            }
        }
    }
}

@Composable
private fun GuidedPromptBubble(
    roleLabel: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PillBadge(
                    text = roleLabel,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                content()
            }
        }
    }
}

@Composable
private fun GuidedUserBubble(
    roleLabel: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp),
            modifier = Modifier.widthIn(max = 260.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PillBadge(
                    text = roleLabel,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
