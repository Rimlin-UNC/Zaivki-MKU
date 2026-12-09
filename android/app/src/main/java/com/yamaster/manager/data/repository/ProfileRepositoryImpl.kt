package com.yamaster.manager.data.repository

import com.yamaster.manager.data.local.dao.ProfileDao
import com.yamaster.manager.data.mappers.toDomain
import com.yamaster.manager.data.mappers.toEntity
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val profileDao: ProfileDao
) : ProfileRepository {

    override fun observeAll(): Flow<List<CompanyProfile>> =
        profileDao.observeAll().map { it.map { entity -> entity.toDomain() } }

    override fun observeActive(): Flow<CompanyProfile?> =
        profileDao.observeActive().map { it?.toDomain() }

    override suspend fun getActive(): CompanyProfile? = profileDao.getActive()?.toDomain()

    override suspend fun save(profile: CompanyProfile): Result<Unit> = runCatching {
        val entity = profile.toEntity()
        profileDao.upsert(entity)
        // Первый профиль или явно помеченный — делаем активным
        if (profile.isActive || profileDao.count() == 1) {
            profileDao.deactivateAll()
            profileDao.activate(entity.id)
        }
    }

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        profileDao.delete(id)
        // Если удалили активный профиль — активируем первый из оставшихся
        if (profileDao.getActive() == null) {
            val remaining = profileDao.getAllOnce()
            if (remaining.isNotEmpty()) {
                profileDao.deactivateAll()
                profileDao.activate(remaining.first().id)
            }
        }
    }

    override suspend fun setActive(id: String): Result<Unit> = runCatching {
        profileDao.deactivateAll()
        profileDao.activate(id)
    }
}
