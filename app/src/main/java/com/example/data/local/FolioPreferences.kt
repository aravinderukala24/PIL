package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DarkModePreference
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.folioDataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_settings")

data class FolioSettings(
    val activeDiaryId: String = "diary_daily",
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val flatReadingMode: Boolean = false,
    val appPinHash: String = "",
    val biometricLockEnabled: Boolean = false,
    val aiAssistantOptIn: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 30,
    val lastCloudBackupMillis: Long = 0L
) {
    val hasAppLock: Boolean get() = appPinHash.isNotBlank()
}

class FolioPreferences(private val context: Context) {
    private val store = context.applicationContext.folioDataStore

    val settingsFlow: Flow<FolioSettings> = store.data.map { prefs ->
        FolioSettings(
            activeDiaryId = prefs[KEY_ACTIVE_DIARY_ID] ?: "diary_daily",
            darkMode = DarkModePreference.fromRaw(prefs[KEY_DARK_MODE] ?: DarkModePreference.SYSTEM.name),
            flatReadingMode = prefs[KEY_FLAT_READING_MODE] ?: false,
            appPinHash = prefs[KEY_APP_PIN_HASH] ?: "",
            biometricLockEnabled = prefs[KEY_BIOMETRIC_ENABLED] ?: false,
            aiAssistantOptIn = prefs[KEY_AI_OPT_IN] ?: false,
            reminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
            reminderHour = prefs[KEY_REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 30,
            lastCloudBackupMillis = prefs[KEY_LAST_BACKUP_MILLIS] ?: 0L
        )
    }

    suspend fun setActiveDiaryId(diaryId: String) {
        store.edit { it[KEY_ACTIVE_DIARY_ID] = diaryId }
    }

    suspend fun setDarkMode(mode: DarkModePreference) {
        store.edit { it[KEY_DARK_MODE] = mode.name }
    }

    suspend fun setFlatReadingMode(enabled: Boolean) {
        store.edit { it[KEY_FLAT_READING_MODE] = enabled }
    }

    suspend fun setAppPin(pin: String?) {
        store.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs[KEY_APP_PIN_HASH] = ""
                prefs[KEY_BIOMETRIC_ENABLED] = false
            } else {
                prefs[KEY_APP_PIN_HASH] = hashPin(pin)
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        store.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAiAssistantOptIn(enabled: Boolean) {
        store.edit { it[KEY_AI_OPT_IN] = enabled }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        store.edit {
            it[KEY_REMINDER_ENABLED] = enabled
            it[KEY_REMINDER_HOUR] = hour
            it[KEY_REMINDER_MINUTE] = minute
        }
    }

    suspend fun setLastCloudBackupMillis(millis: Long) {
        store.edit { it[KEY_LAST_BACKUP_MILLIS] = millis }
    }

    companion object {
        private val KEY_ACTIVE_DIARY_ID = stringPreferencesKey("active_diary_id")
        private val KEY_DARK_MODE = stringPreferencesKey("dark_mode")
        private val KEY_FLAT_READING_MODE = booleanPreferencesKey("flat_reading_mode")
        private val KEY_APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        private val KEY_AI_OPT_IN = booleanPreferencesKey("ai_assistant_opt_in")
        private val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        private val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        private val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        private val KEY_LAST_BACKUP_MILLIS = longPreferencesKey("last_cloud_backup_millis")

        fun hashPin(pin: String): String {
            val salted = "folio_salt_v1:$pin"
            val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
