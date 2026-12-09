package com.yamaster.manager.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import com.yamaster.manager.data.local.entities.OrderEntity
import com.yamaster.manager.data.local.entities.WorkItemEntity
import com.yamaster.manager.data.local.entities.WorkPhotoEntity
import kotlinx.coroutines.flow.Flow

/** Позиция работы вместе с её фотографиями. */
data class WorkItemWithPhotos(
    @Embedded val work: WorkItemEntity,
    @Relation(parentColumn = "id", entityColumn = "workItemId", entity = WorkPhotoEntity::class)
    val photos: List<WorkPhotoEntity>
)

/** Заявка со всеми вложенными позициями и фотографиями. */
data class OrderWithRelations(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "orderId", entity = WorkItemEntity::class)
    val items: List<WorkItemWithPhotos>,
    @Relation(parentColumn = "id", entityColumn = "orderId", entity = WorkPhotoEntity::class)
    val photos: List<WorkPhotoEntity>
)

@Dao
interface OrderDao {

    @Transaction
    @Query("SELECT * FROM orders ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<OrderWithRelations>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeById(id: String): Flow<OrderWithRelations?>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getById(id: String): OrderWithRelations?

    @Transaction
    @Query("SELECT * FROM orders WHERE invoiceNumber = :number LIMIT 1")
    suspend fun getByInvoiceNumber(number: String): OrderWithRelations?

    @Transaction
    @Query("SELECT * FROM orders ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<OrderWithRelations>

    @Upsert
    suspend fun upsertOrder(order: OrderEntity)

    @Query("UPDATE orders SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("UPDATE orders SET invoiceNumber = :number, invoiceDate = :date WHERE id = :id")
    suspend fun setInvoice(id: String, number: String, date: Long)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteOrder(id: String)

    @Query("SELECT COUNT(*) FROM orders WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query("SELECT COUNT(*) FROM orders WHERE status IN ('new','in_progress')")
    suspend fun unfinishedCount(): Int
}

@Dao
interface WorkItemDao {

    @Upsert
    suspend fun upsertAll(items: List<WorkItemEntity>)

    @Query("SELECT * FROM work_items WHERE orderId = :orderId")
    suspend fun getByOrder(orderId: String): List<WorkItemEntity>

    @Query("DELETE FROM work_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM work_items WHERE orderId = :orderId")
    suspend fun deleteByOrder(orderId: String)
}

@Dao
interface WorkPhotoDao {

    @Upsert
    suspend fun upsertAll(photos: List<WorkPhotoEntity>)

    @Query("SELECT * FROM work_photos WHERE orderId = :orderId")
    suspend fun getByOrder(orderId: String): List<WorkPhotoEntity>

    @Query("DELETE FROM work_photos WHERE orderId = :orderId")
    suspend fun deleteByOrder(orderId: String)

    @Query("DELETE FROM work_photos WHERE workItemId = :workItemId")
    suspend fun deleteByWorkItem(workItemId: String)
}
