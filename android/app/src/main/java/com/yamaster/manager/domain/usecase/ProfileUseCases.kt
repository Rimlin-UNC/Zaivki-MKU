package com.yamaster.manager.domain.usecase

import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.ProfileType
import com.yamaster.manager.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveProfilesUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    operator fun invoke(): Flow<List<CompanyProfile>> = repository.observeAll()
}

class ObserveActiveProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    operator fun invoke(): Flow<CompanyProfile?> = repository.observeActive()
}

class SaveProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(profile: CompanyProfile): Result<Unit> = runCatching {
        require(profile.companyName.isNotBlank()) { "Укажите наименование или ФИО" }
        if (profile.type == ProfileType.OOO) {
            require(profile.inn.length == 10 || profile.inn.isBlank()) { "ИНН ООО — 10 цифр" }
        }
        if (profile.type == ProfileType.IP || profile.type == ProfileType.FL) {
            require(profile.inn.length == 12 || profile.inn.isBlank()) { "ИНН ИП/физлица — 12 цифр" }
        }
        repository.save(profile).getOrThrow()
    }
}

class DeleteProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.delete(id)
}

class SetActiveProfileUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.setActive(id)
}
