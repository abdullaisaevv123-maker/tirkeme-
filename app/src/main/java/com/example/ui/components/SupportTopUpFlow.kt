package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalSupportStrings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentBankItem

enum class ChatTopUpStep {
    IDLE,
    ASK_AMOUNT,
    ASK_BANK,
    WAIT_RECEIPT
}

data class ChatTopUpFlowState(
    val step: ChatTopUpStep = ChatTopUpStep.IDLE,
    val amountKgs: Int = 0,
    val selectedBank: PaymentBankItem? = null,
    val orderCode: String = ""
)

fun generateTopUpOrderCode(): String = "CM-%04d".format((1000..9999).random())

private val QUICK_AMOUNTS_KGS = listOf(100, 200, 500, 1000)

/**
 * Streamlined direct top-up flow:
 *   1. "Канча сом?" (quick-pick chips + numeric input)
 *   2. "Кайсы банкка?" (tapping a bank immediately jumps into that exact bank app with ZERO intermediate QR / copy / share UI)
 *   3. Minimal "Чекти жөнөтүү" button waiting for the user to attach their receipt when returning from the bank.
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

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSubmitReceiptUri(uri)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Step 1: "Канча сом?"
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

        // Step 2: Chosen amount + bank selector (tapping launches that bank app immediately!)
        if (flowState.step == ChatTopUpStep.ASK_BANK) {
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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

        // Step 3: Minimal receipt upload button + unique reference code after jumping directly into the bank app
        if (flowState.step == ChatTopUpStep.WAIT_RECEIPT && flowState.selectedBank != null) {
            val bank = flowState.selectedBank
            val codeSuffix = if (flowState.orderCode.isNotBlank()) " • #${flowState.orderCode}" else ""
            GuidedUserBubble(
                roleLabel = sp.supportRoleUser,
                text = "${bank.name} • ${flowState.amountKgs} ${w.walletCurrency}$codeSuffix"
            )
            GuidedPromptBubble(roleLabel = sp.supportRoleAdmin) {
                Text(
                    text = v4.chatFlowTransferAndSendReceipt,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (flowState.orderCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = v4.chatFlowOrderCodeLabel(flowState.orderCode),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(v4.chatFlowSendReceiptBtn, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onCancelFlow,
                    enabled = !isSubmittingTopUp,
                    modifier = Modifier.height(48.dp)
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
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 4.dp,
                bottomEnd = 18.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 4.dp
            ),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
