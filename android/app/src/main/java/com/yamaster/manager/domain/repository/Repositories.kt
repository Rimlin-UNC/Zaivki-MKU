package com.yamaster.manager.domain.repository

import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.MkuObject
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.model.ThemeMode
import com.yamaster.manager.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

/** Сортировка списка заявок. */
enum class SortOrder(val title: String) {
    DATE_DESC("Сначала новые"),
    DATE_ASC("Сначала старые"),
    SUM_DESC("По сумме ↓"),
    SUM_ASC("По сумме ↑"),
    STATUS("По статусу")
}

/** Репозиторий заявок. */
interface OrderRepository {
    fun observeAll(): Flow<List<Order>>
    fun observeById(id: String): Flow<Order?>
    suspend fun getById(id: String): Order?
    suspend fun getByInvoiceNumber(number: String): Order?
    suspend fun save(order: Order): Result<String>
    suspend fun delete(id: String): Result<Unit>
    suspend fun updateStatus(id: String, status: OrderStatus): Result<Unit>
    suspend fun nextInvoiceNumber(): String
    suspend fun countByStatus(status: OrderStatus): Int
    suspend fun getAllOnce(): List<Order>
    suspend fun unfinishedCount(): Int
}

/** Репозиторий каталога услуг. */
interface CatalogRepository {
    fun observeAll(): Flow<List<ServiceItem>>
    suspend fun search(query: String): List<ServiceItem>
    suspend fun add(item: ServiceItem): Result<Unit>
    suspend fun update(item: ServiceItem): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
    suspend fun replaceAll(items: List<ServiceItem>, sourceName: String?): Result<Int>
    suspend fun resetToDefaults(): Result<Unit>
    suspend fun count(): Int
}

/** Репозиторий профилей исполнителя. */
interface ProfileRepository {
    fun observeAll(): Flow<List<CompanyProfile>>
    fun observeActive(): Flow<CompanyProfile?>
    suspend fun getActive(): CompanyProfile?
    suspend fun save(profile: CompanyProfile): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
    suspend fun setActive(id: String): Result<Unit>
}

/** Справочник объектов МКУ (статичные данные из assets). */
interface MkuRepository {
    suspend fun objects(org: MkuOrganization? = null): List<MkuObject>
    suspend fun findById(id: String): MkuObject?
}

/** Настройки приложения (DataStore). */
interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCurrency(symbol: String)
    suspend fun setDatePattern(pattern: String)
    suspend fun setHaptic(enabled: Boolean)
    suspend fun setBiometric(enabled: Boolean)
    suspend fun setReminders(enabled: Boolean)
    suspend fun markBackupDone(time: Long)
}
