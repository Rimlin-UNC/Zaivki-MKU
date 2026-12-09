package com.yamaster.manager.presentation.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.BuildConfig
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.ThemeMode
import com.yamaster.manager.presentation.components.AppCard
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTopBar
import com.yamaster.manager.presentation.components.PrimaryButton
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.navigation.AppTab
import com.yamaster.manager.presentation.theme.AppIcons

/** Экран настроек приложения. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenTab: (AppTab) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationsGranted = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.setReminders(true)
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) viewModel.restoreBackup(uri) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = { AppTopBar(title = "Настройки", onBack = onBack) },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Оформление ----------
            AppCard {
                SectionTitle(text = "Оформление", icon = AppIcons.Palette)
                AppDropdown(
                    items = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
                    selected = state.settings.themeMode,
                    onSelect = viewModel::setTheme,
                    itemLabel = {
                        when (it) {
                            ThemeMode.SYSTEM -> "Как в системе"
                            ThemeMode.LIGHT -> "Светлая"
                            ThemeMode.DARK -> "Тёмная"
                        }
                    },
                    label = "Тема",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    AppDropdown(
                        items = listOf("₽", "$", "€"),
                        selected = state.settings.currencySymbol,
                        onSelect = viewModel::setCurrency,
                        itemLabel = { it },
                        label = "Валюта",
                        modifier = Modifier.weight(1f)
                    )
                    AppDropdown(
                        items = listOf("dd.MM.yyyy", "dd.MM.yy", "yyyy-MM-dd", "dd MMMM yyyy"),
                        selected = state.settings.datePattern,
                        onSelect = viewModel::setDatePattern,
                        itemLabel = { it },
                        label = "Формат даты",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---------- Поведение ----------
            AppCard {
                SectionTitle(text = "Поведение", icon = AppIcons.Vibration)
                SwitchRow(
                    title = "Вибрация при нажатиях",
                    icon = AppIcons.Vibration,
                    checked = state.settings.hapticEnabled,
                    onCheckedChange = viewModel::setHaptic
                )
                SwitchRow(
                    title = "Вход по отпечатку / лицу",
                    icon = AppIcons.Fingerprint,
                    checked = state.settings.biometricEnabled,
                    onCheckedChange = viewModel::setBiometric
                )
                SwitchRow(
                    title = "Напоминания о заявках",
                    icon = Icons.Default.Notifications,
                    checked = state.settings.remindersEnabled && notificationsGranted,
                    onCheckedChange = { enabled ->
                        if (enabled && !notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setReminders(enabled)
                        }
                    }
                )
            }

            // ---------- Данные ----------
            AppCard {
                SectionTitle(text = "Резервное копирование", icon = AppIcons.Backup)
                Text(
                    text = "Последняя копия: " +
                        (state.settings.lastBackupAt?.let { Formatters.dateTime(it) } ?: "не создавалась"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Фото на устройстве: ${state.photosSizeBytes / 1024} КБ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    PrimaryButton(
                        text = "Экспорт",
                        onClick = viewModel::exportBackup,
                        icon = AppIcons.Backup,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { restoreLauncher.launch("application/json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Restore, contentDescription = null)
                        Text("Импорт", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                OutlinedButton(
                    onClick = viewModel::resetCatalog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) { Text("Сбросить каталог к стандартному") }
            }

            // ---------- Поддержка ----------
            AppCard {
                SectionTitle(text = "Поддержка", icon = AppIcons.Support)
                Text(
                    text = "Отчёт содержит версию, модель устройства и объёмы данных. " +
                        "Персональные данные заказчиков в отчёт не попадают.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = viewModel::sendDiagnostics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) { Text("Сформировать отчёт для поддержки") }
                Text(
                    text = "Поддержка: support@yamaster.ru · Ответ в течение 1 рабочего дня",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // ---------- О приложении ----------
            AppCard {
                SectionTitle(text = "О приложении", icon = AppIcons.DarkMode)
                Text("Ямастер · Управление заявками", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Версия ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " +
                        "офлайн-хранение данных · Android 11+",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Сборка: ${BuildConfig.BUILD_TIMESTAMP}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
        )
    }
}
