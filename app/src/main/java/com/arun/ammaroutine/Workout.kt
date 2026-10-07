@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arun.ammaroutine

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.concurrent.TimeUnit

@Composable
fun WorkoutScreen(
    viewModel: AppViewModel,
    sessionType: String,
    onBack: () -> Unit,
    onReturnHome: () -> Unit
) {
    val workout by viewModel.workout.collectAsState()
    var showRestartConfirmation by rememberSaveable { mutableStateOf(false) }
    var resumeHandledForSession by rememberSaveable { mutableStateOf(0L) }

    LaunchedEffect(sessionType) {
        val current = viewModel.workout.value
        if (current == null || current.sessionType != sessionType) {
            viewModel.openWorkout(sessionType)
        }
    }

    BackHandler(onBack = onBack)

    val state = workout
    if (state == null || state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.error != null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("${sessionLabel(sessionType)} Workout") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error!!, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(18.dp))
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Return")
                }
            }
        }
        return
    }

    if (state.completed) {
        WorkoutCompletionScreen(state = state, onReturnHome = onReturnHome)
        return
    }

    if (state.records.isEmpty()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("${sessionLabel(sessionType)} Workout") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No exercises are available for this workout.")
            }
        }
        return
    }

    val shouldOfferResume = state.resumedExisting && resumeHandledForSession != state.sessionId
    if (shouldOfferResume) {
        AlertDialog(
            onDismissRequest = { resumeHandledForSession = state.sessionId },
            title = { Text("Continue ${sessionLabel(state.sessionType)} Workout?") },
            text = {
                val done = state.records.count { it.completed }
                Text("You already completed $done of ${state.records.size} exercises. Continue from where you stopped?")
            },
            confirmButton = {
                Button(onClick = { resumeHandledForSession = state.sessionId }) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    resumeHandledForSession = state.sessionId
                    showRestartConfirmation = true
                }) {
                    Text("Restart Workout")
                }
            }
        )
    }

    if (showRestartConfirmation) {
        AlertDialog(
            onDismissRequest = { showRestartConfirmation = false },
            title = { Text("Restart workout?") },
            text = {
                Text(
                    "Your progress in this ${sessionLabel(state.sessionType).lowercase()} workout will be cleared and the routine will start again from exercise 1."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRestartConfirmation = false
                    resumeHandledForSession = 0L
                    viewModel.restartWorkout()
                }) { Text("Restart") }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirmation = false }) { Text("Cancel") }
            }
        )
    }

    val safeIndex = state.currentIndex.coerceIn(0, state.records.lastIndex)
    val record = state.records[safeIndex]
    val completedCount = state.records.count { it.completed }
    val progress = completedCount.toFloat() / state.records.size.toFloat()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${sessionLabel(state.sessionType)} Workout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showRestartConfirmation = true }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Restart workout")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp)
        ) {
            // On tablets and landscape/wide phones, keep the video visible beside the controls.
            // Portrait/standing screens use a single vertical flow with comfortable scrolling.
            val useWideLayout = maxWidth > maxHeight && maxWidth >= 480.dp

            if (useWideLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.12f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Spacer(Modifier.height(2.dp))
                        WorkoutProgressHeader(
                            current = safeIndex,
                            total = state.records.size,
                            completed = completedCount,
                            progress = progress
                        )
                        Text(
                            record.exerciseNameSnapshot,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        key(record.id) {
                            ExerciseMedia(
                                imagePath = record.imagePathSnapshot,
                                videoPath = record.videoPathSnapshot,
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }

                    Column(
                        modifier = Modifier.weight(0.88f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Spacer(Modifier.height(2.dp))
                        WorkoutInfoCards(record)
                        WorkoutNavigationAndComplete(
                            state = state,
                            safeIndex = safeIndex,
                            record = record,
                            onPrevious = { viewModel.setWorkoutIndex(safeIndex - 1) },
                            onNext = { viewModel.setWorkoutIndex(safeIndex + 1) },
                            onComplete = viewModel::completeCurrentExercise
                        )
                        Spacer(Modifier.height(20.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Spacer(Modifier.height(2.dp))
                    WorkoutProgressHeader(
                        current = safeIndex,
                        total = state.records.size,
                        completed = completedCount,
                        progress = progress
                    )
                    Text(
                        record.exerciseNameSnapshot,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    key(record.id) {
                        ExerciseMedia(
                            imagePath = record.imagePathSnapshot,
                            videoPath = record.videoPathSnapshot,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                    }
                    WorkoutInfoCards(record)
                    WorkoutNavigationAndComplete(
                        state = state,
                        safeIndex = safeIndex,
                        record = record,
                        onPrevious = { viewModel.setWorkoutIndex(safeIndex - 1) },
                        onNext = { viewModel.setWorkoutIndex(safeIndex + 1) },
                        onComplete = viewModel::completeCurrentExercise
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkoutProgressHeader(
    current: Int,
    total: Int,
    completed: Int,
    progress: Float
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Exercise ${current + 1} of $total",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text("$completed complete", style = MaterialTheme.typography.bodyMedium)
    }
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(8.dp)
    )
}

@Composable
private fun WorkoutInfoCards(record: WorkoutExerciseRecordEntity) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Repetitions / duration", style = MaterialTheme.typography.labelLarge)
            Text(
                record.repsSnapshot ?: record.durationSnapshot ?: "As comfortable",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    Card(shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Why this helps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(record.purposeSnapshot, style = MaterialTheme.typography.bodyLarge)
            if (record.instructionsSnapshot.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("Instructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(record.instructionsSnapshot, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun WorkoutNavigationAndComplete(
    state: WorkoutUiState,
    safeIndex: Int,
    record: WorkoutExerciseRecordEntity,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onComplete: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onPrevious,
            enabled = safeIndex > 0,
            modifier = Modifier.weight(1f).height(52.dp)
        ) {
            Text("Previous")
        }
        OutlinedButton(
            onClick = onNext,
            enabled = safeIndex < state.records.lastIndex && record.completed,
            modifier = Modifier.weight(1f).height(52.dp)
        ) {
            Text("Next")
        }
    }

    val isLast = safeIndex == state.records.lastIndex
    val primaryLabel = when {
        record.completed -> "Next Exercise"
        isLast -> "Complete ${sessionLabel(state.sessionType)} Session"
        else -> "Complete & Next"
    }

    Button(
        onClick = onComplete,
        modifier = Modifier.fillMaxWidth().height(62.dp)
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text(primaryLabel)
    }

    Text(
        "Progress is saved automatically. You can leave and continue later.",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun WorkoutCompletionScreen(
    state: WorkoutUiState,
    onReturnHome: () -> Unit
) {
    val elapsed = if (state.startedAt > 0L && state.completedAt != null) {
        (state.completedAt - state.startedAt).coerceAtLeast(0L)
    } else 0L
    val minutes = TimeUnit.MILLISECONDS.toMinutes(elapsed)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(elapsed) % 60
    val durationText = when {
        minutes > 0 -> "$minutes min ${seconds}s"
        seconds > 0 -> "$seconds sec"
        else -> "Less than a minute"
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(86.dp),
                tint = SuccessGreen
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "${sessionLabel(state.sessionType)} Session Complete!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text("Well done.", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Completed", style = MaterialTheme.typography.labelLarge)
                    Text("${state.records.count { it.completed }} exercises", style = MaterialTheme.typography.titleLarge)
                    Text("Duration", style = MaterialTheme.typography.labelLarge)
                    Text(durationText, style = MaterialTheme.typography.titleLarge)
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onReturnHome, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Text("Return Home")
            }
        }
    }
}
