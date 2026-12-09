package com.yamaster.manager.presentation.orderform

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.util.HapticHelper
import com.yamaster.manager.data.local.PhotoStorage
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.MkuObject
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.model.WorkItem
import com.yamaster.manager.domain.model.WorkPhoto
import com.yamaster.manager.domain.repository.MkuRepository
import com.yamaster.manager.domain.repository.OrderRepository
import com.yamaster.manager.domain.repository.ProfileRepository
import com.yamaster.manager.domain.usecase.GetNextInvoiceNumberUseCase
import com.yamaster.manager.domain.usecase.ObserveProfilesUseCase
import com.yamaster.manager.domain.usecase.ObserveServicesUseCase
import com.yamaster.manager.domain.usecase.SaveOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Состояние формы заявки (создание/редактирование). */
data class OrderFormUiState(
    val orderId: String? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerFloor: String = "",
    val notes: String = "",
    val isMkuCustomer: Boolean = false,
    val mkuOrganization: MkuOrganization? = null,
    val mkuObjectId: String? = null,
    val mkuObjects: List<MkuObject> = emptyList(),
    val expandedObjectId: String? = null,
    val profiles: List<CompanyProfile> = emptyList(),
    val profileId: String? = null,
    val paymentPurpose: String = "Возврат займа",
    val items: List<WorkItem> = emptyList(),
    val status: OrderStatus = OrderStatus.NEW,
    val invoiceNumber: String? = null,
    val invoiceDate: Long? = null,
    val nextInvoiceNumber: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errors: List<String> = emptyList(),
    val total: Double = 0.0
)

@HiltViewModel
class OrderFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    private val saveOrder: SaveOrderUseCase,
    private val nextInvoiceNumber: GetNextInvoiceNumberUseCase,
    observeProfiles: ObserveProfilesUseCase,
    observeServices: ObserveServicesUseCase,
    private val mkuRepository: MkuRepository,
    private val profileRepository: ProfileRepository,
    private val photoStorage: PhotoStorage,
    private val hapticHelper: HapticHelper
) : ViewModel() {

    private val orderId: String? = savedStateHandle.get<String>("orderId")

    private val _state = MutableStateFlow(OrderFormUiState())
    val state: StateFlow<OrderFormUiState> = _state.asStateFlow()

    /** Каталог услуг для вкладки «Работы». */
    val services: StateFlow<List<ServiceItem>> = observeServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val profiles: StateFlow<List<CompanyProfile>> = observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val objects = mkuRepository.objects()
            val activeProfile = profileRepository.getActive()
            _state.update {
                it.copy(
                    mkuObjects = objects,
                    profileId = activeProfile?.id
                )
            }
            if (orderId == null) {
                _state.update { it.copy(nextInvoiceNumber = nextInvoiceNumber()) }
            } else {
                loadOrder(orderId)
            }
        }
    }

    /** Загрузка существующей заявки для редактирования. */
    private suspend fun loadOrder(id: String) {
        _state.update { it.copy(isLoading = true) }
        val order = orderRepository.getById(id)
        if (order == null) {
            _state.update { it.copy(isLoading = false, errors = listOf("Заявка не найдена")) }
            return
        }
        _state.update {
            it.copy(
                orderId = order.id,
                customerName = order.customerName,
                customerPhone = order.customerPhone,
                customerAddress = order.customerAddress,
                customerFloor = order.customerFloor,
                notes = order.notes,
                isMkuCustomer = order.mkuOrganization != null,
                mkuOrganization = order.mkuOrganization,
                mkuObjectId = order.mkuObjectId,
                profiles = it.profiles,
                profileId = order.profileId ?: it.profileId,
                paymentPurpose = order.paymentPurpose,
                items = order.items,
                status = order.status,
                invoiceNumber = order.invoiceNumber,
                invoiceDate = order.invoiceDate,
                createdAt = order.createdAt,
                updatedAt = order.updatedAt,
                isLoading = false
            )
        }
    }

    // ---------- Вкладка «Заказчик» ----------

    fun onCustomerName(value: String) = _state.update { it.copy(customerName = value) }
    fun onCustomerPhone(value: String) = _state.update { it.copy(customerPhone = value) }
    fun onCustomerAddress(value: String) = _state.update { it.copy(customerAddress = value) }
    fun onCustomerFloor(value: String) = _state.update { it.copy(customerFloor = value) }
    fun onNotes(value: String) = _state.update { it.copy(notes = value) }
    fun onPaymentPurpose(value: String) = _state.update { it.copy(paymentPurpose = value) }
    fun onProfileSelected(profile: CompanyProfile) {
        _state.update { it.copy(profileId = profile.id, paymentPurpose = profile.paymentPurpose.ifBlank { it.paymentPurpose }) }
        hapticHelper.tick()
    }

    /** Переключение «заказчик — МКУ». */
    fun onMkuToggle(enabled: Boolean) {
        hapticHelper.tick()
        _state.update {
            it.copy(
                isMkuCustomer = enabled,
                mkuOrganization = if (enabled) it.mkuOrganization else null,
                mkuObjectId = if (enabled) it.mkuObjectId else null
            )
        }
    }

    /** Выбор организации МКУ (УС / УЗНТ). */
    fun onMkuOrganization(org: MkuOrganization) {
        _state.update { it.copy(mkuOrganization = org, mkuObjectId = null, expandedObjectId = null) }
        hapticHelper.tick()
    }

    /** Выбор объекта МКУ: подставляем адрес и телефон из справочника. */
    fun onMkuObject(objectId: String?) {
        viewModelScope.launch {
            val obj = objectId?.let { mkuRepository.findById(it) }
            _state.update {
                it.copy(
                    mkuObjectId = objectId,
                    customerName = obj?.name ?: it.customerName,
                    customerAddress = obj?.address ?: it.customerAddress,
                    customerPhone = obj?.phone ?: it.customerPhone
                )
            }
        }
    }

    fun onObjectExpanded(id: String?) = _state.update { it.copy(expandedObjectId = id) }

    // ---------- Вкладка «Работы» ----------

    /** Добавление работы из каталога. */
    fun addFromCatalog(service: ServiceItem) {
        _state.update { state ->
            state.copy(
                items = state.items + WorkItem(
                    id = UUID.randomUUID().toString(),
                    name = service.name,
                    unit = service.unit,
                    quantity = 1.0,
                    price = service.price,
                    position = state.items.size
                )
            )
        }
        hapticHelper.tick()
    }

    /** Пустая работа для ручного заполнения. */
    fun addEmptyWork() {
        hapticHelper.tick()
        _state.update { state ->
            state.copy(
                items = state.items + WorkItem(
                    id = UUID.randomUUID().toString(),
                    unit = "шт.",
                    quantity = 1.0,
                    position = state.items.size
                )
            )
        }
    }

    /** Изменение любого поля позиции с пересчётом суммы. */
    fun updateWork(id: String, name: String? = null, unit: String? = null, quantity: Double? = null, price: Double? = null) {
        _state.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id != id) item
                    else item.copy(
                        name = name ?: item.name,
                        unit = unit ?: item.unit,
                        quantity = quantity ?: item.quantity,
                        price = price ?: item.price
                    )
                }
            ).recalculated()
        }
    }

    fun removeWork(id: String) {
        hapticHelper.tick()
        _state.update { state -> state.copy(items = state.items.filterNot { it.id == id }).recalculated() }
    }

    fun moveWork(from: Int, to: Int) {
        _state.update { state ->
            val mutable = state.items.toMutableList()
            if (from in mutable.indices && to in mutable.indices) {
                val item = mutable.removeAt(from)
                mutable.add(to, item)
                hapticHelper.tick(8)
            }
            state.copy(items = mutable.mapIndexed { index, work -> work.copy(position = index) })
        }
    }

    /** Добавление фото к позиции (со сжатием до 150 КБ). */
    fun addPhoto(workItemId: String, uri: Uri) {
        viewModelScope.launch {
            val orderIdForPhoto = _state.value.orderId ?: UUID.randomUUID().toString()
            val photo = photoStorage.save(orderIdForPhoto, workItemId, uri) ?: return@launch
            _state.update { state ->
                state.copy(
                    items = state.items.map { item ->
                        if (item.id != workItemId || item.photos.size >= MAX_PHOTOS) item
                        else item.copy(photos = item.photos + photo)
                    }
                )
            }
            hapticHelper.tick()
        }
    }

    fun removePhoto(photo: WorkPhoto) {
        viewModelScope.launch {
            photoStorage.deleteFile(photo.path)
            _state.update { state ->
                state.copy(
                    items = state.items.map { item ->
                        item.copy(photos = item.photos.filterNot { it.id == photo.id })
                    }
                )
            }
        }
    }

    // ---------- Вкладка «Итог» ----------

    fun onStatusChange(status: OrderStatus) {
        hapticHelper.tick()
        _state.update { state ->
            val number = when (status) {
                OrderStatus.DONE -> state.invoiceNumber ?: state.nextInvoiceNumber
                else -> null
            }
            val stamp = if (number != null) state.invoiceDate ?: System.currentTimeMillis() else null
            state.copy(status = status, invoiceNumber = number, invoiceDate = stamp)
        }
    }

    // ---------- Сохранение ----------

    fun save() {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errors = emptyList()) }
            val order = buildOrder()
            saveOrder(order)
                .onSuccess { id ->
                    hapticHelper.tick(40)
                    _state.update { it.copy(isSaving = false, saved = true, orderId = id) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isSaving = false,
                            errors = (error as? com.yamaster.manager.domain.usecase.ValidationException)
                                ?.errors
                                ?: listOf(error.message ?: "Не удалось сохранить заявку")
                        )
                    }
                }
        }
    }

    /** Автосохранение черновика (при выходе из формы). */
    fun saveDraft() {
        val state = _state.value
        if (state.items.none { it.isValid }) return
        viewModelScope.launch {
            runCatching { orderRepository.save(buildOrder(status = state.status)) }
        }
    }

    fun delete() {
        val id = _state.value.orderId ?: return
        viewModelScope.launch {
            orderRepository.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }

    private fun buildOrder(status: OrderStatus? = null): Order {
        val state = _state.value
        val now = System.currentTimeMillis()
        return Order(
            id = state.orderId ?: UUID.randomUUID().toString(),
            customerName = state.customerName,
            customerPhone = state.customerPhone,
            customerAddress = state.customerAddress,
            customerFloor = state.customerFloor,
            notes = state.notes,
            status = status ?: state.status,
            items = state.items.mapIndexed { index, item -> item.copy(position = index) },
            mkuOrganization = if (state.isMkuCustomer) state.mkuOrganization else null,
            mkuObjectId = if (state.isMkuCustomer) state.mkuObjectId else null,
            paymentPurpose = state.paymentPurpose,
            profileId = state.profileId,
            invoiceNumber = state.invoiceNumber,
            invoiceDate = if (state.invoiceNumber != null) (state.invoiceDate ?: now) else null,
            createdAt = state.createdAt,
            updatedAt = now
        )
    }

    private fun OrderFormUiState.recalculated(): OrderFormUiState =
        copy(total = items.sumOf { it.sum })

    companion object {
        const val MAX_PHOTOS = 10
    }
}
