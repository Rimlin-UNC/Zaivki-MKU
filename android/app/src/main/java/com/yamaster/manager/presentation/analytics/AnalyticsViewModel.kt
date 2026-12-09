package com.yamaster.manager.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.domain.model.UserSettings
import com.yamaster.manager.domain.repository.SettingsRepository
import com.yamaster.manager.domain.usecase.AnalyticsSummary
import com.yamaster.manager.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val getAnalytics: GetAnalyticsUseCase,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val summary = MutableStateFlow(AnalyticsSummary())

    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val uiState: StateFlow<AnalyticsSummary> = combine(summary, settings) { data, _ -> data }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsSummary())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            summary.value = getAnalytics(monthsBack = 6)
            refreshTick.value = System.currentTimeMillis()
        }
    }
}
