package com.yamaster.manager.shared.business

/** Строка работ (чистая модель, не зависит от Android/Room). */
data class WorkLine(
    val name: String = "",
    val unit: String = "шт.",
    val quantity: Double = 1.0,
    val price: Double = 0.0
) {
    val sum: Double get() = quantity * price
    val isValid: Boolean get() = name.isNotBlank()
}

/** Результат бизнес-проверки заявки. */
data class ValidationResult(val errors: List<String>) {
    val isValid: Boolean get() = errors.isEmpty()
}

/**
 * Бизнес-правила заявки — единое место истины.
 *
 * Модуль `:core` не знает про Android, поэтому правила запускаются и в приложении,
 * и в обычных JVM-тестах, и (в будущем) на бэкенде при синхронизации.
 */
object OrderRules {

    const val MAX_PHOTOS_PER_POSITION = 10

    /** Сумма по всем заполненным позициям. */
    fun total(lines: List<WorkLine>): Double =
        lines.filter { it.isValid }.sumOf { it.sum }

    /**
     * Проверка заявки перед сохранением.
     * @param customerName ФИО заказчика (для заявок без объекта МКУ).
     * @param hasMkuObject Выбран ли объект МКУ.
     * @param hasMkuOrganization Выбрана ли организация МКУ.
     */
    fun validate(
        lines: List<WorkLine>,
        customerName: String,
        hasMkuObject: Boolean,
        hasMkuOrganization: Boolean
    ): ValidationResult {
        val errors = mutableListOf<String>()
        if (!hasMkuObject && customerName.isBlank()) {
            errors += "Укажите имя заказчика или выберите объект МКУ"
        }
        if (hasMkuObject && !hasMkuOrganization) {
            errors += "Выберите организацию МКУ"
        }
        if (lines.none { it.isValid }) {
            errors += "Добавьте хотя бы одну работу"
        }
        if (lines.any { it.isValid && it.price < 0 }) {
            errors += "Цена не может быть отрицательной"
        }
        if (lines.any { it.isValid && it.quantity <= 0 }) {
            errors += "Количество должно быть больше нуля"
        }
        return ValidationResult(errors)
    }
}

/**
 * Нумерация счетов.
 *
 * Правило из веб-версии: номер счёта = (количество выполненных заявок + 1),
 * формат 4 цифры с ведущими нулями: 0001, 0002, …
 */
object InvoiceNumbering {

    fun next(doneCount: Int): String = (doneCount + 1).coerceAtLeast(1).toString().padStart(4, '0')

    /** Проверка формата номера счёта (используется при QR-сканировании). */
    fun isValid(number: String): Boolean = number.matches(Regex("""\d{4,}"""))
}

/**
 * Расчёт НДС для счёта. Исполнитель на УСН может работать без НДС —
 * тогда [ratePercent] = 0 и НДС не выделяется.
 */
object Vat {

    data class Split(val net: Double, val vat: Double, val gross: Double)

    fun split(gross: Double, ratePercent: Double): Split {
        if (ratePercent <= 0.0 || gross == 0.0) return Split(net = gross, vat = 0.0, gross = gross)
        val net = gross / (1 + ratePercent / 100.0)
        val vat = gross - net
        return Split(net = round2(net), vat = round2(vat), gross = round2(gross))
    }

    fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}

/**
 * Проверка ИНН по контрольным суммам (10 знаков — организация, 12 — ИП/физлицо).
 * Предотвращает опечатки в реквизитах счёта.
 */
object InnChecksum {

    fun isValid(inn: String): Boolean {
        val digits = inn.trim()
        if (digits.length != 10 && digits.length != 12) return false
        if (!digits.all { it.isDigit() }) return false
        return if (digits.length == 10) check10(digits) else check12(digits)
    }

    private fun check10(inn: String): Boolean {
        val weights = intArrayOf(2, 4, 10, 3, 5, 9, 4, 6, 8)
        var sum = 0
        for (i in 0..8) sum += (inn[i] - '0') * weights[i]
        return sum % 11 % 10 == inn[9] - '0'
    }

    private fun check12(inn: String): Boolean {
        val w1 = intArrayOf(7, 2, 4, 10, 3, 5, 9, 4, 6, 8)
        val w2 = intArrayOf(3, 7, 2, 4, 10, 3, 5, 9, 4, 6, 8)
        val d1 = (0..9).sumOf { (inn[it] - '0') * w1[it] } % 11 % 10
        val d2 = (0..10).sumOf { (inn[it] - '0') * w2[it] } % 11 % 10
        return d1 == inn[10] - '0' && d2 == inn[11] - '0'
    }
}

/**
 * Сборка CSV для Excel: разделитель «;», BOM для кириллицы,
 * экранирование кавычек и переводов строк.
 */
object CsvBuilder {

    private const val BOM = '\uFEFF'
    private const val SEPARATOR = ';'

    fun build(header: List<String>, rows: List<List<String>>): String = buildString {
        append(BOM)
        appendLine(header.joinToString(SEPARATOR.toString()) { escape(it) })
        rows.forEach { row ->
            appendLine(row.joinToString(SEPARATOR.toString()) { escape(it) })
        }
    }

    fun escape(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""
}
