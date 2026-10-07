package com.arun.ammaroutine

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "profile_settings")

data class AppPreferences(
    val loaded: Boolean = false,
    val name: String = "",
    val age: Int = 0,
    val photoPath: String? = null,
    val onboardingComplete: Boolean = false,
    val authEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val NAME = stringPreferencesKey("name")
        val AGE = intPreferencesKey("age")
        val PHOTO = stringPreferencesKey("photo_path")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val AUTH = booleanPreferencesKey("auth_enabled")
    }

    val prefs: Flow<AppPreferences> = context.dataStore.data.map { p ->
        AppPreferences(
            loaded = true,
            name = p[Keys.NAME] ?: "",
            age = p[Keys.AGE] ?: 0,
            photoPath = p[Keys.PHOTO],
            onboardingComplete = p[Keys.ONBOARDING] ?: false,
            authEnabled = p[Keys.AUTH] ?: true
        )
    }

    suspend fun saveProfile(name: String, age: Int, photoPath: String?) {
        context.dataStore.edit { p ->
            p[Keys.NAME] = name.trim()
            p[Keys.AGE] = age
            if (photoPath == null) p.remove(Keys.PHOTO) else p[Keys.PHOTO] = photoPath
        }
    }

    suspend fun setOnboardingComplete(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING] = value }
    }

    suspend fun setAuthEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.AUTH] = value }
    }
}
