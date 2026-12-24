package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.SharedVideoItem
import com.example.data.UploadContentType
import com.example.data.VideoCommentItem
import com.example.ui.components.PillBadge
import com.example.ui.components.VideoCommentsSheet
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
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val v2 = LocalV2Strings.current
    var pendingDelete by remember { mutableStateOf<SharedVideoItem?>(null) }
    var commentsVideo by remember { mutableStateOf<SharedVideoItem?>(null) }
    var isMuted by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071412))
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
            VerticalPager(
                state = pagerState,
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
                    onOpenComments = {
                        onObserveVideoSocial(video.id)
                        commentsVideo = video
                    },
                    onDeleteRequest = { pendingDelete = video },
                    bottomOverlayPadding = contentPadding.calculateBottomPadding() + 72.dp
                )
            }
        }

        // Top floating bar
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
                containerColor = Color.Black.copy(alpha = 0.45f),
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
    onOpenComments: () -> Unit,
    onDeleteRequest: () -> Unit,
    bottomOverlayPadding: androidx.compose.ui.unit.Dp
) {
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val thumbBmp by rememberBase64Bitmap(video.coverThumbBase64)

    var localFile by remember(video.id) { mutableStateOf<File?>(null) }
    var directStreamUrl by remember(video.id) { mutableStateOf<String?>(null) }
    var fallbackToCache by remember(video.id) { mutableStateOf(false) }
    var downloadProgress by remember(video.id) { mutableFloatStateOf(if (isCachedInitially) 1f else 0f) }
    var isLoading by remember(video.id) { mutableStateOf(!isLocked) }
    var loadError by remember(video.id) { mutableStateOf(false) }
    var isPausedByUser by remember(video.id) { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    val playbackUri: Uri? = remember(localFile, directStreamUrl) {
        localFile?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
            ?: directStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    LaunchedEffect(video.id, isActive, isLocked, fallbackToCache) {
        if (isLocked || !isActive) {
            isLoading = false
            return@LaunchedEffect
        }
        if (localFile != null && localFile!!.exists()) {
            isLoading = false
            return@LaunchedEffect
        }
        if (!fallbackToCache && !isCachedInitially) {
            val streamUrl = getStreamUrl(video)
            if (!streamUrl.isNullOrBlank()) {
                directStreamUrl = streamUrl
                isLoading = true
                loadError = false
                return@LaunchedEffect
            }
        }
        directStreamUrl = null
        isLoading = true
        loadError = false
        val res = ensureVideoCached(video) { p -> downloadProgress = p }
        res.onSuccess { f ->
            localFile = f
            isLoading = false
        }.onFailure {
            loadError = true
            isLoading = false
        }
    }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    LaunchedEffect(isActive, isPausedByUser, playbackUri) {
        val vv = videoViewRef ?: return@LaunchedEffect
        if (isActive && !isPausedByUser && playbackUri != null) {
            runCatching { vv.start() }
        } else {
            runCatching { if (vv.isPlaying) vv.pause() }
        }
    }

    DisposableEffect(video.id) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            mediaPlayerRef = null
            videoViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071412))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (playbackUri != null) isPausedByUser = !isPausedByUser
            }
    ) {
        if (playbackUri != null) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            mediaPlayerRef = mp
                            isLoading = false
                            loadError = false
                            if (isActive && !isPausedByUser) start()
                        }
                        setOnInfoListener { _, what, _ ->
                            when (what) {
                                MediaPlayer.MEDIA_INFO_BUFFERING_START -> isLoading = true
                                MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> isLoading = false
                            }
                            false
                        }
                        setOnErrorListener { _, _, _ ->
                            if (directStreamUrl != null && !fallbackToCache) {
                                directStreamUrl = null
                                fallbackToCache = true
                            } else {
                                loadError = true
                                isLoading = false
                            }
                            true
                        }
                        setVideoURI(playbackUri)
                        videoViewRef = this
                    }
                },
                update = { vv ->
                    videoViewRef = vv
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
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

        // Bottom dark scrim for legible metadata
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        ex.videoLoadFailed,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
            isLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color(0xFF5AD1B8))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        ex.videoLoading((downloadProgress * 100).toInt()),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        color = Color(0xFF5AD1B8),
                        trackColor = Color.White.copy(alpha = 0.25f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .width(160.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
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

        // Right-side Shorts action rail (Like, Comment, Mute, Play/Pause, Admin delete)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = bottomOverlayPadding + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f)
                ) {
                    IconButton(onClick = onToggleLike, modifier = Modifier.testTag("video_like_btn")) {
                        Icon(
                            if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = LocalV2Strings.current.videoLikeLabel,
                            tint = if (isLiked) Color(0xFFFF4D6D) else Color.White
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
                color = Color.Black.copy(alpha = 0.48f)
            ) {
                IconButton(onClick = onOpenComments, modifier = Modifier.testTag("video_comment_btn")) {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = LocalV2Strings.current.videoCommentsTitle,
                        tint = Color.White
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = if (isMuted) ex.videoMutedLabel else ex.videoSoundOnLabel,
                        tint = Color.White
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(onClick = { if (localFile != null) isPausedByUser = !isPausedByUser }) {
                    Icon(
                        if (isPausedByUser) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = ex.videoTapToPlay,
                        tint = Color.White
                    )
                }
            }
            if (isAdmin) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.5f)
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

        // Bottom-left metadata overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = bottomOverlayPadding + 24.dp),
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
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.description.isNotBlank()) {
                Text(
                    video.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                ex.videoSwipeHint,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}
