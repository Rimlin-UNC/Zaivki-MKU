package com.yamaster.manager.presentation.orders

import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.WorkItem
import com.yamaster.manager.domain.repository.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты логики списка заявок: поиск, фильтр по статусу, сортировка, счётчики.
 * Чистые функции — без корутин, моков и Android, поэтому детерминированы.
 */
class OrdersQueryTest {

    private fun order(
        id: String,
        name: String = "Заказчик",
        address: String = "адрес",
        phone: String = "+7 900 000-00-00",
        status: OrderStatus = OrderStatus.NEW,
        invoice: String? = null,
        updatedAt: Long = 0L,
        items: List<WorkItem> = emptyList()
    ) = Order(
        id = id,
        customerName = name,
        customerAddress = address,
        customerPhone = phone,
        status = status,
        invoiceNumber = invoice,
        updatedAt = updatedAt,
        items = items
    )

    private fun work(name: String, price: Double, qty: Double = 1.0) =
        WorkItem(id = name.hashCode().toString(), name = name, quantity = qty, price = price)

    private val sample = listOf(
        order("by-name", name = "Иванов Иван", updatedAt = 100L, items = listOf(work("Замок", 1000.0))),
        order("by-address", address = "ул. Ленина, 5", updatedAt = 300L, items = listOf(work("Монтаж", 900.0))),
        order("by-phone", phone = "+7 921 555-44-33", updatedAt = 200L, items = listOf(work("Смеситель", 250.0, 2.0))),
        order("by-invoice", invoice = "0042", status = OrderStatus.DONE, updatedAt = 400L),
        order("other", name = "Петров", address = "иной адрес", status = OrderStatus.IN_PROGRESS, updatedAt = 500L)
    )

    @Test
    fun `blank query matches everything`() {
        assertTrue(sample.all { OrdersQuery.matches(it, "") })
        assertTrue(sample.all { OrdersQuery.matches(it, "   ") })
    }

    @Test
    fun `search by name is case insensitive`() {
        assertEquals(listOf("by-name"), sample.filter { OrdersQuery.matches(it, "иванов") }.map { it.id })
        assertEquals(listOf("by-name"), sample.filter { OrdersQuery.matches(it, "ИВАН") }.map { it.id })
    }

    @Test
    fun `search finds address phone invoice and work names`() {
        assertEquals(listOf("by-address"), sample.filter { OrdersQuery.matches(it, "ленина") }.map { it.id })
        assertEquals(listOf("by-phone"), sample.filter { OrdersQuery.matches(it, "921") }.map { it.id })
        assertEquals(listOf("by-invoice"), sample.filter { OrdersQuery.matches(it, "0042") }.map { it.id })
        // в заявке by-phone работа называется «Смеситель» — проверяем поиск по корню слова
        assertEquals(listOf("by-phone"), sample.filter { OrdersQuery.matches(it, "смесител") }.map { it.id })
    }

    @Test
    fun `search trims surrounding spaces`() {
        assertEquals(listOf("by-invoice"), sample.filter { OrdersQuery.matches(it, "  0042  ") }.map { it.id })
    }

    @Test
    fun `search does not match unrelated text`() {
        assertFalse(OrdersQuery.matches(sample.first(), "нет-такого"))
    }

    @Test
    fun `counts are grouped by status and independent of filter`() {
        val counts = OrdersQuery.counts(sample)
        // NEW: by-name, by-address, by-phone
        assertEquals(3, counts[OrderStatus.NEW])
        assertEquals(1, counts[OrderStatus.DONE])
        assertEquals(1, counts[OrderStatus.IN_PROGRESS])
        assertEquals(null, counts[OrderStatus.CANCELLED])
        assertEquals(5, counts.values.sum())
    }

    @Test
    fun `status filter narrows list`() {
        assertEquals(
            listOf("by-invoice"),
            OrdersQuery.applyFilter(sample, OrderStatus.DONE.key).map { it.id }
        )
        assertEquals(5, OrdersQuery.applyFilter(sample, OrdersQuery.FILTER_ALL).size)
        // неизвестный ключ не должен «протекать» как фильтр «всё»
        assertEquals(0, OrdersQuery.applyFilter(sample, "unknown").size)
    }

    @Test
    fun `sorting by date and sum in both directions`() {
        assertEquals(
            listOf("other", "by-invoice", "by-address", "by-phone", "by-name"),
            OrdersQuery.sort(sample, SortOrder.DATE_DESC).map { it.id }
        )
        assertEquals(
            listOf("by-name", "by-phone", "by-address", "by-invoice", "other"),
            OrdersQuery.sort(sample, SortOrder.DATE_ASC).map { it.id }
        )
        // суммы: Замок 1000, Смеситель 500, Монтаж 900, у остальных 0
        val sums = OrdersQuery.sort(sample, SortOrder.SUM_DESC).map { it.id to it.total }
        assertEquals("by-name", sums.first().first)
        assertEquals(1000.0, sums.first().second, 0.001)
        val sumsAsc = OrdersQuery.sort(sample, SortOrder.SUM_ASC).map { it.total }
        assertEquals(sumsAsc, sumsAsc.sorted())
    }

    @Test
    fun `sort by status puts cancelled and new first`() {
        val mixed = listOf(
            order("done", status = OrderStatus.DONE),
            order("new", status = OrderStatus.NEW),
            order("cancelled", status = OrderStatus.CANCELLED),
            order("progress", status = OrderStatus.IN_PROGRESS)
        )
        val ids = OrdersQuery.sort(mixed, SortOrder.STATUS).map { it.id }
        // исходный порядок enum: NEW, IN_PROGRESS, DONE, CANCELLED; список переворачивается
        assertEquals(listOf("cancelled", "done", "progress", "new"), ids)
    }

    @Test
    fun `pipeline combines filter search and sort`() {
        val result = OrdersQuery.apply(
            orders = sample,
            query = "иван",
            statusFilter = OrderStatus.NEW.key,
            sortOrder = SortOrder.DATE_DESC
        )
        assertEquals(listOf("by-name"), result.map { it.id })

        val none = OrdersQuery.apply(sample, "иван", OrderStatus.DONE.key, SortOrder.DATE_DESC)
        assertTrue(none.isEmpty())
    }

    @Test
    fun `empty source yields empty result`() {
        assertTrue(OrdersQuery.apply(emptyList(), "x", OrdersQuery.FILTER_ALL, SortOrder.DATE_DESC).isEmpty())
        assertTrue(OrdersQuery.counts(emptyList()).isEmpty())
    }
}
