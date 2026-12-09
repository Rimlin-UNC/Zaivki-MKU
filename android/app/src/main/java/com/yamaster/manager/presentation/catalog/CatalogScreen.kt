package com.yamaster.manager.presentation.catalog

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTextField
import com.yamaster.manager.presentation.components.EmptyState
import com.yamaster.manager.presentation.components.FilterChipRow
import com.yamaster.manager.presentation.components.NumberField
import com.yamaster.manager.presentation.components.PrimaryButton
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.navigation.AppTab
import com.yamaster.manager.presentation.navigation.MainScaffold
import com.yamaster.manager.presentation.theme.AppIcons

/** Экран каталога услуг. */
@Composable
fun CatalogScreen(
    onOpenTab: (AppTab) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importFrom(uri)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    MainScaffold(
        title = "Каталог услуг",
        selectedTab = AppTab.CATALOG,
        onTabSelected = onOpenTab,
        fabText = "Добавить услугу",
        onFabClick = { viewModel.startEditing(viewModel.newItem()) },
        actions = {
            IconButton(onClick = { importLauncher.launch("text/*") }) {
                Icon(AppIcons.FileDownload, contentDescription = "Импорт CSV")
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbar) },
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                AppTextField(
                    value = state.query,
                    onValueChange = viewModel::onQuery,
                    label = "Поиск услуги",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                FilterChipRow(
                    items = MkuBinding.entries.map { it.key to it.title },
                    selectedKey = state.binding.key,
                    onSelect = { key -> viewModel.onBindingFilter(MkuBinding.fromKey(key)) },
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = viewModel::shareTemplate, modifier = Modifier.weight(1f)) {
                        Text("Шаблон CSV")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch("text/*") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Импорт") }
                }

                if (state.filtered.isEmpty()) {
                    EmptyState(text = "Услуг не найдено", icon = AppIcons.ListAlt)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = state.filtered, key = { it.id }) { service ->
                            ServiceRow(
                                service = service,
                                onEdit = { viewModel.startEditing(service) },
                                onDelete = { viewModel.delete(service) }
                            )
                        }
                    }
                }
            }
        }
    )

    state.editing?.let { item ->
        ServiceEditSheet(
            item = item,
            onSave = { viewModel.save(it) },
            onDismiss = { viewModel.startEditing(null) }
        )
    }
}

@Composable
private fun ServiceRow(service: ServiceItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp, shadowElevation = 1.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(service.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "${service.unit} · ${Formatters.moneyShort(service.price)} · ${service.category} · ${service.binding.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Редактировать", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Форма добавления/редактирования услуги (диалог). */
@Composable
fun ServiceEditSheet(
    item: ServiceItem,
    onSave: (ServiceItem) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(item.id) { androidx.compose.runtime.mutableStateOf(item.name) }
    var unit by remember(item.id) { androidx.compose.runtime.mutableStateOf(item.unit) }
    var price by remember(item.id) { androidx.compose.runtime.mutableStateOf(if (item.price > 0) item.price.toLong().toString() else "") }
    var category by remember(item.id) { androidx.compose.runtime.mutableStateOf(item.category) }
    var binding by remember(item.id) { androidx.compose.runtime.mutableStateOf(item.binding) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                SectionTitle(text = if (item.name.isBlank()) "Новая услуга" else "Редактирование")
                AppTextField(value = name, onValueChange = { name = it }, label = "Наименование", modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    AppTextField(value = unit, onValueChange = { unit = it }, label = "Ед. изм.", modifier = Modifier.weight(1f))
                    NumberField(value = price, onValueChange = { price = it }, label = "Цена", modifier = Modifier.weight(1f))
                }
                AppTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Категория",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                AppDropdown(
                    items = MkuBinding.entries,
                    selected = binding,
                    onSelect = { binding = it },
                    itemLabel = { it.title },
                    label = "Привязка к МКУ",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    PrimaryButton(
                        text = "Сохранить",
                        onClick = {
                            onSave(
                                item.copy(
                                    name = name.trim(),
                                    unit = unit.trim(),
                                    price = price.toDoubleOrNull() ?: 0.0,
                                    category = category.trim().ifBlank { "Разное" },
                                    binding = binding
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Add
                    )
                }
            }
        }
    }
}
