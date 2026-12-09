package com.yamaster.manager.data.repository

import com.yamaster.manager.data.local.dao.ServiceDao
import com.yamaster.manager.data.mappers.toDomain
import com.yamaster.manager.data.mappers.toEntity
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val serviceDao: ServiceDao
) : CatalogRepository {

    override fun observeAll(): Flow<List<ServiceItem>> =
        serviceDao.observeAll().map { it.map { entity -> entity.toDomain() } }

    override suspend fun search(query: String): List<ServiceItem> =
        serviceDao.search(query.trim()).map { it.toDomain() }

    override suspend fun add(item: ServiceItem): Result<Unit> = runCatching {
        serviceDao.upsertAll(listOf(item.toEntity()))
    }

    override suspend fun update(item: ServiceItem): Result<Unit> = add(item)

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        serviceDao.delete(id)
    }

    override suspend fun replaceAll(items: List<ServiceItem>, sourceName: String?): Result<Int> =
        runCatching {
            serviceDao.clear()
            serviceDao.upsertAll(items.map { it.toEntity() })
            items.size
        }

    override suspend fun resetToDefaults(): Result<Unit> = runCatching {
        serviceDao.clear()
    }

    override suspend fun count(): Int = serviceDao.count()
}
