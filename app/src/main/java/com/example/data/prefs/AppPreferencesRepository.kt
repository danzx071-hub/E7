package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.data.local.StarterAccountSeeder
import com.example.ui.theme.AccentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "e7_optimizer_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.PT,
    val accentTheme: AccentTheme = AccentTheme.ARCANE_BLUE,
    val onboardingCompleted: Boolean = false,
    val activeProfileId: String = StarterAccountSeeder.DEFAULT_PROFILE_ID,
    val notificationsEnabled: Boolean = true
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val lang = prefs[Keys.LANGUAGE]?.let { code ->
            AppLanguage.entries.find { it.code == code }
        } ?: AppLanguage.PT
        val theme = prefs[Keys.ACCENT_THEME]?.let { name ->
            runCatching { AccentTheme.valueOf(name) }.getOrNull()
        } ?: AccentTheme.ARCANE_BLUE
        UserPreferences(
            language = lang,
            accentTheme = theme,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: StarterAccountSeeder.DEFAULT_PROFILE_ID,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setAccentTheme(theme: AccentTheme) {
        context.dataStore.edit { it[Keys.ACCENT_THEME] = theme.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
