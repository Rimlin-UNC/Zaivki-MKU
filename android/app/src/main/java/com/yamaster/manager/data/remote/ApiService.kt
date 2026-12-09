package com.yamaster.manager.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Задел под будущий серверный API (синхронизация заявок, каталога и профилей).
 *
 * Сейчас приложение работает полностью офлайн: все данные хранятся в Room.
 * Когда появится бэкенд, достаточно реализовать этот интерфейс
 * и добавить вызовы в SyncWorker — бизнес-логика и UI не изменятся.
 */
interface ApiService {

    /** Получить заявки, изменённые после указанной даты. */
    @GET("orders")
    suspend fun getOrders(): List<OrderDto>

    /** Отправить заявки на сервер (пакетная синхронизация). */
    @POST("orders/sync")
    suspend fun syncOrders(@Body orders: List<OrderDto>): SyncResultDto

    /** Актуальный каталог услуг. */
    @GET("services")
    suspend fun getServices(): List<ServiceDto>
}

/** DTO заявки для обмена с сервером. */
data class OrderDto(
    val id: String,
    val customerName: String,
    val customerPhone: String?,
    val customerAddress: String?,
    val status: String,
    val total: Double,
    val updatedAt: Long
)

data class ServiceDto(
    val id: String,
    val name: String,
    val unit: String,
    val price: Double,
    val category: String
)

data class SyncResultDto(val accepted: Int, val rejected: Int)
