package com.githubmanager.shahid.app.core.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore by preferencesDataStore(name = "ghmp_settings")

@Serializable
enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultBranch: String = "main",
    val commitAuthorName: String = "",
    val commitAuthorEmail: String = "",
    val notificationsEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSeconds: Int = 60,
    val onboardingCompleted: Boolean = false,
    val lastUnlockedAtMillis: Long = 0L
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_BRANCH = stringPreferencesKey("default_branch")
        val AUTHOR_NAME = stringPreferencesKey("author_name")
        val AUTHOR_EMAIL = stringPreferencesKey("author_email")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT = intPreferencesKey("app_lock_timeout_seconds")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val LAST_UNLOCKED = longPreferencesKey("last_unlocked_at_millis")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            defaultBranch = p[Keys.DEFAULT_BRANCH] ?: "main",
            commitAuthorName = p[Keys.AUTHOR_NAME] ?: "",
            commitAuthorEmail = p[Keys.AUTHOR_EMAIL] ?: "",
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            appLockTimeoutSeconds = p[Keys.APP_LOCK_TIMEOUT] ?: 60,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            lastUnlockedAtMillis = p[Keys.LAST_UNLOCKED] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultBranch(branch: String) {
        context.dataStore.edit { it[Keys.DEFAULT_BRANCH] = branch.ifBlank { "main" } }
    }

    suspend fun setCommitAuthor(name: String, email: String) {
        context.dataStore.edit {
            it[Keys.AUTHOR_NAME] = name.trim()
            it[Keys.AUTHOR_EMAIL] = email.trim()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setAppLock(enabled: Boolean, timeoutSeconds: Int) {
        context.dataStore.edit {
            it[Keys.APP_LOCK] = enabled
            it[Keys.APP_LOCK_TIMEOUT] = timeoutSeconds.coerceAtLeast(0)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun recordUnlock(nowMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_UNLOCKED] = nowMillis }
    }

    suspend fun restoreFromBackup(settings: AppSettings) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = settings.themeMode.name
            it[Keys.DEFAULT_BRANCH] = settings.defaultBranch
            it[Keys.AUTHOR_NAME] = settings.commitAuthorName
            it[Keys.AUTHOR_EMAIL] = settings.commitAuthorEmail
            it[Keys.NOTIFICATIONS] = settings.notificationsEnabled
            it[Keys.APP_LOCK] = settings.appLockEnabled
            it[Keys.APP_LOCK_TIMEOUT] = settings.appLockTimeoutSeconds
        }
    }
}
