package com.example.ui.screens

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.SharedVideoItem
import com.example.data.UploadContentType
import com.example.data.VideoCommentItem
import com.example.data.VideoPlayerCache
import com.example.ui.components.PillBadge
import com.example.ui.components.VideoCommentsSheet
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoShortsScreen(
    videos: List<SharedVideoItem>,
    currentUserId: String = "",
    isAdmin: Boolean,
    isAdult: Boolean,
    purchasedIds: Set<String>,
    videoLikesMap: Map<String, Set<String>> = emptyMap(),
    activeComments: List<VideoCommentItem> = emptyList(),
    ensureVideoCached: suspend (SharedVideoItem, (Float) -> Unit) -> Result<File>,
    getStreamUrl: (SharedVideoItem) -> String? = { null },
    isVideoCached: (String) -> Boolean,
    onLockedVideoClick: (SharedVideoItem) -> Unit,
    onOpenAdminUpload: () -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    onObserveVideoSocial: (String) -> Unit = {},
    onToggleLike: (videoId: String, currentlyLiked: Boolean) -> Unit = { _, _ -> },
    onAddComment: (videoId: String, text: String) -> Unit = { _, _ -> },
    onDeleteComment: (videoId: String, comment: VideoCommentItem) -> Unit = { _, _ -> },
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    var pendingDelete by remember { mutableStateOf<SharedVideoItem?>(null) }
    var commentsVideo by remember { mutableStateOf<SharedVideoItem?>(null) }
    var isMuted by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (videos.isEmpty()) {
            Image(
                painter = painterResource(id = R.drawable.img_shorts_backdrop_1797951410986),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    ex.videoEmptyTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isAdult) ex.videoEmptySub else ex.videoEmptyMinorHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                if (isAdmin) {
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onOpenAdminUpload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF5AD1B8),
                            contentColor = Color(0xFF042B24)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("video_empty_upload_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(ex.studioPublishBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { videos.size })

            // Preload next 2 unlocked reels in background for zero-stutter Instagram-style swiping
            LaunchedEffect(pagerState.currentPage, videos) {
                val nextIndices = listOf(pagerState.currentPage + 1, pagerState.currentPage + 2)
                    .filter { it in videos.indices }
                for (idx in nextIndices) {
                    val v = videos[idx]
                    val locked = !isAdmin && v.priceKgs > 0 &&
                        !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, v.id))
                    if (!locked) {
                        val url = getStreamUrl(v)
                        if (!url.isNullOrBlank()) {
                            VideoPlayerCache.preloadVideoHead(context, url)
                        }
                    }
                }
            }

            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_shorts_pager")
            ) { page ->
                val video = videos[page]
                val isActive = pagerState.currentPage == page
                val isLocked = !isAdmin && video.priceKgs > 0 &&
                    !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                val likeSet = videoLikesMap[video.id].orEmpty()
                val isLiked = currentUserId.isNotBlank() && likeSet.contains(currentUserId)
                LaunchedEffect(video.id, isActive) {
                    if (isActive) onObserveVideoSocial(video.id)
                }
                ShortVideoPage(
                    video = video,
                    isActive = isActive,
                    isLocked = isLocked,
                    isMuted = isMuted,
                    isAdmin = isAdmin,
                    isLiked = isLiked,
                    likeCount = likeSet.size,
                    isCachedInitially = isVideoCached(video.id),
                    ensureVideoCached = ensureVideoCached,
                    getStreamUrl = getStreamUrl,
                    onUnlockClick = { onLockedVideoClick(video) },
                    onToggleMute = { isMuted = !isMuted },
                    onToggleLike = { onToggleLike(video.id, isLiked) },
                    onDoubleTapLike = { if (!isLiked) onToggleLike(video.id, false) },
                    onOpenComments = {
                        onObserveVideoSocial(video.id)
                        commentsVideo = video
                    },
                    onDeleteRequest = { pendingDelete = video },
                    bottomOverlayPadding = contentPadding.calculateBottomPadding() + 72.dp
                )
            }
        }

        // Top floating bar (Instagram Reels clean header)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PillBadge(
                text = ex.videoTitle,
                containerColor = Color.Black.copy(alpha = 0.42f),
                contentColor = Color.White
            )
            if (isAdmin) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF5AD1B8),
                    contentColor = Color(0xFF042B24),
                    modifier = Modifier.testTag("video_admin_upload_button")
                ) {
                    IconButton(onClick = onOpenAdminUpload) {
                        Icon(Icons.Outlined.Add, contentDescription = ex.studioPublishBtn)
                    }
                }
            }
        }
    }

    pendingDelete?.let { video ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(ex.videoDeleteTitle) },
            text = { Text(ex.videoDeleteBody(video.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVideo(video)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
    commentsVideo?.let { targetVideo ->
        VideoCommentsSheet(
            comments = activeComments,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            onSendComment = { txt -> onAddComment(targetVideo.id, txt) },
            onDeleteComment = { cm -> onDeleteComment(targetVideo.id, cm) },
            onDismiss = { commentsVideo = null }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ShortVideoPage(
    video: SharedVideoItem,
    isActive: Boolean,
    isLocked: Boolean,
    isMuted: Boolean,
    isAdmin: Boolean,
    isLiked: Boolean,
    likeCount: Int,
    isCachedInitially: Boolean,
    ensureVideoCached: suspend (SharedVideoItem, (Float) -> Unit) -> Result<File>,
    getStreamUrl: (SharedVideoItem) -> String? = { null },
    onUnlockClick: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDeleteRequest: () -> Unit,
    bottomOverlayPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val thumbBmp by rememberBase64Bitmap(video.coverThumbBase64)

    var localFile by remember(video.id) { mutableStateOf<File?>(null) }
    var directStreamUrl by remember(video.id) { mutableStateOf<String?>(null) }
    var fallbackToCache by remember(video.id) { mutableStateOf(false) }
    var downloadProgress by remember(video.id) { mutableFloatStateOf(if (isCachedInitially) 1f else 0f) }
    var playbackProgress by remember(video.id) { mutableFloatStateOf(0f) }
    var isBuffering by remember(video.id) { mutableStateOf(!isLocked) }
    var firstFrameRendered by remember(video.id) { mutableStateOf(false) }
    var loadError by remember(video.id) { mutableStateOf(false) }
    var isPausedByUser by remember(video.id) { mutableStateOf(false) }
    var showHeartBurst by remember(video.id) { mutableStateOf(false) }
    var isResumed by remember { mutableStateOf(true) }

    val playbackUri: Uri? = remember(localFile, directStreamUrl) {
        localFile?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
            ?: directStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    // Create one fast-start ExoPlayer per Reel page (kept ready by beyondViewportPageCount = 1)
    val exoPlayer = remember(video.id) {
        VideoPlayerCache.buildExoPlayer(
            context = context,
            repeatOne = true,
            fastStart = true
        )
    }

    // Resolve stream URL immediately (even for adjacent page so it buffers before swipe!)
    LaunchedEffect(video.id, isLocked, fallbackToCache) {
        if (isLocked) {
            isBuffering = false
            return@LaunchedEffect
        }
        if (localFile != null && localFile!!.exists()) {
            isBuffering = false
            return@LaunchedEffect
        }
        if (!fallbackToCache && !isCachedInitially) {
            val streamUrl = getStreamUrl(video)
            if (!streamUrl.isNullOrBlank()) {
                directStreamUrl = streamUrl
                loadError = false
                return@LaunchedEffect
            }
        }
        directStreamUrl = null
        isBuffering = true
        loadError = false
        val res = ensureVideoCached(video) { p -> downloadProgress = p }
        res.onSuccess { f ->
            localFile = f
        }.onFailure {
            loadError = true
            isBuffering = false
        }
    }

    // Prepare media item as soon as URI is known
    LaunchedEffect(exoPlayer, playbackUri) {
        if (playbackUri == null) return@LaunchedEffect
        firstFrameRendered = false
        loadError = false
        isBuffering = true
        exoPlayer.setMediaItem(MediaItem.fromUri(playbackUri))
        exoPlayer.prepare()
    }

    // Listen to ExoPlayer events for zero-flash transition & auto-fallback
    DisposableEffect(exoPlayer, video.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> isBuffering = true
                    Player.STATE_READY -> isBuffering = false
                    Player.STATE_ENDED -> isBuffering = false
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
                isBuffering = false
            }

            override fun onPlayerError(error: PlaybackException) {
                if (directStreamUrl != null && !fallbackToCache) {
                    directStreamUrl = null
                    fallbackToCache = true
                } else {
                    loadError = true
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Control play/pause & mute state cleanly
    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }
    LaunchedEffect(exoPlayer, isActive, isPausedByUser, isLocked, isResumed, playbackUri) {
        exoPlayer.playWhenReady = isActive && !isPausedByUser && !isLocked && isResumed && playbackUri != null
    }

    // Smooth thin playback progress bar updates while active
    LaunchedEffect(exoPlayer, isActive, isPausedByUser) {
        while (isActive && !isPausedByUser) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0L && pos >= 0L) {
                playbackProgress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            delay(120L)
        }
    }

    // Double-tap heart burst auto-hide
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (showHeartBurst) 1.25f else 0.7f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heartBurst"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked, playbackUri) {
                detectTapGestures(
                    onTap = {
                        if (!isLocked && playbackUri != null) {
                            isPausedByUser = !isPausedByUser
                        }
                    },
                    onDoubleTap = {
                        if (!isLocked) {
                            showHeartBurst = true
                            onDoubleTapLike()
                        }
                    }
                )
            }
    ) {
        // Video surface (Media3 PlayerView with RESIZE_MODE_ZOOM = Instagram Reels full-bleed)
        if (!isLocked && playbackUri != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        keepScreenOn = isActive
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    view.keepScreenOn = isActive && !isPausedByUser
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Cover thumbnail overlay until first frame renders (eliminates black flash!)
        if (isLocked || !firstFrameRendered) {
            val bmp = thumbBmp
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_shorts_backdrop_1797951410986),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top & bottom subtle gradients for crisp text contrast (Instagram Reels polish)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Double-tap heart animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = fadeIn(tween(120)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut(tween(260)) + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF3B6B),
                modifier = Modifier
                    .size(110.dp)
                    .scale(heartScale)
                    .alpha(0.95f)
            )
        }

        // Center status indicator (locked / loading / paused / error)
        when {
            isLocked -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = w.walletLockedBadge,
                                tint = Color(0xFF5AD1B8),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    if (video.previewText.isNotBlank()) {
                        Text(
                            video.previewText,
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onUnlockClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF5AD1B8),
                            contentColor = Color(0xFF042B24)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(w.teaserUnlockBtn(video.priceKgs), fontWeight = FontWeight.Bold)
                    }
                }
            }
            loadError -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            ex.videoLoadFailed,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                    Button(
                        onClick = {
                            loadError = false
                            fallbackToCache = !fallbackToCache
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF5AD1B8),
                            contentColor = Color(0xFF042B24)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Кайра аракет", fontWeight = FontWeight.Bold)
                    }
                }
            }
            isBuffering && isActive -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color(0xFF5AD1B8), strokeWidth = 3.dp)
                    if (fallbackToCache && downloadProgress in 0.01f..0.99f) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            ex.videoLoading((downloadProgress * 100).toInt()),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            isPausedByUser -> {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = ex.videoTapToPlay,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }

        // Right-side Instagram Reels action rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = bottomOverlayPadding + 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f)
                ) {
                    IconButton(onClick = onToggleLike, modifier = Modifier.testTag("video_like_btn")) {
                        Icon(
                            if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = LocalV2Strings.current.videoLikeLabel,
                            tint = if (isLiked) Color(0xFFFF3B6B) else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                if (likeCount > 0) {
                    Text(
                        likeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f)
            ) {
                IconButton(onClick = onOpenComments, modifier = Modifier.testTag("video_comment_btn")) {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = LocalV2Strings.current.videoCommentsTitle,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f)
            ) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = if (isMuted) ex.videoMutedLabel else ex.videoSoundOnLabel,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f)
            ) {
                IconButton(onClick = { if (!isLocked && playbackUri != null) isPausedByUser = !isPausedByUser }) {
                    Icon(
                        if (isPausedByUser) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = ex.videoTapToPlay,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (isAdmin) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f)
                ) {
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = ex.videoDeleteTitle,
                            tint = Color(0xFFFFB4AB)
                        )
                    }
                }
            }
        }

        // Bottom-left metadata overlay (clean Reels typography)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = bottomOverlayPadding + 22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PillBadge(
                    text = video.language.shortCode,
                    containerColor = Color(0xFF5AD1B8),
                    contentColor = Color(0xFF042B24)
                )
                if (video.isAdultContent) {
                    PillBadge(
                        text = "18+",
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                }
                if (localFile != null) {
                    Icon(
                        Icons.Outlined.CloudDone,
                        contentDescription = ex.videoCachedOffline,
                        tint = Color(0xFF5AD1B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                video.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.description.isNotBlank()) {
                Text(
                    video.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Ultra-thin Instagram-style playback progress indicator at bottom edge
        if (!isLocked && firstFrameRendered) {
            LinearProgressIndicator(
                progress = { playbackProgress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = bottomOverlayPadding + 6.dp, start = 12.dp, end = 12.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}
