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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onStartWorkout: (String) -> Unit
) {
    val prefs by viewModel.prefs.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.now()) }

    val morning = sessionForDate(sessions, today, SessionTypes.MORNING)
    val evening = sessionForDate(sessions, today, SessionTypes.EVENING)
    val morningDone = morning?.status == WorkoutStatuses.COMPLETED
    val eveningDone = evening?.status == WorkoutStatuses.COMPLETED
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val activeDays = (0L..6L).count { offset ->
        val date = weekStart.plusDays(offset)
        sessions.any { it.date == date.toString() && it.status == WorkoutStatuses.COMPLETED }
    }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    selectedDay?.let { detail ->
        DayHistoryDialog(detail = detail, onDismiss = viewModel::clearSelectedDay)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(14.dp)) }
        item {
            Text(
                "$greeting, ${prefs.name.ifBlank { "Amma" }} 👋",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(formatDate(today), style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ChevronLeft, "Previous month") }
                Text(
                    month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + month.year,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, "Next month") }
            }
            MonthlyCalendar(
                month = month,
                sessions = sessions,
                onSelectDate = { viewModel.loadDayHistory(it.toString()) }
            )
        }
        item {
            Text("Today's Workout", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        item {
            WorkoutStatusCard(
                title = "Morning Routine",
                session = morning,
                enabled = true,
                lockedMessage = null,
                onStart = { onStartWorkout(SessionTypes.MORNING) }
            )
        }
        item {
            WorkoutStatusCard(
                title = "Evening Routine",
                session = evening,
                enabled = morningDone,
                lockedMessage = if (!morningDone) "Complete your morning routine first." else null,
                onStart = { onStartWorkout(SessionTypes.EVENING) }
            )
        }
        if (morningDone && eveningDone) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.13f)),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CompletedBadge("Today's Workout Complete ✓")
                        Text("Well done, ${prefs.name.ifBlank { "Amma" }}.", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Weekly Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("$activeDays active days this week", style = MaterialTheme.typography.headlineSmall)
                    Text("A simple record of staying active — no calorie targets or pressure.")
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun WorkoutStatusCard(
    title: String,
    session: WorkoutSessionEntity?,
    enabled: Boolean,
    lockedMessage: String?,
    onStart: () -> Unit
) {
    Card(shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            when {
                session?.status == WorkoutStatuses.COMPLETED -> CompletedBadge("Completed at ${formatTime(session.completionTime)}")
                session?.status == WorkoutStatuses.IN_PROGRESS -> {
                    Text("Workout in progress", color = PartialAmber, style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Continue Workout") }
                }
                enabled -> Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Start Workout") }
                else -> {
                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Locked") }
                    lockedMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: AppViewModel) {
    val sessions by viewModel.sessions.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekDates = (0L..6L).map { weekStart.plusDays(it).toString() }.toSet()
    val weekSessions = sessions.filter { it.date in weekDates && it.status == WorkoutStatuses.COMPLETED }
    val morningCount = weekSessions.count { it.sessionType == SessionTypes.MORNING }
    val eveningCount = weekSessions.count { it.sessionType == SessionTypes.EVENING }
    val activeDays = weekSessions.map { it.date }.distinct().size

    selectedDay?.let { detail -> DayHistoryDialog(detail, viewModel::clearSelectedDay) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(16.dp)) }
        item { Text("History", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ChevronLeft, "Previous month") }
                Text(
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, "Next month") }
            }
            MonthlyCalendar(month, sessions, { viewModel.loadDayHistory(it.toString()) })
        }
        item {
            Text("This week", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Morning", "$morningCount/7", Modifier.weight(1f))
                StatCard("Evening", "$eveningCount/7", Modifier.weight(1f))
            }
        }
        item {
            StatCard("Total completed sessions", "${morningCount + eveningCount}", Modifier.fillMaxWidth())
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    if (activeDays > 0) "Great job — you stayed active on $activeDays day${if (activeDays == 1) "" else "s"} this week."
                    else "Your completed workouts will appear here.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ProfileScreen(
    viewModel: AppViewModel,
    onEditProfile: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Spacer(Modifier.height(22.dp)) }
        item {
            if (MediaStorage.fileExists(prefs.photoPath)) {
                AsyncImage(
                    model = File(prefs.photoPath!!),
                    contentDescription = "Profile photo",
                    modifier = Modifier.size(120.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Card(modifier = Modifier.size(120.dp), shape = CircleShape) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(54.dp))
                    }
                }
            }
        }
        item {
            Text(prefs.name.ifBlank { "Amma" }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Age ${prefs.age}", style = MaterialTheme.typography.bodyLarge)
        }
        item {
            OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Text("  Edit Profile")
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = null)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("App security", style = MaterialTheme.typography.titleMedium)
                        Text("Fingerprint or device screen lock")
                    }
                    Switch(checked = prefs.authEnabled, onCheckedChange = viewModel::setAuthEnabled)
                }
            }
        }
        item {
            Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth().height(58.dp)) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Text("  Admin")
            }
            Text(
                "Admin requires device authentication and lets you add, edit, reorder, deactivate or delete exercises and configure local media.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        item {
            Card(shape = MaterialTheme.shapes.extraLarge) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Shashu Daily Exercise", style = MaterialTheme.typography.titleMedium)
                    Text("Version 1.0 • Offline-first")
                    Text("Workout history and configured media are stored locally on this phone.")
                    Text("Daily pending-workout reminders: 10:00 AM and 9:00 PM.")
                }
            }
        }
    }
}

@Composable
fun ProfileEditScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val prefs by viewModel.prefs.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(prefs.name) { mutableStateOf(prefs.name) }
    var age by remember(prefs.age) { mutableStateOf(prefs.age.toString()) }
    var photoPath by remember(prefs.photoPath) { mutableStateOf(prefs.photoPath) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            MediaStorage.importUri(context, uri, "profile")?.let { photoPath = it }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit profile") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item { Spacer(Modifier.height(8.dp)) }
            item {
                if (MediaStorage.fileExists(photoPath)) {
                    AsyncImage(model = File(photoPath!!), contentDescription = "Profile photo", modifier = Modifier.size(110.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Card(modifier = Modifier.size(110.dp), shape = CircleShape) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(48.dp))
                        }
                    }
                }
                TextButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(if (photoPath == null) "Add photo" else "Change photo")
                }
                if (photoPath != null) TextButton(onClick = { photoPath = null }) { Text("Remove photo") }
            }
            item {
                OutlinedTextField(name, { name = it; error = null }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            item {
                OutlinedTextField(age, { age = it.filter(Char::isDigit).take(3); error = null }, label = { Text("Age") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
            item {
                Button(
                    onClick = {
                        val ageValue = age.toIntOrNull()
                        when {
                            name.isBlank() -> error = "Please enter a name."
                            ageValue == null || ageValue !in 1..120 -> error = "Please enter a valid age."
                            else -> {
                                viewModel.saveProfile(name, ageValue, photoPath)
                                onBack()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) { Text("Save profile") }
            }
        }
    }
}
