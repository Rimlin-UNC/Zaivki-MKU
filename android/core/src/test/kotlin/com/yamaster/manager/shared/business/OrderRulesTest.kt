package com.yamaster.manager.shared.business

import com.yamaster.manager.shared.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тесты бизнес-правил заявки: сумма, валидация, нумерация счетов. */
class OrderRulesTest {

    private val lines = listOf(
        WorkLine(name = "Замена замка", unit = "шт.", quantity = 2.0, price = 1000.0),
        WorkLine(name = "", quantity = 1.0, price = 500.0), // пустая строка не участвует
        WorkLine(name = "Монтаж", unit = "м", quantity = 1.5, price = 200.0)
    )

    @Test
    fun `total counts only valid lines`() {
        assertEquals(2300.0, OrderRules.total(lines), 0.001)
    }

    @Test
    fun `validation passes for complete order`() {
        val result = OrderRules.validate(lines, "Иванов Иван", hasMkuObject = false, hasMkuOrganization = false)
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `validation reports all problems at once`() {
        // Объект МКУ выбран, организация — нет, работ нет, заказчик пуст.
        val result = OrderRules.validate(emptyList(), "", hasMkuObject = true, hasMkuOrganization = false)
        assertFalse(result.isValid)
        // «Укажите имя заказчика» здесь не применяется: заявка оформляется на объект МКУ
        assertEquals("ожидались две ошибки: ${result.errors}", 2, result.errors.size)
        assertTrue("${result.errors}", result.errors.any { it.contains("организацию МКУ") })
        assertTrue("${result.errors}", result.errors.any { it.contains("хотя бы одну работу") })
    }

    @Test
    fun `validation requires customer name for non-mku order`() {
        val result = OrderRules.validate(lines, "", hasMkuObject = false, hasMkuOrganization = false)
        assertFalse(result.isValid)
        assertEquals("${result.errors}", 1, result.errors.size)
        assertTrue(result.errors.first().contains("заказчика"))
    }

    @Test
    fun `validation rejects negative price and zero quantity`() {
        val bad = listOf(
            WorkLine(name = "Работа", quantity = 1.0, price = -10.0),
            WorkLine(name = "Работа 2", quantity = 0.0, price = 100.0)
        )
        val result = OrderRules.validate(bad, "Заказчик", false, false)
        assertFalse(result.isValid)
        assertEquals(2, result.errors.size)
    }

    @Test
    fun `invoice numbering starts with 0001 and pads four digits`() {
        assertEquals("0001", InvoiceNumbering.next(0))
        assertEquals("0002", InvoiceNumbering.next(1))
        assertEquals("0042", InvoiceNumbering.next(41))
        assertEquals("1234", InvoiceNumbering.next(1233))
        assertEquals("0001", InvoiceNumbering.next(-5))
    }

    @Test
    fun `invoice number format validation`() {
        assertTrue(InvoiceNumbering.isValid("0001"))
        assertTrue(InvoiceNumbering.isValid("12345"))
        assertFalse(InvoiceNumbering.isValid("12"))
        assertFalse(InvoiceNumbering.isValid("ab12"))
    }

    @Test
    fun `vat split for 20 percent`() {
        val split = Vat.split(1200.0, 20.0)
        assertEquals(1000.0, split.net, 0.001)
        assertEquals(200.0, split.vat, 0.001)
        assertEquals(1200.0, split.gross, 0.001)
    }

    @Test
    fun `vat is not applied for usn`() {
        val split = Vat.split(1200.0, 0.0)
        assertEquals(1200.0, split.net, 0.001)
        assertEquals(0.0, split.vat, 0.001)
    }

    @Test
    fun `inn checksum accepts known valid values`() {
        assertTrue(InnChecksum.isValid("7707083893")) // ПАО Сбербанк
        assertTrue(InnChecksum.isValid("500100732259"))
        assertFalse(InnChecksum.isValid("7707083894"))
        assertFalse(InnChecksum.isValid("12345"))
        assertFalse(InnChecksum.isValid("12345678901234"))
    }

    @Test
    fun `csv escapes separators quotes and keeps BOM`() {
        val csv = CsvBuilder.build(
            header = listOf("Номер", "Примечание"),
            rows = listOf(listOf("0001", "Замок; дверь \"входная\""))
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Номер\";\"Примечание\""))
        assertTrue(csv.contains("\"0001\";\"Замок; дверь \"\"входная\"\"\""))
    }

    @Test
    fun `formatters produce russian money and dates`() {
        assertEquals("12 500,00 ₽", Formatters.money(12500.0))
        assertEquals("12 500 ₽", Formatters.moneyShort(12500.0))
        assertEquals("12500,00", Formatters.numberForCsv(12500.0))
        assertEquals("1500,50", Formatters.numberForCsv(1500.5))
        assertEquals("+7 (999) 123-45-67", Formatters.phoneMask("79991234567"))
        // plural() возвращает только словоформу — число подставляет вызывающий код
        assertEquals("позиция", Formatters.plural(1, "позиция", "позиции", "позиций"))
        assertEquals("позиции", Formatters.plural(3, "позиция", "позиции", "позиций"))
        assertEquals("позиций", Formatters.plural(11, "позиция", "позиции", "позиций"))
        // 21 → «21 позиция» (mod10 == 1 и mod100 != 11), 12 и 14 — исключения
        assertEquals("позиция", Formatters.plural(21, "позиция", "позиции", "позиций"))
        assertEquals("позиций", Formatters.plural(12, "позиция", "позиции", "позиций"))
        assertEquals("позиций", Formatters.plural(14, "позиция", "позиции", "позиций"))
        assertEquals("позиции", Formatters.plural(22, "позиция", "позиции", "позиций"))
        assertEquals("позиций", Formatters.plural(0, "позиция", "позиции", "позиций"))
        // проверяем и полную фразу, как её собирает UI-уведомление
        assertEquals(
            "5 позиций",
            "5 " + Formatters.plural(5, "позиция", "позиции", "позиций")
        )
    }
}
