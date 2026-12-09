package com.yamaster.manager.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yamaster.manager.data.local.dao.OrderDao
import com.yamaster.manager.data.local.dao.WorkItemDao
import com.yamaster.manager.data.local.dao.WorkPhotoDao
import com.yamaster.manager.data.local.entities.OrderEntity
import com.yamaster.manager.data.local.entities.WorkItemEntity
import com.yamaster.manager.data.local.entities.WorkPhotoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Инструментальные тесты уровня БД (Room на реальном SQLite устройства/эмулятора).
 *
 * Проверяют то, что нельзя проверить на JVM: SQL-запросы, каскадное удаление,
 * индексы и корректность отношений между заявкой, позициями и фотографиями.
 * Запуск: `./gradlew :app:connectedDebugAndroidTest` или workflow «Android instrumented».
 */
@RunWith(AndroidJUnit4::class)
class OrderDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var orderDao: OrderDao
    private lateinit var workItemDao: WorkItemDao
    private lateinit var photoDao: WorkPhotoDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        orderDao = db.orderDao()
        workItemDao = db.workItemDao()
        photoDao = db.workPhotoDao()
    }

    @After
    fun tearDown() = db.close()

    private fun order(
        id: String,
        status: String = "new",
        invoice: String? = null,
        updatedAt: Long = 1L
    ) = OrderEntity(
        id = id,
        customerName = "Иванов Иван",
        customerPhone = "+7 900 111-22-33",
        customerAddress = "ул. Тестовая, 1",
        customerFloor = "2",
        notes = "",
        status = status,
        mkuOrganization = null,
        mkuObjectId = null,
        paymentPurpose = "Возврат займа",
        profileId = "default-ooo",
        invoiceNumber = invoice,
        invoiceDate = invoice?.let { 1_700_000_000_000L },
        createdAt = 1L,
        updatedAt = updatedAt
    )

    private fun item(id: String, orderId: String, position: Int = 0, price: Double = 100.0) =
        WorkItemEntity(
            id = id,
            orderId = orderId,
            name = "Работа $id",
            unit = "шт.",
            quantity = 2.0,
            price = price,
            position = position
        )

    private fun photo(id: String, orderId: String, workItemId: String) = WorkPhotoEntity(
        id = id,
        workItemId = workItemId,
        orderId = orderId,
        path = "/data/user/0/com.yamaster.manager/files/photos/$orderId/$id.jpg",
        createdAt = 1L
    )

    @Test
    fun insertOrderWithItemsAndPhoto_returnsFullRelations() = runBlocking {
        orderDao.upsertOrder(order("o1"))
        workItemDao.upsertAll(listOf(item("i1", "o1", 0), item("i2", "o1", 1)))
        photoDao.upsertAll(listOf(photo("p1", "o1", "i1")))

        val loaded = orderDao.getById("o1")
        assertNotNull(loaded)
        assertEquals("Иванов Иван", loaded!!.order.customerName)
        assertEquals(2, loaded.items.size)
        assertEquals(1, loaded.photos.size)
        // фото привязано именно к позиции i1
        val itemWithPhoto = loaded.items.first { it.work.id == "i1" }
        assertEquals(1, itemWithPhoto.photos.size)
        val itemWithoutPhoto = loaded.items.first { it.work.id == "i2" }
        assertTrue(itemWithoutPhoto.photos.isEmpty())
    }

    @Test
    fun deleteOrder_cascadesToItemsAndPhotos() = runBlocking {
        orderDao.upsertOrder(order("o2"))
        workItemDao.upsertAll(listOf(item("i3", "o2")))
        photoDao.upsertAll(listOf(photo("p2", "o2", "i3")))

        orderDao.deleteOrder("o2")

        assertNull(orderDao.getById("o2"))
        assertTrue(workItemDao.getByOrder("o2").isEmpty())
        assertTrue(photoDao.getByOrder("o2").isEmpty())
    }

    @Test
    fun countByStatus_and_unfinishedCount() = runBlocking {
        orderDao.upsertOrder(order("n1", status = "new"))
        orderDao.upsertOrder(order("n2", status = "new"))
        orderDao.upsertOrder(order("p1", status = "in_progress"))
        orderDao.upsertOrder(order("d1", status = "done", invoice = "0001"))
        orderDao.upsertOrder(order("c1", status = "cancelled"))

        assertEquals(2, orderDao.countByStatus("new"))
        assertEquals(1, orderDao.countByStatus("in_progress"))
        assertEquals(1, orderDao.countByStatus("done"))
        assertEquals(1, orderDao.countByStatus("cancelled"))
        // «незавершённые» = new + in_progress
        assertEquals(3, orderDao.unfinishedCount())
    }

    @Test
    fun updateStatus_and_setInvoice_persist() = runBlocking {
        orderDao.upsertOrder(order("o3"))
        orderDao.updateStatus("o3", "done", 99L)
        orderDao.setInvoice("o3", "0042", 555L)

        val loaded = orderDao.getById("o3")!!
        assertEquals("done", loaded.order.status)
        assertEquals(99L, loaded.order.updatedAt)
        assertEquals("0042", loaded.order.invoiceNumber)
        assertEquals(555L, loaded.order.invoiceDate)
        // поиск по номеру счёта (используется QR-сканером)
        assertEquals("o3", orderDao.getByInvoiceNumber("0042")?.order?.id)
        assertNull(orderDao.getByInvoiceNumber("9999"))
    }

    @Test
    fun observeAll_emitsSortedByUpdatedAtDesc() = runBlocking {
        orderDao.upsertOrder(order("old", updatedAt = 100L))
        orderDao.upsertOrder(order("new", updatedAt = 300L))
        orderDao.upsertOrder(order("mid", updatedAt = 200L))

        val list = orderDao.observeAll().first()
        assertEquals(listOf("new", "mid", "old"), list.map { it.order.id })
    }

    @Test
    fun upsertReplacesExistingOrder() = runBlocking {
        orderDao.upsertOrder(order("o4"))
        orderDao.upsertOrder(order("o4", status = "done", invoice = "0007"))

        val loaded = orderDao.getById("o4")!!
        assertEquals("done", loaded.order.status)
        assertEquals("0007", loaded.order.invoiceNumber)
        assertEquals(1, orderDao.observeAll().first().size)
    }

    @Test
    fun deleteByWorkItem_removesOnlyItsPhotos() = runBlocking {
        orderDao.upsertOrder(order("o5"))
        workItemDao.upsertAll(listOf(item("i4", "o5"), item("i5", "o5")))
        photoDao.upsertAll(listOf(photo("p3", "o5", "i4"), photo("p4", "o5", "i5")))

        photoDao.deleteByWorkItem("i4")

        val loaded = orderDao.getById("o5")!!
        assertEquals(1, loaded.photos.size)
        assertEquals("i5", loaded.photos.first().workItemId)
    }
}
