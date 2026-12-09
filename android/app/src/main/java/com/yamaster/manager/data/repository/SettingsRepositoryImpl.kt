package com.yamaster.manager.data.repository

import com.yamaster.manager.data.local.prefs.SettingsDataStore
import com.yamaster.manager.domain.model.ThemeMode
import com.yamaster.manager.domain.model.UserSettings
import com.yamaster.manager.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: SettingsDataStore
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.settings

    override suspend fun setThemeMode(mode: ThemeMode) = dataStore.setThemeMode(mode)
    override suspend fun setCurrency(symbol: String) = dataStore.setCurrency(symbol)
    override suspend fun setDatePattern(pattern: String) = dataStore.setDatePattern(pattern)
    override suspend fun setHaptic(enabled: Boolean) = dataStore.setHaptic(enabled)
    override suspend fun setBiometric(enabled: Boolean) = dataStore.setBiometric(enabled)
    override suspend fun setReminders(enabled: Boolean) = dataStore.setReminders(enabled)
    override suspend fun markBackupDone(time: Long) = dataStore.markBackup(time)
}
