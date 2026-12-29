package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.data.LocalAppStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentBankItem
import com.example.data.SupportMessageItem
import com.example.data.SupportMessageRole
import com.example.data.SupportThreadItem
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.ChatImagePreviewDialog
import com.example.ui.components.ChatMediaInputButtons
import com.example.ui.components.ChatPendingPhotoBar
import com.example.ui.components.ChatTopUpFlowState
import com.example.ui.components.ChatTopUpStep
import com.example.ui.components.PillBadge
import com.example.ui.components.SupportTopUpFlowBubbles
import com.example.ui.components.VoiceMessageBubblePlayer
import com.example.ui.components.generateTopUpOrderCode
import com.example.ui.components.openBankAppDirectly
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportChatScreen(
    thread: SupportThreadItem?,
    messages: List<SupportMessageItem>,
    paymentBanks: List<PaymentBankItem> = emptyList(),
    balanceKgs: Long = 0L,
    hasPendingTopUp: Boolean = false,
    isSubmittingTopUp: Boolean = false,
    incomingSharedPhotoUri: Uri? = null,
    onConsumeSharedPhotoUri: () -> Unit = {},
    onSendMessage: (String) -> Unit,
    onSendPhoto: (Uri) -> Unit = {},
    onSendVoice: (audioBase64: String, durationSec: Int) -> Unit = { _, _ -> },
    onSubmitTopUpReceipt: (bank: PaymentBankItem?, amountKgs: Int, receiptUri: Uri, note: String) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val sp = LocalSupportStrings.current
    val v4 = LocalV4Strings.current
    val context = LocalContext.current
    val isWaitingForAdmin = thread?.awaitingAdminReply == true

    var draft by remember { mutableStateOf("") }
    var isVoiceRecording by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var previewImageB64 by remember { mutableStateOf<String?>(null) }
    var flowState by remember { mutableStateOf(ChatTopUpFlowState()) }
    var isOpeningBank by remember { mutableStateOf(false) }
    var awaitingBankReturn by remember { mutableStateOf(false) }
    var bankLaunchedAtMillis by remember { mutableLongStateOf(0L) }
    var showReturnReceiptDialog by remember { mutableStateOf(false) }
    val bankLaunchScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    val returnReceiptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showReturnReceiptDialog = false
            val codeNote = if (flowState.orderCode.isNotBlank()) "Код: #${flowState.orderCode}" else ""
            onSubmitTopUpReceipt(flowState.selectedBank, flowState.amountKgs, uri, codeNote)
        }
    }

    val currentAwaitingReturn by rememberUpdatedState(awaitingBankReturn)
    val currentLaunchedAt by rememberUpdatedState(bankLaunchedAtMillis)
    val currentFlowState by rememberUpdatedState(flowState)
    val currentWaitingAdmin by rememberUpdatedState(isWaitingForAdmin)
    val currentHasPending by rememberUpdatedState(hasPendingTopUp)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && currentAwaitingReturn) {
                val elapsed = System.currentTimeMillis() - currentLaunchedAt
                if (elapsed >= 1200L) {
                    awaitingBankReturn = false
                    if (currentFlowState.step == ChatTopUpStep.WAIT_RECEIPT &&
                        currentFlowState.selectedBank != null &&
                        !currentWaitingAdmin &&
                        !currentHasPending
                    ) {
                        showReturnReceiptDialog = true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        if (flowState.step != ChatTopUpStep.IDLE && !isSubmittingTopUp) {
            flowState = ChatTopUpFlowState()
            awaitingBankReturn = false
            showReturnReceiptDialog = false
            draft = ""
        } else {
            onBack()
        }
    }

    LaunchedEffect(isWaitingForAdmin) {
        if (isWaitingForAdmin) {
            flowState = ChatTopUpFlowState()
            awaitingBankReturn = false
            showReturnReceiptDialog = false
            pendingPhotoUri = null
            draft = ""
        }
    }

    LaunchedEffect(incomingSharedPhotoUri) {
        val uri = incomingSharedPhotoUri ?: return@LaunchedEffect
        pendingPhotoUri = uri
        onConsumeSharedPhotoUri()
    }

    val totalScrollItems = messages.size + if (flowState.step != ChatTopUpStep.IDLE) 1 else 0
    LaunchedEffect(totalScrollItems, flowState.step) {
        if (totalScrollItems > 0) {
            runCatching { listState.animateScrollToItem(totalScrollItems - 1) }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(sp.supportScreenTitle, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("support_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.close)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isWaitingForAdmin) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.HourglassTop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        v4.walletTopUpFlowChecking,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        v4.walletTopUpFlowCheckingBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        pendingPhotoUri?.let { uri ->
                            ChatPendingPhotoBar(
                                photoUri = uri,
                                sendLabel = if (flowState.step == ChatTopUpStep.WAIT_RECEIPT) v4.chatFlowSendReceiptBtn else sp.supportSendBtn,
                                cancelContentDescription = s.cancel,
                                onConfirmSend = {
                                    pendingPhotoUri = null
                                    if (flowState.step == ChatTopUpStep.WAIT_RECEIPT) {
                                        val codeNote = if (flowState.orderCode.isNotBlank()) "Код: #${flowState.orderCode}" else ""
                                        onSubmitTopUpReceipt(flowState.selectedBank, flowState.amountKgs, uri, codeNote)
                                    } else {
                                        onSendPhoto(uri)
                                    }
                                },
                                onCancel = { pendingPhotoUri = null }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ChatMediaInputButtons(
                                enabled = !isWaitingForAdmin && !isSubmittingTopUp,
                                onPhotoSelected = { uri -> pendingPhotoUri = uri },
                                onVoiceRecorded = onSendVoice,
                                onRecordingStateChange = { rec, _, _, _ -> isVoiceRecording = rec }
                            )
                            if (!isVoiceRecording && !isWaitingForAdmin && !hasPendingTopUp && flowState.step == ChatTopUpStep.IDLE) {
                                FilledTonalButton(
                                    onClick = {
                                        flowState = ChatTopUpFlowState(step = ChatTopUpStep.ASK_AMOUNT)
                                        draft = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("support_transfer_btn")
                                ) {
                                    Icon(
                                        Icons.Outlined.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(v4.walletTopUpActionBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (!isVoiceRecording) {
                            val isAskingAmount = flowState.step == ChatTopUpStep.ASK_AMOUNT && !isWaitingForAdmin
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = {
                                        if (!isWaitingForAdmin) {
                                            draft = if (isAskingAmount) it.filter(Char::isDigit).take(7) else it.take(1000)
                                        }
                                    },
                                    enabled = !isWaitingForAdmin && !isSubmittingTopUp,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (isAskingAmount) KeyboardType.Number else KeyboardType.Text
                                    ),
                                    placeholder = {
                                        Text(
                                            when {
                                                isWaitingForAdmin -> v4.walletTopUpFlowChecking
                                                isAskingAmount -> v4.chatFlowAmountPlaceholder
                                                else -> sp.supportInputPlaceholder
                                            }
                                        )
                                    },
                                    maxLines = if (isAskingAmount) 1 else 3,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("support_message_input")
                                )
                                FilledIconButton(
                                    onClick = {
                                        val clean = draft.trim()
                                        if (isWaitingForAdmin || clean.isEmpty()) return@FilledIconButton
                                        if (isAskingAmount) {
                                            val amt = clean.filter(Char::isDigit).toIntOrNull()
                                            if (amt != null && amt in 1..1_000_000) {
                                                flowState = flowState.copy(
                                                    step = ChatTopUpStep.ASK_BANK,
                                                    amountKgs = amt
                                                )
                                                draft = ""
                                            } else {
                                                Toast.makeText(context, v4.chatFlowAmountInvalid, Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            onSendMessage(clean)
                                            draft = ""
                                        }
                                    },
                                    enabled = !isWaitingForAdmin && !isSubmittingTopUp && draft.trim().isNotEmpty(),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("support_send_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = sp.supportSendBtn
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Persistent Balance & Top-Up bar (stays visible every time user opens Tech Support)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LocalWalletStrings.current.walletBalanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${balanceKgs} сом",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (!isWaitingForAdmin && !hasPendingTopUp && flowState.step == ChatTopUpStep.IDLE) {
                        FilledTonalButton(
                            onClick = {
                                flowState = ChatTopUpFlowState(step = ChatTopUpStep.ASK_AMOUNT)
                                draft = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("support_header_topup_btn")
                        ) {
                            Icon(
                                Icons.Outlined.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(v4.walletTopUpActionBtn, fontWeight = FontWeight.Bold)
                        }
                    } else if (isWaitingForAdmin || hasPendingTopUp) {
                        PillBadge(
                            text = v4.walletTopUpFlowChecking,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            if (messages.isEmpty() && flowState.step == ChatTopUpStep.IDLE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            sp.supportEmptyUserTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            sp.supportEmptyUserBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (!isWaitingForAdmin && !hasPendingTopUp) {
                            Button(
                                onClick = {
                                    flowState = ChatTopUpFlowState(step = ChatTopUpStep.ASK_AMOUNT)
                                    draft = ""
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("support_empty_transfer_btn")
                            ) {
                                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(v4.walletTopUpActionBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderRole == SupportMessageRole.USER || msg.senderRole == SupportMessageRole.SYSTEM
                        SupportMessageBubble(
                            message = msg,
                            isMine = isMine,
                            isPeerRead = if (isMine) msg.readByAdmin else msg.readByUser,
                            onImageClick = { b64 -> previewImageB64 = b64 }
                        )
                    }
                    if (flowState.step != ChatTopUpStep.IDLE) {
                        item(key = "guided_topup_flow") {
                            SupportTopUpFlowBubbles(
                                flowState = flowState,
                                paymentBanks = paymentBanks,
                                isSubmittingTopUp = isSubmittingTopUp,
                                onSelectAmount = { amt ->
                                    flowState = flowState.copy(step = ChatTopUpStep.ASK_BANK, amountKgs = amt)
                                    draft = ""
                                },
                                onSelectBank = { bank ->
                                    if (isOpeningBank) return@SupportTopUpFlowBubbles
                                    val amt = flowState.amountKgs
                                    val orderCode = generateTopUpOrderCode()
                                    flowState = flowState.copy(
                                        step = ChatTopUpStep.WAIT_RECEIPT,
                                        selectedBank = bank,
                                        orderCode = orderCode
                                    )
                                    awaitingBankReturn = true
                                    bankLaunchedAtMillis = System.currentTimeMillis()
                                    showReturnReceiptDialog = false
                                    if (!isWaitingForAdmin) {
                                        onSendMessage(v4.chatFlowIntentNote(orderCode, bank.name, amt))
                                    }
                                    bankLaunchScope.launch {
                                        isOpeningBank = true
                                        try {
                                            openBankAppDirectly(
                                                context = context,
                                                bank = bank,
                                                amountKgs = amt,
                                                orderCode = orderCode
                                            )
                                        } finally {
                                            isOpeningBank = false
                                        }
                                    }
                                },
                                onSubmitReceiptUri = { uri ->
                                    showReturnReceiptDialog = false
                                    val codeNote = if (flowState.orderCode.isNotBlank()) "Код: #${flowState.orderCode}" else ""
                                    onSubmitTopUpReceipt(flowState.selectedBank, flowState.amountKgs, uri, codeNote)
                                },
                                onCancelFlow = {
                                    flowState = ChatTopUpFlowState()
                                    awaitingBankReturn = false
                                    showReturnReceiptDialog = false
                                    draft = ""
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReturnReceiptDialog && flowState.step == ChatTopUpStep.WAIT_RECEIPT && flowState.selectedBank != null && !isWaitingForAdmin && !hasPendingTopUp) {
        val bank = flowState.selectedBank!!
        AlertDialog(
            onDismissRequest = { showReturnReceiptDialog = false },
            icon = { BankLogoBadge(bankName = bank.name, size = 44.dp) },
            title = {
                Text(
                    text = v4.returnReceiptTitle,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = v4.returnReceiptBody(bank.name, flowState.amountKgs, flowState.orderCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (flowState.orderCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = v4.chatFlowOrderCodeLabel(flowState.orderCode),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        returnReceiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSubmittingTopUp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("return_attach_receipt_btn")
                ) {
                    Text(v4.returnReceiptAttachBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReturnReceiptDialog = false },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("return_later_btn")
                ) {
                    Text(v4.returnReceiptLaterBtn)
                }
            }
        )
    }

    previewImageB64?.let { b64 ->
        ChatImagePreviewDialog(imageBase64 = b64, onDismiss = { previewImageB64 = null })
    }
}

@Composable
fun SupportMessageBubble(
    message: SupportMessageItem,
    isMine: Boolean,
    isPeerRead: Boolean = if (isMine) message.readByAdmin else message.readByUser,
    onImageClick: ((String) -> Unit)? = null
) {
    val sp = LocalSupportStrings.current
    val receiptBmp by rememberBase64Bitmap(message.receiptThumbBase64)
    val timeLabel = remember(message.createdAtMillis) {
        if (message.createdAtMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAtMillis))
        } else ""
    }
    val roleLabel = when (message.senderRole) {
        SupportMessageRole.ADMIN -> sp.supportRoleAdmin
        SupportMessageRole.USER -> sp.supportRoleUser
        SupportMessageRole.SYSTEM -> sp.supportRoleSystem
    }

    val containerColor = when {
        message.senderRole == SupportMessageRole.SYSTEM ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        message.senderRole == SupportMessageRole.SYSTEM ->
            MaterialTheme.colorScheme.onSecondaryContainer
        isMine -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            border = if (!isMine && message.senderRole != SupportMessageRole.SYSTEM) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            } else null,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillBadge(
                        text = roleLabel,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                    }
                }
                val bmp = receiptBmp
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = roleLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = onImageClick != null && message.receiptThumbBase64.isNotBlank()) {
                                onImageClick?.invoke(message.receiptThumbBase64)
                            }
                    )
                }
                if (message.audioBase64.isNotBlank()) {
                    VoiceMessageBubblePlayer(
                        messageId = message.id,
                        audioBase64 = message.audioBase64,
                        durationSec = message.audioDurationSec,
                        contentColor = contentColor
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor
                    )
                }
                if (isMine) {
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isPeerRead) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                            contentDescription = null,
                            tint = if (isPeerRead) Color(0xFF0EA5E9) else contentColor.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
