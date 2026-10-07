package com.arun.ammaroutine

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import kotlinx.coroutines.delay
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
fun AmmaRoutineApp(
    viewModel: AppViewModel,
    requestAuthentication: (String, String, (Boolean, String?) -> Unit) -> Unit,
    requestNotificationPermission: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsState()
    var unlocked by remember { mutableStateOf(false) }
    var authAttempted by remember { mutableStateOf(false) }
    var lockMessage by remember { mutableStateOf<String?>(null) }
    var launchBrandShown by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(700)
        launchBrandShown = true
    }

    if (!prefs.loaded || !launchBrandShown) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Shashu Daily Exercise",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator()
            }
        }
        return
    }

    if (!prefs.onboardingComplete) {
        OnboardingFlow(
            viewModel = viewModel,
            prefs = prefs,
            requestAuthentication = requestAuthentication
        )
        return
    }

    LaunchedEffect(prefs.onboardingComplete) {
        if (prefs.onboardingComplete) requestNotificationPermission()
    }

    LaunchedEffect(prefs.authEnabled, prefs.onboardingComplete) {
        if (!prefs.authEnabled) {
            unlocked = true
        } else if (!unlocked && !authAttempted) {
            authAttempted = true
            requestAuthentication(
                "Unlock Shashu",
                "Use fingerprint or your phone's screen lock"
            ) { success, message ->
                unlocked = success
                lockMessage = if (success) null else message
            }
        }
    }

    if (!unlocked) {
        LockedScreen(
            message = lockMessage,
            onUnlock = {
                lockMessage = null
                requestAuthentication(
                    "Unlock Shashu",
                    "Use fingerprint or your phone's screen lock"
                ) { success, message ->
                    unlocked = success
                    lockMessage = if (success) null else message
                }
            },
            onDisableLock = {
                viewModel.setAuthEnabled(false)
                unlocked = true
            }
        )
        return
    }

    MainNavigation(viewModel, requestAuthentication)
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit
)

@Composable
private fun MainNavigation(
    viewModel: AppViewModel,
    requestAuthentication: (String, String, (Boolean, String?) -> Unit) -> Unit
) {
    val navController = rememberNavController()
    var adminAuthError by rememberSaveable { mutableStateOf<String?>(null) }
    val destinations = remember {
        listOf(
            BottomDestination("home", "Home") { Icon(Icons.Default.Home, contentDescription = null) },
            BottomDestination("history", "History") { Icon(Icons.Default.History, contentDescription = null) },
            BottomDestination("profile", "Profile") { Icon(Icons.Default.Person, contentDescription = null) }
        )
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in destinations.map { it.route }

    adminAuthError?.let { message ->
        AlertDialog(
            onDismissRequest = { adminAuthError = null },
            title = { Text("Admin access not granted") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { adminAuthError = null }) { Text("OK") }
            }
        )
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = destination.icon,
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onStartWorkout = { type -> navController.navigate("workout/$type") }
                )
            }
            composable("history") {
                HistoryScreen(viewModel)
            }
            composable("profile") {
                ProfileScreen(
                    viewModel = viewModel,
                    onEditProfile = { navController.navigate("profile/edit") },
                    onOpenAdmin = {
                        adminAuthError = null
                        requestAuthentication(
                            "Admin access",
                            "Confirm fingerprint or device screen lock"
                        ) { success, message ->
                            if (success) {
                                navController.navigate("admin")
                            } else {
                                adminAuthError = message ?: "Admin authentication was not completed."
                            }
                        }
                    }
                )
            }
            composable("profile/edit") {
                ProfileEditScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("admin") {
                AdminScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEditExercise = { id, session ->
                        navController.navigate("admin/edit/$id/$session")
                    }
                )
            }
            composable("admin/edit/{id}/{session}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                val session = entry.arguments?.getString("session") ?: SessionTypes.MORNING
                AdminExerciseEditorRoute(
                    viewModel = viewModel,
                    exerciseId = id,
                    defaultSession = session,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("workout/{type}") { entry ->
                val type = entry.arguments?.getString("type") ?: SessionTypes.MORNING
                WorkoutScreen(
                    viewModel = viewModel,
                    sessionType = type,
                    onBack = {
                        viewModel.clearWorkout()
                        navController.popBackStack()
                    },
                    onReturnHome = {
                        viewModel.clearWorkout()
                        navController.navigate("home") {
                            popUpTo("home") { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
