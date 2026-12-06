package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.devouementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "devouement_preferences"
)

data class UserPreferences(
    val hasCompletedIntro: Boolean = false,
    val lastRoute: String = "timeline",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.SAPPHIRE,
    val snapIntervalMinutes: Int = 30,
    val use24HourFormat: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val alarmVibrationDefault: Boolean = true,
    val dailyDigestHour: Int = 8
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val HAS_COMPLETED_INTRO = booleanPreferencesKey("has_completed_intro")
        val LAST_ROUTE = stringPreferencesKey("last_route")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val SNAP_INTERVAL = intPreferencesKey("snap_interval_minutes")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour_format")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ALARM_VIBRATION = booleanPreferencesKey("alarm_vibration_default")
        val DAILY_DIGEST_HOUR = intPreferencesKey("daily_digest_hour")
    }

    val preferencesFlow: Flow<UserPreferences> = context.devouementDataStore.data.map { prefs ->
        UserPreferences(
            hasCompletedIntro = prefs[Keys.HAS_COMPLETED_INTRO] ?: false,
            lastRoute = prefs[Keys.LAST_ROUTE] ?: "timeline",
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.DARK,
            accentPreset = AccentPreset.fromName(prefs[Keys.ACCENT_PRESET]),
            snapIntervalMinutes = prefs[Keys.SNAP_INTERVAL] ?: 30,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            alarmVibrationDefault = prefs[Keys.ALARM_VIBRATION] ?: true,
            dailyDigestHour = prefs[Keys.DAILY_DIGEST_HOUR] ?: 8
        )
    }

    suspend fun setHasCompletedIntro(completed: Boolean) {
        context.devouementDataStore.edit { it[Keys.HAS_COMPLETED_INTRO] = completed }
    }

    suspend fun setLastRoute(route: String) {
        context.devouementDataStore.edit { it[Keys.LAST_ROUTE] = route }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.devouementDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.devouementDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setSnapIntervalMinutes(minutes: Int) {
        context.devouementDataStore.edit { it[Keys.SNAP_INTERVAL] = minutes }
    }

    suspend fun setUse24HourFormat(use24Hour: Boolean) {
        context.devouementDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.devouementDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAlarmVibrationDefault(enabled: Boolean) {
        context.devouementDataStore.edit { it[Keys.ALARM_VIBRATION] = enabled }
    }

    suspend fun setDailyDigestHour(hour: Int) {
        context.devouementDataStore.edit { it[Keys.DAILY_DIGEST_HOUR] = hour.coerceIn(5, 22) }
    }
}
