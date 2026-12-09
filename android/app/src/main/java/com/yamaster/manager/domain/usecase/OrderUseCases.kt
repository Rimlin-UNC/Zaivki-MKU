package com.yamaster.manager.domain.usecase

import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Поток всех заявок. */
class ObserveOrdersUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    operator fun invoke(): Flow<List<Order>> = repository.observeAll()
}

/** Поток одной заявки. */
class ObserveOrderUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    operator fun invoke(id: String): Flow<Order?> = repository.observeById(id)
}

/** Разовая загрузка заявки (например, по QR-коду). */
class GetOrderUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(id: String): Order? = repository.getById(id)

    /** Поиск по номеру счёта (формат QR: yamaster://order/0007). */
    suspend fun byInvoice(number: String): Order? = repository.getByInvoiceNumber(number)
}

/**
 * Сохранение заявки с валидацией.
 * @return Result с id сохранённой заявки либо ошибкой [ValidationException].
 */
class SaveOrderUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(order: Order): Result<String> {
        val errors = validate(order)
        if (errors.isNotEmpty()) return Result.failure(ValidationException(errors))
        return repository.save(order)
    }

    /** Проверка бизнес-правил. Возвращает список текстов ошибок. */
    fun validate(order: Order): List<String> {
        val errors = mutableListOf<String>()
        if (order.mkuObjectId == null && order.customerName.isBlank()) {
            errors += "Укажите имя заказчика или выберите объект МКУ"
        }
        if (order.mkuObjectId != null && order.mkuOrganization == null) {
            errors += "Выберите организацию МКУ"
        }
        if (order.items.none { it.isValid }) {
            errors += "Добавьте хотя бы одну работу"
        }
        if (order.items.any { it.isValid && it.price < 0 }) {
            errors += "Цена не может быть отрицательной"
        }
        if (order.items.any { it.isValid && it.quantity <= 0 }) {
            errors += "Количество должно быть больше нуля"
        }
        return errors
    }
}

class DeleteOrderUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.delete(id)
}

/** Смена статуса: при переходе в «Выполнена» автоматически присваивается номер счёта. */
class UpdateOrderStatusUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(order: Order, status: OrderStatus): Result<Order> = runCatching {
        val updated = when (status) {
            OrderStatus.DONE -> {
                val number = order.invoiceNumber ?: repository.nextInvoiceNumber()
                val stamp = order.invoiceDate ?: System.currentTimeMillis()
                order.copy(status = status, invoiceNumber = number, invoiceDate = stamp)
            }
            OrderStatus.CANCELLED -> order.copy(status = status, invoiceNumber = null, invoiceDate = null)
            else -> order.copy(status = status)
        }
        repository.save(updated).getOrThrow()
        updated
    }
}

/** Следующий номер счёта (для предпросмотра на вкладке «Итог»). */
class GetNextInvoiceNumberUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(): String = repository.nextInvoiceNumber()
}

/** Количество незавершённых заявок (для напоминаний). */
class GetUnfinishedCountUseCase @Inject constructor(
    private val repository: OrderRepository
) {
    suspend operator fun invoke(): Int = repository.unfinishedCount()
}

/** Ошибка валидации формы заявки. */
class ValidationException(val errors: List<String>) :
    IllegalArgumentException(errors.joinToString("\n"))
