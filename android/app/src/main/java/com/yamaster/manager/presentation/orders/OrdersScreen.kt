package com.yamaster.manager.presentation.orders

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.repository.SortOrder
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.ConfirmDialog
import com.yamaster.manager.presentation.components.EmptyState
import com.yamaster.manager.presentation.components.FilterChipRow
import com.yamaster.manager.presentation.components.StatusChip
import com.yamaster.manager.presentation.components.statusColors
import com.yamaster.manager.presentation.navigation.AppTab
import com.yamaster.manager.presentation.navigation.MainScaffold
import com.yamaster.manager.presentation.theme.Brand
import com.yamaster.manager.presentation.theme.AppIcons

/**
 * Главный экран: список заявок с поиском, фильтрами, сортировкой,
 * pull-to-refresh и смахиванием для удаления.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    onOpenOrder: (String) -> Unit,
    onCreateOrder: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenTab: (AppTab) -> Unit,
    viewModel: OrdersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var orderToDelete by remember { mutableStateOf<Order?>(null) }

    MainScaffold(
        title = "Заявки",
        subtitle = "Ямастер · Строительно-монтажные работы",
        selectedTab = AppTab.ORDERS,
        onTabSelected = onOpenTab,
        fabText = "Новая заявка",
        onFabClick = onCreateOrder,
        actions = {
            IconButton(onClick = onOpenScan) {
                Icon(AppIcons.QrCodeScanner, contentDescription = "Сканировать QR")
            }
            IconButton(onClick = { viewModel.exportCsv() }) {
                Icon(AppIcons.IosShare, contentDescription = "Экспорт CSV")
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CountersRow(counts = state.counts, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

                SearchField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                FilterChipRow(
                    items = filterItems(state.counts),
                    selectedKey = state.statusFilter,
                    onSelect = viewModel::onStatusFilter,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                SortRow(
                    sort = state.sort,
                    onSortChange = viewModel::onSortChange,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                if (state.orders.isEmpty()) {
                    EmptyState(
                        text = if (state.query.isBlank() && state.statusFilter == OrdersUiState.FILTER_ALL)
                            "Заявок пока нет. Нажмите «Новая заявка», чтобы создать первую."
                        else "Ничего не найдено",
                        icon = AppIcons.Description
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = state.orders, key = { it.id }) { order ->
                            SwipeToDeleteCard(
                                order = order,
                                onDelete = { orderToDelete = order },
                                onClick = { onOpenOrder(order.id) },
                                onPdf = { viewModel.exportPdf(order) },
                                currency = settings.currencySymbol,
                                datePattern = settings.datePattern
                            )
                        }
                    }
                }
            }
        }
    }

    orderToDelete?.let { order ->
        ConfirmDialog(
            title = "Удалить заявку?",
            text = "Заявка №${order.displayNumber} (${order.customerName}) будет удалена безвозвратно.",
            onConfirm = {
                viewModel.delete(order.id)
                orderToDelete = null
            },
            onDismiss = { orderToDelete = null }
        )
    }
}

/** Счётчики заявок по статусам. */
@Composable
private fun CountersRow(counts: Map<OrderStatus, Int>, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CounterCard(
            title = "Новых",
            value = counts[OrderStatus.NEW] ?: 0,
            color = Brand.Status.New,
            modifier = Modifier.weight(1f)
        )
        CounterCard(
            title = "В работе",
            value = counts[OrderStatus.IN_PROGRESS] ?: 0,
            color = Brand.Status.InProgress,
            modifier = Modifier.weight(1f)
        )
        CounterCard(
            title = "Готово",
            value = counts[OrderStatus.DONE] ?: 0,
            color = Brand.Status.Done,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CounterCard(
    title: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(targetValue = if (value > 0) 1f else 0.96f, label = "counter")
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.scaleCompat(scale)
            )
            Text(text = title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Modifier.scaleCompat(scale: Float): Modifier = this.scale(scale)

/** Поисковая строка. */
@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Поиск: имя, адрес, телефон, работа, № счёта") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp)
    )
}

/** Сортировка списка. */
@Composable
private fun SortRow(
    sort: SortOrder,
    onSortChange: (SortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            AppIcons.Sort,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        AppDropdown(
            items = SortOrder.entries,
            selected = sort,
            onSelect = onSortChange,
            itemLabel = { it.title },
            label = "Сортировка",
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp)
        )
    }
}

/** Карточка заявки со смахиванием для удаления. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteCard(
    order: Order,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onPdf: () -> Unit,
    currency: String,
    datePattern: String,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brand.Danger)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color.White)
            }
        }
    ) {
        OrderCard(
            order = order,
            onClick = onClick,
            onPdf = onPdf,
            currency = currency,
            datePattern = datePattern
        )
    }
}

/** Содержимое карточки заявки. */
@Composable
fun OrderCard(
    order: Order,
    onClick: () -> Unit,
    onPdf: () -> Unit,
    currency: String,
    datePattern: String,
    modifier: Modifier = Modifier
) {
    val (_, statusColor) = statusColors(order.status)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickableCompat { onClick() },
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Цветовая полоса статуса
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 56.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(statusColor)
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "№ ${order.displayNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    StatusChip(order.status, modifier = Modifier.padding(start = 8.dp))
                    Text(
                        text = Formatters.date(order.createdAt, datePattern),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    text = order.customerName.ifBlank { "Заказчик не указан" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (order.customerPhone.isNotBlank()) {
                    Text(
                        text = order.customerPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (order.customerAddress.isNotBlank()) {
                    Text(
                        text = order.customerAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${order.itemsCount} " +
                        Formatters.plural(order.itemsCount, "позиция", "позиции", "позиций"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.moneyShort(order.total, currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onPdf) {
                    Icon(AppIcons.Description, contentDescription = "Счёт PDF", tint = MaterialTheme.colorScheme.primary)
                }
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun Modifier.clickableCompat(onClick: () -> Unit): Modifier = this.clickable { onClick() }

/** Элементы фильтра со счётчиками. */
private fun filterItems(counts: Map<OrderStatus, Int>): List<Pair<String, String>> = listOf(
    OrdersUiState.FILTER_ALL to "Все (${counts.values.sum()})",
    OrderStatus.NEW.key to "Новые (${counts[OrderStatus.NEW] ?: 0})",
    OrderStatus.IN_PROGRESS.key to "В работе (${counts[OrderStatus.IN_PROGRESS] ?: 0})",
    OrderStatus.DONE.key to "Готово (${counts[OrderStatus.DONE] ?: 0})",
    OrderStatus.CANCELLED.key to "Отмены (${counts[OrderStatus.CANCELLED] ?: 0})"
)
