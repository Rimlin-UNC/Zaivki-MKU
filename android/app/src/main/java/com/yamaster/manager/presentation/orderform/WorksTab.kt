package com.yamaster.manager.presentation.orderform

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.model.WorkItem
import com.yamaster.manager.domain.model.WorkPhoto
import com.yamaster.manager.presentation.components.AppCard
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTextField
import com.yamaster.manager.presentation.components.FilterChipRow
import com.yamaster.manager.presentation.components.NumberField
import com.yamaster.manager.presentation.components.PhotoSection
import com.yamaster.manager.presentation.components.ReorderableList
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.theme.AppIcons

/** Вкладка 2 — «Работы». */
@Composable
fun WorksTab(
    state: OrderFormUiState,
    services: List<ServiceItem>,
    onAddFromCatalog: (ServiceItem) -> Unit,
    onAddEmpty: () -> Unit,
    onUpdateWork: (String, String?, String?, Double?, Double?) -> Unit,
    onRemoveWork: (String) -> Unit,
    onMoveWork: (Int, Int) -> Unit,
    onAddPhoto: (String) -> Unit,
    onRemovePhoto: (WorkPhoto) -> Unit,
    onOpenPhoto: (WorkPhoto) -> Unit,
    onOpenCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bindingFilter by remember { mutableStateOf(MkuBinding.COMMON) }
    var query by remember { mutableStateOf("") }
    val filteredServices = remember(services, bindingFilter, query) {
        services
            .filter { bindingFilter == MkuBinding.COMMON || it.binding == bindingFilter || it.binding == MkuBinding.COMMON }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .take(100)
    }
    var selectedService by remember { mutableStateOf<ServiceItem?>(null) }

    Column(modifier = modifier) {
        // ---------- Добавление из каталога ----------
        AppCard(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(text = "Добавить из каталога", icon = AppIcons.ListAlt)
            FilterChipRow(
                items = MkuBinding.entries.map { it.key to it.title },
                selectedKey = bindingFilter.key,
                onSelect = { key -> bindingFilter = MkuBinding.fromKey(key) }
            )
            AppTextField(
                value = query,
                onValueChange = { query = it },
                label = "Поиск услуги",
                leadingIcon = Icons.Default.Search,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            AppDropdown(
                items = filteredServices,
                selected = selectedService,
                onSelect = { selectedService = it },
                itemLabel = { it.name },
                label = "Услуга",
                supportingText = { "${it.unit} · ${Formatters.moneyShort(it.price)} · ${it.category}" },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { selectedService?.let(onAddFromCatalog) },
                    enabled = selectedService != null,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Добавить", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(onClick = onOpenCatalog, shape = MaterialTheme.shapes.small) {
                    Text("Каталог")
                }
            }
        }

        // ---------- Список работ ----------
        if (state.items.isEmpty()) {
            Text(
                text = "Работ не добавлено. Выберите услугу из каталога или добавьте пустую позицию вручную.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        } else {
            ReorderableList(
                items = state.items,
                keyOf = { it.id },
                onReorder = { from, to -> onMoveWork(from, to) },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) { item, index, isDragging, itemModifier ->
                WorkItemCard(
                    item = item,
                    index = index,
                    isDragging = isDragging,
                    services = services,
                    onUpdate = onUpdateWork,
                    onRemove = onRemoveWork,
                    onAddPhoto = onAddPhoto,
                    onRemovePhoto = onRemovePhoto,
                    onOpenPhoto = onOpenPhoto,
                    modifier = itemModifier.padding(vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onAddEmpty, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Добавить работу вручную", modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

/** Карточка одной работы: поля, сумма и фотографии. */
@Composable
private fun WorkItemCard(
    item: WorkItem,
    index: Int,
    isDragging: Boolean,
    services: List<ServiceItem>,
    onUpdate: (String, String?, String?, Double?, Double?) -> Unit,
    onRemove: (String) -> Unit,
    onAddPhoto: (String) -> Unit,
    onRemovePhoto: (WorkPhoto) -> Unit,
    onOpenPhoto: (WorkPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation = if (isDragging) 8.dp else 2.dp
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = elevation,
        shadowElevation = elevation,
        border = if (isDragging) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    AppIcons.DragHandle,
                    contentDescription = "Перетащить",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Работа №${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                )
                Text(
                    text = Formatters.moneyShort(item.sum),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { onRemove(item.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить работу", tint = MaterialTheme.colorScheme.error)
                }
            }

            var nameQuery by remember(item.id) { mutableStateOf(item.name) }
            AppTextField(
                value = nameQuery,
                onValueChange = { value ->
                    nameQuery = value
                    onUpdate(item.id, value, null, null, null)
                },
                label = "Наименование",
                modifier = Modifier.fillMaxWidth()
            )

            // Автодополнение: подставляем цену и единицу из каталога
            val suggestions = remember(nameQuery, services) {
                if (nameQuery.length < 2) emptyList()
                else services.filter { it.name.contains(nameQuery, ignoreCase = true) }.take(5)
            }
            if (suggestions.isNotEmpty() && nameQuery != suggestions.firstOrNull()?.name) {
                Column {
                    suggestions.forEach { service ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clickableCompat {
                                    nameQuery = service.name
                                    onUpdate(item.id, service.name, service.unit, null, service.price)
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${service.name} · ${service.unit} · ${Formatters.moneyShort(service.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppTextField(
                    value = item.unit,
                    onValueChange = { onUpdate(item.id, null, it, null, null) },
                    label = "Ед. изм.",
                    modifier = Modifier.weight(1f)
                )
                NumberField(
                    value = item.quantity.toPlainString(),
                    onValueChange = { onUpdate(item.id, null, null, it.toDoubleOrNull() ?: 0.0, null) },
                    label = "Кол-во",
                    modifier = Modifier.weight(1f)
                )
                NumberField(
                    value = item.price.toPlainString(),
                    onValueChange = { onUpdate(item.id, null, null, null, it.toDoubleOrNull() ?: 0.0) },
                    label = "Цена",
                    modifier = Modifier.weight(1f)
                )
            }

            PhotoSection(
                photos = item.photos,
                onAddClick = { onAddPhoto(item.id) },
                onRemove = onRemovePhoto,
                onOpen = onOpenPhoto,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

private fun Double.toPlainString(): String =
    if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()

private fun Modifier.clickableCompat(onClick: () -> Unit): Modifier = this.clickable { onClick() }
