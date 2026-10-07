@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arun.ammaroutine

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onEditExercise: (Long, String) -> Unit
) {
    val exercises by viewModel.exercises.collectAsState()
    var filter by remember { mutableStateOf(SessionTypes.MORNING) }
    val filtered = exercises.filter { it.sessionType == filter }.sortedWith(compareBy<ExerciseEntity> { it.orderIndex }.thenBy { it.id })
    val morningCount = exercises.count { it.sessionType == SessionTypes.MORNING && it.active }
    val eveningCount = exercises.count { it.sessionType == SessionTypes.EVENING && it.active }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Manage the routine without rebuilding the app. Changes apply to future workouts; completed workout records keep their saved exercise details.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminCountCard("Morning", morningCount, Modifier.weight(1f))
                    AdminCountCard("Evening", eveningCount, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = filter == SessionTypes.MORNING,
                        onClick = { filter = SessionTypes.MORNING },
                        label = { Text("Morning") }
                    )
                    FilterChip(
                        selected = filter == SessionTypes.EVENING,
                        onClick = { filter = SessionTypes.EVENING },
                        label = { Text("Evening") }
                    )
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { onEditExercise(0L, filter) }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(" Add")
                    }
                }
            }
            items(filtered, key = { it.id }) { exercise ->
                val index = filtered.indexOfFirst { it.id == exercise.id }
                AdminExerciseCard(
                    exercise = exercise,
                    canMoveUp = index > 0,
                    canMoveDown = index >= 0 && index < filtered.lastIndex,
                    onMoveUp = { viewModel.moveExercise(exercise, -1) },
                    onMoveDown = { viewModel.moveExercise(exercise, 1) },
                    onToggle = { viewModel.setExerciseActive(exercise, it) },
                    onEdit = { onEditExercise(exercise.id, exercise.sessionType) }
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AdminCountCard(title: String, count: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text("$count exercises", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AdminExerciseCard(
    exercise: ExerciseEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    Card(shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${exercise.orderIndex}.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(exercise.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(exercise.repetitions ?: exercise.duration ?: "No repetitions/duration set")
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onMoveUp, enabled = canMoveUp) { Text("Move up") }
                TextButton(onClick = onMoveDown, enabled = canMoveDown) { Text("Move down") }
                Spacer(Modifier.weight(1f))
                Text(if (exercise.active) "Active" else "Inactive")
                Spacer(Modifier.size(8.dp))
                Switch(checked = exercise.active, onCheckedChange = onToggle)
            }
        }
    }
}

@Composable
fun AdminExerciseEditorRoute(
    viewModel: AppViewModel,
    exerciseId: Long,
    defaultSession: String,
    onBack: () -> Unit
) {
    val exercises by viewModel.exercises.collectAsState()
    if (exerciseId != 0L && exercises.none { it.id == exerciseId }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
        }
        return
    }
    val exercise = exercises.firstOrNull { it.id == exerciseId }
    val defaultOrder = exercises.filter { it.sessionType == defaultSession }.maxOfOrNull { it.orderIndex }?.plus(1) ?: 1
    ExerciseEditorScreen(
        exercise = exercise,
        defaultSession = defaultSession,
        defaultOrder = defaultOrder,
        allowDelete = exercise != null,
        onSave = { viewModel.saveExercise(it, onBack) },
        onDelete = { id -> viewModel.deleteExercise(id, onBack) },
        onBack = onBack
    )
}

@Composable
fun ExerciseEditorScreen(
    exercise: ExerciseEntity?,
    defaultSession: String,
    defaultOrder: Int,
    allowDelete: Boolean,
    onSave: (ExerciseEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val key = exercise?.id ?: -1L

    var name by remember(key) { mutableStateOf(exercise?.name ?: "") }
    var sessionType by remember(key) { mutableStateOf(exercise?.sessionType ?: defaultSession) }
    var order by remember(key) { mutableStateOf((exercise?.orderIndex ?: defaultOrder).toString()) }
    var repetitions by remember(key) { mutableStateOf(exercise?.repetitions ?: "") }
    var duration by remember(key) { mutableStateOf(exercise?.duration ?: "") }
    var purpose by remember(key) { mutableStateOf(exercise?.purpose ?: "") }
    var instructions by remember(key) { mutableStateOf(exercise?.instructions ?: "") }
    var imagePath by remember(key) { mutableStateOf(exercise?.imagePath) }
    var videoPath by remember(key) { mutableStateOf(exercise?.videoPath) }
    var active by remember(key) { mutableStateOf(exercise?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            MediaStorage.importUri(context, uri, "exercise_images")?.let { imagePath = it }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            MediaStorage.importUri(context, uri, "exercise_videos")?.let { videoPath = it }
        }
    }

    if (confirmDelete && exercise != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${exercise.name}?") },
            text = { Text("This removes it from future workouts. Previous workout history will remain available.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(exercise.id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (exercise == null) "Add exercise" else "Edit exercise") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    if (allowDelete && exercise != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(2.dp)) }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Exercise name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Text("Session", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = sessionType == SessionTypes.MORNING, onClick = { sessionType = SessionTypes.MORNING })
                    Text("Morning")
                    Spacer(Modifier.size(20.dp))
                    RadioButton(selected = sessionType == SessionTypes.EVENING, onClick = { sessionType = SessionTypes.EVENING })
                    Text("Evening")
                }
            }
            item {
                OutlinedTextField(
                    value = order,
                    onValueChange = { order = it.filter(Char::isDigit).take(3) },
                    label = { Text("Order / sequence number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = repetitions,
                        onValueChange = { repetitions = it },
                        label = { Text("Repetitions") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Duration") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it; error = null },
                    label = { Text("Why this exercise is done") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
            item {
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Detailed instructions (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
            item {
                Text("Exercise media", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                ExerciseMedia(
                    imagePath = imagePath,
                    videoPath = videoPath,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Text(if (imagePath == null) " Add image" else " Change image")
                    }
                    if (imagePath != null) TextButton(onClick = { imagePath = null }) { Text("Remove") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null)
                        Text(if (videoPath == null) " Add video" else " Change video")
                    }
                    if (videoPath != null) TextButton(onClick = { videoPath = null }) { Text("Remove") }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Active", style = MaterialTheme.typography.titleMedium)
                            Text("Inactive exercises stay in Admin but are omitted from future workouts.")
                        }
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            }
            if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
            item {
                Button(
                    onClick = {
                        val orderValue = order.toIntOrNull()
                        when {
                            name.isBlank() -> error = "Exercise name is required."
                            purpose.isBlank() -> error = "Please enter why this exercise is done."
                            orderValue == null || orderValue < 1 -> error = "Please enter a valid order number."
                            repetitions.isBlank() && duration.isBlank() -> error = "Add repetitions or a duration."
                            else -> onSave(
                                ExerciseEntity(
                                    id = exercise?.id ?: 0L,
                                    name = name.trim(),
                                    sessionType = sessionType,
                                    orderIndex = orderValue,
                                    repetitions = repetitions.trim().ifBlank { null },
                                    duration = duration.trim().ifBlank { null },
                                    purpose = purpose.trim(),
                                    instructions = instructions.trim(),
                                    imagePath = imagePath,
                                    videoPath = videoPath,
                                    active = active,
                                    deleted = exercise?.deleted ?: false,
                                    createdAt = exercise?.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) { Text("Save exercise") }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
