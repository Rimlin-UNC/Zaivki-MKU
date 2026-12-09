package com.yamaster.manager.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Заявка. */
@Entity(
    tableName = "orders",
    indices = [Index("status"), Index("updatedAt"), Index("invoiceNumber")]
)
data class OrderEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val customerFloor: String,
    val notes: String,
    val status: String,
    val mkuOrganization: String?,
    val mkuObjectId: String?,
    val paymentPurpose: String,
    val profileId: String?,
    val invoiceNumber: String?,
    val invoiceDate: Long?,
    val createdAt: Long,
    val updatedAt: Long
)

/** Позиция (работа) внутри заявки. */
@Entity(
    tableName = "work_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId"), Index("position")]
)
data class WorkItemEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val name: String,
    val unit: String,
    val quantity: Double,
    val price: Double,
    val position: Int
)

/** Фотография работы (до 10 штук на позицию). */
@Entity(
    tableName = "work_photos",
    foreignKeys = [
        ForeignKey(
            entity = WorkItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["workItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workItemId"), Index("orderId")]
)
data class WorkPhotoEntity(
    @PrimaryKey val id: String,
    val workItemId: String,
    val orderId: String,
    val path: String,
    val createdAt: Long
)

/** Услуга каталога. */
@Entity(tableName = "services", indices = [Index("category"), Index("name")])
data class ServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    val price: Double,
    val category: String,
    val binding: String
)

/** Профиль исполнителя (реквизиты для счёта). */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val type: String,
    val companyName: String,
    val fullCompanyName: String,
    val inn: String,
    val kpp: String,
    val ogrn: String,
    val ogrnip: String,
    val legalAddress: String,
    val postalAddress: String,
    val bankName: String,
    val bankAddress: String,
    val bik: String,
    val correspondentAccount: String,
    val checkingAccount: String,
    val phone: String,
    val email: String,
    val taxSystem: String,
    val address: String,
    val paymentPurpose: String,
    val isActive: Boolean
)
