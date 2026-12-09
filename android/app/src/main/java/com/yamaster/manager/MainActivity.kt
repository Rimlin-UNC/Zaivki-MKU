package com.yamaster.manager

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.biometric.BiometricLock
import com.yamaster.manager.core.work.NotificationHelper
import com.yamaster.manager.core.work.ReminderScheduler
import com.yamaster.manager.data.seed.DatabaseSeeder
import com.yamaster.manager.domain.model.UserSettings
import com.yamaster.manager.domain.repository.SettingsRepository
import com.yamaster.manager.presentation.navigation.AppNavGraph
import com.yamaster.manager.presentation.navigation.DeepLinks
import com.yamaster.manager.presentation.navigation.Routes
import com.yamaster.manager.presentation.theme.YamasterTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** ViewModel уровня Activity: настройки темы и первичное наполнение базы. */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val seeder: DatabaseSeeder
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    init {
        // Первичное наполнение каталога услуг и профиля по умолчанию
        viewModelScope.launch { seeder.seedIfNeeded() }
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper(this).createChannels()

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsState()
            YamasterTheme(themeMode = settings.themeMode) {
                AppContent(
                    startDestination = rememberStartDestination(intent),
                    biometricEnabled = settings.biometricEnabled,
                    remindersEnabled = settings.remindersEnabled
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }
}

/** Разбор deep link из ярлыков и QR-кодов. */
@Composable
private fun rememberStartDestination(intent: Intent?): String = remember(intent) {
    val uri = intent?.data?.toString()
    when {
        uri == DeepLinks.NEW_ORDER -> Routes.orderForm()
        uri == DeepLinks.SCAN -> Routes.SCAN
        else -> Routes.ORDERS
    }
}

@Composable
private fun AppContent(
    startDestination: String,
    biometricEnabled: Boolean,
    remindersEnabled: Boolean
) {
    val activity = androidx.compose.ui.platform.LocalContext.current as? FragmentActivity
    var unlocked by remember { mutableStateOf(!biometricEnabled) }

    // Планирование напоминаний при включённой настройке
    LaunchedEffect(remindersEnabled) {
        activity?.let {
            if (remindersEnabled) ReminderScheduler.enable(it) else ReminderScheduler.disable(it)
        }
    }

    // Биометрическая блокировка при старте
    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && activity != null && !unlocked && BiometricLock.isAvailable(activity)) {
            BiometricLock.authenticate(
                activity = activity,
                onSuccess = { unlocked = true },
                onError = { activity.finish() }
            )
        }
    }

    if (unlocked) {
        AppNavGraph(startDestination = startDestination)
    }
}
