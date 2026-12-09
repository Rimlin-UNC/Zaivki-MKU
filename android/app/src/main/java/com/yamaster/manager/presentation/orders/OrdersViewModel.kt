package com.yamaster.manager.presentation.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.util.CsvExporter
import com.yamaster.manager.core.util.FileShare
import com.yamaster.manager.core.util.HapticHelper
import com.yamaster.manager.core.util.InvoicePdfGenerator
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.UserSettings
import com.yamaster.manager.domain.repository.ProfileRepository
import com.yamaster.manager.domain.repository.SettingsRepository
import com.yamaster.manager.domain.repository.SortOrder
import com.yamaster.manager.domain.usecase.DeleteOrderUseCase
import com.yamaster.manager.domain.usecase.ObserveOrdersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Состояние экрана со списком заявок. */
data class OrdersUiState(
    val orders: List<Order> = emptyList(),
    val counts: Map<OrderStatus, Int> = emptyMap(),
    val query: String = "",
    val statusFilter: String = FILTER_ALL,
    val sort: SortOrder = SortOrder.DATE_DESC,
    val isRefreshing: Boolean = false,
    val message: String? = null
) {
    companion object {
        const val FILTER_ALL = "all"
    }
}

/** Ошибки/уведомления экрана (одноразовые события обрабатывает UI). */
sealed interface OrdersEvent {
    data class Message(val text: String) : OrdersEvent
    data class Error(val text: String) : OrdersEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrdersViewModel @Inject constructor(
    observeOrders: ObserveOrdersUseCase,
    private val deleteOrder: DeleteOrderUseCase,
    private val settingsRepository: SettingsRepository,
    private val csvExporter: CsvExporter,
    private val pdfGenerator: InvoicePdfGenerator,
    private val fileShare: FileShare,
    private val profileRepository: ProfileRepository,
    private val hapticHelper: HapticHelper
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(OrdersUiState.FILTER_ALL)
    private val sortOrder = MutableStateFlow(SortOrder.DATE_DESC)
    private val refreshTick = MutableStateFlow(0L)

    /** Настройки (валюта, отклик вибрацией). */
    val settings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val uiState: StateFlow<OrdersUiState> = combine(
        refreshTick.flatMapLatest { observeOrders() },
        query,
        statusFilter,
        sortOrder,
        settings
    ) { orders, text, filter, sort, _ ->
        val counts = orders.groupingBy { it.status }.eachCount()
        val filtered = orders
            .filter { order -> filter == OrdersUiState.FILTER_ALL || order.status.key == filter }
            .filter { order -> matches(order, text) }
            .let { list -> sortOrders(list, sort) }
        OrdersUiState(
            orders = filtered,
            counts = counts,
            query = text,
            statusFilter = filter,
            sort = sort
        )
    }
        // Тяжёлая работа (поиск + сортировка) — вне главного потока
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState())

    init {
        // Вибрация управляется настройкой
        viewModelScope.launch {
            settings.collect { hapticHelper.setEnabled(it.hapticEnabled) }
        }
    }

    private fun matches(order: Order, text: String): Boolean {
        if (text.isBlank()) return true
        val q = text.trim().lowercase()
        return order.customerName.lowercase().contains(q) ||
            order.customerAddress.lowercase().contains(q) ||
            order.customerPhone.lowercase().contains(q) ||
            (order.invoiceNumber?.lowercase()?.contains(q) == true) ||
            order.items.any { it.name.lowercase().contains(q) }
    }

    private fun sortOrders(list: List<Order>, sort: SortOrder): List<Order> = when (sort) {
        SortOrder.DATE_DESC -> list.sortedByDescending { it.updatedAt }
        SortOrder.DATE_ASC -> list.sortedBy { it.updatedAt }
        SortOrder.SUM_DESC -> list.sortedByDescending { it.total }
        SortOrder.SUM_ASC -> list.sortedBy { it.total }
        SortOrder.STATUS -> list.sortedWith(compareBy({ it.status.ordinal }, { it.updatedAt })).reversed()
    }

    // ---------- Действия пользователя ----------

    fun onQueryChange(value: String) { query.value = value }

    fun onStatusFilter(value: String) {
        statusFilter.value = value
        hapticHelper.tick()
    }

    fun onSortChange(value: SortOrder) { sortOrder.value = value }

    fun refresh() {
        refreshTick.value = System.currentTimeMillis()
        hapticHelper.tick()
    }

    fun delete(orderId: String) {
        viewModelScope.launch {
            deleteOrder(orderId)
                .onSuccess { hapticHelper.tick(30) }
                .onFailure { /* ошибка показывается через отсутствие элемента в списке */ }
        }
    }

    /** Экспорт реестра заявок в CSV и системный шаринг. */
    fun exportCsv() {
        viewModelScope.launch {
            val orders = uiState.value.orders
            if (orders.isEmpty()) return@launch
            val file = csvExporter.exportOrders(orders, settings.value.datePattern)
            fileShare.share(file, "text/csv", "Реестр заявок")
        }
    }

    /** Печать счёта по заявке в PDF и его шаринг. */
    fun exportPdf(order: Order) {
        viewModelScope.launch {
            val profile = profileRepository.getActive()
            val file = pdfGenerator.generate(order, profile, settings.value.currencySymbol)
            if (file != null) {
                fileShare.share(file, "application/pdf", "Счёт №${order.displayNumber}")
            }
        }
    }
}
