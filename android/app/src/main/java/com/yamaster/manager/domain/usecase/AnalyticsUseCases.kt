package com.yamaster.manager.domain.usecase

import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.repository.OrderRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

/** Статистика по месяцам. */
data class MonthStat(
    val label: String,
    val year: Int,
    val month: Int,
    val ordersCount: Int,
    val sum: Double
)

/** Популярная услуга (название + число упоминаний в заявках). */
data class TopService(val name: String, val count: Int, val sum: Double)

/** Сводка для экрана «Аналитика». */
data class AnalyticsSummary(
    val totalOrders: Int = 0,
    val totalSum: Double = 0.0,
    val avgCheck: Double = 0.0,
    val byStatus: Map<OrderStatus, Int> = emptyMap(),
    val monthly: List<MonthStat> = emptyList(),
    val topServices: List<TopService> = emptyList(),
    val unfinishedCount: Int = 0
)

/** Сбор аналитики по всем заявкам. */
class GetAnalyticsUseCase @Inject constructor(
    private val repository: OrderRepository
) {

    suspend operator fun invoke(monthsBack: Int = 6): AnalyticsSummary {
        val orders = repository.getAllOnce()
        if (orders.isEmpty()) return AnalyticsSummary()

        val byStatus = orders.groupingBy { it.status }.eachCount()
        val totalSum = orders.sumOf { it.total }
        val avgCheck = if (orders.isNotEmpty()) totalSum / orders.size else 0.0

        val monthFormatter = SimpleDateFormat("LLL yy", Locale("ru"))
        val monthly = (monthsBack - 1 downTo 0).map { offset ->
            // Отдельный календарь на каждый месяц, чтобы не портить состояние соседних итераций
            val monthStart = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
            val year = monthStart.get(Calendar.YEAR)
            val month = monthStart.get(Calendar.MONTH)
            val inMonth = orders.filter { order ->
                val orderDate = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                orderDate.get(Calendar.YEAR) == year && orderDate.get(Calendar.MONTH) == month
            }
            MonthStat(
                label = monthFormatter.format(monthStart.time),
                year = year,
                month = month,
                ordersCount = inMonth.size,
                sum = inMonth.sumOf { it.total }
            )
        }

        val topServices = orders.flatMap { it.items }
            .filter { it.isValid }
            .groupBy { it.name.trim().lowercase(Locale("ru")) }
            .map { (_, group) ->
                TopService(
                    name = group.first().name.trim(),
                    count = group.size,
                    sum = group.sumOf { it.sum }
                )
            }
            .sortedByDescending { it.count }
            .take(5)

        return AnalyticsSummary(
            totalOrders = orders.size,
            totalSum = totalSum,
            avgCheck = avgCheck,
            byStatus = byStatus,
            monthly = monthly,
            topServices = topServices,
            unfinishedCount = orders.count { it.status == OrderStatus.NEW || it.status == OrderStatus.IN_PROGRESS }
        )
    }
}
