package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ArticleItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem

private enum class LikedFilterTab(val label: String) {
    ALL("Баары"),
    BOOKS("Китеп"),
    VIDEOS("Видео"),
    ARTICLES("Макала")
}

private sealed class LikedEntry(val key: String) {
    data class BookEntry(val book: SharedPdfItem) : LikedEntry("b_${book.id}")
    data class VideoEntry(val video: SharedVideoItem) : LikedEntry("v_${video.id}")
    data class ArticleEntry(val article: ArticleItem) : LikedEntry("a_${article.id}")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikedItemsScreen(
    likedVideos: List<SharedVideoItem>,
    likedArticles: List<ArticleItem>,
    onOpenVideo: (SharedVideoItem) -> Unit,
    onUnlikeVideo: (SharedVideoItem) -> Unit,
    onUnlikeArticle: (ArticleItem) -> Unit,
    onBack: () -> Unit,
    likedBooks: List<SharedPdfItem> = emptyList(),
    onOpenBook: (SharedPdfItem) -> Unit = {},
    onUnlikeBook: (SharedPdfItem) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableStateOf(LikedFilterTab.ALL) }
    var readingArticle by remember { mutableStateOf<ArticleItem?>(null) }

    val entries = remember(likedBooks, likedVideos, likedArticles, selectedTab) {
        when (selectedTab) {
            LikedFilterTab.ALL -> likedBooks.map { LikedEntry.BookEntry(it) } +
                likedVideos.map { LikedEntry.VideoEntry(it) } +
                likedArticles.map { LikedEntry.ArticleEntry(it) }
            LikedFilterTab.BOOKS -> likedBooks.map { LikedEntry.BookEntry(it) }
            LikedFilterTab.VIDEOS -> likedVideos.map { LikedEntry.VideoEntry(it) }
            LikedFilterTab.ARTICLES -> likedArticles.map { LikedEntry.ArticleEntry(it) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Лайк басылгандар",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("liked_items_back_btn")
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
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LikedFilterTab.entries.forEach { tab ->
                        val count = when (tab) {
                            LikedFilterTab.ALL -> likedBooks.size + likedVideos.size + likedArticles.size
                            LikedFilterTab.BOOKS -> likedBooks.size
                            LikedFilterTab.VIDEOS -> likedVideos.size
                            LikedFilterTab.ARTICLES -> likedArticles.size
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = {
                                Text(
                                    text = "${tab.label} ($count)",
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("liked_filter_${tab.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (entries.isEmpty()) {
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
                                shape = CircleShape,
                                color = Color(0xFFE11D48).copy(alpha = 0.1f),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        tint = Color(0xFFE11D48),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Лайк басылган материалдар жок",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Видео же макалаларга жүрөкчө бассаңыз, алар ушул жерде сакталып калат.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(entries, key = { it.key }) { entry ->
                            when (entry) {
                                is LikedEntry.BookEntry -> LikedBookRow(
                                    book = entry.book,
                                    onOpen = { onOpenBook(entry.book) },
                                    onUnlike = { onUnlikeBook(entry.book) }
                                )
                                is LikedEntry.VideoEntry -> LikedVideoRow(
                                    video = entry.video,
                                    onOpen = { onOpenVideo(entry.video) },
                                    onUnlike = { onUnlikeVideo(entry.video) }
                                )
                                is LikedEntry.ArticleEntry -> LikedArticleRow(
                                    article = entry.article,
                                    onOpen = { readingArticle = entry.article },
                                    onUnlike = { onUnlikeArticle(entry.article) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline article reader overlay so back preserves exact scroll position in Liked list
        readingArticle?.let { article ->
            BackHandler { readingArticle = null }
            val bmp by rememberBase64Bitmap(article.coverThumbBase64)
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
                            IconButton(onClick = { readingArticle = null }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Артка")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                onUnlikeArticle(article)
                                readingArticle = null
                            }) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = "Лайкты алуу",
                                    tint = Color(0xFFE11D48)
                                )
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
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val decoded = bmp
                    if (decoded != null && !decoded.isRecycled) {
                        val ratio = (decoded.width.toFloat() / decoded.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = article.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    } else if (article.coverImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = article.coverImageUrl,
                            contentDescription = article.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = article.body,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LikedVideoRow(
    video: SharedVideoItem,
    onOpen: () -> Unit,
    onUnlike: () -> Unit
) {
    val bmp by rememberBase64Bitmap(video.coverThumbBase64)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("liked_video_${video.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF0F172A)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (video.coverImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.coverImageUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Көрүү",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.PlayCircleOutline,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (video.isLongVideo) "Видео" else "Кыска видео",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.durationSec > 0) {
                    Text(
                        text = formatSec(video.durationSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onUnlike,
                modifier = Modifier.testTag("unlike_video_${video.id}")
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = "Лайкты алуу",
                    tint = Color(0xFFE11D48),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LikedArticleRow(
    article: ArticleItem,
    onOpen: () -> Unit,
    onUnlike: () -> Unit
) {
    val bmp by rememberBase64Bitmap(article.coverThumbBase64)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("liked_article_${article.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (article.coverImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = article.coverImageUrl,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Outlined.Article,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Макала",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.subtitle.isNotBlank()) {
                    Text(
                        text = article.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onUnlike,
                modifier = Modifier.testTag("unlike_article_${article.id}")
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = "Лайкты алуу",
                    tint = Color(0xFFE11D48),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LikedBookRow(
    book: SharedPdfItem,
    onOpen: () -> Unit,
    onUnlike: () -> Unit
) {
    val bmp by rememberBase64Bitmap(book.coverThumbBase64)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("liked_book_${book.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(94.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                val decoded = bmp
                when {
                    book.coverImageUrl.isNotBlank() -> {
                        AsyncImage(
                            model = book.coverImageUrl,
                            contentDescription = book.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    decoded != null && !decoded.isRecycled -> {
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = book.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Icon(
                            Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Китеп",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.uploadedByName.ifBlank { "Chempion Men" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onUnlike,
                modifier = Modifier.testTag("unlike_book_${book.id}")
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = "Лайкты алуу",
                    tint = Color(0xFFE11D48),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun formatSec(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%d:%02d".format(m, s)
}
