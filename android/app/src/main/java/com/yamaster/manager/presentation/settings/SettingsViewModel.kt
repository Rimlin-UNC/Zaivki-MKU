package com.yamaster.manager.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.util.BackupManager
import com.yamaster.manager.core.util.DiagnosticsReporter
import com.yamaster.manager.core.util.FileShare
import com.yamaster.manager.core.work.ReminderScheduler
import com.yamaster.manager.data.local.PhotoStorage
import com.yamaster.manager.data.seed.DatabaseSeeder
import com.yamaster.manager.domain.model.ThemeMode
import com.yamaster.manager.domain.model.UserSettings
import com.yamaster.manager.domain.repository.CatalogRepository
import com.yamaster.manager.domain.repository.OrderRepository
import com.yamaster.manager.domain.repository.ProfileRepository
import com.yamaster.manager.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val photosSizeBytes: Long = 0,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val orderRepository: OrderRepository,
    private val catalogRepository: CatalogRepository,
    private val profileRepository: ProfileRepository,
    private val backupManager: BackupManager,
    private val fileShare: FileShare,
    private val photoStorage: PhotoStorage,
    private val diagnosticsReporter: DiagnosticsReporter,
    private val seeder: DatabaseSeeder,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)
    private val photosSize = MutableStateFlow(0L)

    val uiState: StateFlow<SettingsUiState> = kotlinx.coroutines.flow.combine(
        settingsRepository.settings,
        message,
        photosSize
    ) { settings, msg, size ->
        SettingsUiState(settings = settings, photosSizeBytes = size, message = msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init { refreshPhotosSize() }

    fun setTheme(mode: ThemeMode) { viewModelScope.launch { settingsRepository.setThemeMode(mode) } }
    fun setCurrency(symbol: String) { viewModelScope.launch { settingsRepository.setCurrency(symbol) } }
    fun setDatePattern(pattern: String) { viewModelScope.launch { settingsRepository.setDatePattern(pattern) } }
    fun setHaptic(enabled: Boolean) { viewModelScope.launch { settingsRepository.setHaptic(enabled) } }

    fun setBiometric(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBiometric(enabled) }
    }

    /** Напоминания: включаем/выключаем периодическую работу WorkManager. */
    fun setReminders(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReminders(enabled)
            if (enabled) ReminderScheduler.enable(appContext) else ReminderScheduler.disable(appContext)
        }
    }

    /** Экспорт полного бэкапа в JSON и шаринг. */
    fun exportBackup() {
        viewModelScope.launch {
            val orders = orderRepository.getAllOnce()
            val serviceList = catalogRepository.observeAll().first()
            val profiles = profileRepository.observeAll().first()
            val file: File = backupManager.createBackup(orders, serviceList, profiles)
            settingsRepository.markBackupDone(System.currentTimeMillis())
            fileShare.share(file, "application/json", "Резервная копия")
        }
    }

    /** Восстановление данных из бэкапа. */
    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val payload = backupManager.readBackup(uri)
            if (payload == null) {
                message.value = "Не удалось прочитать файл"
                return@launch
            }
            payload.profiles.forEach { runCatching { profileRepository.save(it) } }
            if (payload.services.isNotEmpty()) catalogRepository.replaceAll(payload.services, "backup")
            payload.orders.forEach { runCatching { orderRepository.save(it) } }
            message.value = "Восстановлено: заявок ${payload.orders.size}, услуг ${payload.services.size}"
            refreshPhotosSize()
        }
    }

    /** Сброс каталога к стандартному набору услуг. */
    fun resetCatalog() {
        viewModelScope.launch {
            catalogRepository.resetToDefaults()
            seeder.seedIfNeeded()
            message.value = "Каталог сброшен к стандартному"
        }
    }

    fun refreshPhotosSize() {
        viewModelScope.launch { photosSize.value = photoStorage.photosSizeBytes() }
    }

    /**
     * Диагностический отчёт для поддержки: версия, устройство, объёмы данных.
     * Персональные данные заказчиков в отчёт не включаются.
     */
    fun sendDiagnostics() {
        viewModelScope.launch {
            val orders = orderRepository.getAllOnce()
            val services = catalogRepository.count()
            val profiles = profileRepository.observeAll().first()
            val dbFile = appContext.getDatabasePath("yamaster.db")
            val report = diagnosticsReporter.buildReport(
                ordersTotal = orders.size,
                ordersUnfinished = orders.count {
                    it.status == com.yamaster.manager.domain.model.OrderStatus.NEW ||
                        it.status == com.yamaster.manager.domain.model.OrderStatus.IN_PROGRESS
                },
                servicesCount = services,
                profilesCount = profiles.size,
                photosCount = orders.sumOf { it.photosCount },
                photosSizeBytes = photoStorage.photosSizeBytes(),
                databaseSizeBytes = if (dbFile.exists()) dbFile.length() else 0L
            )
            val file = diagnosticsReporter.writeReport(report)
            fileShare.share(file, "text/plain", "Диагностика Ямастер")
        }
    }

    fun consumeMessage() { message.value = null }
}
