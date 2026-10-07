package com.arun.ammaroutine

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val SuccessGreen = Color(0xFF2E7D32)
val PartialAmber = Color(0xFFF9A825)
val NeutralGrey = Color(0xFFBDBDBD)
val MissedRed = Color(0xFFC62828)

@Composable
fun LockedScreen(
    message: String?,
    onUnlock: () -> Unit,
    onDisableLock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(20.dp))
        Text("Shashu is locked", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        Text(
            message ?: "Authenticate with fingerprint or your phone's screen lock.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Unlock", fontSize = 18.sp)
        }
        if (message?.contains("unavailable", ignoreCase = true) == true ||
            message?.contains("Set up", ignoreCase = true) == true
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onDisableLock, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Use app without lock")
            }
        }
    }
}

@Composable
fun ExerciseMedia(
    imagePath: String?,
    videoPath: String?,
    modifier: Modifier = Modifier
) {
    when {
        MediaStorage.fileExists(videoPath) -> LocalVideoPlayer(videoPath!!, modifier)
        MediaStorage.fileExists(imagePath) -> {
            Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
                AsyncImage(
                    model = File(imagePath!!),
                    contentDescription = "Exercise image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        else -> {
            Card(
                modifier = modifier,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No media added", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
fun LocalVideoPlayer(path: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    keepScreenOn = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

fun sessionLabel(type: String): String = if (type == SessionTypes.MORNING) "Morning" else "Evening"

fun formatTime(epochMillis: Long?): String {
    if (epochMillis == null) return "—"
    val time = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalTime()
    return time.format(DateTimeFormatter.ofPattern("h:mm a"))
}

fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))

fun sessionForDate(
    sessions: List<WorkoutSessionEntity>,
    date: LocalDate,
    type: String
): WorkoutSessionEntity? = sessions.firstOrNull { it.date == date.toString() && it.sessionType == type }

@Composable
fun DayHistoryDialog(
    detail: DayHistoryUi,
    onDismiss: () -> Unit
) {
    val date = runCatching { LocalDate.parse(detail.date) }.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text(date?.format(DateTimeFormatter.ofPattern("d MMMM yyyy")) ?: detail.date) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SessionHistoryBlock("Morning Workout", detail.morning)
                SessionHistoryBlock("Evening Workout", detail.evening)
            }
        }
    )
}

@Composable
private fun SessionHistoryBlock(title: String, detail: SessionDetail?) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        when {
            detail == null -> Text("Not started", style = MaterialTheme.typography.bodyMedium)
            detail.session.status == WorkoutStatuses.COMPLETED -> {
                Text("Completed — ${formatTime(detail.session.completionTime)}")
                val completed = detail.records.filter { it.completed }
                if (completed.isNotEmpty()) {
                    Text(
                        completed.joinToString(" • ") { it.exerciseNameSnapshot },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            else -> {
                val count = detail.records.count { it.completed }
                Text("In progress — $count/${detail.records.size} exercises completed")
            }
        }
    }
}

@Composable
fun MonthlyCalendar(
    month: YearMonth,
    sessions: List<WorkoutSessionEntity>,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1 // Monday = 1
    val total = month.lengthOfMonth()
    val cells = leading + total
    val rows = (cells + 6) / 7

    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                java.time.DayOfWeek.values().forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            repeat(rows) { rowIndex ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { col ->
                        val cell = rowIndex * 7 + col
                        val dayNumber = cell - leading + 1
                        if (dayNumber !in 1..total) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = month.atDay(dayNumber)
                            val morning = sessionForDate(sessions, date, SessionTypes.MORNING)
                            val evening = sessionForDate(sessions, date, SessionTypes.EVENING)
                            val morningDone = morning?.status == WorkoutStatuses.COMPLETED
                            val eveningDone = evening?.status == WorkoutStatuses.COMPLETED
                            val bg = when {
                                morningDone && eveningDone -> SuccessGreen.copy(alpha = 0.22f)
                                morningDone || eveningDone -> PartialAmber.copy(alpha = 0.26f)
                                else -> MissedRed.copy(alpha = 0.20f)
                            }
                            val border = if (date == today) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else null
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(if (border != null) Modifier.border(border, CircleShape) else Modifier)
                                    .clickable { onSelectDate(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dayNumber.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendDot(MissedRed.copy(alpha = 0.75f)); Text("None", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(12.dp))
                LegendDot(PartialAmber.copy(alpha = 0.7f)); Text("One", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(12.dp))
                LegendDot(SuccessGreen.copy(alpha = 0.7f)); Text("Both", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        Modifier
            .padding(end = 4.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun CompletedBadge(text: String = "Completed") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
        Spacer(Modifier.width(6.dp))
        Text(text, color = SuccessGreen, style = MaterialTheme.typography.titleMedium)
    }
}
