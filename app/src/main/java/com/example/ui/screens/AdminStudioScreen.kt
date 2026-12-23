package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CloudinarySettings
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalWalletStrings
import com.example.data.NewsItem
import com.example.data.PaymentSettings
import com.example.data.SelectedMediaInfo
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.SupportMessageItem
import com.example.data.SupportThreadItem
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.ui.components.AdminNewsSection
import com.example.ui.components.PillBadge
import kotlinx.coroutines.launch

/**
 * Full-screen 6th tab dedicated to the primary Admin account:
 * 0 = Upload (PDF / Video Shorts / Course + live non-secret Cloudinary config)
 * 1 = Manage published items across KY / RU / UZ
 * 2 = Receipts queue & MBank / O!Bank requisites
 * 3 = Tech Support live Q&A chat threads
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStudioScreen(
    initialSection: Int = 0,
    initialUploadType: UploadContentType = UploadContentType.PDF,
    defaultLanguage: AppLanguage,
    isCloudinaryConfigured: Boolean,
    cloudinarySettings: CloudinarySettings,
    isTestingCloudinary: Boolean,
    uploadProgress: Float?,
    isUploading: Boolean,
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allCourses: List<SharedCourseItem>,
    paymentSettings: PaymentSettings,
    topUpRequests: List<TopUpRequestItem>,
    supportThreads: List<SupportThreadItem>,
    activeSupportThread: SupportThreadItem?,
    activeSupportMessages: List<SupportMessageItem>,
    newsList: List<NewsItem> = emptyList(),
    isPublishingNews: Boolean = false,
    onInspectMedia: suspend (Uri) -> Result<SelectedMediaInfo>,
    onSaveCloudinarySettings: (CloudinarySettings) -> Unit,
    onTestCloudinary: (CloudinarySettings) -> Unit,
    onPublishPdf: (
        pdfUri: Uri,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onPublishVideo: (
        videoUri: Uri,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onPublishCourse: (
        imageUri: Uri?,
        title: String,
        summary: String,
        previewText: String,
        priceKgs: Int,
        instructions: String,
        category: String,
        durationMinutes: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onDeletePdf: (SharedPdfItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    onDeleteCourse: (SharedCourseItem) -> Unit,
    onSavePaymentSettings: (PaymentSettings) -> Unit,
    onApproveTopUp: (TopUpRequestItem) -> Unit,
    onRejectTopUp: (TopUpRequestItem) -> Unit,
    onSelectSupportThread: (SupportThreadItem?) -> Unit,
    onSendAdminReply: (SupportThreadItem, String) -> Unit,
    onPublishNews: (
        title: String,
        summary: String,
        body: String,
        category: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteNews: (NewsItem) -> Unit = {},
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val sp = LocalSupportStrings.current
    val ns = LocalNewsStrings.current
    val scope = rememberCoroutineScope()

    var section by remember(initialSection) { mutableIntStateOf(initialSection) }
    var contentType by remember(initialUploadType) { mutableStateOf(initialUploadType) }
    var targetLanguage by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var isAdult by remember { mutableStateOf(false) }

    // Upload form state
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("0") }
    var instructions by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("10") }
    var mainFileUri by remember { mutableStateOf<Uri?>(null) }
    var mainFileName by remember { mutableStateOf("") }
    var mainFileSizeBytes by remember { mutableStateOf(0L) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Cloudinary live config editor
    var cloudNameInput by remember(cloudinarySettings.cloudName) { mutableStateOf(cloudinarySettings.cloudName) }
    var presetInput by remember(cloudinarySettings.uploadPreset) { mutableStateOf(cloudinarySettings.uploadPreset) }
    var showCloudEditor by remember(isCloudinaryConfigured) { mutableStateOf(!isCloudinaryConfigured) }

    // Payment requisites state
    var mbankNumber by remember(paymentSettings.mbankNumber) { mutableStateOf(paymentSettings.mbankNumber) }
    var mbankName by remember(paymentSettings.mbankName) { mutableStateOf(paymentSettings.mbankName) }
    var obankNumber by remember(paymentSettings.obankNumber) { mutableStateOf(paymentSettings.obankNumber) }
    var obankName by remember(paymentSettings.obankName) { mutableStateOf(paymentSettings.obankName) }
    var payNote by remember(paymentSettings.note) { mutableStateOf(paymentSettings.note) }
    var previewReceiptBase64 by remember { mutableStateOf<String?>(null) }

    val pendingReceiptsCount = remember(topUpRequests) { topUpRequests.count { it.status == TopUpStatus.PENDING } }
    val pendingSupportCount = remember(supportThreads) { supportThreads.count { it.hasUnreadForAdmin || it.awaitingAdminReply } }

    // Pickers (zero broad storage permissions)
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainFileUri = uri
            validationError = null
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "PDF"
                mainFileSizeBytes = info?.sizeBytes ?: 0L
                if (title.isBlank() && info != null) title = info.displayName.take(80)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mainFileUri = uri
            validationError = null
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "Video"
                mainFileSizeBytes = info?.sizeBytes ?: 0L
                if (title.isBlank() && info != null) title = info.displayName.take(80)
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    // Active Support Thread detail chat view inside the Admin tab
    if (section == 3 && activeSupportThread != null) {
        BackHandler { onSelectSupportThread(null) }
        var replyDraft by remember(activeSupportThread.userId) { mutableStateOf("") }
        val msgListState = rememberLazyListState()
        LaunchedEffect(activeSupportMessages.size) {
            if (activeSupportMessages.isNotEmpty()) {
                runCatching { msgListState.animateScrollToItem(activeSupportMessages.size - 1) }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectSupportThread(null) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = sp.adminBackToThreads)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeSupportThread.userName.ifBlank {
                                activeSupportThread.userEmail.ifBlank { activeSupportThread.userId.take(12) }
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeSupportThread.lastTopUpAmountKgs > 0) {
                            Text(
                                "${activeSupportThread.lastTopUpBank} • ${activeSupportThread.lastTopUpAmountKgs} ${w.walletCurrency}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (activeSupportThread.awaitingAdminReply) {
                        PillBadge(
                            text = sp.adminSupportAwaitingBadge,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }

            LazyColumn(
                state = msgListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(activeSupportMessages, key = { it.id }) { msg ->
                    SupportMessageBubble(
                        message = msg,
                        isMine = msg.senderRole == com.example.data.SupportMessageRole.ADMIN
                    )
                }
            }

            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it.take(1000) },
                        placeholder = { Text(sp.adminSupportReplyHint) },
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_support_reply_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val clean = replyDraft.trim()
                            if (clean.isNotEmpty()) {
                                onSendAdminReply(activeSupportThread, clean)
                                replyDraft = ""
                            }
                        },
                        enabled = replyDraft.trim().isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_support_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = sp.supportSendBtn)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding()
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ex.studioTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    ex.studioSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Clean scrollable 5-section Admin tab bar (Upload / Manage / Receipts / Support / News)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = section == 0,
                    onClick = { section = 0 },
                    label = { Text(ex.studioUploadTab, maxLines = 1) },
                    modifier = Modifier.testTag("admin_tab_upload")
                )
            }
            item {
                FilterChip(
                    selected = section == 1,
                    onClick = { section = 1 },
                    label = { Text("${allPdfs.size + allVideos.size + allCourses.size}", maxLines = 1) },
                    modifier = Modifier.testTag("admin_tab_manage")
                )
            }
            item {
                FilterChip(
                    selected = section == 2,
                    onClick = { section = 2 },
                    label = {
                        Text(
                            if (pendingReceiptsCount > 0) "${sp.adminReceiptsTab} ($pendingReceiptsCount)"
                            else sp.adminReceiptsTab,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_receipts")
                )
            }
            item {
                FilterChip(
                    selected = section == 3,
                    onClick = { section = 3 },
                    label = {
                        Text(
                            if (pendingSupportCount > 0) "${sp.adminSupportTab} ($pendingSupportCount)"
                            else sp.adminSupportTab,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_support")
                )
            }
            item {
                FilterChip(
                    selected = section == 4,
                    onClick = { section = 4 },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            if (newsList.isNotEmpty()) "${ns.adminTabLabel} (${newsList.size})"
                            else ns.adminTabLabel,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_news")
                )
            }
        }

        if (section == 4) {
            AdminNewsSection(
                newsList = newsList,
                isPublishing = isPublishingNews,
                onPublishNews = onPublishNews,
                onDeleteNews = onDeleteNews
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

        when (section) {
            // ---------- 0. UPLOAD + LIVE CLOUDINARY CONFIG ----------
            0 -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCloudinaryConfigured) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isCloudinaryConfigured) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCloudEditor = !showCloudEditor },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (isCloudinaryConfigured) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        tint = if (isCloudinaryConfigured) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error
                                    )
                                    Column {
                                        Text(
                                            sp.cloudinaryCardTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (isCloudinaryConfigured) sp.cloudinaryStatusReady
                                            else sp.cloudinaryStatusMissing,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { showCloudEditor = !showCloudEditor }) {
                                    Text(if (showCloudEditor) s.close else ex.profileEditBtn)
                                }
                            }

                            if (showCloudEditor) {
                                Text(
                                    sp.cloudinaryCardSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = cloudNameInput,
                                    onValueChange = { cloudNameInput = it.trim().take(64) },
                                    label = { Text(sp.cloudinaryCloudNameLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_cloud_name_input")
                                )
                                OutlinedTextField(
                                    value = presetInput,
                                    onValueChange = { presetInput = it.trim().take(128) },
                                    label = { Text(sp.cloudinaryPresetLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_cloud_preset_input")
                                )
                                Text(
                                    sp.cloudinaryHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onTestCloudinary(
                                                CloudinarySettings(cloudNameInput.trim(), presetInput.trim())
                                            )
                                        },
                                        enabled = !isTestingCloudinary && cloudNameInput.isNotBlank() && presetInput.isNotBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        if (isTestingCloudinary) {
                                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(sp.cloudinaryTestBtn)
                                    }
                                    Button(
                                        onClick = {
                                            onSaveCloudinarySettings(
                                                CloudinarySettings(cloudNameInput.trim(), presetInput.trim())
                                            )
                                        },
                                        enabled = cloudNameInput.isNotBlank() && presetInput.isNotBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("admin_cloud_save_button")
                                    ) {
                                        Text(sp.cloudinarySaveBtn, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = contentType == UploadContentType.PDF,
                            onClick = {
                                contentType = UploadContentType.PDF
                                mainFileUri = null; mainFileName = ""; mainFileSizeBytes = 0L; validationError = null
                            },
                            label = { Text(ex.studioTypePdf) },
                            leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = contentType == UploadContentType.VIDEO,
                            onClick = {
                                contentType = UploadContentType.VIDEO
                                mainFileUri = null; mainFileName = ""; mainFileSizeBytes = 0L; validationError = null
                            },
                            label = { Text(ex.studioTypeVideo) },
                            leadingIcon = { Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = contentType == UploadContentType.COURSE,
                            onClick = {
                                contentType = UploadContentType.COURSE
                                mainFileUri = null; mainFileName = ""; mainFileSizeBytes = 0L; validationError = null
                            },
                            label = { Text(ex.studioTypeCourse) },
                            leadingIcon = { Icon(Icons.Outlined.FitnessCenter, null, Modifier.size(16.dp)) }
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ex.studioTargetLangLabel, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = targetLanguage == lang,
                                    onClick = { targetLanguage = lang },
                                    label = { Text(lang.nativeLabel) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(7) },
                            label = { Text(w.studioPriceLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.studioAdultSwitch, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(ex.studioAdultSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = isAdult, onCheckedChange = { isAdult = it })
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(100); validationError = null },
                            label = { Text(ex.studioTitleLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = previewText,
                            onValueChange = { previewText = it.take(500) },
                            label = { Text(w.studioPreviewLabel) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(600) },
                            label = { Text(ex.studioDescLabel) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (contentType == UploadContentType.COURSE) {
                            OutlinedTextField(
                                value = instructions,
                                onValueChange = { instructions = it.take(3500) },
                                label = { Text(ex.studioInstructionsLabel) },
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = { category = it.take(50) },
                                    label = { Text(ex.studioCategoryLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = durationText,
                                    onValueChange = { durationText = it.filter { c -> c.isDigit() }.take(3) },
                                    label = { Text(ex.studioDurationLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        }

                        when (contentType) {
                            UploadContentType.PDF -> OutlinedButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                enabled = !isUploading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickPdfBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            UploadContentType.VIDEO -> OutlinedButton(
                                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                enabled = !isUploading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickVideoBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            UploadContentType.COURSE -> Unit
                        }

                        if (mainFileSizeBytes > 10L * 1024L * 1024L && contentType != UploadContentType.COURSE) {
                            val mbStr = "%.1f".format(mainFileSizeBytes / (1024f * 1024f))
                            Text(
                                sp.videoSizeWarning(mbStr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Image, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (imageUri != null) ex.studioImageAttached else ex.studioPickImageBtn)
                        }

                        if (validationError != null) {
                            Text(validationError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        if (isUploading && uploadProgress != null) {
                            Text(ex.studioUploading((uploadProgress * 100).toInt()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            LinearProgressIndicator(
                                progress = { uploadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Button(
                            onClick = {
                                val cleanTitle = title.trim()
                                val price = (priceText.toIntOrNull() ?: 0).coerceIn(0, 1_000_000)
                                val cleanPreview = previewText.trim()
                                when (contentType) {
                                    UploadContentType.PDF -> {
                                        val f = mainFileUri
                                        if (cleanTitle.isBlank() || f == null) validationError = ex.studioFileRequired
                                        else onPublishPdf(f, imageUri, cleanTitle, description.trim(), cleanPreview, price, targetLanguage, isAdult)
                                    }
                                    UploadContentType.VIDEO -> {
                                        val f = mainFileUri
                                        if (cleanTitle.isBlank() || f == null) validationError = ex.studioFileRequired
                                        else onPublishVideo(f, imageUri, cleanTitle, description.trim(), cleanPreview, price, targetLanguage, isAdult)
                                    }
                                    UploadContentType.COURSE -> {
                                        if (cleanTitle.isBlank()) validationError = ex.studioFileRequired
                                        else {
                                            val dur = durationText.toIntOrNull()?.coerceIn(1, 300) ?: 10
                                            onPublishCourse(imageUri, cleanTitle, description.trim().ifBlank { cleanTitle }, cleanPreview, price, instructions.trim(), category.trim(), dur, targetLanguage, isAdult)
                                        }
                                    }
                                }
                            },
                            enabled = !isUploading && (contentType == UploadContentType.COURSE || isCloudinaryConfigured),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_publish_button")
                        ) {
                            Icon(Icons.Outlined.CloudUpload, null)
                            Spacer(Modifier.width(8.dp))
                            Text(ex.studioPublishBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- 1. MANAGE PUBLISHED CONTENT ----------
            1 -> {
                if (allPdfs.isEmpty() && allVideos.isEmpty() && allCourses.isEmpty()) {
                    item {
                        Text(ex.studioAllLangsEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(allPdfs, key = { "adm_pdf_${it.id}" }) { pdf ->
                        AdminManageItemRow(
                            badge = "PDF • ${pdf.language.shortCode}",
                            priceBadge = if (pdf.priceKgs > 0) w.walletPriceBadge(pdf.priceKgs) else w.walletFreeBadge,
                            isAdult = pdf.isAdultContent,
                            title = pdf.title,
                            onDelete = { onDeletePdf(pdf) }
                        )
                    }
                    items(allVideos, key = { "adm_vid_${it.id}" }) { video ->
                        AdminManageItemRow(
                            badge = "VIDEO • ${video.language.shortCode}",
                            priceBadge = if (video.priceKgs > 0) w.walletPriceBadge(video.priceKgs) else w.walletFreeBadge,
                            isAdult = video.isAdultContent,
                            title = video.title,
                            onDelete = { onDeleteVideo(video) }
                        )
                    }
                    items(allCourses, key = { "adm_crs_${it.id}" }) { course ->
                        AdminManageItemRow(
                            badge = "COURSE • ${course.language.shortCode}",
                            priceBadge = if (course.priceKgs > 0) w.walletPriceBadge(course.priceKgs) else w.walletFreeBadge,
                            isAdult = course.isAdultContent,
                            title = course.title,
                            onDelete = { onDeleteCourse(course) }
                        )
                    }
                }
            }

            // ---------- 2. RECEIPTS & PAYMENT REQUISITES ----------
            2 -> {
                item {
                    Text("${w.studioPendingTopUpsTitle} (${topUpRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (topUpRequests.isEmpty()) {
                    item {
                        Text(w.studioNoTopUps, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(topUpRequests, key = { "adm_top_${it.id}" }) { req ->
                        AdminReceiptCard(
                            request = req,
                            onPreviewReceipt = { previewReceiptBase64 = req.receiptThumbBase64 },
                            onApprove = { onApproveTopUp(req) },
                            onReject = { onRejectTopUp(req) }
                        )
                    }
                }
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(w.studioPaymentConfigTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mbankNumber, onValueChange = { mbankNumber = it.take(40) }, label = { Text(w.studioMbankNumberLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = mbankName, onValueChange = { mbankName = it.take(80) }, label = { Text(w.studioMbankNameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = obankNumber, onValueChange = { obankNumber = it.take(40) }, label = { Text(w.studioObankNumberLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = obankName, onValueChange = { obankName = it.take(80) }, label = { Text(w.studioObankNameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = payNote, onValueChange = { payNote = it.take(400) }, label = { Text(w.studioPaymentNoteLabel) }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onSavePaymentSettings(
                                    PaymentSettings(mbankNumber.trim(), mbankName.trim(), obankNumber.trim(), obankName.trim(), payNote.trim())
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(w.studioSaveRequisitesBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- 3. SUPPORT CHAT THREADS ----------
            else -> {
                if (supportThreads.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.SupportAgent, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Text(sp.adminSupportEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(supportThreads, key = { "thr_${it.userId}" }) { thread ->
                        Card(
                            onClick = { onSelectSupportThread(thread) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (thread.awaitingAdminReply || thread.hasUnreadForAdmin) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("admin_thread_${thread.userId}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        thread.userName.ifBlank { thread.userEmail.ifBlank { thread.userId.take(10) } },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (thread.awaitingAdminReply || thread.hasUnreadForAdmin) {
                                        PillBadge(
                                            text = sp.adminSupportAwaitingBadge,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                if (thread.lastTopUpAmountKgs > 0) {
                                    Text(
                                        "${thread.lastTopUpBank} • ${thread.lastTopUpAmountKgs} ${w.walletCurrency}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    thread.lastMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    previewReceiptBase64?.let { b64 ->
        val bmp by rememberBase64Bitmap(b64)
        AlertDialog(
            onDismissRequest = { previewReceiptBase64 = null },
            title = { Text(w.studioReceiptLabel) },
            text = {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = w.studioReceiptLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(340.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewReceiptBase64 = null }) { Text(s.close) }
            }
        )
    }
    }
}

@Composable
private fun AdminReceiptCard(
    request: TopUpRequestItem,
    onPreviewReceipt: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val w = LocalWalletStrings.current
    val receiptBmp by rememberBase64Bitmap(request.receiptThumbBase64)
    val statusColor = when (request.status) {
        TopUpStatus.PENDING -> MaterialTheme.colorScheme.secondary
        TopUpStatus.APPROVED -> MaterialTheme.colorScheme.primary
        TopUpStatus.REJECTED -> MaterialTheme.colorScheme.error
    }
    val statusText = when (request.status) {
        TopUpStatus.PENDING -> w.topUpStatusPending
        TopUpStatus.APPROVED -> w.topUpStatusApproved
        TopUpStatus.REJECTED -> w.topUpStatusRejected
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillBadge(text = request.bank.label)
                    PillBadge(text = "${request.amountKgs} ${w.walletCurrency}", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                PillBadge(text = statusText, containerColor = statusColor.copy(alpha = 0.14f), contentColor = statusColor)
            }
            Text(request.userName.ifBlank { request.userEmail.ifBlank { request.userId.take(10) } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (request.senderPhone.isNotBlank()) {
                Text(request.senderPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (request.note.isNotBlank()) {
                Text(request.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val decoded = receiptBmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = w.studioReceiptLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onPreviewReceipt)
                )
            }
            if (request.status == TopUpStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) { Text(w.studioRejectBtn, maxLines = 1) }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(w.studioApproveBtn, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminManageItemRow(
    badge: String,
    priceBadge: String,
    isAdult: Boolean,
    title: String,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillBadge(text = badge)
                    PillBadge(text = priceBadge, containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    if (isAdult) PillBadge(text = "18+", containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                }
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
