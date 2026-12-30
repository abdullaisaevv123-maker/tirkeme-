package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalAppStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.PdfPageItem
import com.example.data.SharedPdfItem
import com.example.ui.components.PillBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private val sharedPageHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
}

private val bookPageBitmapCache = object : LruCache<String, Bitmap>(8) {}

private sealed class PageLoadState {
    data object Loading : PageLoadState()
    data class Loaded(val bitmap: Bitmap) : PageLoadState()
    data object Error : PageLoadState()
}

private enum class BookEyeCareMode(val code: String) {
    DAY("day"),
    SEPIA("sepia"),
    NIGHT("night");

    companion object {
        fun fromCode(code: String?): BookEyeCareMode = entries.firstOrNull { it.code == code } ?: DAY
    }
}

private fun eyeCareColorFilter(mode: BookEyeCareMode): ColorFilter? = when (mode) {
    BookEyeCareMode.DAY -> null
    BookEyeCareMode.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.96f, 0f, 0f, 0f, 6f,
                0f, 0.90f, 0f, 0f, 2f,
                0f, 0f, 0.78f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    BookEyeCareMode.NIGHT -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -0.86f, 0f, 0f, 0f, 232f,
                0f, -0.86f, 0f, 0f, 232f,
                0f, 0f, -0.82f, 0f, 224f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

/**
 * Modern 3D Page-Turn Book Reader:
 * - Realistic 3D book page-turn rotation around spine with subtle depth shadow
 * - Eye-care reading modes (Day / Sepia / Night dark invert) + comfort dimmer slider
 * - Automatic last-page resume & reading progress % bar persisted locally per book
 * - Persistent bookmarks with quick jump sheet
 * - Keep-screen-on while reading + Double-tap & pinch-to-zoom + Paywall gate
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagedBookReaderScreen(
    book: SharedPdfItem,
    pages: List<PdfPageItem>,
    isUnlocked: Boolean,
    onUnlockClick: () -> Unit,
    onBack: () -> Unit,
    onDownloadLegacyPdf: (() -> Unit)? = null,
    balanceKgs: Long = 0L,
    isPurchasing: Boolean = false,
    onBuyNowClick: (() -> Unit)? = null,
    onTopUpClick: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("chempion_reader_prefs", Context.MODE_PRIVATE) }

    // Keep screen comfortably awake while reading
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // One-time cleanup of legacy cache files
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                context.cacheDir.listFiles { f ->
                    f.name.startsWith("book_pg_") && !f.name.startsWith("book_pg_v3_")
                }?.forEach { it.delete() }
            }
        }
    }

    val sortedPages = remember(book.id, pages) {
        pages.filter { it.pdfId.isBlank() || it.pdfId == book.id }.sortedBy { it.index }
    }
    val totalPages = maxOf(book.pageCount, sortedPages.size).coerceAtLeast(1)
    val freeLimit = if (!isUnlocked && book.priceKgs > 0) 5 else book.freePreviewPages.coerceAtLeast(0)

    val savedStartPage = remember(book.id, totalPages) {
        prefs.getInt("last_page_${book.id}", 0).coerceIn(0, totalPages - 1)
    }
    val pagerState = rememberPagerState(initialPage = savedStartPage, pageCount = { totalPages })

    var eyeMode by remember { mutableStateOf(BookEyeCareMode.fromCode(prefs.getString("eye_mode", "day"))) }
    var dimmerAlpha by remember { mutableFloatStateOf(prefs.getFloat("dimmer_alpha", 0f).coerceIn(0f, 0.55f)) }
    var bookmarks by remember(book.id) {
        mutableStateOf(
            prefs.getStringSet("bookmarks_${book.id}", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                .orEmpty()
        )
    }

    var isCurrentPageZoomed by remember(book.id) { mutableStateOf(false) }
    var showControls by remember(book.id) { mutableStateOf(true) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showDimmerPanel by remember { mutableStateOf(false) }

    val pageFilter = remember(eyeMode) { eyeCareColorFilter(eyeMode) }
    val readerBg = when (eyeMode) {
        BookEyeCareMode.DAY -> Color(0xFFECEAE4)
        BookEyeCareMode.SEPIA -> Color(0xFFEBDDC0)
        BookEyeCareMode.NIGHT -> Color(0xFF0E1211)
    }
    val pageSurfaceBg = when (eyeMode) {
        BookEyeCareMode.DAY -> Color.White
        BookEyeCareMode.SEPIA -> Color(0xFFF6ECD5)
        BookEyeCareMode.NIGHT -> Color(0xFF171C1B)
    }
    val hudContainerColor = when (eyeMode) {
        BookEyeCareMode.DAY -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        BookEyeCareMode.SEPIA -> Color(0xFFF2E6CD).copy(alpha = 0.95f)
        BookEyeCareMode.NIGHT -> Color(0xFF1A2120).copy(alpha = 0.95f)
    }
    val hudContentColor = when (eyeMode) {
        BookEyeCareMode.NIGHT -> Color(0xFFE8ECEB)
        else -> Color(0xFF18201E)
    }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
        prefs.edit().putInt("last_page_${book.id}", pagerState.currentPage).apply()
    }

    fun toggleBookmark(pageIdx: Int) {
        val next = if (bookmarks.contains(pageIdx)) bookmarks - pageIdx else bookmarks + pageIdx
        bookmarks = next
        prefs.edit().putStringSet("bookmarks_${book.id}", next.map { it.toString() }.toSet()).apply()
    }

    val readPercent = (((pagerState.currentPage + 1).toFloat() / totalPages.toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1).toFloat() / totalPages.toFloat(),
        label = "bookReadProgress"
    )
    val isCurrentBookmarked = bookmarks.contains(pagerState.currentPage)
    val lang = book.language

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBg)
    ) {
        if (sortedPages.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                TopAppBar(
                    title = {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("paged_reader_back")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.BrokenImage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = v3.pdfNoPagesTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = v3.pdfNoPagesBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onDownloadLegacyPdf != null && book.secureUrl.isNotBlank()) {
                                Button(
                                    onClick = onDownloadLegacyPdf,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("paged_reader_legacy_btn")
                                ) {
                                    Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(v3.pdfRetryBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(s.back)
                            }
                        }
                    }
                }
            }
        } else {
            // Fullscreen edge-to-edge 3D Page-Turn HorizontalPager
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier
                    .fillMaxSize()
                    .background(readerBg)
            ) { pageIdx ->
                val pageOffset = (pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction
                val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                val isLockedPage = !isUnlocked && book.priceKgs > 0 && pageIdx >= freeLimit

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (pageOffset >= 0f) 0f else 1f,
                                pivotFractionY = 0.5f
                            )
                            rotationY = (-pageOffset * 58f).coerceIn(-58f, 58f)
                            val sc = 1f - absOffset * 0.07f
                            scaleX = sc
                            scaleY = sc
                            alpha = (1f - absOffset * 0.25f).coerceIn(0.68f, 1f)
                        }
                        .background(pageSurfaceBg)
                ) {
                    if (isLockedPage) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { showControls = !showControls }
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    val canAfford = balanceKgs >= book.priceKgs.toLong()
                                    Text(
                                        text = if (canAfford) "Китепти улантуу үчүн сатып алыңыз" else "Балансыңыз жетиштүү эмес — толтуруңуз",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Биринчи $freeLimit бетти акысыз окудуңуз (жалпы $totalPages бет).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Китептин баасы",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${book.priceKgs} сом",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Балансыңыз",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "$balanceKgs сом",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (canAfford) Color(0xFF15803D) else MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (canAfford) {
                                                onBuyNowClick?.invoke() ?: onUnlockClick()
                                            } else {
                                                onTopUpClick?.invoke() ?: onUnlockClick()
                                            }
                                        },
                                        enabled = !isPurchasing,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (canAfford) MaterialTheme.colorScheme.primary else Color(0xFFD97706)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("paged_reader_unlock_btn")
                                    ) {
                                        if (isPurchasing) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.4.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (canAfford) "Сатып алуу (${book.priceKgs} сом)" else "Толтуруу",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val pageItem = sortedPages.firstOrNull { it.index == pageIdx } ?: sortedPages.getOrNull(pageIdx)
                        val pageUrl = pageItem?.imageUrl.orEmpty()
                        PagedRemoteImage(
                            cacheKey = "${book.id}_$pageIdx",
                            url = pageUrl,
                            pageLabel = v2.bookPageCounter(pageIdx + 1, totalPages),
                            colorFilter = pageFilter,
                            onSingleTap = {
                                showControls = !showControls
                                if (!showControls) showDimmerPanel = false
                            },
                            onZoomChanged = { zoomed ->
                                if (pagerState.currentPage == pageIdx) {
                                    isCurrentPageZoomed = zoomed
                                }
                            }
                        )
                    }

                    // Subtle dynamic spine shadow during 3D page turn
                    if (absOffset > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (pageOffset >= 0f) {
                                            listOf(
                                                Color.Black.copy(alpha = absOffset * 0.28f),
                                                Color.Transparent
                                            )
                                        } else {
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = absOffset * 0.28f)
                                            )
                                        }
                                    )
                                )
                        )
                    }
                }
            }

            // Comfort dimmer overlay (software eye-protection without WRITE_SETTINGS permission)
            if (dimmerAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimmerAlpha))
                )
            }

            // Thin persistent progress hairline at the very top when chrome is hidden
            if (!showControls) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    trackColor = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.TopCenter)
                )
            }

            // Overlay TopAppBar (toggled cleanly on single tap)
            AnimatedVisibility(
                visible = showControls,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    color = hudContainerColor,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hudContentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${v2.bookPageCounter(pagerState.currentPage + 1, totalPages)} • $readPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hudContentColor.copy(alpha = 0.7f)
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("paged_reader_back")) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back, tint = hudContentColor)
                            }
                        },
                        actions = {
                            if (!isUnlocked && book.priceKgs > 0 && freeLimit > 0) {
                                PillBadge(
                                    text = v2.bookFreePagesBadge(freeLimit),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { toggleBookmark(pagerState.currentPage) },
                                modifier = Modifier.testTag("paged_reader_bookmark_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isCurrentBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = s.bookmark,
                                    tint = if (isCurrentBookmarked) MaterialTheme.colorScheme.primary else hudContentColor
                                )
                            }
                            IconButton(
                                onClick = { showBookmarksSheet = true },
                                modifier = Modifier.testTag("paged_reader_bookmarks_list")
                            ) {
                                Icon(
                                    Icons.Outlined.Bookmarks,
                                    contentDescription = s.pdfBookmarksTitle,
                                    tint = hudContentColor
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                }
            }

            // Modern Floating Reader HUD Dock (progress %, Jump pill, Eye-Care Theme Swatches, Dimmer)
            AnimatedVisibility(
                visible = showControls,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = showDimmerPanel) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = hudContainerColor,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, hudContentColor.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.BrightnessLow,
                                    contentDescription = null,
                                    tint = hudContentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Slider(
                                    value = dimmerAlpha,
                                    onValueChange = { v ->
                                        dimmerAlpha = v
                                        prefs.edit().putFloat("dimmer_alpha", v).apply()
                                    },
                                    valueRange = 0f..0.55f,
                                    modifier = Modifier.weight(1f).testTag("paged_reader_dimmer_slider")
                                )
                                Text(
                                    text = "${((1f - dimmerAlpha) * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = hudContentColor
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = hudContainerColor,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, hudContentColor.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = hudContentColor.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { showJumpDialog = true }
                                        .testTag("paged_reader_jump_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${pagerState.currentPage + 1} / $totalPages",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "• $readPercent%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EyeCareSwatchButton(
                                        label = when (lang) {
                                            AppLanguage.RU -> "Д"
                                            AppLanguage.UZ -> "K"
                                            AppLanguage.KY -> "А"
                                        },
                                        swatchColor = Color.White,
                                        textColor = Color(0xFF18201E),
                                        selected = eyeMode == BookEyeCareMode.DAY,
                                        onClick = {
                                            eyeMode = BookEyeCareMode.DAY
                                            prefs.edit().putString("eye_mode", "day").apply()
                                        },
                                        testTag = "reader_theme_day"
                                    )
                                    EyeCareSwatchButton(
                                        label = when (lang) {
                                            AppLanguage.RU -> "С"
                                            AppLanguage.UZ -> "S"
                                            AppLanguage.KY -> "С"
                                        },
                                        swatchColor = Color(0xFFF3E2C1),
                                        textColor = Color(0xFF3E2E14),
                                        selected = eyeMode == BookEyeCareMode.SEPIA,
                                        onClick = {
                                            eyeMode = BookEyeCareMode.SEPIA
                                            prefs.edit().putString("eye_mode", "sepia").apply()
                                        },
                                        testTag = "reader_theme_sepia"
                                    )
                                    EyeCareSwatchButton(
                                        label = when (lang) {
                                            AppLanguage.RU -> "Н"
                                            AppLanguage.UZ -> "T"
                                            AppLanguage.KY -> "Т"
                                        },
                                        swatchColor = Color(0xFF1A2120),
                                        textColor = Color(0xFFE8ECEB),
                                        selected = eyeMode == BookEyeCareMode.NIGHT,
                                        onClick = {
                                            eyeMode = BookEyeCareMode.NIGHT
                                            prefs.edit().putString("eye_mode", "night").apply()
                                        },
                                        testTag = "reader_theme_night"
                                    )
                                    IconButton(
                                        onClick = { showDimmerPanel = !showDimmerPanel },
                                        modifier = Modifier.testTag("paged_reader_dimmer_btn")
                                    ) {
                                        Icon(
                                            Icons.Outlined.BrightnessLow,
                                            contentDescription = "Жарык",
                                            tint = if (showDimmerPanel || dimmerAlpha > 0.01f) {
                                                MaterialTheme.colorScheme.primary
                                            } else hudContentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarksSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sortedMarks = remember(bookmarks) { bookmarks.sorted() }
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.pdfBookmarksTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showBookmarksSheet = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = s.close)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (sortedMarks.isEmpty()) {
                    Text(
                        s.pdfNoBookmarks,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sortedMarks, key = { it }) { pageIdx ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showBookmarksSheet = false
                                        scope.launch { pagerState.scrollToPage(pageIdx.coerceIn(0, totalPages - 1)) }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        v2.bookPageCounter(pageIdx + 1, totalPages),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { toggleBookmark(pageIdx) }) {
                                        Icon(
                                            Icons.Outlined.Bookmark,
                                            contentDescription = s.bookmarkRemove,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf((pagerState.currentPage + 1).toString()) }
        var errText by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = {
                Text(
                    when (lang) {
                        AppLanguage.KY -> "Кайсы бетке өтүү?"
                        AppLanguage.RU -> "Перейти к странице"
                        AppLanguage.UZ -> "Qaysi sahifaga o‘tish?"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1 – $totalPages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw ->
                            pageInput = raw.filter(Char::isDigit).take(5)
                            errText = null
                        },
                        label = {
                            Text(
                                when (lang) {
                                    AppLanguage.KY -> "Бет номери"
                                    AppLanguage.RU -> "Номер страницы"
                                    AppLanguage.UZ -> "Sahifa raqami"
                                }
                            )
                        },
                        singleLine = true,
                        isError = errText != null,
                        supportingText = errText?.let { m -> { Text(m) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("paged_reader_jump_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val num = pageInput.toIntOrNull()
                        if (num != null && num in 1..totalPages) {
                            showJumpDialog = false
                            scope.launch {
                                pagerState.scrollToPage(num - 1)
                            }
                        } else {
                            errText = "1–$totalPages"
                        }
                    },
                    modifier = Modifier.height(48.dp).testTag("paged_reader_jump_confirm")
                ) {
                    Text(
                        when (lang) {
                            AppLanguage.KY -> "Өтүү"
                            AppLanguage.RU -> "Перейти"
                            AppLanguage.UZ -> "O‘tish"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showJumpDialog = false },
                    modifier = Modifier.height(48.dp)
                ) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun EyeCareSwatchButton(
    label: String,
    swatchColor: Color,
    textColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.45f),
                    shape = CircleShape
                )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = textColor
            )
        }
    }
}

@Composable
private fun PagedRemoteImage(
    cacheKey: String,
    url: String,
    pageLabel: String,
    colorFilter: ColorFilter? = null,
    onSingleTap: () -> Unit,
    onZoomChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val v3 = LocalV3Strings.current
    var retryToken by remember(cacheKey, url) { mutableIntStateOf(0) }
    var scale by remember(cacheKey) { mutableFloatStateOf(1f) }
    var offset by remember(cacheKey) { mutableStateOf(Offset.Zero) }

    val memCacheKey = remember(cacheKey, url) { "${cacheKey}_${url.hashCode()}" }
    val cachedBitmap = remember(memCacheKey) {
        bookPageBitmapCache.get(memCacheKey)?.takeUnless { it.isRecycled }
    }

    val loadState by produceState<PageLoadState>(
        initialValue = if (cachedBitmap != null) PageLoadState.Loaded(cachedBitmap) else PageLoadState.Loading,
        cacheKey,
        url,
        retryToken
    ) {
        if (cachedBitmap != null && retryToken == 0) {
            value = PageLoadState.Loaded(cachedBitmap)
            return@produceState
        }
        value = PageLoadState.Loading
        if (url.isBlank()) {
            value = PageLoadState.Error
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val safeKey = cacheKey.filter { it.isLetterOrDigit() || it == '_' }.take(28)
                val urlHash = MessageDigest.getInstance("SHA-256")
                    .digest(url.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val cacheFile = File(context.cacheDir, "book_pg_v3_${safeKey}_$urlHash.img")
                val tmpFile = File(context.cacheDir, "book_pg_v3_${safeKey}_$urlHash.tmp")

                fun decodeValid(file: File): Bitmap? {
                    if (!file.exists() || file.length() == 0L) return null
                    return BitmapFactory.decodeFile(file.absolutePath)
                }

                var bmp = decodeValid(cacheFile)
                if (bmp == null) {
                    if (cacheFile.exists()) cacheFile.delete()
                    val req = Request.Builder().url(url).get().build()
                    sharedPageHttpClient.newCall(req).execute().use { resp ->
                        check(resp.isSuccessful) { "HTTP ${resp.code}" }
                        val body = resp.body ?: error("Empty body")
                        tmpFile.outputStream().use { out ->
                            body.byteStream().copyTo(out)
                        }
                    }
                    check(tmpFile.exists() && tmpFile.length() > 0L) { "Empty file" }
                    bmp = decodeValid(tmpFile) ?: error("Invalid image bytes")
                    if (!tmpFile.renameTo(cacheFile)) {
                        tmpFile.copyTo(cacheFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
                bookPageBitmapCache.put(memCacheKey, bmp)
                PageLoadState.Loaded(bmp)
            }.getOrElse {
                PageLoadState.Error
            }
        }
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 3.5f)
        scale = nextScale
        offset = if (nextScale > 1.05f) {
            Offset(
                x = (offset.x + panChange.x).coerceIn(-600f * (nextScale - 1f), 600f * (nextScale - 1f)),
                y = (offset.y + panChange.y).coerceIn(-900f * (nextScale - 1f), 900f * (nextScale - 1f))
            )
        } else {
            Offset.Zero
        }
        onZoomChanged(nextScale > 1.05f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(cacheKey) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                            onZoomChanged(false)
                        } else {
                            scale = 2.2f
                            onZoomChanged(true)
                        }
                    }
                )
            }
            .then(
                if (loadState is PageLoadState.Loaded && scale > 1.01f) {
                    Modifier.transformable(state = transformState)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when (val st = loadState) {
            PageLoadState.Loading -> CircularProgressIndicator(strokeWidth = 3.dp)
            PageLoadState.Error -> {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.BrokenImage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = v3.pdfLoadErrorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = v3.pdfLoadErrorBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { retryToken++ },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("paged_reader_retry_btn")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(v3.pdfRetryBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
            is PageLoadState.Loaded -> {
                if (!st.bitmap.isRecycled) {
                    Image(
                        bitmap = st.bitmap.asImageBitmap(),
                        contentDescription = pageLabel,
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
            }
        }
    }
}
