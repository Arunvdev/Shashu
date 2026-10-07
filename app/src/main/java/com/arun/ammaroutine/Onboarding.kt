@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arun.ammaroutine

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun OnboardingFlow(
    viewModel: AppViewModel,
    prefs: AppPreferences,
    requestAuthentication: (String, String, (Boolean, String?) -> Unit) -> Unit
) {
    val exercises by viewModel.exercises.collectAsState()
    var step by remember { mutableIntStateOf(0) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var editingDefaultSession by remember { mutableStateOf(SessionTypes.MORNING) }

    if (editingId != null) {
        val exercise = exercises.firstOrNull { it.id == editingId }
        ExerciseEditorScreen(
            exercise = exercise,
            defaultSession = editingDefaultSession,
            defaultOrder = exercises.filter { it.sessionType == editingDefaultSession }.maxOfOrNull { it.orderIndex }?.plus(1) ?: 1,
            allowDelete = exercise != null,
            onSave = { viewModel.saveExercise(it) { editingId = null } },
            onDelete = { id -> viewModel.deleteExercise(id) { editingId = null } },
            onBack = { editingId = null }
        )
        return
    }

    when (step) {
        0 -> OnboardingProfileStep(
            prefs = prefs,
            onSave = { name, age, photo ->
                viewModel.saveProfile(name, age, photo)
                step = 1
            }
        )
        1 -> OnboardingSecurityStep(
            authEnabled = prefs.authEnabled,
            onAuthEnabledChange = viewModel::setAuthEnabled,
            requestAuthentication = requestAuthentication,
            onBack = { step = 0 },
            onNext = { step = 2 }
        )
        else -> OnboardingRoutineStep(
            exercises = exercises,
            onBack = { step = 1 },
            onEdit = { exercise ->
                editingDefaultSession = exercise.sessionType
                editingId = exercise.id
            },
            onAdd = { session ->
                editingDefaultSession = session
                editingId = 0L
            },
            onMove = viewModel::moveExercise,
            onToggle = viewModel::setExerciseActive,
            onFinish = { viewModel.setOnboardingComplete(true) }
        )
    }
}

@Composable
private fun OnboardingProfileStep(
    prefs: AppPreferences,
    onSave: (String, Int, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(prefs.name) { mutableStateOf(prefs.name) }
    var age by remember(prefs.age) { mutableStateOf(if (prefs.age > 0) prefs.age.toString() else "") }
    var photoPath by remember(prefs.photoPath) { mutableStateOf(prefs.photoPath) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorage.importUri(context, uri, "profile")?.let { photoPath = it }
            }
        }
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(Modifier.height(28.dp)) }
            item {
                Text("Set up Shashu Daily Exercise", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "First, create the profile used on the daily workout screens.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    if (MediaStorage.fileExists(photoPath)) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = "Profile photo",
                            modifier = Modifier.size(112.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Card(
                            modifier = Modifier.size(112.dp),
                            shape = CircleShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(42.dp))
                            }
                        }
                    }
                    TextButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(if (photoPath == null) "Add photo" else "Change photo") }
                }
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it.filter(Char::isDigit).take(3); error = null },
                    label = { Text("Age") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
            item {
                Button(
                    onClick = {
                        val ageValue = age.toIntOrNull()
                        when {
                            name.isBlank() -> error = "Please enter a name."
                            ageValue == null || ageValue !in 1..120 -> error = "Please enter a valid age."
                            else -> onSave(name.trim(), ageValue, photoPath)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) { Text("Continue") }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun OnboardingSecurityStep(
    authEnabled: Boolean,
    onAuthEnabledChange: (Boolean) -> Unit,
    requestAuthentication: (String, String, (Boolean, String?) -> Unit) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var testMessage by remember { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Security & safety") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("App lock", style = MaterialTheme.typography.titleLarge)
                        Text("Use the phone's fingerprint, PIN, password or pattern when opening the app.")
                    }
                    Switch(checked = authEnabled, onCheckedChange = onAuthEnabledChange)
                }
            }

            if (authEnabled) {
                OutlinedButton(
                    onClick = {
                        requestAuthentication(
                            "Test Shashu Daily Exercise security",
                            "Confirm with fingerprint or device screen lock"
                        ) { success, message ->
                            testMessage = if (success) "Authentication is working." else (message ?: "Authentication was not completed.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Test device authentication") }
            }
            testMessage?.let {
                Text(it, color = if (it.contains("working")) SuccessGreen else MaterialTheme.colorScheme.error)
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Safety note", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Perform exercises only within a comfortable range. Stop if there is sharp pain, dizziness, chest discomfort, unusual breathlessness or worsening swelling.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text("Arm movements should remain gentle and comfortable.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.weight(1f))
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(58.dp)) {
                Text("Configure exercises")
            }
        }
    }
}

@Composable
private fun OnboardingRoutineStep(
    exercises: List<ExerciseEntity>,
    onBack: () -> Unit,
    onEdit: (ExerciseEntity) -> Unit,
    onAdd: (String) -> Unit,
    onMove: (ExerciseEntity, Int) -> Unit,
    onToggle: (ExerciseEntity, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val morning = exercises.filter { it.sessionType == SessionTypes.MORNING }.sortedBy { it.orderIndex }
    val evening = exercises.filter { it.sessionType == SessionTypes.EVENING }.sortedBy { it.orderIndex }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configure exercises") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "The exercises from your supplied routine are already loaded. Review or edit them now; you can also change them later from Admin.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item { RoutineHeading("Morning routine", morning.count { it.active }, { onAdd(SessionTypes.MORNING) }) }
            items(morning, key = { "m_${it.id}" }) { exercise ->
                SetupExerciseRow(exercise, morning, onEdit, onMove, onToggle)
            }
            item { Spacer(Modifier.height(10.dp)) }
            item { RoutineHeading("Evening routine", evening.count { it.active }, { onAdd(SessionTypes.EVENING) }) }
            items(evening, key = { "e_${it.id}" }) { exercise ->
                SetupExerciseRow(exercise, evening, onEdit, onMove, onToggle)
            }
            item {
                Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(60.dp).padding(vertical = 4.dp)) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Finish setup")
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun RoutineHeading(title: String, activeCount: Int, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("$activeCount active exercises", style = MaterialTheme.typography.bodyMedium)
        }
        TextButton(onClick = onAdd) { Text("+ Add") }
    }
}

@Composable
private fun SetupExerciseRow(
    exercise: ExerciseEntity,
    list: List<ExerciseEntity>,
    onEdit: (ExerciseEntity) -> Unit,
    onMove: (ExerciseEntity, Int) -> Unit,
    onToggle: (ExerciseEntity, Boolean) -> Unit
) {
    val index = list.indexOfFirst { it.id == exercise.id }
    Card(shape = MaterialTheme.shapes.large) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${exercise.orderIndex}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                Text(exercise.repetitions ?: exercise.duration ?: "No reps/duration", style = MaterialTheme.typography.bodyMedium)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    TextButton(onClick = { onMove(exercise, -1) }, enabled = index > 0) { Text("↑") }
                    TextButton(onClick = { onMove(exercise, 1) }, enabled = index >= 0 && index < list.lastIndex) { Text("↓") }
                }
                Switch(checked = exercise.active, onCheckedChange = { onToggle(exercise, it) })
            }
            IconButton(onClick = { onEdit(exercise) }) { Icon(Icons.Default.Edit, contentDescription = "Edit ${exercise.name}") }
        }
    }
}
