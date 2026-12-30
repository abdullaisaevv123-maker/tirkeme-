package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.ArticleItem
import com.example.data.BookLikesStore
import com.example.data.DriveFileSummary
import com.example.data.DriveFolderTarget
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchasedFilter
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.AdminDriveSection
import com.example.ui.components.PillBadge
import com.example.ui.theme.ThemeMode

/**
 * Clean V3 ProfileScreen:
 * - Top bar with Name & top-right 3-dot menu (`⋮`) containing:
 *   Language, Theme, Sound, Vibration, Reset data, Sign out.
 * - Main body ONLY contains:
 *   1. Name & Avatar header (with age & gender badge)
 *   2. Капчык (Wallet)
 *   3. Сатып алгандарым (Китеп, Видео, Тренинг, Рецепттер)
 * (News, Support, and Admin Panel moved to Chat Hub!)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: MainUiState,
    userEmail: String,
    userDisplayName: String,
    balanceKgs: Long,
    pendingTopUpCount: Int,
    onOpenWallet: () -> Unit,
    onOpenPurchased: (PurchasedFilter) -> Unit,
    onLoadAllLikes: () -> Unit = {},
    onOpenLikedBook: (SharedPdfItem) -> Unit = {},
    onOpenLikedVideo: (SharedVideoItem) -> Unit = {},
    onUnlikeVideo: (SharedVideoItem) -> Unit = {},
    onUnlikeArticle: (ArticleItem) -> Unit = {},
    onSaveProfile: (
        name: String,
        age: Int,
        gender: String,
        country: String,
        region: String,
        city: String,
        address: String
    ) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onResetData: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchAccount: () -> Unit = onSignOut,
    hasAppPassword: Boolean = false,
    onSetAppPassword: (String) -> Unit = {},
    onClearAppPassword: () -> Unit = {},
    onDriveAccessToken: (String) -> Unit = {},
    onDisconnectDrive: () -> Unit = {},
    onEnsureDriveFolder: suspend (String, String) -> Result<DriveFileSummary> = { _, _ -> Result.failure(IllegalStateException()) },
    onListDriveFiles: suspend (String, String) -> Result<List<DriveFileSummary>> = { _, _ -> Result.failure(IllegalStateException()) },
    onListAllDriveAppFiles: (suspend (String, String?) -> Result<List<DriveFileSummary>>)? = null,
    onListDriveSubfolders: suspend (String, String?) -> Result<List<DriveFileSummary>> = { _, _ -> Result.success(emptyList()) },
    onCreateDriveSubfolder: suspend (String, String, String?) -> Result<DriveFileSummary> = { _, _, _ -> Result.failure(IllegalStateException()) },
    onSaveDriveConnection: (String, String) -> Unit = { _, _ -> },
    onSaveTypedDriveFolder: (DriveFolderTarget, String, String) -> Unit = { _, _, _ -> },
    onSettingsOpenChanged: (Boolean) -> Unit = {},
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val v4 = LocalV4Strings.current
    val context = LocalContext.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAppPasswordDialog by remember { mutableStateOf(false) }
    var showLikedScreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onLoadAllLikes()
    }
    LaunchedEffect(showSettingsSheet, showLikedScreen) {
        onSettingsOpenChanged(showSettingsSheet || showLikedScreen)
    }
    DisposableEffect(Unit) {
        onDispose { onSettingsOpenChanged(false) }
    }

    androidx.compose.runtime.LaunchedEffect(uiState.userId) {
        BookLikesStore.ensureLoaded(context, uiState.userId)
    }
    val bookLikesMap by BookLikesStore.likesByUser.collectAsStateWithLifecycle()
    val likedBooks = remember(uiState.sharedPdfs, bookLikesMap, uiState.userId) {
        val uid = uiState.userId.trim().ifBlank { "default" }
        val ids = bookLikesMap[uid].orEmpty()
        uiState.sharedPdfs.filter { ids.contains(it.id) }
    }
    val likedVideos = remember(uiState.sharedVideos, uiState.videoLikesMap, uiState.userId) {
        val uid = uiState.userId
        if (uid.isBlank()) emptyList()
        else uiState.sharedVideos.filter { uiState.videoLikesMap[it.id]?.contains(uid) == true }
    }
    val likedArticles = remember(uiState.articles, uiState.articleLikesMap, uiState.userId) {
        val uid = uiState.userId
        if (uid.isBlank()) emptyList()
        else uiState.articles.filter { uiState.articleLikesMap[it.id]?.contains(uid) == true }
    }
    val totalLikedCount = likedBooks.size + likedVideos.size + likedArticles.size

    val displayName = uiState.prefs.displayName.ifBlank { userDisplayName.ifBlank { ex.homeDefaultName } }
    val booksCount = uiState.purchases.count { it.itemType == UploadContentType.PDF }
    val videosCount = uiState.purchases.count { it.itemType == UploadContentType.VIDEO }
    val coursesCount = uiState.purchases.count { it.itemType == UploadContentType.COURSE }
    val recipesCount = uiState.purchases.count { it.itemType == UploadContentType.RECIPE }
    val audiosCount = uiState.purchases.count { it.itemType == UploadContentType.AUDIO }
    val genderLabel = when (uiState.prefs.gender) {
        "MALE" -> v3.genderMale
        "FEMALE" -> v3.genderFemale
        else -> ""
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top header row: Profile title + 3-dot settings menu
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = ex.tabProfile,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("profile_more_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = v3.profileMenuDesc
                    )
                }
            }
        }

        // 1. Name & Avatar Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AccountCircle,
                                contentDescription = displayName,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.prefs.age > 0 || genderLabel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (uiState.prefs.age > 0) {
                                    PillBadge(
                                        text = v3.adminUserAgeLabel(uiState.prefs.age),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (genderLabel.isNotBlank()) {
                                    val isMale = uiState.prefs.gender == "MALE"
                                    val gColor = if (isMale) Color(0xFF0284C7) else Color(0xFFDB2777)
                                    PillBadge(
                                        text = genderLabel,
                                        containerColor = gColor.copy(alpha = 0.14f),
                                        contentColor = gColor
                                    )
                                }
                            }
                        }
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("profile_edit_btn")) {
                        Icon(Icons.Outlined.Edit, contentDescription = ex.profileEditBtn)
                    }
                }
            }
        }

        // 2. Wallet (Капчык)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenWallet)
                    .testTag("profile_wallet_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AccountBalanceWallet,
                                contentDescription = w.walletTitle,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            w.walletTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            "$balanceKgs ${w.walletCurrency}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (pendingTopUpCount > 0) {
                        PillBadge(
                            text = "$pendingTopUpCount",
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                    Button(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(w.walletTopUpBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. My Purchases (Китеп, Видео, Тренинг, Рецепттер)
        item {
            Text(
                text = v2.profileMyLibraryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PurchasedTile(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = v2.profileMyBooks,
                        count = booksCount,
                        onClick = { onOpenPurchased(PurchasedFilter.BOOK) },
                        modifier = Modifier.weight(1f)
                    )
                    PurchasedTile(
                        icon = Icons.Outlined.PlayCircleOutline,
                        label = v2.profileMyVideos,
                        count = videosCount,
                        onClick = { onOpenPurchased(PurchasedFilter.VIDEO) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PurchasedTile(
                        icon = Icons.Outlined.FitnessCenter,
                        label = v2.profileMyTraining,
                        count = coursesCount,
                        onClick = { onOpenPurchased(PurchasedFilter.TRAINING) },
                        modifier = Modifier.weight(1f)
                    )
                    PurchasedTile(
                        icon = Icons.Outlined.RestaurantMenu,
                        label = v2.profileMyRecipes,
                        count = recipesCount,
                        onClick = { onOpenPurchased(PurchasedFilter.RECIPE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                PurchasedTile(
                    icon = Icons.Outlined.Headphones,
                    label = v4.libSubAudio,
                    count = audiosCount,
                    onClick = { onOpenPurchased(PurchasedFilter.AUDIO) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Liked Items ("Лайк басылгандар")
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onLoadAllLikes()
                        showLikedScreen = true
                    }
                    .testTag("profile_liked_items_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE11D48).copy(alpha = 0.12f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = "Лайк басылгандар",
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Лайк басылгандар",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Китеп: ${likedBooks.size} • Видео: ${likedVideos.size} • Макала: ${likedArticles.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (totalLikedCount > 0) {
                        PillBadge(
                            text = totalLikedCount.toString(),
                            containerColor = Color(0xFFE11D48).copy(alpha = 0.14f),
                            contentColor = Color(0xFFE11D48)
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showLikedScreen) {
        LikedItemsScreen(
            likedVideos = likedVideos,
            likedArticles = likedArticles,
            likedBooks = likedBooks,
            onOpenBook = { book ->
                showLikedScreen = false
                onOpenLikedBook(book)
            },
            onUnlikeBook = { book ->
                BookLikesStore.unlike(context, uiState.userId, book.id)
            },
            onOpenVideo = { vid ->
                showLikedScreen = false
                onOpenLikedVideo(vid)
            },
            onUnlikeVideo = onUnlikeVideo,
            onUnlikeArticle = onUnlikeArticle,
            onBack = { showLikedScreen = false }
        )
    }

    // Instagram-style right-side slide-in Settings panel
    if (showSettingsSheet) {
        BackHandler { showSettingsSheet = false }
    }
    AnimatedVisibility(
        visible = showSettingsSheet,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showSettingsSheet = false }
        )
    }
    AnimatedVisibility(
        visible = showSettingsSheet,
        enter = slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }),
        exit = slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth }),
        modifier = Modifier.align(Alignment.CenterEnd)
    ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 16.dp,
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 380.dp)
                    .testTag("profile_settings_side_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = contentPadding.calculateTopPadding() + 12.dp,
                            bottom = contentPadding.calculateBottomPadding() + 28.dp
                        )
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showSettingsSheet = false }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                        }
                        Text(
                            text = v3.profileMenuTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider()

                    // Compact Language picker row (opens neat dialog)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { showLanguageDialog = true }
                            .testTag("settings_language_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = s.languageSection,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = uiState.prefs.language.nativeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact App Password Lock row
                    val appPassLabel = when (uiState.prefs.language) {
                        AppLanguage.KY -> "Колдонмо сырсөзү"
                        AppLanguage.RU -> "Пароль входа"
                        AppLanguage.UZ -> "Kirish paroli"
                    }
                    val appPassStatus = if (hasAppPassword) {
                        when (uiState.prefs.language) {
                            AppLanguage.KY -> "Күйүк"
                            AppLanguage.RU -> "Вкл."
                            AppLanguage.UZ -> "Yoq."
                        }
                    } else {
                        when (uiState.prefs.language) {
                            AppLanguage.KY -> "Коюлган эмес"
                            AppLanguage.RU -> "Не задан"
                            AppLanguage.UZ -> "Qo‘yilmagan"
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { showAppPasswordDialog = true }
                            .testTag("settings_app_password_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = appPassLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = appPassStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasAppPassword) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Appearance / Theme group
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(s.themeSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ThemeMode.entries.forEach { tm ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (uiState.prefs.themeMode == tm) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onThemeChange(tm) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = s.themeLabel(tm),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (uiState.prefs.themeMode == tm) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (uiState.prefs.themeMode == tm) {
                                            PillBadge(
                                                text = "✓",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Sound & Vibration toggles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(s.soundTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Switch(checked = uiState.prefs.soundEnabled, onCheckedChange = onSoundChange)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(s.vibrationTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Switch(checked = uiState.prefs.vibrationEnabled, onCheckedChange = onVibrationChange)
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Google Drive Settings (Takrir-style account & separate Video/PDF/Audio folders) for admins
                    if (uiState.isEffectiveAdmin) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminDriveSection(
                                currentAdminEmail = userEmail,
                                driveConnections = uiState.driveConnections,
                                driveTypedFolders = uiState.driveTypedFolders,
                                activeAccessToken = uiState.driveAccessToken,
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
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }

                    // Actions
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showSettingsSheet = false
                                showResetConfirm = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.clearDataBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                showSettingsSheet = false
                                onSwitchAccount()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("switch_account_btn")
                        ) {
                            Icon(Icons.Outlined.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (uiState.prefs.language) {
                                    AppLanguage.KY -> "Аккаунт алмаштыруу"
                                    AppLanguage.RU -> "Сменить аккаунт"
                                    AppLanguage.UZ -> "Akkauntni almashtirish"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                showSettingsSheet = false
                                onSignOut()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.signOutBtn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            icon = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(s.languageSection) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = uiState.prefs.language == lang
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLanguageChange(lang)
                                    showLanguageDialog = false
                                }
                                .testTag("settings_lang_option_${lang.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (selected) {
                                    PillBadge(
                                        text = "✓",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showAppPasswordDialog) {
        var pass1 by remember { mutableStateOf("") }
        var pass2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAppPasswordDialog = false },
            icon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Text(
                    when (uiState.prefs.language) {
                        AppLanguage.KY -> if (hasAppPassword) "Сырсөздү жаңыртуу" else "Сырсөз коюу"
                        AppLanguage.RU -> if (hasAppPassword) "Обновить пароль" else "Установить пароль"
                        AppLanguage.UZ -> if (hasAppPassword) "Parolni yangilash" else "Parol qo‘yish"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (uiState.prefs.language) {
                            AppLanguage.KY -> "Кийинки киргенде сакталган аккаунтту коргоо үчүн сырсөз (кеминде 4 белги)."
                            AppLanguage.RU -> "Защитите сохранённый аккаунт локальным паролем входа (мин. 4 символа)."
                            AppLanguage.UZ -> "Saqlangan akkauntni kirish paroli bilan himoyalang (kamida 4 belgi)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pass1,
                        onValueChange = { pass1 = it.take(32); err = null },
                        label = { Text(if (uiState.prefs.language == AppLanguage.RU) "Новый пароль" else "Жаңы сырсөз") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pass2,
                        onValueChange = { pass2 = it.take(32); err = null },
                        label = { Text(if (uiState.prefs.language == AppLanguage.RU) "Повторите пароль" else "Сырсөздү кайталаңыз") },
                        singleLine = true,
                        isError = err != null,
                        supportingText = err?.let { msg -> { Text(msg) } },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hasAppPassword) {
                        TextButton(
                            onClick = {
                                onClearAppPassword()
                                showAppPasswordDialog = false
                            }
                        ) {
                            Text(
                                text = when (uiState.prefs.language) {
                                    AppLanguage.KY -> "Сырсөздү өчүрүү"
                                    AppLanguage.RU -> "Отключить пароль"
                                    AppLanguage.UZ -> "Parolni o‘chirish"
                                },
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pass1.length < 4 -> err = if (uiState.prefs.language == AppLanguage.RU) "Минимум 4 символа" else "Кеминде 4 белги болушу керек"
                            pass1 != pass2 -> err = if (uiState.prefs.language == AppLanguage.RU) "Пароли не совпадают" else "Сырсөздөр дал келбейт"
                            else -> {
                                onSetAppPassword(pass1)
                                showAppPasswordDialog = false
                            }
                        }
                    }
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAppPasswordDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(uiState.prefs.displayName) }
        var ageInput by remember { mutableStateOf(uiState.prefs.age.takeIf { it > 0 }?.toString().orEmpty()) }
        var genderInput by remember { mutableStateOf(uiState.prefs.gender) }
        var countryInput by remember { mutableStateOf(uiState.prefs.country) }
        var regionInput by remember { mutableStateOf(uiState.prefs.region) }
        var cityInput by remember { mutableStateOf(uiState.prefs.city) }
        var addressInput by remember { mutableStateOf(uiState.prefs.address) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(ex.profileEditBtn) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it.take(80) }, label = { Text(ex.onboardNameLabel) }, singleLine = true)
                    OutlinedTextField(value = ageInput, onValueChange = { ageInput = it.filter(Char::isDigit).take(3) }, label = { Text(ex.onboardAgeLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Text(v3.genderLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = genderInput == "MALE",
                            onClick = { genderInput = "MALE" },
                            leadingIcon = { Icon(Icons.Outlined.Male, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(v3.genderMale) }
                        )
                        FilterChip(
                            selected = genderInput == "FEMALE",
                            onClick = { genderInput = "FEMALE" },
                            leadingIcon = { Icon(Icons.Outlined.Female, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(v3.genderFemale) }
                        )
                    }
                    OutlinedTextField(value = countryInput, onValueChange = { countryInput = it.take(80) }, label = { Text(ex.onboardCountryLabel) }, singleLine = true)
                    OutlinedTextField(value = regionInput, onValueChange = { regionInput = it.take(80) }, label = { Text(ex.onboardRegionLabel) }, singleLine = true)
                    OutlinedTextField(value = cityInput, onValueChange = { cityInput = it.take(80) }, label = { Text(ex.onboardCityLabel) }, singleLine = true)
                    OutlinedTextField(value = addressInput, onValueChange = { addressInput = it.take(160) }, label = { Text(ex.onboardAddressLabel) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(
                        nameInput,
                        ageInput.toIntOrNull() ?: uiState.prefs.age,
                        genderInput,
                        countryInput,
                        regionInput,
                        cityInput,
                        addressInput
                    )
                    showEditDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(s.clearDataDialogTitle) },
            text = { Text(s.clearDataDialogBody) },
            confirmButton = {
                Button(
                    onClick = { onResetData(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun PurchasedTile(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (count > 0) "$count" else "0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
