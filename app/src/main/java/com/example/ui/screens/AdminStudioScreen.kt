package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminRoleItem
import com.example.data.AppLanguage
import androidx.compose.material.icons.outlined.CloudDone
import com.example.data.ArticleItem
import com.example.data.CloudinarySettings
import com.example.data.DriveConnectionItem
import com.example.data.DriveFileSummary
import com.example.data.DriveFolderTarget
import com.example.data.GoogleDriveRepository
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.NewsItem
import com.example.data.PaymentBankItem
import com.example.data.RecipeItem
import com.example.data.SelectedMediaInfo
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.SupportMessageItem
import com.example.data.SupportMessageRole
import com.example.data.SupportThreadItem
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.data.UserDirectoryItem
import com.example.data.VideoFormat
import com.example.ui.components.AdminArticlesSection
import com.example.ui.components.AdminBanksManagerCard
import com.example.ui.components.AdminDriveSection
import com.example.ui.components.AdminNewsSection
import com.example.ui.components.AdminRecipesSection
import com.example.ui.components.AdminUsersSection
import com.example.ui.components.ChatImagePreviewDialog
import com.example.ui.components.ChatMediaInputButtons
import com.example.ui.components.PillBadge
import kotlinx.coroutines.launch

private const val SEC_LAUNCHER = -1
private const val SEC_PDF = 0
private const val SEC_VIDEO = 1
private const val SEC_RECIPE = 2
private const val SEC_COURSE = 3
private const val SEC_ARTICLE = 4
private const val SEC_NEWS = 5
private const val SEC_RECEIPTS_BANKS = 6
private const val SEC_SUPPORT = 7
private const val SEC_MANAGE = 8
private const val SEC_USERS = 9
private const val SEC_AUDIO = 10
private const val SEC_DRIVE_SETTINGS = 11

private data class AdminLauncherCardData(
    val sectionId: Int,
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val badgeCount: Int = 0
)

/**
 * Full-screen Admin Panel opened from Profile → Админ панель.
 * Displays a clean category launcher first; Back from any section returns to launcher,
 * and Back from launcher closes Admin Studio back to Profile.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStudioScreen(
    initialSection: Int = SEC_LAUNCHER,
    initialVideoFormat: String = VideoFormat.SHORTS.wireValue,
    returnToCallerOnBack: Boolean = false,
    bottomNavPadding: androidx.compose.ui.unit.Dp = 0.dp,
    currentAdminEmail: String = "",
    isOwner: Boolean = false,
    adminRoles: List<AdminRoleItem> = emptyList(),
    driveConnections: List<DriveConnectionItem> = emptyList(),
    driveTypedFolders: Map<DriveFolderTarget, Pair<String, String>> = emptyMap(),
    driveAccessToken: String? = null,
    onDriveAccessToken: (String) -> Unit = {},
    onDisconnectDrive: () -> Unit = {},
    onEnsureDriveFolder: suspend (String, String) -> Result<DriveFileSummary> = { _, _ -> Result.failure(IllegalStateException()) },
    onListDriveFiles: suspend (String, String) -> Result<List<DriveFileSummary>> = { _, _ -> Result.failure(IllegalStateException()) },
    onListAllDriveAppFiles: (suspend (String, String?) -> Result<List<DriveFileSummary>>)? = null,
    onListDriveSubfolders: suspend (String, String?) -> Result<List<DriveFileSummary>> = { _, _ -> Result.success(emptyList()) },
    onCreateDriveSubfolder: suspend (String, String, String?) -> Result<DriveFileSummary> = { _, _, _ -> Result.failure(IllegalStateException()) },
    onSaveDriveConnection: (folderId: String, folderName: String) -> Unit = { _, _ -> },
    onSaveTypedDriveFolder: (DriveFolderTarget, String, String) -> Unit = { _, _, _ -> },
    onGrantAdmin: (email: String, displayName: String) -> Unit = { _, _ -> },
    onRevokeAdmin: (email: String) -> Unit = {},
    defaultLanguage: AppLanguage,
    isCloudinaryConfigured: Boolean,
    cloudinarySettings: CloudinarySettings,
    isTestingCloudinary: Boolean,
    uploadProgress: Float?,
    uploadStatusText: String?,
    uploadErrorText: String? = null,
    onClearUploadError: () -> Unit = {},
    isUploading: Boolean,
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allAudios: List<SharedAudioItem> = emptyList(),
    allExercises: List<com.example.data.ExerciseTimerItem> = emptyList(),
    allCourses: List<SharedCourseItem>,
    allRecipes: List<RecipeItem>,
    allArticles: List<ArticleItem>,
    paymentBanks: List<PaymentBankItem>,
    topUpRequests: List<TopUpRequestItem>,
    supportThreads: List<SupportThreadItem>,
    activeSupportThread: SupportThreadItem?,
    activeSupportMessages: List<SupportMessageItem>,
    newsList: List<NewsItem>,
    userDirectory: List<UserDirectoryItem> = emptyList(),
    isPublishingNews: Boolean,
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
        freePreviewPages: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onPublishDrivePdf: (
        driveFileId: String,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        freePreviewPages: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onPublishVideo: (
        videoUri: Uri,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        videoFormat: String
    ) -> Unit,
    onPublishDriveVideo: (
        driveFileId: String,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        videoFormat: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onPublishAudio: (
        audioUri: Uri?,
        driveFileId: String,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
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
    onPublishRecipe: (
        title: String,
        summary: String,
        ingredients: String,
        instructions: String,
        prepMinutes: Int,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        imageUri: Uri?
    ) -> Unit,
    onPublishArticle: (
        title: String,
        subtitle: String,
        body: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) -> Unit,
    onPublishNews: (
        title: String,
        summary: String,
        body: String,
        category: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) -> Unit,
    onDeletePdf: (SharedPdfItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    onDeleteAudio: (SharedAudioItem) -> Unit = {},
    onDeleteCourse: (SharedCourseItem) -> Unit,
    onDeleteRecipe: (RecipeItem) -> Unit,
    onDeleteArticle: (ArticleItem) -> Unit,
    onDeleteNews: (NewsItem) -> Unit,
    onSaveBank: (name: String, accountNumber: String, recipientName: String, qrUri: Uri?) -> Unit,
    onDeleteBank: (PaymentBankItem) -> Unit,
    onApproveTopUp: (TopUpRequestItem, Int) -> Unit,
    onRejectTopUp: (TopUpRequestItem) -> Unit,
    onSelectSupportThread: (SupportThreadItem?) -> Unit,
    onSendAdminReply: (SupportThreadItem, String) -> Unit,
    onSendAdminPhoto: (SupportThreadItem, Uri) -> Unit = { _, _ -> },
    onSendAdminVoice: (SupportThreadItem, String, Int) -> Unit = { _, _, _ -> },
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val sp = LocalSupportStrings.current
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val v4 = LocalV4Strings.current

    var section by remember(initialSection) { mutableIntStateOf(initialSection) }
    var previewReceiptBase64 by remember { mutableStateOf<String?>(null) }

    val pendingReceiptsCount = remember(topUpRequests) { topUpRequests.count { it.status == TopUpStatus.PENDING } }
    val pendingSupportCount = remember(supportThreads) { supportThreads.sumOf { if (it.unreadCountForAdmin > 0) it.unreadCountForAdmin else if (it.hasUnreadForAdmin || it.awaitingAdminReply) 1 else 0 } }
    val totalManagedCount = allPdfs.size + allVideos.size + allAudios.size + allCourses.size + allRecipes.size + allArticles.size

    val handleBack: () -> Unit = {
        when {
            section == SEC_SUPPORT && activeSupportThread != null -> onSelectSupportThread(null)
            returnToCallerOnBack && section == initialSection -> onBack()
            section != SEC_LAUNCHER -> section = SEC_LAUNCHER
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    val topTitle = when (section) {
        SEC_PDF -> v2.adminCatPdf
        SEC_VIDEO -> v2.adminCatVideo
        SEC_AUDIO -> v4.adminCatAudio
        SEC_RECIPE -> v2.adminCatRecipe
        SEC_COURSE -> v2.adminCatExercise
        SEC_ARTICLE -> v2.adminCatArticle
        SEC_NEWS -> v2.adminCatNews
        SEC_RECEIPTS_BANKS -> v2.adminCatReceiptsBanks
        SEC_SUPPORT -> if (activeSupportThread != null) {
            activeSupportThread.userName.ifBlank { activeSupportThread.userEmail.ifBlank { v2.adminCatSupport } }
        } else v2.adminCatSupport
        SEC_MANAGE -> v2.adminCatManage
        SEC_USERS -> v3.adminCatUsers
        SEC_DRIVE_SETTINGS -> "Google Диск"
        else -> v2.adminStudioHomeTitle
    }

    val isChatThreadOpen = section == SEC_SUPPORT && activeSupportThread != null
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("admin_studio_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .then(if (isChatThreadOpen) Modifier else Modifier.navigationBarsPadding())
                .padding(bottom = bottomNavPadding)
        ) {
            when (section) {
                SEC_LAUNCHER -> {
                    val cards = listOf(
                        AdminLauncherCardData(SEC_PDF, v2.adminCatPdf, Icons.Outlined.PictureAsPdf, Color(0xFFD97706)),
                        AdminLauncherCardData(SEC_VIDEO, v2.adminCatVideo, Icons.Outlined.VideoLibrary, Color(0xFFDC2626)),
                        AdminLauncherCardData(SEC_AUDIO, v4.adminCatAudio, Icons.Outlined.Headphones, Color(0xFF9333EA)),
                        AdminLauncherCardData(SEC_RECIPE, v2.adminCatRecipe, Icons.Outlined.RestaurantMenu, Color(0xFF059669)),
                        AdminLauncherCardData(SEC_COURSE, v2.adminCatExercise, Icons.Outlined.FitnessCenter, Color(0xFF2563EB)),
                        AdminLauncherCardData(SEC_ARTICLE, v2.adminCatArticle, Icons.AutoMirrored.Outlined.Article, Color(0xFF7C3AED)),
                        AdminLauncherCardData(SEC_NEWS, v2.adminCatNews, Icons.Outlined.Campaign, Color(0xFF0891B2)),
                        AdminLauncherCardData(SEC_RECEIPTS_BANKS, v2.adminCatReceiptsBanks, Icons.Outlined.AccountBalance, Color(0xFF16A34A)),
                        AdminLauncherCardData(SEC_SUPPORT, v2.adminCatSupport, Icons.Outlined.SupportAgent, Color(0xFFEA580C), pendingSupportCount + pendingReceiptsCount),
                        AdminLauncherCardData(SEC_USERS, "${v3.adminCatUsers} (${userDirectory.size})", Icons.Outlined.People, Color(0xFF0284C7)),
                        AdminLauncherCardData(SEC_MANAGE, "${v2.adminCatManage} ($totalManagedCount)", Icons.Outlined.Inventory2, Color(0xFF475569)),
                        AdminLauncherCardData(SEC_DRIVE_SETTINGS, "Google Диск", Icons.Outlined.CloudDone, Color(0xFF0F766E))
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(cards, key = { it.sectionId }) { item ->
                            Card(
                                onClick = { section = item.sectionId },
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .testTag("admin_cat_${item.sectionId}")
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                    if (item.badgeCount > 0) {
                                        Badge(modifier = Modifier.align(Alignment.TopEnd)) {
                                            Text(item.badgeCount.coerceAtMost(99).toString())
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = item.tint.copy(alpha = 0.14f),
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(25.dp))
                                            }
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SEC_PDF -> AdminMediaUploadForm(
                    uploadType = UploadContentType.PDF,
                    currentAdminEmail = currentAdminEmail,
                    driveConnections = driveConnections,
                    driveTypedFolders = driveTypedFolders,
                    driveAccessToken = driveAccessToken,
                    onDriveAccessToken = onDriveAccessToken,
                    onDisconnectDrive = onDisconnectDrive,
                    onEnsureDriveFolder = onEnsureDriveFolder,
                    onListDriveFiles = onListDriveFiles,
                    onListAllDriveAppFiles = onListAllDriveAppFiles,
                    onListDriveSubfolders = onListDriveSubfolders,
                    onCreateDriveSubfolder = onCreateDriveSubfolder,
                    onSaveDriveConnection = onSaveDriveConnection,
                    onSaveTypedDriveFolder = onSaveTypedDriveFolder,
                    defaultLanguage = defaultLanguage,
                    isCloudinaryConfigured = isCloudinaryConfigured,
                    cloudinarySettings = cloudinarySettings,
                    isTestingCloudinary = isTestingCloudinary,
                    uploadProgress = uploadProgress,
                    uploadStatusText = uploadStatusText,
                    uploadErrorText = uploadErrorText,
                    onClearUploadError = onClearUploadError,
                    isUploading = isUploading,
                    onInspectMedia = onInspectMedia,
                    onSaveCloudinarySettings = onSaveCloudinarySettings,
                    onTestCloudinary = onTestCloudinary,
                    onPublishPdf = onPublishPdf,
                    onPublishDrivePdf = onPublishDrivePdf,
                    onPublishVideo = onPublishVideo,
                    onPublishDriveVideo = onPublishDriveVideo,
                    onPublishAudio = onPublishAudio,
                    onPublishCourse = onPublishCourse
                )

                SEC_VIDEO -> AdminMediaUploadForm(
                    uploadType = UploadContentType.VIDEO,
                    initialVideoFormat = initialVideoFormat,
                    currentAdminEmail = currentAdminEmail,
                    driveConnections = driveConnections,
                    driveTypedFolders = driveTypedFolders,
                    driveAccessToken = driveAccessToken,
                    onDriveAccessToken = onDriveAccessToken,
                    onDisconnectDrive = onDisconnectDrive,
                    onEnsureDriveFolder = onEnsureDriveFolder,
                    onListDriveFiles = onListDriveFiles,
                    onListAllDriveAppFiles = onListAllDriveAppFiles,
                    onListDriveSubfolders = onListDriveSubfolders,
                    onCreateDriveSubfolder = onCreateDriveSubfolder,
                    onSaveDriveConnection = onSaveDriveConnection,
                    onSaveTypedDriveFolder = onSaveTypedDriveFolder,
                    defaultLanguage = defaultLanguage,
                    isCloudinaryConfigured = isCloudinaryConfigured,
                    cloudinarySettings = cloudinarySettings,
                    isTestingCloudinary = isTestingCloudinary,
                    uploadProgress = uploadProgress,
                    uploadStatusText = uploadStatusText,
                    uploadErrorText = uploadErrorText,
                    onClearUploadError = onClearUploadError,
                    isUploading = isUploading,
                    onInspectMedia = onInspectMedia,
                    onSaveCloudinarySettings = onSaveCloudinarySettings,
                    onTestCloudinary = onTestCloudinary,
                    onPublishPdf = onPublishPdf,
                    onPublishDrivePdf = onPublishDrivePdf,
                    onPublishVideo = onPublishVideo,
                    onPublishDriveVideo = onPublishDriveVideo,
                    onPublishAudio = onPublishAudio,
                    onPublishCourse = onPublishCourse
                )

                SEC_AUDIO -> AdminMediaUploadForm(
                    uploadType = UploadContentType.AUDIO,
                    currentAdminEmail = currentAdminEmail,
                    driveConnections = driveConnections,
                    driveTypedFolders = driveTypedFolders,
                    driveAccessToken = driveAccessToken,
                    onDriveAccessToken = onDriveAccessToken,
                    onDisconnectDrive = onDisconnectDrive,
                    onEnsureDriveFolder = onEnsureDriveFolder,
                    onListDriveFiles = onListDriveFiles,
                    onListAllDriveAppFiles = onListAllDriveAppFiles,
                    onListDriveSubfolders = onListDriveSubfolders,
                    onCreateDriveSubfolder = onCreateDriveSubfolder,
                    onSaveDriveConnection = onSaveDriveConnection,
                    onSaveTypedDriveFolder = onSaveTypedDriveFolder,
                    defaultLanguage = defaultLanguage,
                    isCloudinaryConfigured = isCloudinaryConfigured,
                    cloudinarySettings = cloudinarySettings,
                    isTestingCloudinary = isTestingCloudinary,
                    uploadProgress = uploadProgress,
                    uploadStatusText = uploadStatusText,
                    uploadErrorText = uploadErrorText,
                    onClearUploadError = onClearUploadError,
                    isUploading = isUploading,
                    onInspectMedia = onInspectMedia,
                    onSaveCloudinarySettings = onSaveCloudinarySettings,
                    onTestCloudinary = onTestCloudinary,
                    onPublishPdf = onPublishPdf,
                    onPublishDrivePdf = onPublishDrivePdf,
                    onPublishVideo = onPublishVideo,
                    onPublishDriveVideo = onPublishDriveVideo,
                    onPublishAudio = onPublishAudio,
                    onPublishCourse = onPublishCourse
                )

                SEC_COURSE -> AdminMediaUploadForm(
                    uploadType = UploadContentType.COURSE,
                    currentAdminEmail = currentAdminEmail,
                    driveConnections = driveConnections,
                    driveTypedFolders = driveTypedFolders,
                    driveAccessToken = driveAccessToken,
                    onDriveAccessToken = onDriveAccessToken,
                    onDisconnectDrive = onDisconnectDrive,
                    onEnsureDriveFolder = onEnsureDriveFolder,
                    onListDriveFiles = onListDriveFiles,
                    onListAllDriveAppFiles = onListAllDriveAppFiles,
                    onListDriveSubfolders = onListDriveSubfolders,
                    onCreateDriveSubfolder = onCreateDriveSubfolder,
                    onSaveDriveConnection = onSaveDriveConnection,
                    onSaveTypedDriveFolder = onSaveTypedDriveFolder,
                    defaultLanguage = defaultLanguage,
                    isCloudinaryConfigured = isCloudinaryConfigured,
                    cloudinarySettings = cloudinarySettings,
                    isTestingCloudinary = isTestingCloudinary,
                    uploadProgress = uploadProgress,
                    uploadStatusText = uploadStatusText,
                    uploadErrorText = uploadErrorText,
                    onClearUploadError = onClearUploadError,
                    isUploading = isUploading,
                    onInspectMedia = onInspectMedia,
                    onSaveCloudinarySettings = onSaveCloudinarySettings,
                    onTestCloudinary = onTestCloudinary,
                    onPublishPdf = onPublishPdf,
                    onPublishDrivePdf = onPublishDrivePdf,
                    onPublishVideo = onPublishVideo,
                    onPublishDriveVideo = onPublishDriveVideo,
                    onPublishAudio = onPublishAudio,
                    onPublishCourse = onPublishCourse
                )

                SEC_RECIPE -> AdminRecipesSection(
                    recipes = allRecipes,
                    defaultLanguage = defaultLanguage,
                    isPublishing = isUploading,
                    onPublishRecipe = onPublishRecipe,
                    onDeleteRecipe = onDeleteRecipe
                )

                SEC_ARTICLE -> AdminArticlesSection(
                    articles = allArticles,
                    allPdfs = allPdfs,
                    allVideos = allVideos,
                    allCourses = allCourses,
                    allRecipes = allRecipes,
                    allAudios = allAudios,
                    allExercises = allExercises,
                    isPublishing = isUploading,
                    onPublishArticle = onPublishArticle,
                    onDeleteArticle = onDeleteArticle
                )

                SEC_NEWS -> AdminNewsSection(
                    newsList = newsList,
                    isPublishing = isPublishingNews,
                    onPublishNews = onPublishNews,
                    onDeleteNews = onDeleteNews
                )

                SEC_RECEIPTS_BANKS -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminBanksManagerCard(
                            banks = paymentBanks,
                            onSaveBank = onSaveBank,
                            onDeleteBank = onDeleteBank
                        )
                    }
                }

                SEC_SUPPORT -> if (activeSupportThread != null) {
                    val userPendingRequests = remember(topUpRequests, activeSupportThread.userId) {
                        topUpRequests.filter { it.userId == activeSupportThread.userId && it.status == TopUpStatus.PENDING }
                    }
                    AdminSupportThreadChat(
                        thread = activeSupportThread,
                        messages = activeSupportMessages,
                        pendingRequests = userPendingRequests,
                        onPreviewReceipt = { b64 -> previewReceiptBase64 = b64 },
                        onApproveTopUp = onApproveTopUp,
                        onRejectTopUp = onRejectTopUp,
                        onSendReply = { onSendAdminReply(activeSupportThread, it) },
                        onSendPhoto = { uri -> onSendAdminPhoto(activeSupportThread, uri) },
                        onSendVoice = { b64, dur -> onSendAdminVoice(activeSupportThread, b64, dur) }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (supportThreads.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.SupportAgent, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                                    Text(sp.adminSupportEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            items(supportThreads, key = { "thr_${it.userId}" }) { thread ->
                                Card(
                                    onClick = { onSelectSupportThread(thread) },
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (thread.awaitingAdminReply || thread.hasUnreadForAdmin) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_thread_${thread.userId}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                thread.userName.ifBlank { thread.userEmail.ifBlank { thread.userId.take(10) } },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val thrUnread = if (thread.unreadCountForAdmin > 0) thread.unreadCountForAdmin else if (thread.awaitingAdminReply || thread.hasUnreadForAdmin) 1 else 0
                                            if (thrUnread > 0) {
                                                PillBadge(
                                                    text = if (thread.unreadCountForAdmin > 0) v3.chatUnreadBadge(thread.unreadCountForAdmin) else sp.adminSupportAwaitingBadge,
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Text(thread.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                SEC_USERS -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminUsersSection(
                            users = userDirectory,
                            isOwner = isOwner,
                            adminRoles = adminRoles,
                            onGrantAdmin = onGrantAdmin,
                            onRevokeAdmin = onRevokeAdmin
                        )
                    }
                }

                SEC_MANAGE -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (totalManagedCount == 0) {
                        item { Text(LocalExtendedStrings.current.studioAllLangsEmpty, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(allPdfs, key = { "m_pdf_${it.id}" }) { pdf ->
                        AdminManageItemRow(
                            badge = "PDF • ${pdf.language.shortCode}",
                            priceBadge = if (pdf.priceKgs > 0) w.walletPriceBadge(pdf.priceKgs) else w.walletFreeBadge,
                            isAdult = pdf.isAdultContent,
                            title = pdf.title,
                            subtitle = if (pdf.isPagedMode) "${pdf.pageCount} бет • ${pdf.freePreviewPages} бекер" else "",
                            onDelete = { onDeletePdf(pdf) }
                        )
                    }
                    items(allVideos, key = { "m_vid_${it.id}" }) { v ->
                        AdminManageItemRow(
                            badge = "${if (v.isLongVideo) "LONG" else "SHORT"} • ${v.language.shortCode}",
                            priceBadge = if (v.priceKgs > 0) w.walletPriceBadge(v.priceKgs) else w.walletFreeBadge,
                            isAdult = v.isAdultContent,
                            title = v.title,
                            subtitle = if (v.driveFileId.isNotBlank()) "Google Диск" else if (v.chunkCount > 0) "${v.chunkCount} бөлүк" else "",
                            onDelete = { onDeleteVideo(v) }
                        )
                    }
                    items(allAudios, key = { "m_aud_${it.id}" }) { a ->
                        AdminManageItemRow(
                            badge = "AUDIO • ${a.language.shortCode}",
                            priceBadge = if (a.priceKgs > 0) w.walletPriceBadge(a.priceKgs) else w.walletFreeBadge,
                            isAdult = a.isAdultContent,
                            title = a.title,
                            subtitle = if (a.driveFileId.isNotBlank()) "Google Диск" else "",
                            onDelete = { onDeleteAudio(a) }
                        )
                    }
                    items(allCourses, key = { "m_crs_${it.id}" }) { c ->
                        AdminManageItemRow(
                            badge = "COURSE • ${c.language.shortCode}",
                            priceBadge = if (c.priceKgs > 0) w.walletPriceBadge(c.priceKgs) else w.walletFreeBadge,
                            isAdult = c.isAdultContent,
                            title = c.title,
                            onDelete = { onDeleteCourse(c) }
                        )
                    }
                    items(allRecipes, key = { "m_rcp_${it.id}" }) { r ->
                        AdminManageItemRow(
                            badge = "RECIPE • ${r.language.shortCode}",
                            priceBadge = if (r.priceKgs > 0) w.walletPriceBadge(r.priceKgs) else w.walletFreeBadge,
                            isAdult = r.isAdultContent,
                            title = r.title,
                            onDelete = { onDeleteRecipe(r) }
                        )
                    }
                    items(allArticles, key = { "m_art_${it.id}" }) { a ->
                        AdminManageItemRow(
                            badge = "ARTICLE • ${a.language}",
                            priceBadge = a.linkedItemTitle.take(18).ifBlank { w.walletFreeBadge },
                            isAdult = false,
                            title = a.title,
                            onDelete = { onDeleteArticle(a) }
                        )
                    }
                }

                SEC_DRIVE_SETTINGS -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminDriveSection(
                            currentAdminEmail = currentAdminEmail,
                            driveConnections = driveConnections,
                            driveTypedFolders = driveTypedFolders,
                            activeAccessToken = driveAccessToken,
                            isSettingsMode = true,
                            onAccessTokenObtained = onDriveAccessToken,
                            onDisconnectDrive = onDisconnectDrive,
                            onEnsureFolder = onEnsureDriveFolder,
                            onListFolderFiles = onListDriveFiles,
                            onListAppFiles = onListAllDriveAppFiles,
                            onSaveConnection = onSaveDriveConnection,
                            onSaveTypedFolder = onSaveTypedDriveFolder,
                            onListSubfolders = onListDriveSubfolders,
                            onCreateSubfolder = onCreateDriveSubfolder
                        )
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
                        modifier = Modifier.fillMaxWidth().height(360.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewReceiptBase64 = null }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun AdminMediaUploadForm(
    uploadType: UploadContentType,
    initialVideoFormat: String = VideoFormat.SHORTS.wireValue,
    currentAdminEmail: String,
    driveConnections: List<DriveConnectionItem>,
    driveTypedFolders: Map<DriveFolderTarget, Pair<String, String>> = emptyMap(),
    driveAccessToken: String?,
    onDriveAccessToken: (String) -> Unit,
    onDisconnectDrive: () -> Unit = {},
    onEnsureDriveFolder: suspend (String, String) -> Result<DriveFileSummary>,
    onListDriveFiles: suspend (String, String) -> Result<List<DriveFileSummary>>,
    onListAllDriveAppFiles: (suspend (String, String?) -> Result<List<DriveFileSummary>>)? = null,
    onListDriveSubfolders: suspend (String, String?) -> Result<List<DriveFileSummary>>,
    onCreateDriveSubfolder: suspend (String, String, String?) -> Result<DriveFileSummary>,
    onSaveDriveConnection: (String, String) -> Unit,
    onSaveTypedDriveFolder: (DriveFolderTarget, String, String) -> Unit = { _, _, _ -> },
    defaultLanguage: AppLanguage,
    isCloudinaryConfigured: Boolean,
    cloudinarySettings: CloudinarySettings,
    isTestingCloudinary: Boolean,
    uploadProgress: Float?,
    uploadStatusText: String?,
    uploadErrorText: String? = null,
    onClearUploadError: () -> Unit = {},
    isUploading: Boolean,
    onInspectMedia: suspend (Uri) -> Result<SelectedMediaInfo>,
    onSaveCloudinarySettings: (CloudinarySettings) -> Unit,
    onTestCloudinary: (CloudinarySettings) -> Unit,
    onPublishPdf: (Uri, Uri?, String, String, String, Int, Int, AppLanguage, Boolean) -> Unit,
    onPublishDrivePdf: (String, Uri?, String, String, String, Int, Int, AppLanguage, Boolean) -> Unit,
    onPublishVideo: (Uri, Uri?, String, String, String, Int, AppLanguage, Boolean, String) -> Unit,
    onPublishDriveVideo: (String, Uri?, String, String, String, Int, AppLanguage, Boolean, String) -> Unit,
    onPublishAudio: (Uri?, String, Uri?, String, String, String, Int, AppLanguage, Boolean) -> Unit,
    onPublishCourse: (Uri?, String, String, String, Int, String, String, Int, AppLanguage, Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val sp = LocalSupportStrings.current
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val v4 = LocalV4Strings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var targetLanguage by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var videoFormat by remember(initialVideoFormat) { mutableStateOf(VideoFormat.fromWire(initialVideoFormat).wireValue) }
    var isAdult by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("0") }
    var freePagesText by remember { mutableStateOf("3") }
    var instructions by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("10") }
    var driveLinkInput by remember { mutableStateOf("") }
    var showDriveLinkField by remember { mutableStateOf(false) }
    var mainFileUri by remember { mutableStateOf<Uri?>(null) }
    var mainFileName by remember { mutableStateOf("") }
    var mainFileSizeBytes by remember { mutableStateOf(0L) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainFileUri = uri; driveLinkInput = ""; validationError = null; onClearUploadError()
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "PDF"
                mainFileSizeBytes = info?.sizeBytes ?: 0L
                if (title.isBlank() && info != null) title = info.displayName.removeSuffix(".pdf").take(80)
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainFileUri = uri; driveLinkInput = ""; validationError = null; onClearUploadError()
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "Audio"
                mainFileSizeBytes = info?.sizeBytes ?: 0L
                if (title.isBlank() && info != null) title = info.displayName.substringBeforeLast('.').take(80)
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mainFileUri = uri; driveLinkInput = ""; validationError = null; onClearUploadError()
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (uploadType != UploadContentType.COURSE) {
            item {
                val formFolderTarget = when (uploadType) {
                    UploadContentType.PDF -> DriveFolderTarget.PDF
                    UploadContentType.AUDIO -> DriveFolderTarget.AUDIO
                    else -> DriveFolderTarget.VIDEO
                }
                AdminDriveSection(
                    currentAdminEmail = currentAdminEmail,
                    driveConnections = driveConnections,
                    driveTypedFolders = driveTypedFolders,
                    activeAccessToken = driveAccessToken,
                    isSettingsMode = false,
                    folderTarget = formFolderTarget,
                    onAccessTokenObtained = onDriveAccessToken,
                    onDisconnectDrive = onDisconnectDrive,
                    onEnsureFolder = onEnsureDriveFolder,
                    onListFolderFiles = onListDriveFiles,
                    onListAppFiles = onListAllDriveAppFiles,
                    onListSubfolders = onListDriveSubfolders,
                    onCreateSubfolder = onCreateDriveSubfolder,
                    onSaveConnection = onSaveDriveConnection,
                    onSaveTypedFolder = onSaveTypedDriveFolder,
                    onPickDriveFile = { file ->
                        driveLinkInput = file.webViewLink.ifBlank { file.id }
                        mainFileUri = null
                        if (title.isBlank()) title = file.name.substringBeforeLast('.').take(80)
                        validationError = null
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ex.studioTargetLangLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang.nativeLabel) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit).take(7) },
                        label = { Text(w.studioPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (uploadType == UploadContentType.PDF) {
                        OutlinedTextField(
                            value = freePagesText,
                            onValueChange = { freePagesText = it.filter(Char::isDigit).take(3) },
                            label = { Text(v2.adminFreePreviewPagesLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("admin_free_pages_input")
                        )
                    }
                }

                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.studioAdultSwitch, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(ex.studioAdultSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = isAdult, onCheckedChange = { isAdult = it })
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it.take(100); validationError = null }, label = { Text(ex.studioTitleLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = previewText, onValueChange = { previewText = it.take(500) }, label = { Text(w.studioPreviewLabel) }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it.take(600) }, label = { Text(ex.studioDescLabel) }, maxLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

                if (uploadType == UploadContentType.COURSE) {
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it.take(3500) }, label = { Text(ex.studioInstructionsLabel) }, maxLines = 5, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = category, onValueChange = { category = it.take(50) }, label = { Text(ex.studioCategoryLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = durationText, onValueChange = { durationText = it.filter(Char::isDigit).take(3) }, label = { Text(ex.studioDurationLabel) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp), modifier = Modifier.width(120.dp))
                    }
                }

                if (uploadType != UploadContentType.COURSE) {
                    if (showDriveLinkField || driveLinkInput.isNotBlank()) {
                        OutlinedTextField(
                            value = driveLinkInput,
                            onValueChange = {
                                driveLinkInput = it.take(300)
                                if (it.isNotBlank()) mainFileUri = null
                                validationError = null
                            },
                            label = { Text(v4.driveLinkOrIdLabel) },
                            placeholder = { Text(v4.driveLinkHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_drive_link_input")
                        )
                    } else {
                        TextButton(
                            onClick = { showDriveLinkField = true },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text("Шилтеме аркылуу кошуу", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                when (uploadType) {
                    UploadContentType.PDF -> OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickPdfBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    UploadContentType.VIDEO -> {
                        Text(v3.videoFormatLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = videoFormat == VideoFormat.SHORTS.wireValue,
                                onClick = { videoFormat = VideoFormat.SHORTS.wireValue },
                                label = { Text(v3.videoFormatShorts) },
                                modifier = Modifier.testTag("admin_video_format_shorts")
                            )
                            FilterChip(
                                selected = videoFormat == VideoFormat.LONG.wireValue,
                                onClick = { videoFormat = VideoFormat.LONG.wireValue },
                                label = { Text(v3.videoFormatLong) },
                                modifier = Modifier.testTag("admin_video_format_long")
                            )
                        }
                        OutlinedButton(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickVideoBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (mainFileSizeBytes > 0L) {
                            val sizeStr = if (mainFileSizeBytes >= 1_073_741_824L) {
                                "%.2f GB".format(mainFileSizeBytes / 1_073_741_824.0)
                            } else {
                                "%.1f MB".format(mainFileSizeBytes / (1024f * 1024f))
                            }
                            Text(
                                if (!driveAccessToken.isNullOrBlank()) "$sizeStr — 10 GB чейин Google Дискке түз жүктөлөт."
                                else "$sizeStr — Google Диск туташтырсаңыз 10 GB чейин видео да бат жүктөлөт.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    UploadContentType.AUDIO -> {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Outlined.Headphones, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (mainFileUri != null) ex.studioFileAttached(mainFileName) else v4.audioPickBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(v4.audioDriveHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> Unit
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

                if (isUploading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            uploadStatusText ?: ex.studioUploading(((uploadProgress ?: 0f) * 100).toInt()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { (uploadProgress ?: 0f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                if (!uploadErrorText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_upload_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = uploadErrorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("upload_error", uploadErrorText))
                                        Toast.makeText(context, "Көчүрүлдү", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Көчүрүү", maxLines = 1)
                                }
                                TextButton(
                                    onClick = onClearUploadError,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Жабуу", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                val extractedDriveId = GoogleDriveRepository.extractDriveId(driveLinkInput)
                if (uploadType != UploadContentType.COURSE && driveAccessToken.isNullOrBlank() && extractedDriveId.isBlank()) {
                    Text(
                        text = "Биринчи жогорудагы картадан же Профиль → ⋮ → Google Дисктен аккаунтту туташтырыңыз.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        val price = (priceText.toIntOrNull() ?: 0).coerceIn(0, 1_000_000)
                        val freePages = (freePagesText.toIntOrNull() ?: 3).coerceIn(0, 500)
                        when (uploadType) {
                            UploadContentType.PDF -> {
                                val f = mainFileUri
                                if (cleanTitle.isBlank() || (extractedDriveId.isBlank() && f == null)) validationError = ex.studioFileRequired
                                else if (extractedDriveId.isNotBlank()) onPublishDrivePdf(extractedDriveId, imageUri, cleanTitle, description.trim(), previewText.trim(), price, freePages, targetLanguage, isAdult)
                                else onPublishPdf(f!!, imageUri, cleanTitle, description.trim(), previewText.trim(), price, freePages, targetLanguage, isAdult)
                            }
                            UploadContentType.VIDEO -> {
                                val f = mainFileUri
                                if (cleanTitle.isBlank() || (extractedDriveId.isBlank() && f == null)) validationError = ex.studioFileRequired
                                else if (extractedDriveId.isNotBlank()) onPublishDriveVideo(extractedDriveId, imageUri, cleanTitle, description.trim(), previewText.trim(), price, targetLanguage, isAdult, videoFormat)
                                else onPublishVideo(f!!, imageUri, cleanTitle, description.trim(), previewText.trim(), price, targetLanguage, isAdult, videoFormat)
                            }
                            UploadContentType.AUDIO -> {
                                val f = mainFileUri
                                if (cleanTitle.isBlank() || (extractedDriveId.isBlank() && f == null)) validationError = ex.studioFileRequired
                                else onPublishAudio(f, extractedDriveId, imageUri, cleanTitle, description.trim(), previewText.trim(), price, targetLanguage, isAdult)
                            }
                            UploadContentType.COURSE -> {
                                if (cleanTitle.isBlank()) validationError = ex.studioFileRequired
                                else onPublishCourse(imageUri, cleanTitle, description.trim().ifBlank { cleanTitle }, previewText.trim(), price, instructions.trim(), category.trim(), durationText.toIntOrNull()?.coerceIn(1, 300) ?: 10, targetLanguage, isAdult)
                            }
                            else -> Unit
                        }
                    },
                    enabled = !isUploading && (
                        uploadType == UploadContentType.COURSE ||
                            extractedDriveId.isNotBlank() ||
                            !driveAccessToken.isNullOrBlank()
                        ),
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
}

@Composable
private fun AdminSupportThreadChat(
    thread: SupportThreadItem,
    messages: List<SupportMessageItem>,
    pendingRequests: List<TopUpRequestItem> = emptyList(),
    onPreviewReceipt: (String) -> Unit = {},
    onApproveTopUp: (TopUpRequestItem, Int) -> Unit = { _, _ -> },
    onRejectTopUp: (TopUpRequestItem) -> Unit = {},
    onSendReply: (String) -> Unit,
    onSendPhoto: (Uri) -> Unit = {},
    onSendVoice: (String, Int) -> Unit = { _, _ -> }
) {
    val sp = LocalSupportStrings.current
    val s = LocalAppStrings.current
    var replyDraft by remember(thread.userId) { mutableStateOf("") }
    var isVoiceRecording by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember(thread.userId) { mutableStateOf<Uri?>(null) }
    var previewImageB64 by remember { mutableStateOf<String?>(null) }
    val msgListState = rememberLazyListState()
    val lastReceiptMsgId = remember(messages) {
        messages.lastOrNull { it.senderRole == SupportMessageRole.SYSTEM && it.receiptThumbBase64.isNotBlank() }?.id
    }
    LaunchedEffect(messages.size, pendingRequests.size) {
        val total = messages.size + pendingRequests.size
        if (total > 0) runCatching { msgListState.animateScrollToItem(total - 1) }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = msgListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderRole == SupportMessageRole.ADMIN
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportMessageBubble(
                        message = msg,
                        isMine = isMine,
                        isPeerRead = if (isMine) msg.readByUser else msg.readByAdmin,
                        onImageClick = { b64 -> previewImageB64 = b64 }
                    )
                    if (msg.id == lastReceiptMsgId && pendingRequests.isNotEmpty()) {
                        pendingRequests.forEach { req ->
                            AdminReceiptCard(
                                request = req,
                                onPreviewReceipt = { onPreviewReceipt(req.receiptThumbBase64) },
                                onApprove = { exactAmt -> onApproveTopUp(req, exactAmt) },
                                onReject = { onRejectTopUp(req) }
                            )
                        }
                    }
                }
            }
            if (lastReceiptMsgId == null && pendingRequests.isNotEmpty()) {
                items(pendingRequests, key = { "inline_req_${it.id}" }) { req ->
                    AdminReceiptCard(
                        request = req,
                        onPreviewReceipt = { onPreviewReceipt(req.receiptThumbBase64) },
                        onApprove = { exactAmt -> onApproveTopUp(req, exactAmt) },
                        onReject = { onRejectTopUp(req) }
                    )
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                pendingPhotoUri?.let { uri ->
                    com.example.ui.components.ChatPendingPhotoBar(
                        photoUri = uri,
                        sendLabel = sp.supportSendBtn,
                        cancelContentDescription = s.cancel,
                        onConfirmSend = {
                            pendingPhotoUri = null
                            onSendPhoto(uri)
                        },
                        onCancel = { pendingPhotoUri = null }
                    )
                }
                ChatMediaInputButtons(
                    enabled = true,
                    onPhotoSelected = { uri -> pendingPhotoUri = uri },
                    onVoiceRecorded = onSendVoice,
                    onRecordingStateChange = { rec, _, _, _ -> isVoiceRecording = rec }
                )
                if (!isVoiceRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it.take(1000) },
                            placeholder = { Text(sp.adminSupportReplyHint) },
                            maxLines = 3,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f).testTag("admin_support_reply_input")
                        )
                        FilledIconButton(
                            onClick = {
                                val clean = replyDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onSendReply(clean)
                                    replyDraft = ""
                                }
                            },
                            enabled = replyDraft.trim().isNotEmpty(),
                            modifier = Modifier.size(48.dp).testTag("admin_support_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = sp.supportSendBtn)
                        }
                    }
                }
            }
        }
    }

    previewImageB64?.let { b64 ->
        ChatImagePreviewDialog(imageBase64 = b64, onDismiss = { previewImageB64 = null })
    }
}

@Composable
private fun AdminReceiptCard(
    request: TopUpRequestItem,
    onPreviewReceipt: () -> Unit,
    onApprove: (Int) -> Unit,
    onReject: () -> Unit
) {
    val w = LocalWalletStrings.current
    val v2 = LocalV2Strings.current
    val receiptBmp by rememberBase64Bitmap(request.receiptThumbBase64)
    var exactAmountText by remember(request.id, request.amountKgs) {
        mutableStateOf(if (request.amountKgs > 0) request.amountKgs.toString() else "")
    }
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
    val bankBadge = request.bankName.ifBlank { request.bank.label }

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillBadge(text = bankBadge)
                    val displayAmt = if (request.approvedAmountKgs > 0) request.approvedAmountKgs else request.amountKgs
                    if (displayAmt > 0) {
                        PillBadge(text = "$displayAmt ${w.walletCurrency}", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                PillBadge(text = statusText, containerColor = statusColor.copy(alpha = 0.14f), contentColor = statusColor)
            }
            Text(request.userName.ifBlank { request.userEmail.ifBlank { request.userId.take(10) } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (request.senderPhone.isNotBlank()) Text(request.senderPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (request.note.isNotBlank()) Text(request.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val decoded = receiptBmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = w.studioReceiptLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onPreviewReceipt)
                )
            }
            if (request.status == TopUpStatus.PENDING) {
                OutlinedTextField(
                    value = exactAmountText,
                    onValueChange = { exactAmountText = it.filter(Char::isDigit).take(7) },
                    label = { Text(v2.walletAdminExactAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_exact_amount_${request.id}")
                )
                val parsedAmt = exactAmountText.toIntOrNull() ?: 0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(w.studioRejectBtn, maxLines = 1) }
                    Button(
                        onClick = { onApprove(parsedAmt) },
                        enabled = parsedAmt > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_approve_btn_${request.id}")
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
    subtitle: String = "",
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
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
