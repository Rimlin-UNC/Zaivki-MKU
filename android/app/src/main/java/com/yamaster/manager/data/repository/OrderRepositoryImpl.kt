package com.yamaster.manager.data.repository

import androidx.room.withTransaction
import com.yamaster.manager.data.local.AppDatabase
import com.yamaster.manager.data.local.PhotoStorage
import com.yamaster.manager.data.local.dao.OrderDao
import com.yamaster.manager.data.local.dao.WorkItemDao
import com.yamaster.manager.data.local.dao.WorkPhotoDao
import com.yamaster.manager.data.mappers.toDomain
import com.yamaster.manager.data.mappers.toEntity
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Реализация репозитория заявок на базе Room + файлового хранилища фото. */
@Singleton
class OrderRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val orderDao: OrderDao,
    private val workItemDao: WorkItemDao,
    private val photoDao: WorkPhotoDao,
    private val photoStorage: PhotoStorage
) : OrderRepository {

    override fun observeAll(): Flow<List<Order>> =
        orderDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: String): Flow<Order?> =
        orderDao.observeById(id).map { it?.toDomain() }

    override suspend fun getById(id: String): Order? =
        runCatching { orderDao.getById(id)?.toDomain() }.getOrNull()

    override suspend fun getByInvoiceNumber(number: String): Order? =
        runCatching { orderDao.getByInvoiceNumber(number)?.toDomain() }.getOrNull()

    override suspend fun save(order: Order): Result<String> = runCatching {
        database.withTransaction {
            orderDao.upsertOrder(order.toEntity())

            // В базу попадают только заполненные позиции
            val validItems = order.items.filter { it.isValid }
            val keepIds = validItems.map { it.id }.toSet()
            workItemDao.getByOrder(order.id)
                .filter { it.id !in keepIds }
                .forEach { workItemDao.deleteById(it.id) }

            workItemDao.upsertAll(
                validItems.mapIndexed { index, item -> item.toEntity(order.id, index) }
            )

            // Фотографии перезаписываем полностью — так проще поддерживать порядок
            val photos = validItems.flatMap { it.photos }.ifEmpty { order.photos }
            photoDao.deleteByOrder(order.id)
            if (photos.isNotEmpty()) {
                photoDao.upsertAll(photos.map { it.toEntity(order.id) })
            }
        }
        order.id
    }

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        photoStorage.deleteOrderPhotos(id)
        orderDao.deleteOrder(id) // позиции и фото удалятся каскадом
    }

    override suspend fun updateStatus(id: String, status: OrderStatus): Result<Unit> = runCatching {
        orderDao.updateStatus(id, status.key, System.currentTimeMillis())
    }

    /** Номер счёта: порядковый номер среди выполненных заявок (0001, 0002, ...). */
    override suspend fun nextInvoiceNumber(): String {
        val done = orderDao.countByStatus(OrderStatus.DONE.key)
        return (done + 1).toString().padStart(4, '0')
    }

    override suspend fun countByStatus(status: OrderStatus): Int =
        orderDao.countByStatus(status.key)

    override suspend fun getAllOnce(): List<Order> =
        orderDao.getAllOnce().map { it.toDomain() }

    override suspend fun unfinishedCount(): Int = orderDao.unfinishedCount()
}
