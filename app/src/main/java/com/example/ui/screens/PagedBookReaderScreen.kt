package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

/**
 * 3D Page-Turn Book Reader:
 * - Realistic 3D book page-turn rotation around spine with subtle depth shadow
 * - In-memory LRU bitmap cache (8 pages) + beyondViewportPageCount = 2 for silky flipping
 * - Single-tap toggles clean fullscreen reading vs. HUD chrome
 * - Clickable page pill opens editable page-number jump dialog
 * - Right-edge vertical side scrollbar rail for fast chapter/page scrubbing
 * - Double-tap & pinch-to-zoom on each page + Paywall gate after free preview pages
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagedBookReaderScreen(
    book: SharedPdfItem,
    pages: List<PdfPageItem>,
    isUnlocked: Boolean,
    onUnlockClick: () -> Unit,
    onBack: () -> Unit,
    onDownloadLegacyPdf: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val freeLimit = book.freePreviewPages.coerceAtLeast(0)
    val pagerState = rememberPagerState(pageCount = { totalPages })

    var isCurrentPageZoomed by remember(book.id) { mutableStateOf(false) }
    var showControls by remember(book.id) { mutableStateOf(true) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var isDraggingRail by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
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
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) { pageIdx ->
                val pageOffset = (pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction
                val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                val isLockedPage = !isUnlocked && book.priceKgs > 0 && pageIdx >= freeLimit

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            // Hinge around the left spine for the outgoing page, right edge for incoming
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (pageOffset >= 0f) 0f else 1f,
                                pivotFractionY = 0.5f
                            )
                            rotationY = (-pageOffset * 62f).coerceIn(-62f, 62f)
                            val sc = 1f - absOffset * 0.08f
                            scaleX = sc
                            scaleY = sc
                            alpha = (1f - absOffset * 0.28f).coerceIn(0.65f, 1f)
                        }
                        .background(MaterialTheme.colorScheme.surface)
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
                                    Text(
                                        text = v2.bookPaywallTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = v2.bookPaywallBody(freeLimit, totalPages),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = onUnlockClick,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("paged_reader_unlock_btn")
                                    ) {
                                        Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = v2.bookPaywallBtn(book.priceKgs),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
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
                            onSingleTap = { showControls = !showControls },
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

            // Overlay TopAppBar (toggled cleanly on single tap)
            AnimatedVisibility(
                visible = showControls,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = v2.bookPageCounter(pagerState.currentPage + 1, totalPages),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("paged_reader_back")) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                            }
                        },
                        actions = {
                            if (!isUnlocked && book.priceKgs > 0 && freeLimit > 0) {
                                PillBadge(
                                    text = v2.bookFreePagesBadge(freeLimit),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                }
            }

            // Right-edge Vertical Side Scrollbar Rail (replaces bottom scroll bar)
            AnimatedVisibility(
                visible = showControls && totalPages > 1 && !isCurrentPageZoomed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 84.dp, bottom = 76.dp, end = 6.dp)
            ) {
                VerticalPageScrollRail(
                    currentPage = pagerState.currentPage,
                    totalPages = totalPages,
                    onJumpToPage = { targetIdx ->
                        scope.launch {
                            pagerState.scrollToPage(targetIdx.coerceIn(0, totalPages - 1))
                        }
                    },
                    onDraggingChanged = { isDraggingRail = it }
                )
            }

            // Sleek clickable page counter pill (tapping opens editable page-number jump dialog!)
            AnimatedVisibility(
                visible = showControls || isDraggingRail,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .clickable { showJumpDialog = true }
                        .testTag("paged_reader_jump_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                        Text(
                            text = "• Бетке өтүү",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf((pagerState.currentPage + 1).toString()) }
        var errText by remember { mutableStateOf<String?>(null) }
        val lang = book.language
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
                    modifier = Modifier.testTag("paged_reader_jump_confirm")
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
                TextButton(onClick = { showJumpDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun VerticalPageScrollRail(
    currentPage: Int,
    totalPages: Int,
    onJumpToPage: (Int) -> Unit,
    onDraggingChanged: (Boolean) -> Unit
) {
    val maxIdx = (totalPages - 1).coerceAtLeast(1)
    val fraction = (currentPage.toFloat() / maxIdx.toFloat()).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = Modifier
            .width(36.dp)
            .fillMaxHeight()
            .pointerInput(totalPages) {
                detectTapGestures { offset ->
                    val frac = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onJumpToPage((frac * maxIdx).roundToInt())
                }
            }
            .pointerInput(totalPages) {
                detectVerticalDragGestures(
                    onDragStart = { onDraggingChanged(true) },
                    onDragEnd = { onDraggingChanged(false) },
                    onDragCancel = { onDraggingChanged(false) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onJumpToPage((frac * maxIdx).roundToInt())
                    }
                )
            }
            .testTag("paged_reader_side_scrollbar"),
        contentAlignment = Alignment.TopCenter
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat()
        val thumbSizeDp = 28.dp
        val usablePx = (trackHeightPx - with(androidx.compose.ui.platform.LocalDensity.current) { thumbSizeDp.toPx() })
            .coerceAtLeast(1f)

        // Track pill
        Box(
            modifier = Modifier
                .width(6.dp)
                .fillMaxHeight()
                .background(
                    MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.22f),
                    RoundedCornerShape(999.dp)
                )
        )
        // Draggable thumb
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp,
            modifier = Modifier
                .offset { IntOffset(x = 0, y = (fraction * usablePx).roundToInt()) }
                .size(thumbSizeDp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${currentPage + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PagedRemoteImage(
    cacheKey: String,
    url: String,
    pageLabel: String,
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
