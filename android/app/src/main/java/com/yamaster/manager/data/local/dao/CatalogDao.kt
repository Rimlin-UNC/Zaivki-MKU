package com.yamaster.manager.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.yamaster.manager.data.local.entities.ServiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceDao {

    @Query("SELECT * FROM services ORDER BY category, name")
    fun observeAll(): Flow<List<ServiceEntity>>

    @Query(
        "SELECT * FROM services WHERE name LIKE '%' || :query || '%' " +
            "OR category LIKE '%' || :query || '%' ORDER BY name LIMIT 50"
    )
    suspend fun search(query: String): List<ServiceEntity>

    @Query("SELECT * FROM services WHERE binding = :binding ORDER BY name")
    fun observeByBinding(binding: String): Flow<List<ServiceEntity>>

    @Upsert
    suspend fun upsertAll(items: List<ServiceEntity>)

    @Query("DELETE FROM services WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM services")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM services")
    suspend fun count(): Int
}
