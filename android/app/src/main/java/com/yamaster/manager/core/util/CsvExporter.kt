package com.yamaster.manager.core.util

import android.content.Context
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.shared.business.CsvBuilder
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.shared.util.Formatters
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Экспорт данных: список заявок в CSV, шаблон каталога услуг.
 * Файлы складываются в cacheDir/export и затем шарятся через FileProvider.
 */
@Singleton
class CsvExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** Экспорт всех заявок (реестр для бухгалтерии). */
    fun exportOrders(orders: List<Order>, datePattern: String = "dd.MM.yyyy"): File {
        val header = listOf(
            "Номер", "Дата", "Статус", "Заказчик", "Телефон", "Адрес",
            "Позиций", "Сумма", "Примечание"
        )
        val rows = orders.map { order ->
            listOf(
                order.displayNumber,
                Formatters.date(order.createdAt, datePattern),
                order.status.title,
                order.customerName,
                order.customerPhone,
                order.customerAddress,
                order.itemsCount.toString(),
                Formatters.numberForCsv(order.total),
                order.notes
            )
        }
        return writeCsv("yamaster_zayavki", header, rows)
    }

    /** Детальный экспорт позиций (для смет). */
    fun exportOrderItems(orders: List<Order>): File {
        val header = listOf("Заявка", "Работа", "Ед.", "Кол-во", "Цена", "Сумма", "Фото")
        val rows = orders.flatMap { order ->
            order.items.filter { it.isValid }.map { item ->
                listOf(
                    order.displayNumber,
                    item.name,
                    item.unit,
                    Formatters.quantity(item.quantity),
                    Formatters.numberForCsv(item.price),
                    Formatters.numberForCsv(item.sum),
                    item.photos.size.toString()
                )
            }
        }
        return writeCsv("yamaster_pozicii", header, rows)
    }

    /** Шаблон файла для импорта каталога услуг. */
    fun catalogTemplate(): File = writeCsv(
        name = "yamaster_services_sample",
        header = listOf("Категория", "Наименование", "Единица", "Цена"),
        rows = listOf(
            listOf("Мелкий ремонт", "Замена замка", "шт.", "1000"),
            listOf("Сантехника", "Замена смесителя", "шт.", "1500")
        )
    )

    /**
     * Запись CSV единым правилом из `:core` (BOM для Excel, разделитель «;»,
     * экранирование кавычек). Правило покрыто тестами `CsvBuilder`.
     */
    private fun writeCsv(name: String, header: List<String>, rows: List<List<String>>): File {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, "$name.csv")
        file.writeText(CsvBuilder.build(header, rows), Charsets.UTF_8)
        return file
    }

    /** Справочник статусов для экспорта (используется в отчётах). */
    fun statusTitle(status: OrderStatus): String = status.title
}
