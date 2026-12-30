package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ArticleItem
import com.example.data.ExerciseTimerItem
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.NewsItem
import com.example.data.VideoCommentItem
import com.example.ui.MainUiState
import com.example.ui.components.CreateStoryDialog
import com.example.ui.components.HomeMixArticleCard
import com.example.ui.components.HomeRectStoriesStrip
import com.example.ui.components.HomeShortsShelf
import com.example.ui.components.HomeStoryEntry
import com.example.ui.components.PillBadge
import com.example.ui.components.StoryStatusViewerDialog
import com.example.ui.components.VideoCommentsSheet
import com.example.ui.components.linkedTypeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clean flagship Home screen:
 * - Compact greeting + Wallet chip + Admin upload "+" button
 * - Rounded-rectangle permanent Stories strip (stays until Admin deletes) with full-screen Status Viewer
 *   and interactive Video / Book / Course / Recipe / Audio / Exercise link buttons
 * - Compact News pulse card (when announcement exists)
 * - Shorts vertical 9:16 video carousel (when real videos exist)
 * - Spacious Facebook-style editorial post cards with warm Odnoklassniki-style "Класс" reaction strip
 * - Zero filter chips bar and zero "Макала" word labels on Home
 * - Always-mounted LazyColumn underneath the reader overlay so Back restores exact pixel scroll position
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    userDisplayName: String,
    balanceKgs: Long,
    articles: List<ArticleItem>,
    latestNews: NewsItem? = null,
    hasUnreadNews: Boolean = false,
    isAdmin: Boolean = false,
    currentUserId: String = "",
    articleLikesMap: Map<String, Set<String>> = emptyMap(),
    activeArticleComments: List<VideoCommentItem> = emptyList(),
    onEnsureArticleLikesLoaded: (String) -> Unit = {},
    onObserveArticleSocial: (String) -> Unit = {},
    onToggleArticleLike: (articleId: String, currentlyLiked: Boolean) -> Unit = { _, _ -> },
    onAddArticleComment: (articleId: String, text: String) -> Unit = { _, _ -> },
    onDeleteArticleComment: (articleId: String, comment: VideoCommentItem) -> Unit = { _, _ -> },
    onAdminAddArticle: () -> Unit = {},
    onOpenWallet: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenArticleTarget: (linkedType: String, linkedItemId: String) -> Unit,
    onArticleOpenChanged: (Boolean) -> Unit = {},
    exerciseTimers: List<ExerciseTimerItem> = emptyList(),
    isPublishingStory: Boolean = false,
    onPublishStory: (
        title: String,
        caption: String,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteStory: (ArticleItem) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues
) {
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val ns = LocalNewsStrings.current
    val v2 = LocalV2Strings.current
    val greetingName = uiState.prefs.displayName.ifBlank { userDisplayName.ifBlank { ex.homeDefaultName } }

    var activeArticle by remember { mutableStateOf<ArticleItem?>(null) }
    var commentsArticleId by remember { mutableStateOf<String?>(null) }
    var activeStoryIndex by remember { mutableStateOf<Int?>(null) }
    var showCreateStory by remember { mutableStateOf(false) }

    val permanentStories = remember(articles) { articles.filter { it.isStory } }
    val feedPosts = remember(articles) { articles.filterNot { it.isStory } }
    val feedVideos = remember(uiState.sharedVideos) {
        uiState.sharedVideos.sortedBy { if (it.isLongVideo) 1 else 0 }
    }

    val storyEntries = remember(latestNews, hasUnreadNews, permanentStories, ns.cardTitle) {
        buildList {
            if (latestNews != null) {
                add(
                    HomeStoryEntry(
                        id = "news_${latestNews.id}",
                        title = latestNews.title.ifBlank { ns.cardTitle },
                        caption = latestNews.summary.ifBlank { latestNews.body },
                        authorName = latestNews.authorName.ifBlank { "Chempion Men" },
                        imageUrl = latestNews.coverImageUrl,
                        thumbBase64 = latestNews.coverThumbBase64,
                        icon = Icons.Outlined.Campaign,
                        isAccent = true,
                        hasBadgeDot = hasUnreadNews,
                        isNewsEntry = true
                    )
                )
            }
            permanentStories.forEach { st ->
                add(
                    HomeStoryEntry(
                        id = st.id,
                        title = st.title,
                        caption = st.body,
                        authorName = st.authorName.ifBlank { "Chempion Men" },
                        imageUrl = st.coverImageUrl,
                        thumbBase64 = st.coverThumbBase64,
                        linkedType = st.linkedType,
                        linkedItemId = st.linkedItemId,
                        linkedItemTitle = st.linkedItemTitle,
                        icon = Icons.Outlined.Campaign,
                        isAccent = st.linkedType.isNotBlank(),
                        isPermanentStory = true,
                        sourceArticle = st
                    )
                )
            }
        }
    }

    LaunchedEffect(activeArticle != null) {
        onArticleOpenChanged(activeArticle != null)
    }
    LaunchedEffect(activeArticle?.id) {
        activeArticle?.id?.let { onObserveArticleSocial(it) }
    }
    LaunchedEffect(commentsArticleId) {
        commentsArticleId?.let { onObserveArticleSocial(it) }
    }
    DisposableEffect(Unit) {
        onDispose { onArticleOpenChanged(false) }
    }

    val feedBg = MaterialTheme.colorScheme.surfaceContainerLow

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(feedBg),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Top Greeting + Wallet Chip + Admin Upload "+" Button
            item(key = "home_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = v2.homeGreeting(greetingName),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Chempion Men",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenWallet)
                                .testTag("home_wallet_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = w.walletTitle,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$balanceKgs ${w.walletCurrency}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isAdmin) {
                            IconButton(
                                onClick = onAdminAddArticle,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_admin_add_article_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = "Жүктөө",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Beautiful Rounded-Rectangle Permanent Stories Strip
            if (isAdmin || storyEntries.isNotEmpty()) {
                item(key = "home_rect_stories") {
                    HomeRectStoriesStrip(
                        stories = storyEntries,
                        isAdmin = isAdmin,
                        onAddStory = { showCreateStory = true },
                        onOpenStoryAt = { idx -> activeStoryIndex = idx }
                    )
                }
            }

            // 3. Compact News Pulse Card (when announcement exists)
            if (latestNews != null) {
                item(key = "home_news_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (hasUnreadNews) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (hasUnreadNews) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(onClick = onOpenNews)
                            .testTag("home_news_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasUnreadNews) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Campaign,
                                        contentDescription = ns.cardTitle,
                                        tint = if (hasUnreadNews) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ns.cardTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (hasUnreadNews) {
                                        PillBadge(
                                            text = ns.badgeNew,
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        )
                                    }
                                }
                                Text(
                                    text = latestNews.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = ns.homeSeeAllBtn,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 4. Shorts vertical 9:16 Quick Video Carousel
            if (feedVideos.isNotEmpty()) {
                item(key = "home_shorts_shelf") {
                    HomeShortsShelf(
                        videos = feedVideos,
                        onOpenVideo = { video -> onOpenArticleTarget("VIDEO", video.id) },
                        onSeeAllVideos = { onOpenArticleTarget("VIDEO", "") }
                    )
                }
            }

            // 5. Feed Posts (no "Макала" heading or chip label!)
            if (feedPosts.isEmpty() && isAdmin) {
                item(key = "home_admin_empty_prompt") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(onClick = onAdminAddArticle)
                            .testTag("home_admin_empty_upload_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Жаңы жарыя кошуу",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Сүрөт, текст же шилтеме менен бөлүшүңүз",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                items(feedPosts, key = { it.id }) { article ->
                    LaunchedEffect(article.id) {
                        onEnsureArticleLikesLoaded(article.id)
                    }
                    val likesSet = articleLikesMap[article.id].orEmpty()
                    val isLiked = currentUserId.isNotBlank() && likesSet.contains(currentUserId)
                    HomeMixArticleCard(
                        article = article,
                        isLiked = isLiked,
                        likesCount = likesSet.size,
                        pinnedLabel = ns.badgePinned,
                        v2 = v2,
                        onOpenArticle = { activeArticle = article },
                        onToggleLike = { onToggleArticleLike(article.id, isLiked) },
                        onOpenComments = {
                            onObserveArticleSocial(article.id)
                            commentsArticleId = article.id
                        },
                        onOpenLinkedTarget = {
                            onOpenArticleTarget(article.linkedType, article.linkedItemId)
                        }
                    )
                }
            }
        }

        // Overlay full reader ABOVE the always-mounted LazyColumn so Back preserves exact pixel scroll position!
        activeArticle?.let { article ->
            BackHandler { activeArticle = null }
            val bmp by rememberBase64Bitmap(article.coverThumbBase64)
            val likesSet = articleLikesMap[article.id].orEmpty()
            val isLiked = currentUserId.isNotBlank() && likesSet.contains(currentUserId)
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = article.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.ExtraBold
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { activeArticle = null },
                                modifier = Modifier.testTag("article_reader_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Артка")
                            }
                        }
                    )
                }
            ) { pad ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(pad)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val decoded = bmp
                    when {
                        decoded != null && !decoded.isRecycled -> {
                            val ratio = (decoded.width.toFloat() / decoded.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                            Image(
                                bitmap = decoded.asImageBitmap(),
                                contentDescription = article.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }
                        article.coverImageUrl.isNotBlank() -> {
                            AsyncImage(
                                model = article.coverImageUrl,
                                contentDescription = article.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }
                    }
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (article.subtitle.isNotBlank()) {
                        Text(
                            text = article.subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val likeBg = if (isLiked) Color(0xFFF59E0B).copy(alpha = 0.2f) else Color.Transparent
                            val likeFg = if (isLiked) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurface
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(likeBg)
                                    .clickable { onToggleArticleLike(article.id, isLiked) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("article_reader_like_btn")
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                    contentDescription = "Класс",
                                    tint = likeFg,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (likesSet.isNotEmpty()) "${likesSet.size} Класс" else "Класс",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = likeFg
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { commentsArticleId = article.id }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("article_reader_comment_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = v2.videoCommentsTitle,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (activeArticleComments.isNotEmpty()) {
                                        "${activeArticleComments.size} Коммент"
                                    } else {
                                        "Коммент"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Text(
                        text = article.body,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
                    )
                    if (article.linkedType.isNotBlank() && article.linkedItemId.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val type = article.linkedType
                                    val id = article.linkedItemId
                                    activeArticle = null
                                    onOpenArticleTarget(type, id)
                                }
                                .testTag("article_read_more_link")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Дагы да кененирээк ушул жакта",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Button(
                                    onClick = {
                                        val type = article.linkedType
                                        val id = article.linkedItemId
                                        activeArticle = null
                                        onOpenArticleTarget(type, id)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Text(
                                        text = article.linkedItemTitle.takeIf { it.isNotBlank() }
                                            ?.let { "${linkedTypeLabel(article.linkedType, v2)}: $it" }
                                            ?: linkedTypeLabel(article.linkedType, v2),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen WhatsApp/Instagram Status-style Story Viewer
        activeStoryIndex?.let { startIdx ->
            StoryStatusViewerDialog(
                stories = storyEntries,
                initialIndex = startIdx,
                isAdmin = isAdmin,
                v2 = v2,
                onOpenLinkedTarget = onOpenArticleTarget,
                onOpenNews = onOpenNews,
                onDeleteStory = onDeleteStory,
                onDismiss = { activeStoryIndex = null }
            )
        }

        // Admin Create Permanent Story Dialog
        if (showCreateStory && isAdmin) {
            CreateStoryDialog(
                videos = uiState.sharedVideos,
                books = uiState.sharedPdfs,
                courses = uiState.sharedCourses,
                recipes = uiState.recipes,
                audios = uiState.sharedAudios,
                exercises = exerciseTimers,
                isPublishing = isPublishingStory,
                onPublish = onPublishStory,
                onDismiss = { showCreateStory = false }
            )
        }

        commentsArticleId?.let { targetArticleId ->
            VideoCommentsSheet(
                comments = activeArticleComments,
                currentUserId = currentUserId,
                isAdmin = isAdmin,
                onSendComment = { text -> onAddArticleComment(targetArticleId, text) },
                onDeleteComment = { comment -> onDeleteArticleComment(targetArticleId, comment) },
                onDismiss = { commentsArticleId = null }
            )
        }
    }
}

@Composable
fun rememberBase64Bitmap(base64: String): State<Bitmap?> =
    produceState<Bitmap?>(initialValue = null, base64) {
        if (base64.isBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
