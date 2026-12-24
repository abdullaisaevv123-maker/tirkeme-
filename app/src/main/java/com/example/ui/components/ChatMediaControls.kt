package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.LocalAppStrings
import com.example.data.LocalV4Strings
import kotlinx.coroutines.delay
import java.io.File

private const val MAX_VOICE_SECONDS = 45
private const val MAX_VOICE_BASE64_CHARS = 175_000

/**
 * Compact, user-initiated media controls for Chat input bar:
 * - Gallery photo picker (zero permissions via Android Photo Picker)
 * - Camera capture (requests CAMERA permission only when tapped; uses FileProvider)
 * - Voice message recorder (requests RECORD_AUDIO permission only when tapped; AAC/M4A 16 kbps mono)
 */
@Composable
fun ChatMediaInputButtons(
    enabled: Boolean,
    onPhotoSelected: (Uri) -> Unit,
    onVoiceRecorded: (audioBase64: String, durationSec: Int) -> Unit,
    onRecordingStateChange: (isRecording: Boolean, elapsedSec: Int, stopAndSend: () -> Unit, cancel: () -> Unit) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val v4 = LocalV4Strings.current

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }

    fun createCameraUri(ctx: Context): Uri? = runCatching {
        val dir = File(ctx.cacheDir, "chat_photos").apply { mkdirs() }
        val file = File(dir, "chat_cam_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    }.getOrNull()

    fun releaseRecorder() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
    }

    fun cancelRecording() {
        releaseRecorder()
        recordFile?.delete()
        recordFile = null
        isRecording = false
        elapsedSec = 0
    }

    fun stopAndSendRecording() {
        val duration = elapsedSec.coerceAtLeast(1)
        val outFile = recordFile
        releaseRecorder()
        recordFile = null
        isRecording = false
        elapsedSec = 0
        if (outFile != null && outFile.exists() && outFile.length() > 128L) {
            val bytes = runCatching { outFile.readBytes() }.getOrNull()
            outFile.delete()
            if (bytes != null) {
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (b64.length <= MAX_VOICE_BASE64_CHARS) {
                    onVoiceRecorded(b64, duration)
                } else {
                    Toast.makeText(context, "Үн билдирүү өтө узун — кыскараак жаздырыңыз", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            outFile?.delete()
        }
    }

    fun startRecording() {
        runCatching {
            val dir = File(context.cacheDir, "chat_audio").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(16_000)
                setAudioSamplingRate(16_000)
                setAudioChannels(1)
                setMaxDuration(MAX_VOICE_SECONDS * 1000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            recordFile = file
            elapsedSec = 0
            isRecording = true
        }.onFailure {
            cancelRecording()
            Toast.makeText(context, v4.chatMicDeniedToast, Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (ok && uri != null) onPhotoSelected(uri)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraUri(context)
            if (uri != null) {
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }
        } else {
            Toast.makeText(context, v4.chatCameraDeniedToast, Toast.LENGTH_SHORT).show()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(context, v4.chatMicDeniedToast, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording && elapsedSec < MAX_VOICE_SECONDS) {
                delay(1000L)
                if (isRecording) elapsedSec += 1
            }
            if (isRecording && elapsedSec >= MAX_VOICE_SECONDS) {
                stopAndSendRecording()
            }
        }
    }

    LaunchedEffect(isRecording, elapsedSec) {
        onRecordingStateChange(isRecording, elapsedSec, ::stopAndSendRecording, ::cancelRecording)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) cancelRecording()
        }
    }

    if (isRecording) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = ::cancelRecording,
                modifier = Modifier.size(48.dp).testTag("chat_voice_cancel_btn")
            ) {
                Icon(Icons.Filled.Close, contentDescription = v4.chatCancelRecord, tint = MaterialTheme.colorScheme.error)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = v4.chatRecordingLabel(elapsedSec),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            FilledIconButton(
                onClick = ::stopAndSendRecording,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(48.dp).testTag("chat_voice_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = v4.chatStopAndSend)
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                enabled = enabled,
                onClick = {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.size(48.dp).testTag("chat_attach_gallery_btn")
            ) {
                Icon(Icons.Outlined.Image, contentDescription = v4.chatAttachGallery)
            }
            IconButton(
                enabled = enabled,
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        val uri = createCameraUri(context)
                        if (uri != null) {
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        }
                    } else {
                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.size(48.dp).testTag("chat_attach_camera_btn")
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = v4.chatAttachCamera)
            }
            IconButton(
                enabled = enabled,
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        startRecording()
                    } else {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(48.dp).testTag("chat_record_voice_btn")
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = v4.chatRecordVoice)
            }
        }
    }
}

/**
 * One-tap photo preview bar shown right above the chat input after selecting/capturing an image,
 * matching the simple receipt-sending flow so users & admins clearly confirm and send photos.
 */
@Composable
fun ChatPendingPhotoBar(
    photoUri: Uri,
    sendLabel: String,
    cancelContentDescription: String,
    onConfirmSend: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var previewBmp by remember(photoUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photoUri) {
        previewBmp = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(photoUri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (opts.outWidth / sample > 480 || opts.outHeight / sample > 480) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(photoUri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_pending_photo_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val bmp = previewBmp
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = sendLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Button(
                onClick = onConfirmSend,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("chat_pending_photo_send_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(sendLabel, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_pending_photo_cancel_btn")
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = cancelContentDescription,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Inline audio player bubble for base64 voice notes inside chat threads.
 */
@Composable
fun VoiceMessageBubblePlayer(
    messageId: String,
    audioBase64: String,
    durationSec: Int,
    contentColor: Color
) {
    val context = LocalContext.current
    val v4 = LocalV4Strings.current
    var isPlaying by remember(messageId) { mutableStateOf(false) }
    var progress by remember(messageId) { mutableFloatStateOf(0f) }
    var player by remember(messageId) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(messageId) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            val mp = player
            if (mp != null && mp.duration > 0) {
                progress = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
            }
            delay(200L)
        }
    }

    fun togglePlayback() {
        val current = player
        if (current != null && isPlaying) {
            runCatching { current.pause() }
            isPlaying = false
            return
        }
        if (current != null) {
            runCatching { current.start() }
            isPlaying = true
            return
        }
        runCatching {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val cacheDir = File(context.cacheDir, "chat_audio_play").apply { mkdirs() }
            val tempFile = File(cacheDir, "msg_${messageId.filter { it.isLetterOrDigit() || it == '_' }}.m4a")
            if (!tempFile.exists() || tempFile.length() == 0L) {
                tempFile.writeBytes(bytes)
            }
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    isPlaying = false
                    progress = 0f
                }
                prepare()
                start()
            }
            player = mp
            isPlaying = true
        }.onFailure {
            isPlaying = false
            Toast.makeText(context, "Аудиону ойнотуп болбоду", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = contentColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = ::togglePlayback,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) v4.audioPause else v4.audioPlay
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${v4.chatVoiceMessageLabel} • ${durationSec.coerceAtLeast(1)}с",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                LinearProgressIndicator(
                    progress = { progress },
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

/**
 * Full-screen dialog when tapping a photo inside chat messages.
 */
@Composable
fun ChatImagePreviewDialog(
    imageBase64: String,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val v4 = LocalV4Strings.current
    val bmp by com.example.ui.screens.rememberBase64Bitmap(imageBase64)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(v4.chatPhotoMessageLabel) },
        text = {
            val decoded = bmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = v4.chatPhotoMessageLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    Text(v4.chatPhotoMessageLabel)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )
}
