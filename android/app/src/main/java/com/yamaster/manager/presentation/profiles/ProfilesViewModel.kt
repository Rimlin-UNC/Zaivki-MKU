package com.yamaster.manager.presentation.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.util.HapticHelper
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.usecase.DeleteProfileUseCase
import com.yamaster.manager.domain.usecase.ObserveProfilesUseCase
import com.yamaster.manager.domain.usecase.SaveProfileUseCase
import com.yamaster.manager.domain.usecase.SetActiveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProfilesUiState(
    val profiles: List<CompanyProfile> = emptyList(),
    val editing: CompanyProfile? = null,
    val message: String? = null
)

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    observeProfiles: ObserveProfilesUseCase,
    private val saveProfile: SaveProfileUseCase,
    private val deleteProfile: DeleteProfileUseCase,
    private val setActiveProfile: SetActiveProfileUseCase,
    private val hapticHelper: HapticHelper
) : ViewModel() {

    private val editing = MutableStateFlow<CompanyProfile?>(null)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfilesUiState> = kotlinx.coroutines.flow.combine(
        observeProfiles(),
        editing,
        message
    ) { profiles, edit, msg ->
        ProfilesUiState(profiles = profiles, editing = edit, message = msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfilesUiState())

    fun startEditing(profile: CompanyProfile?) { editing.value = profile }

    fun newProfile(): CompanyProfile = CompanyProfile(id = UUID.randomUUID().toString())

    fun save(profile: CompanyProfile) {
        viewModelScope.launch {
            saveProfile(profile)
                .onSuccess {
                    hapticHelper.tick()
                    editing.value = null
                    message.value = "Профиль сохранён"
                }
                .onFailure { error -> message.value = error.message ?: "Ошибка сохранения" }
        }
    }

    fun delete(profile: CompanyProfile) {
        viewModelScope.launch {
            deleteProfile(profile.id)
                .onSuccess { message.value = "Профиль удалён" }
                .onFailure { error -> message.value = error.message ?: "Ошибка удаления" }
        }
    }

    fun setActive(profile: CompanyProfile) {
        viewModelScope.launch {
            setActiveProfile(profile.id)
            hapticHelper.tick()
            message.value = "Активный профиль: ${profile.displayName}"
        }
    }

    fun consumeMessage() { message.value = null }
}
