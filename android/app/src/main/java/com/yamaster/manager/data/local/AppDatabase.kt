package com.yamaster.manager.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.yamaster.manager.data.local.dao.OrderDao
import com.yamaster.manager.data.local.dao.ProfileDao
import com.yamaster.manager.data.local.dao.ServiceDao
import com.yamaster.manager.data.local.dao.WorkItemDao
import com.yamaster.manager.data.local.dao.WorkPhotoDao
import com.yamaster.manager.data.local.entities.OrderEntity
import com.yamaster.manager.data.local.entities.ProfileEntity
import com.yamaster.manager.data.local.entities.ServiceEntity
import com.yamaster.manager.data.local.entities.WorkItemEntity
import com.yamaster.manager.data.local.entities.WorkPhotoEntity

/**
 * Локальная база приложения (Room) — единственный источник данных.
 * Приложение полностью работает офлайн; сеть нужна только для будущей синхронизации.
 */
@Database(
    entities = [
        OrderEntity::class,
        WorkItemEntity::class,
        WorkPhotoEntity::class,
        ServiceEntity::class,
        ProfileEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun orderDao(): OrderDao
    abstract fun workItemDao(): WorkItemDao
    abstract fun workPhotoDao(): WorkPhotoDao
    abstract fun serviceDao(): ServiceDao
    abstract fun profileDao(): ProfileDao

    companion object {
        const val NAME = "yamaster.db"
    }
}
