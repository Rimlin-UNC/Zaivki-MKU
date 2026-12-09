package com.yamaster.manager.domain.usecase

import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Поток каталога услуг. */
class ObserveServicesUseCase @Inject constructor(
    private val repository: CatalogRepository
) {
    operator fun invoke(): Flow<List<ServiceItem>> = repository.observeAll()
}

/** Поиск услуг (автодополнение при вводе наименования работы). */
class SearchServicesUseCase @Inject constructor(
    private val repository: CatalogRepository
) {
    suspend operator fun invoke(query: String): List<ServiceItem> =
        if (query.isBlank()) emptyList() else repository.search(query)
}

class SaveServiceUseCase @Inject constructor(
    private val repository: CatalogRepository
) {
    suspend operator fun invoke(item: ServiceItem): Result<Unit> = runCatching {
        require(item.name.isNotBlank()) { "Укажите наименование услуги" }
        require(item.price >= 0) { "Цена не может быть отрицательной" }
        repository.add(item).getOrThrow()
    }
}

class DeleteServiceUseCase @Inject constructor(
    private val repository: CatalogRepository
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.delete(id)
}

/** Импорт каталога из CSV (разделитель «;» либо «,»). */
class ImportServicesUseCase @Inject constructor(
    private val repository: CatalogRepository,
    private val seeder: com.yamaster.manager.data.seed.DatabaseSeeder
) {
    suspend operator fun invoke(csv: String, fileName: String?): Result<Int> {
        val items = parseCsv(csv)
        if (items.isEmpty()) return Result.failure(IllegalArgumentException("Файл не содержит данных"))
        return repository.replaceAll(items, fileName)
    }

    /** Возврат к каталогу по умолчанию. */
    suspend fun resetToDefaults(): Result<Unit> = runCatching {
        repository.resetToDefaults().getOrThrow()
        seeder.seedIfNeeded()
    }

    /**
     * Разбор CSV. Поддерживаются форматы:
     *  Категория;Наименование;Единица;Цена
     *  Наименование;Единица;Цена
     */
    fun parseCsv(raw: String): List<ServiceItem> {
        val result = mutableListOf<ServiceItem>()
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .drop(1) // пропускаем заголовок
            .forEach { line ->
                val parts = splitCsvLine(line)
                if (parts.size < 2) return@forEach
                val numbers = parts.map { it.replace(',', '.').toDoubleOrNull() }
                val priceIndex = numbers.indexOfLast { it != null }
                if (priceIndex <= 0) return@forEach
                val name = parts[priceIndex - 1].trim()
                val unit = parts.getOrNull(priceIndex - 2)?.trim()?.takeIf { it.length <= 12 && numbers[priceIndex - 2] == null }
                val category = if (priceIndex >= 3) parts[priceIndex - 3].trim() else "Импортировано"
                result += ServiceItem(
                    name = name,
                    unit = unit ?: "шт.",
                    price = numbers[priceIndex] ?: 0.0,
                    category = category.ifBlank { "Импортировано" }
                )
            }
        return result
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false
        line.forEach { char ->
            when {
                char == '"' -> inQuotes = !inQuotes
                (char == ';' || char == ',') && !inQuotes -> {
                    result += current.toString()
                    current = StringBuilder()
                }
                else -> current.append(char)
            }
        }
        result += current.toString()
        return result
    }
}
