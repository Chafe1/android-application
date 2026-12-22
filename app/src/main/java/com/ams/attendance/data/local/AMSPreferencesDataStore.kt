package com.ams.attendance.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ams.attendance.core.design.theme.ThemeMode
import com.ams.attendance.domain.repositories.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.amsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ams_preferences")

/**
 * Local DataStore preferences for non-sensitive UI settings only.
 * Auth tokens and secrets must NEVER be stored in plain DataStore preferences;
 * use Android Keystore / EncryptedSharedPreferences when real API tokens are introduced.
 */
class AMSPreferencesDataStore(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REMEMBERED_EMAIL = stringPreferencesKey("remembered_email")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val CLASS_REMINDER_COURSE_IDS = stringPreferencesKey("class_reminder_course_ids")
    }

    override val themeMode: Flow<ThemeMode> = context.amsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    override val onboardingCompleted: Flow<Boolean> = context.amsDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    override val rememberedEmail: Flow<String> = context.amsDataStore.data.map { prefs ->
        prefs[Keys.REMEMBERED_EMAIL] ?: ""
    }

    override val notificationsEnabled: Flow<Boolean> = context.amsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    override val language: Flow<String> = context.amsDataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE] ?: "English"
    }

    override val biometricLockEnabled: Flow<Boolean> = context.amsDataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false
    }

    override val classReminderCourseIds: Flow<Set<String>> = context.amsDataStore.data.map { prefs ->
        val raw = prefs[Keys.CLASS_REMINDER_COURSE_IDS].orEmpty()
        if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.amsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.amsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setRememberedEmail(email: String) {
        context.amsDataStore.edit { it[Keys.REMEMBERED_EMAIL] = email }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.amsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun setLanguage(language: String) {
        context.amsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.amsDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    override suspend fun toggleClassReminder(courseId: String) {
        context.amsDataStore.edit { prefs ->
            val current = prefs[Keys.CLASS_REMINDER_COURSE_IDS]
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (!current.add(courseId)) {
                current.remove(courseId)
            }
            prefs[Keys.CLASS_REMINDER_COURSE_IDS] = current.joinToString(",")
        }
    }
}
