package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.PdfPageItem
import com.example.data.SharedPdfItem
import com.example.ui.components.PillBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private val sharedPageHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
}

private sealed class PageLoadState {
    data object Loading : PageLoadState()
    data class Loaded(val bitmap: Bitmap) : PageLoadState()
    data object Error : PageLoadState()
}

/**
 * Resilient paged book reader:
 * - Downloads each page with OkHttp (redirects enabled, atomic .tmp -> rename)
 * - Shows clear retry UI instead of an infinite spinner on error
 * - Supports double-tap & pinch-to-zoom on each page
 * - Shows Paywall card after `freePreviewPages` (default 3)
 * - Falls back cleanly if pages are empty (and allows legacy PDF download when URL exists)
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
    // One-time cleanup of legacy cache files so every book always loads strictly its own pages
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                context.cacheDir.listFiles { f ->
                    f.name.startsWith("book_pg_") && !f.name.startsWith("book_pg_v3_")
                }?.forEach { it.delete() }
            }
        }
    }
    // Strict pdfId filter ensures pages from a previously opened book NEVER render in this book
    val sortedPages = remember(book.id, pages) {
        pages.filter { it.pdfId.isBlank() || it.pdfId == book.id }.sortedBy { it.index }
    }
    val totalPages = maxOf(book.pageCount, sortedPages.size).coerceAtLeast(1)
    val freeLimit = book.freePreviewPages.coerceAtLeast(0)
    val pagerState = rememberPagerState(pageCount = { totalPages })
    var isCurrentPageZoomed by remember(book.id) { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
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
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (sortedPages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(innerPadding)
                    .padding(24.dp),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("paged_reader_legacy_btn")
                            ) {
                                Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(v3.pdfRetryBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(s.back)
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(innerPadding)
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isCurrentPageZoomed,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val isLockedPage = !isUnlocked && book.priceKgs > 0 && pageIdx >= freeLimit
                    if (isLockedPage) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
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
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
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
                            onZoomChanged = { zoomed ->
                                if (pagerState.currentPage == pageIdx) {
                                    isCurrentPageZoomed = zoomed
                                }
                            }
                        )
                    }
                }

                // Floating sleek bottom page pill indicator
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = v2.bookPageCounter(pagerState.currentPage + 1, totalPages),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                        if (!isCurrentPageZoomed) {
                            Text(
                                text = "• ${v3.pdfZoomResetHint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PagedRemoteImage(
    cacheKey: String,
    url: String,
    pageLabel: String,
    onZoomChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val v3 = LocalV3Strings.current
    var retryToken by remember(cacheKey, url) { mutableIntStateOf(0) }
    var scale by remember(cacheKey) { mutableFloatStateOf(1f) }
    var offset by remember(cacheKey) { mutableStateOf(Offset.Zero) }

    val loadState by produceState<PageLoadState>(initialValue = PageLoadState.Loading, cacheKey, url, retryToken) {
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
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("paged_reader_retry_btn")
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
