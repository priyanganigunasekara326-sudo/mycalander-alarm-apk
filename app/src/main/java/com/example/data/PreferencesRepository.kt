package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dayTaskDataStore: DataStore<Preferences> by preferencesDataStore(name = "daytask_prefs")

data class UserPreferences(
    val is24HourClock: Boolean = false,
    val defaultSoundId: String = ReminderSound.CHIME.id,
    val defaultReminderEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 10,
    val darkMode: DarkModeOption = DarkModeOption.SYSTEM,
    val permissionsGuideSeen: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_24_HOUR = booleanPreferencesKey("is_24_hour_clock")
        val DEFAULT_SOUND_ID = stringPreferencesKey("default_sound_id")
        val DEFAULT_REMINDER_ENABLED = booleanPreferencesKey("default_reminder_enabled")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val DARK_MODE = stringPreferencesKey("dark_mode_option")
        val PERMISSIONS_GUIDE_SEEN = booleanPreferencesKey("permissions_guide_seen")
    }

    val userPreferences: Flow<UserPreferences> = context.dayTaskDataStore.data.map { prefs ->
        UserPreferences(
            is24HourClock = prefs[Keys.IS_24_HOUR] ?: false,
            defaultSoundId = prefs[Keys.DEFAULT_SOUND_ID] ?: ReminderSound.CHIME.id,
            defaultReminderEnabled = prefs[Keys.DEFAULT_REMINDER_ENABLED] ?: true,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 10,
            darkMode = DarkModeOption.fromNameOrDefault(prefs[Keys.DARK_MODE]),
            permissionsGuideSeen = prefs[Keys.PERMISSIONS_GUIDE_SEEN] ?: false
        )
    }

    suspend fun set24HourClock(enabled: Boolean) {
        context.dayTaskDataStore.edit { it[Keys.IS_24_HOUR] = enabled }
    }

    suspend fun setDefaultSoundId(soundId: String) {
        context.dayTaskDataStore.edit { it[Keys.DEFAULT_SOUND_ID] = soundId }
    }

    suspend fun setDefaultReminderEnabled(enabled: Boolean) {
        context.dayTaskDataStore.edit { it[Keys.DEFAULT_REMINDER_ENABLED] = enabled }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dayTaskDataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes }
    }

    suspend fun setDarkMode(option: DarkModeOption) {
        context.dayTaskDataStore.edit { it[Keys.DARK_MODE] = option.name }
    }

    suspend fun setPermissionsGuideSeen(seen: Boolean) {
        context.dayTaskDataStore.edit { it[Keys.PERMISSIONS_GUIDE_SEEN] = seen }
    }
}
