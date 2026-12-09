package com.yamaster.manager.data.mappers

import com.yamaster.manager.data.local.dao.OrderWithRelations
import com.yamaster.manager.data.local.dao.WorkItemWithPhotos
import com.yamaster.manager.data.local.entities.OrderEntity
import com.yamaster.manager.data.local.entities.WorkItemEntity
import com.yamaster.manager.data.local.entities.WorkPhotoEntity
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Тесты маппинга Entity ⇄ Domain.
 *
 * Слой данных — самое частое место регресса: если маппер теряет поле,
 * пользователь видит «пустое» значение в PDF и CSV. Тесты дешёвые (JVM, без Android).
 */
class MappersTest {

    private fun orderEntity(
        status: String = "new",
        mku: String? = null,
        invoice: String? = null
    ) = OrderEntity(
        id = "order-1",
        customerName = "Иванов Иван Иванович",
        customerPhone = "+7 900 111-22-33",
        customerAddress = "ул. Тестовая, 1",
        customerFloor = "3",
        notes = "домофон 123",
        status = status,
        mkuOrganization = mku,
        mkuObjectId = "us-1",
        paymentPurpose = "Возврат займа",
        profileId = "default-ooo",
        invoiceNumber = invoice,
        invoiceDate = if (invoice != null) 1_700_000_000_000L else null,
        createdAt = 1_700_000_000_000L,
        updatedAt = 1_700_000_100_000L
    )

    private fun itemEntity(id: String, position: Int) = WorkItemEntity(
        id = id,
        orderId = "order-1",
        name = "Работа $id",
        unit = "шт.",
        quantity = 2.0,
        price = 1500.0,
        position = position
    )

    private fun photoEntity(id: String, itemId: String) = WorkPhotoEntity(
        id = id,
        workItemId = itemId,
        orderId = "order-1",
        path = "/data/photos/$id.jpg",
        createdAt = 1_700_000_050_000L
    )

    @Test
    fun `entity maps to domain keeping all fields`() {
        val entity = OrderWithRelations(
            order = orderEntity(status = "done", mku = "us", invoice = "0007"),
            items = listOf(
                WorkItemWithPhotos(itemEntity("b", position = 2), emptyList()),
                WorkItemWithPhotos(itemEntity("a", position = 1), listOf(photoEntity("p1", "a")))
            ),
            photos = listOf(photoEntity("p1", "a"))
        )

        val order = entity.toDomain()

        assertEquals("order-1", order.id)
        assertEquals("Иванов Иван Иванович", order.customerName)
        assertEquals(OrderStatus.DONE, order.status)
        assertEquals(MkuOrganization.US, order.mkuOrganization)
        assertEquals("0007", order.invoiceNumber)
        assertEquals("0007", order.displayNumber)
        // позиции отсортированы по position, а не по порядку в списке
        assertEquals(listOf("a", "b"), order.items.map { it.id })
        assertEquals(1, order.items.first().photos.size)
        assertEquals(6000.0, order.total, 0.001)
        assertEquals(2, order.itemsCount)
    }

    @Test
    fun `unknown status falls back to NEW`() {
        val order = OrderWithRelations(orderEntity(status = "unknown_status"), emptyList(), emptyList()).toDomain()
        assertEquals(OrderStatus.NEW, order.status)
    }

    @Test
    fun `missing mku organization maps to null`() {
        val order = OrderWithRelations(orderEntity(mku = null), emptyList(), emptyList()).toDomain()
        assertNull(order.mkuOrganization)
    }

    @Test
    fun `round trip domain to entity and back`() {
        val domain = Order(
            id = "order-2",
            customerName = "Петров",
            customerPhone = "+7 900 000-00-00",
            customerAddress = "адрес",
            customerFloor = "1",
            notes = "примечание",
            status = OrderStatus.IN_PROGRESS,
            mkuOrganization = MkuOrganization.UZNT,
            mkuObjectId = "uznt-2",
            paymentPurpose = "Оплата работ",
            profileId = "default-ooo",
            createdAt = 100L,
            updatedAt = 200L
        )

        val entity = domain.toEntity()
        assertEquals(domain.id, entity.id)
        assertEquals("in_progress", entity.status)
        assertEquals("uznt", entity.mkuOrganization)
        assertEquals(domain.paymentPurpose, entity.paymentPurpose)

        val back = OrderWithRelations(entity, emptyList(), emptyList()).toDomain()
        assertEquals(domain.customerName, back.customerName)
        assertEquals(domain.status, back.status)
        assertEquals(domain.mkuObjectId, back.mkuObjectId)
    }

    @Test
    fun `cancelled order has no invoice number`() {
        val cancelled = Order(
            id = "order-3",
            status = OrderStatus.CANCELLED,
            invoiceNumber = null,
            invoiceDate = null
        )
        val entity = cancelled.toEntity()
        assertNull(entity.invoiceNumber)
        assertNull(entity.invoiceDate)
    }

    @Test
    fun `no invoice means display number from id prefix`() {
        val withoutInvoice = OrderEntity(
            id = "abcdef12-3456-7890",
            customerName = "",
            customerPhone = "",
            customerAddress = "",
            customerFloor = "",
            notes = "",
            status = "new",
            mkuOrganization = null,
            mkuObjectId = null,
            paymentPurpose = "",
            profileId = null,
            invoiceNumber = null,
            invoiceDate = null,
            createdAt = 0L,
            updatedAt = 0L
        )
        val mapped = OrderWithRelations(withoutInvoice, emptyList(), emptyList()).toDomain()
        assertEquals("ABCDEF12", mapped.displayNumber)
    }

}
