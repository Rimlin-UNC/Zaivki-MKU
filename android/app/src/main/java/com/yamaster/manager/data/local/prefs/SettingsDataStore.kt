package com.yamaster.manager.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yamaster.manager.domain.model.ThemeMode
import com.yamaster.manager.domain.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "yamaster_settings")

/** Настройки приложения на DataStore Preferences. */
@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val DATE_PATTERN = stringPreferencesKey("date_pattern")
        val HAPTIC = booleanPreferencesKey("haptic")
        val BIOMETRIC = booleanPreferencesKey("biometric")
        val REMINDERS = booleanPreferencesKey("reminders")
        val LAST_BACKUP = longPreferencesKey("last_backup")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data
        .catch { e ->
            // Любая ошибка чтения — возвращаем значения по умолчанию
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserSettings(
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM),
                currencySymbol = prefs[Keys.CURRENCY] ?: "₽",
                datePattern = prefs[Keys.DATE_PATTERN] ?: "dd.MM.yyyy",
                hapticEnabled = prefs[Keys.HAPTIC] ?: true,
                biometricEnabled = prefs[Keys.BIOMETRIC] ?: false,
                remindersEnabled = prefs[Keys.REMINDERS] ?: true,
                lastBackupAt = prefs[Keys.LAST_BACKUP]
            )
        }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setCurrency(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY] = symbol }
    }

    suspend fun setDatePattern(pattern: String) {
        context.settingsDataStore.edit { it[Keys.DATE_PATTERN] = pattern }
    }

    suspend fun setHaptic(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTIC] = enabled }
    }

    suspend fun setBiometric(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC] = enabled }
    }

    suspend fun setReminders(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REMINDERS] = enabled }
    }

    suspend fun markBackup(time: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_BACKUP] = time }
    }
}
