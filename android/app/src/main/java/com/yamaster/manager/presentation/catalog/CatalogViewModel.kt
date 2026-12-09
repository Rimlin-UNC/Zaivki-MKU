package com.yamaster.manager.presentation.catalog

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.core.util.CsvExporter
import com.yamaster.manager.core.util.FileShare
import com.yamaster.manager.core.util.HapticHelper
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.usecase.DeleteServiceUseCase
import com.yamaster.manager.domain.usecase.ImportServicesUseCase
import com.yamaster.manager.domain.usecase.ObserveServicesUseCase
import com.yamaster.manager.domain.usecase.SaveServiceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CatalogUiState(
    val services: List<ServiceItem> = emptyList(),
    val filtered: List<ServiceItem> = emptyList(),
    val query: String = "",
    val binding: MkuBinding = MkuBinding.COMMON,
    val editing: ServiceItem? = null,
    val message: String? = null
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    observeServices: ObserveServicesUseCase,
    private val saveService: SaveServiceUseCase,
    private val deleteService: DeleteServiceUseCase,
    private val importServices: ImportServicesUseCase,
    private val csvExporter: CsvExporter,
    private val fileShare: FileShare,
    private val hapticHelper: HapticHelper,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val binding = MutableStateFlow(MkuBinding.COMMON)
    private val editing = MutableStateFlow<ServiceItem?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val reloadTick = MutableStateFlow(0L)

    val uiState: StateFlow<CatalogUiState> = combine(
        observeServices(),
        query,
        binding,
        editing,
        message
    ) { services, text, filter, edit, msg ->
        val filtered = services
            .filter { filter == MkuBinding.COMMON || it.binding == filter || it.binding == MkuBinding.COMMON }
            .filter { text.isBlank() || it.name.contains(text, ignoreCase = true) || it.category.contains(text, ignoreCase = true) }
        CatalogUiState(
            services = services,
            filtered = filtered,
            query = text,
            binding = filter,
            editing = edit,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogUiState())

    fun onQuery(value: String) { query.value = value }
    fun onBindingFilter(value: MkuBinding) {
        binding.value = value
        hapticHelper.tick()
    }

    fun startEditing(item: ServiceItem?) { editing.value = item }

    fun save(item: ServiceItem) {
        viewModelScope.launch {
            saveService(item)
                .onSuccess {
                    hapticHelper.tick()
                    editing.value = null
                    message.value = "Услуга сохранена"
                    reloadTick.value = System.currentTimeMillis()
                }
                .onFailure { message.value = it.message ?: "Ошибка сохранения" }
        }
    }

    fun delete(item: ServiceItem) {
        viewModelScope.launch {
            deleteService(item.id)
                .onSuccess { message.value = "Услуга удалена" }
                .onFailure { message.value = it.message ?: "Ошибка удаления" }
        }
    }

    fun consumeMessage() { message.value = null }

    /** Шаблон CSV для импорта каталога. */
    fun shareTemplate() {
        val file = csvExporter.catalogTemplate()
        fileShare.share(file, "text/csv", "Шаблон каталога")
    }

    /** Импорт каталога из CSV-файла. */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            val text = runCatching {
                appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                message.value = "Не удалось прочитать файл"
                return@launch
            }
            importServices(text, uri.lastPathSegment)
                .onSuccess { count -> message.value = "Импортировано позиций: $count" }
                .onFailure { error -> message.value = error.message ?: "Ошибка импорта" }
        }
    }

    fun newItem(): ServiceItem = ServiceItem(id = UUID.randomUUID().toString())
}
