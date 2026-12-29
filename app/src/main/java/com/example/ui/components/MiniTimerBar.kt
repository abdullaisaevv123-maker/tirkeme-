package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FloatingTimerSnapshot
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Sleek in-app bottom Mini-Timer Bar matching the bottom navigation bar.
 * Shown whenever an exercise timer is active and minimized inside the app.
 */
@Composable
fun MiniTimerBar(
    snapshot: FloatingTimerSnapshot,
    onOpenFull: () -> Unit,
    onToggleRunning: () -> Unit,
    onRestart: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleSound: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFull)
            .testTag("floating_mini_timer_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { snapshot.progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live countdown pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = snapshot.formattedTime,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.stepTitle.ifBlank { snapshot.title },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = if (snapshot.stepCount > 1) {
                        "${snapshot.stepIndex + 1}/${snapshot.stepCount} • ${snapshot.title}"
                    } else {
                        snapshot.title
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_timer_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Жабуу",
                        tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.72f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onRestart,
                    modifier = Modifier.testTag("mini_timer_restart_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = "Кайра баштоо",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onToggleRunning,
                    modifier = Modifier.testTag("mini_timer_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (snapshot.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (snapshot.isRunning) "Пауза" else "Старт",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (snapshot.stepCount > 1) {
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("mini_timer_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipNext,
                            contentDescription = "Алдыга",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("mini_timer_sound_btn")
                ) {
                    Icon(
                        imageVector = if (snapshot.soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                        contentDescription = if (snapshot.soundEnabled) "Үндү өчүрүү" else "Үндү күйгүзүү",
                        tint = if (snapshot.soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onEnterPip,
                    modifier = Modifier.testTag("mini_timer_pip_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureInPictureAlt,
                        contentDescription = "Мини-терезе",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact, high-contrast horizontal card displayed inside Android Picture-in-Picture (PiP)
 * when the user switches to another app or goes to the home screen.
 * Native Android RemoteActions (Restart / Play-Pause / Next) sit cleanly inside the PiP window!
 */
@Composable
fun PipMiniTimerCard(
    snapshot: FloatingTimerSnapshot
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0B2E28),
                        Color(0xFF134E4A),
                        Color(0xFF0F172A)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (snapshot.isRunning) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                    )
                    Text(
                        text = snapshot.stepTitle.ifBlank { snapshot.title },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (snapshot.stepCount > 1) {
                    Text(
                        text = "${snapshot.stepIndex + 1}/${snapshot.stepCount}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = snapshot.formattedTime,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                color = Color.White
            )

            LinearProgressIndicator(
                progress = { snapshot.progress },
                color = Color(0xFF34D399),
                trackColor = Color.White.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }
    }
}
