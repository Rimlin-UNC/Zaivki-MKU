package com.yamaster.manager.shared.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Форматирование денег, чисел, дат и телефонов.
 *
 * Модуль `:core` — чистый Kotlin без зависимостей от Android, поэтому вся логика
 * форматирования покрыта быстрыми JVM-тестами (`./gradlew :core:test`).
 *
 * Оптимизация: SimpleDateFormat/DecimalFormat «дорогие» в создании,
 * поэтому держим по одному экземпляру на поток (ThreadLocal) и переиспользуем —
 * это заметно ускоряет прокрутку списков и экономит память (меньше мусора).
 */
object Formatters {

    private val RU = Locale("ru")

    private val moneyFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue() = DecimalFormat("#,##0.00", DecimalFormatSymbols(RU))
    }
    private val quantityFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue() = DecimalFormat("#,##0.###", DecimalFormatSymbols(RU))
    }
    private val integerFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue() = DecimalFormat("#,##0", DecimalFormatSymbols(RU))
    }
    private val csvNumberFormatter = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue() = DecimalFormat("0.00", DecimalFormatSymbols(RU))
    }
    private val dateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd.MM.yyyy", RU)
    }
    private val dateTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd.MM.yyyy HH:mm", RU)
    }

    /**
     * Единый вид чисел: вместо неразрывных пробелов (U+00A0/U+202F), которые
     * подставляет CLDR для русской локали, используем обычный пробел.
     * Это делает текст предсказуемым в UI, CSV и тестах.
     */
    private fun sanitize(text: String): String =
        text.replace('\u00A0', ' ').replace('\u202F', ' ')

    /** 12 500,00 ₽ */
    fun money(value: Double, symbol: String = "\u20BD"): String =
        "${sanitize(moneyFormatter.get()!!.format(value))} $symbol"

    /** 12 500 ₽ — без копеек, для крупных сумм в списках (разряды разделяются). */
    fun moneyShort(value: Double, symbol: String = "\u20BD"): String {
        val text = if (value % 1.0 == 0.0) {
            integerFormatter.get()!!.format(value.toLong())
        } else {
            moneyFormatter.get()!!.format(value)
        }
        return "${sanitize(text)} $symbol"
    }

    /**
     * Число для CSV/Excel: без символа валюты и разделителей разрядов,
     * десятичный разделитель — запятая (стандарт для русской локали Excel).
     * Пример: 12500,00
     */
    fun numberForCsv(value: Double): String = sanitize(csvNumberFormatter.get()!!.format(value))

    fun quantity(value: Double): String = sanitize(quantityFormatter.get()!!.format(value))

    fun date(millis: Long, pattern: String = "dd.MM.yyyy"): String =
        dateFormatter.get()!!.apply { applyPattern(pattern) }.format(Date(millis))

    fun dateTime(millis: Long, pattern: String = "dd.MM.yyyy HH:mm"): String =
        dateTimeFormatter.get()!!.apply { applyPattern(pattern) }.format(Date(millis))

    /** Маска +7 (999) 123-45-67 по мере ввода. */
    fun phoneMask(digits: String): String {
        val d = digits.filter { it.isDigit() }.let {
            if (it.startsWith("7")) it.drop(1) else it
        }.take(10)
        return buildString {
            if (d.isEmpty()) return ""
            append("+7")
            if (d.isNotEmpty()) append(" (").append(d.take(3))
            if (d.length >= 3) append(")")
            if (d.length > 3) append(" ").append(d.substring(3, minOf(6, d.length)))
            if (d.length > 6) append("-").append(d.substring(6, minOf(8, d.length)))
            if (d.length > 8) append("-").append(d.substring(8, d.length))
        }
    }

    /** Русская форма множественного числа: 1 позиция / 2 позиции / 5 позиций. */
    fun plural(count: Int, one: String, few: String, many: String): String {
        val mod10 = count % 10
        val mod100 = count % 100
        return when {
            mod10 == 1 && mod100 != 11 -> one
            mod10 in 2..4 && mod100 !in 12..14 -> few
            else -> many
        }
    }
}
