package com.yamaster.manager.presentation.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.usecase.MonthStat
import com.yamaster.manager.domain.usecase.TopService
import com.yamaster.manager.presentation.components.AppCard
import com.yamaster.manager.presentation.components.EmptyState
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.components.statusColors
import com.yamaster.manager.presentation.navigation.AppTab
import com.yamaster.manager.presentation.navigation.MainScaffold
import com.yamaster.manager.presentation.theme.Brand
import com.yamaster.manager.presentation.theme.AppIcons

/** Экран аналитики: суммы, статусы, динамика по месяцам, топ услуг. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onOpenTab: (AppTab) -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var isRefreshing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    MainScaffold(
        title = "Аналитика",
        selectedTab = AppTab.ANALYTICS,
        onTabSelected = onOpenTab,
        actions = {
            IconButton(onClick = {
                isRefreshing = true
                viewModel.refresh()
                isRefreshing = false
            }) {
                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                viewModel.refresh()
                isRefreshing = false
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (data.totalOrders == 0) {
                EmptyState(
                    text = "Пока нет данных для аналитики. Создайте несколько заявок.",
                    icon = AppIcons.BarChart
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(
                                title = "Заявок",
                                value = data.totalOrders.toString(),
                                color = Brand.Orange,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Сумма",
                                value = Formatters.moneyShort(data.totalSum, settings.currencySymbol),
                                color = Brand.Success,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Средний чек",
                                value = Formatters.moneyShort(data.avgCheck, settings.currencySymbol),
                                color = Brand.Info,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item { StatusDistribution(data) }
                    item { MonthlyChart(stats = data.monthly, currency = settings.currencySymbol) }
                    item { TopServicesBlock(services = data.topServices, currency = settings.currencySymbol) }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
    }
}

/** Распределение заявок по статусам. */
@Composable
private fun StatusDistribution(data: com.yamaster.manager.domain.usecase.AnalyticsSummary) {
    AppCard {
        SectionTitle(text = "Заявки по статусам", icon = AppIcons.Description)
        OrderStatus.entries.forEach { status ->
            val count = data.byStatus[status] ?: 0
            val fraction = if (data.totalOrders == 0) 0f else count.toFloat() / data.totalOrders
            val (_, color) = statusColors(status)
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(status.title, style = MaterialTheme.typography.bodyMedium)
                    Text(count.toString(), style = MaterialTheme.typography.bodyMedium, color = color)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(8.dp)
                            .background(color, RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

/** Динамика по месяцам: количество заявок и сумма. */
@Composable
private fun MonthlyChart(stats: List<MonthStat>, currency: String) {
    AppCard {
        SectionTitle(text = "Динамика по месяцам", icon = AppIcons.TrendingUp)
        val maxSum = stats.maxOfOrNull { it.sum }?.takeIf { it > 0 } ?: 1.0
        val maxCount = stats.maxOfOrNull { it.ordersCount }?.takeIf { it > 0 } ?: 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.forEach { stat ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = Formatters.moneyShort(stat.sum, currency).replace(" " + currency, ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(((stat.sum / maxSum) * 90f).toInt().coerceAtLeast(4).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(Brand.Orange)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(((stat.ordersCount.toFloat() / maxCount) * 24f).toInt().coerceAtLeast(2).dp)
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brand.OrangeAccent)
                    )
                    Text(stat.label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Топ-5 самых популярных услуг. */
@Composable
private fun TopServicesBlock(services: List<TopService>, currency: String) {
    AppCard {
        SectionTitle(text = "Топ-5 услуг", icon = AppIcons.AttachMoney)
        if (services.isEmpty()) {
            Text("Нет данных", style = MaterialTheme.typography.bodyMedium)
        } else {
            services.forEachIndexed { index, service ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${index + 1}. ${service.name}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("${service.count} × ${Formatters.moneyShort(service.sum, currency)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
