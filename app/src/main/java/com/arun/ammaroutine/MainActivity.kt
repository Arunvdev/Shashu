package com.arun.ammaroutine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : FragmentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The app remains usable even if reminders are declined. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReminderNotifications.createChannel(this)
        ReminderScheduler.scheduleAll(this)

        val db = AppDatabase.get(this)
        val prefs = PreferencesRepository(this)
        val factory = AppViewModelFactory(db, prefs)

        setContent {
            val appViewModel: AppViewModel = viewModel(factory = factory)
            AmmaRoutineTheme {
                AmmaRoutineApp(
                    viewModel = appViewModel,
                    requestAuthentication = { title, subtitle, result ->
                        authenticate(title, subtitle, result)
                    },
                    requestNotificationPermission = ::requestNotificationPermission
                )
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun authenticate(
        title: String,
        subtitle: String,
        callback: (success: Boolean, message: String?) -> Unit
    ) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val manager = BiometricManager.from(this)
        val canAuthenticate = manager.canAuthenticate(authenticators)
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            callback(false, biometricErrorMessage(canAuthenticate))
            return
        }

        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    callback(true, null)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    callback(false, errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Keep the Android system prompt open after a single failed fingerprint.
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun biometricErrorMessage(code: Int): String = when (code) {
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
            "Set up a fingerprint or device screen lock in Android Settings first."
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
            "This device does not provide compatible biometric authentication."
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
            "Device authentication is temporarily unavailable."
        else -> "Device authentication is unavailable on this phone."
    }
}
