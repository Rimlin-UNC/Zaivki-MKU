package com.yamaster.manager.core.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.Order
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Генерация счёта на оплату в PDF (android.graphics.pdf.PdfDocument — без сторонних библиотек).
 *
 * Формат А4, фирменная оранжевая шапка, блок исполнителя, блок заказчика,
 * таблица работ, итоговая сумма, QR-код со ссылкой на заявку, подвал.
 */
@Singleton
class InvoicePdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val qrGenerator: QrCodeGenerator
) {

    private companion object {
        const val TAG = "InvoicePdf"
        const val PAGE_W = 595
        const val PAGE_H = 842
        const val MARGIN = 40f
        const val BRAND = 0xFFF57C00.toInt()
        const val TEXT = 0xFF1A1A1A.toInt()
        const val GRAY = 0xFF888888.toInt()
        const val LINE = 0xFFDDDDDD.toInt()
    }

    /** Создаёт PDF-файл счёта. */
    suspend fun generate(order: Order, profile: CompanyProfile?, currency: String = "₽"): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val document = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                var y = MARGIN
                y = drawHeader(canvas, order, y)
                y = drawParties(canvas, order, profile, y)
                y = drawItemsTable(canvas, order, currency, y)
                y = drawTotals(canvas, order, currency, y)
                drawQrAndFooter(canvas, order, profile, y)

                document.finishPage(page)

                val dir = File(context.cacheDir, "export").apply { mkdirs() }
                val file = File(dir, "schet_${order.displayNumber}.pdf")
                FileOutputStream(file).use { document.writeTo(it) }
                document.close()
                file
            }.onFailure {
                Log.e(TAG, "Ошибка генерации PDF: ${it.message}", it)
            }.getOrNull()
        }

    // ---------- Отрисовка блоков ----------

    private fun drawHeader(canvas: Canvas, order: Order, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Фирменная шапка
        paint.color = BRAND
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 96f, paint)

        paint.color = Color.WHITE
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("СЧЁТ НА ОПЛАТУ", MARGIN, 44f, paint)

        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Ямастер · Строительно-монтажные работы", MARGIN, 66f, paint)
        canvas.drawText("г. Приозерск · +7 (812) 988-80-80", MARGIN, 82f, paint)

        // Номер и дата — справа
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 16f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val number = order.invoiceNumber ?: "б/н"
        canvas.drawText("№ $number", PAGE_W - MARGIN, 44f, paint)
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("от ${Formatters.date(order.invoiceDate ?: order.updatedAt)}", PAGE_W - MARGIN, 62f, paint)
        paint.textAlign = Paint.Align.LEFT

        return startY + 96f + 8f
    }

    private fun drawParties(
        canvas: Canvas,
        order: Order,
        profile: CompanyProfile?,
        startY: Float
    ): Float {
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEXT; textSize = 10f }
        val columnWidth = (PAGE_W - MARGIN * 2) / 2f - 10f
        var y = startY

        canvas.drawText("ИСПОЛНИТЕЛЬ", MARGIN, y, title)
        canvas.drawText("ЗАКАЗЧИК", MARGIN + columnWidth + 20f, y, title)
        y += 16f

        val executor = buildList {
            add(profile?.fullCompanyName?.takeIf { it.isNotBlank() } ?: profile?.companyName ?: "Исполнитель")
            if (!profile?.inn.isNullOrBlank()) add("ИНН ${profile?.inn}${profile?.kpp?.takeIf { it.isNotBlank() }?.let { " / КПП $it" } ?: ""}")
            if (!profile?.checkingAccount.isNullOrBlank()) add("Р/С ${profile?.checkingAccount}")
            if (!profile?.bankName.isNullOrBlank()) add("Банк: ${profile?.bankName}")
            if (!profile?.bik.isNullOrBlank()) add("БИК ${profile?.bik}")
            if (!profile?.phone.isNullOrBlank()) add("Тел.: ${profile?.phone}")
        }
        val customer = buildList {
            add(order.customerName.ifBlank { "—" })
            if (order.customerPhone.isNotBlank()) add(order.customerPhone)
            if (order.customerAddress.isNotBlank()) add(order.customerAddress)
            if (order.customerFloor.isNotBlank()) add("Этаж/кв.: ${order.customerFloor}")
        }

        val lines = maxOf(executor.size, customer.size)
        for (i in 0 until lines) {
            executor.getOrNull(i)?.let { canvas.drawText(clip(it, columnWidth, body), MARGIN, y, body) }
            customer.getOrNull(i)?.let { canvas.drawText(clip(it, columnWidth, body), MARGIN + columnWidth + 20f, y, body) }
            y += 14f
        }
        y += 8f

        val divider = Paint().apply { color = LINE; strokeWidth = 1f }
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, divider)
        return y + 14f
    }

    private fun drawItemsTable(canvas: Canvas, order: Order, currency: String, startY: Float): Float {
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND; textSize = 9f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cell = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEXT; textSize = 9f }
        val right = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEXT; textSize = 9f; textAlign = Paint.Align.RIGHT }

        val colNo = MARGIN
        val colName = MARGIN + 22f
        val colUnit = MARGIN + 320f
        val colQty = MARGIN + 375f
        val colPrice = MARGIN + 440f
        val colSum = PAGE_W - MARGIN
        var y = startY

        canvas.drawText("№", colNo, y, head)
        canvas.drawText("Наименование работ", colName, y, head)
        canvas.drawText("Ед.", colUnit, y, head)
        canvas.drawText("Кол-во", colQty + 30f, y, right)
        canvas.drawText("Цена", colPrice + 30f, y, right)
        canvas.drawText("Сумма", colSum, y, right)
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = LINE; strokeWidth = 1f })
        y += 14f

        order.items.filter { it.isValid }.forEachIndexed { index, item ->
            canvas.drawText("${index + 1}", colNo, y, cell)
            canvas.drawText(clip(item.name, colUnit - colName - 8f, cell), colName, y, cell)
            canvas.drawText(clip(item.unit, 40f, cell), colUnit, y, cell)
            canvas.drawText(Formatters.quantity(item.quantity), colQty + 30f, y, right)
            canvas.drawText(Formatters.moneyShort(item.price, currency), colPrice + 30f, y, right)
            canvas.drawText(Formatters.moneyShort(item.sum, currency), colSum, y, right)
            y += 14f
            if (y > PAGE_H - 200f) return y // защита от переполнения страницы
        }
        return y + 6f
    }

    private fun drawTotals(canvas: Canvas, order: Order, currency: String, startY: Float): Float {
        var y = startY
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = LINE; strokeWidth = 1f })
        y += 20f

        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEXT; textSize = 11f }
        val total = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND; textSize = 16f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Итого к оплате:", PAGE_W - MARGIN - 160f, y + 4f, label)
        canvas.drawText(Formatters.money(order.total, currency), PAGE_W - MARGIN, y + 6f, total.apply { textAlign = Paint.Align.RIGHT })
        y += 26f

        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRAY; textSize = 9f }
        canvas.drawText("Всего наименований: ${order.itemsCount}", MARGIN, y, small)
        if (order.paymentPurpose.isNotBlank()) {
            canvas.drawText("Назначение платежа: ${order.paymentPurpose}", MARGIN, y + 12f, small)
        }
        return y + 26f
    }

    private fun drawQrAndFooter(
        canvas: Canvas,
        order: Order,
        profile: CompanyProfile?,
        startY: Float
    ) {
        val y = minOf(startY, PAGE_H - 170f)
        val bitmap = qrGenerator.generate(qrGenerator.orderLink(order.id, order.invoiceNumber), 220)
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, MARGIN, y, Paint(Paint.ANTI_ALIAS_FLAG))
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRAY; textSize = 8f }
        val textX = MARGIN + 100f
        canvas.drawText("Отсканируйте, чтобы открыть заявку", textX, y + 100f, small)
        canvas.drawText(qrGenerator.orderLink(order.id, order.invoiceNumber), textX, y + 116f, small)

        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRAY; textSize = 8f; textAlign = Paint.Align.CENTER }
        canvas.drawText(
            "Ямастер · Строительно-монтажные работы · г. Приозерск",
            PAGE_W / 2f,
            PAGE_H - 30f,
            footer
        )
        profile?.companyName?.let {
            canvas.drawText(it, PAGE_W / 2f, PAGE_H - 18f, footer)
        }
    }

    /** Обрезка текста по ширине с многоточием. */
    private fun clip(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var result = text
        while (result.length > 1 && paint.measureText("$result…") > maxWidth) {
            result = result.dropLast(1)
        }
        return "$result…"
    }
}
