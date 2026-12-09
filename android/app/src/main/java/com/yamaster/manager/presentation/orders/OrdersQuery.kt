package com.yamaster.manager.presentation.orders

import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.repository.SortOrder

/**
 * Чистая логика списка заявок: поиск, фильтр по статусу, сортировка, счётчики.
 *
 * Вынесена из `OrdersViewModel`, чтобы проверяться обычными JVM-тестами
 * (`OrdersQueryTest`) без корутин, моков и Android. ViewModel только связывает
 * потоки данных и вызывает эти функции.
 */
object OrdersQuery {

    const val FILTER_ALL = "all"

    /** Поиск по ФИО, адресу, телефону, номеру счёта и наименованиям работ. */
    fun matches(order: Order, query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        return order.customerName.lowercase().contains(q) ||
            order.customerAddress.lowercase().contains(q) ||
            order.customerPhone.lowercase().contains(q) ||
            order.invoiceNumber?.lowercase()?.contains(q) == true ||
            order.items.any { it.name.lowercase().contains(q) }
    }

    /** Количество заявок по каждому статусу (не зависит от активного фильтра). */
    fun counts(orders: List<Order>): Map<OrderStatus, Int> =
        orders.groupingBy { it.status }.eachCount()

    fun sort(orders: List<Order>, sort: SortOrder): List<Order> = when (sort) {
        SortOrder.DATE_DESC -> orders.sortedByDescending { it.updatedAt }
        SortOrder.DATE_ASC -> orders.sortedBy { it.updatedAt }
        SortOrder.SUM_DESC -> orders.sortedByDescending { it.total }
        SortOrder.SUM_ASC -> orders.sortedBy { it.total }
        SortOrder.STATUS -> orders.sortedWith(compareBy({ it.status.ordinal }, { it.updatedAt })).reversed()
    }

    fun applyFilter(orders: List<Order>, statusFilter: String): List<Order> =
        if (statusFilter == FILTER_ALL) orders
        else orders.filter { it.status.key == statusFilter }

    /** Полный конвейер экрана: фильтр → поиск → сортировка. */
    fun apply(
        orders: List<Order>,
        query: String,
        statusFilter: String,
        sortOrder: SortOrder
    ): List<Order> = sort(
        applyFilter(orders, statusFilter).filter { matches(it, query) },
        sortOrder
    )
}
