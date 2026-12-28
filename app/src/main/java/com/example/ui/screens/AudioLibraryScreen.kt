package com.example.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.SharedAudioItem
import com.example.data.UploadContentType
import com.example.ui.components.PillBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Audio Library list with inline MediaPlayer playback (supports Google Drive & Cloudinary cached files),
 * seekbar, duration display, optional paywall, and admin delete.
 */
@Composable
fun AudioLibraryContent(
    audios: List<SharedAudioItem>,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    ensureAudioCached: suspend (SharedAudioItem, (Float) -> Unit) -> Result<File>,
    onLockedAudioClick: (SharedAudioItem) -> Unit,
    onDeleteAudio: (SharedAudioItem) -> Unit,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState()
) {
    val s = LocalAppStrings.current
    val v4 = LocalV4Strings.current
    val w = LocalWalletStrings.current
    val scope = rememberCoroutineScope()

    var pendingDelete by remember { mutableStateOf<SharedAudioItem?>(null) }
    var activeAudioId by remember { mutableStateOf<String?>(null) }
    var isLoadingId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loadProgress by remember { mutableFloatStateOf(0f) }

    val mediaPlayer = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    LaunchedEffect(isPlaying, activeAudioId) {
        while (isPlaying && activeAudioId != null) {
            runCatching {
                positionMs = mediaPlayer.currentPosition
                durationMs = mediaPlayer.duration.coerceAtLeast(1)
            }
            delay(300L)
        }
    }

    val togglePlay: (SharedAudioItem) -> Unit = { audio ->
        val unlocked = isAdmin || audio.priceKgs == 0 ||
            purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.AUDIO, audio.id))
        if (!unlocked) {
            onLockedAudioClick(audio)
        } else if (activeAudioId == audio.id) {
            runCatching {
                if (mediaPlayer.isPlaying) {
                    mediaPlayer.pause()
                    isPlaying = false
                } else {
                    mediaPlayer.start()
                    isPlaying = true
                }
            }
        } else {
            scope.launch {
                loadError = null
                isLoadingId = audio.id
                loadProgress = 0f
                runCatching { mediaPlayer.reset() }
                isPlaying = false
                val res = ensureAudioCached(audio) { p -> loadProgress = p }
                isLoadingId = null
                res.onSuccess { file ->
                    runCatching {
                        mediaPlayer.reset()
                        mediaPlayer.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        mediaPlayer.setDataSource(file.absolutePath)
                        mediaPlayer.setOnCompletionListener {
                            isPlaying = false
                            positionMs = 0
                        }
                        mediaPlayer.prepare()
                        durationMs = mediaPlayer.duration.coerceAtLeast(1)
                        positionMs = 0
                        activeAudioId = audio.id
                        mediaPlayer.start()
                        isPlaying = true
                    }.onFailure { err ->
                        loadError = err.localizedMessage ?: "Audio play error"
                    }
                }.onFailure { err ->
                    loadError = err.localizedMessage ?: "Audio load error"
                }
            }
        }
    }

    if (audios.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 32.dp, end = 32.dp, bottom = contentPadding.calculateBottomPadding() + 80.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = v4.audioEmptyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = v4.audioEmptySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (loadError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = loadError.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            items(audios, key = { it.id }) { audio ->
                val unlocked = isAdmin || audio.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.AUDIO, audio.id))
                val isCurrent = activeAudioId == audio.id
                val loading = isLoadingId == audio.id
                val coverBmp by rememberBase64Bitmap(audio.coverThumbBase64)

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { togglePlay(audio) }
                        .testTag("audio_card_${audio.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = coverBmp
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = audio.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Headphones,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = audio.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!unlocked && audio.priceKgs > 0) {
                                        PillBadge(
                                            text = "${audio.priceKgs} ${w.walletCurrency}",
                                            containerColor = Color(0xFFD4AF37),
                                            contentColor = Color(0xFF1A1405)
                                        )
                                    }
                                    if (audio.driveFileId.isNotBlank()) {
                                        PillBadge(
                                            text = v4.drivePreviewBadge,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (audio.durationSec > 0) {
                                        Text(
                                            text = formatAudioTime(audio.durationSec * 1000),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (isAdmin) {
                                IconButton(onClick = { pendingDelete = audio }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = s.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            FilledIconButton(
                                onClick = { togglePlay(audio) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                when {
                                    loading -> CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    !unlocked -> Icon(Icons.Outlined.Lock, contentDescription = null)
                                    isCurrent && isPlaying -> Icon(Icons.Filled.Pause, contentDescription = v4.audioPause)
                                    else -> Icon(Icons.Filled.PlayArrow, contentDescription = v4.audioPlay)
                                }
                            }
                        }

                        if (audio.description.isNotBlank() && !isCurrent) {
                            Text(
                                text = audio.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isCurrent) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Slider(
                                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                    onValueChange = { next ->
                                        positionMs = next.toInt()
                                        runCatching { mediaPlayer.seekTo(next.toInt()) }
                                    },
                                    valueRange = 0f..durationMs.toFloat(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(formatAudioTime(positionMs), style = MaterialTheme.typography.labelSmall)
                                    Text(formatAudioTime(durationMs), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.sharedDeleteTitle) },
            text = { Text(s.sharedDeleteBody(item.title)) },
            confirmButton = {
                TextButton(onClick = {
                    if (activeAudioId == item.id) {
                        runCatching { mediaPlayer.stop(); mediaPlayer.reset() }
                        activeAudioId = null
                        isPlaying = false
                    }
                    onDeleteAudio(item)
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

private fun formatAudioTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
