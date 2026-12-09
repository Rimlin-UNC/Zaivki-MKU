package com.yamaster.manager.core.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yamaster.manager.R
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.repository.OrderRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Ежедневное напоминание о незавершённых заявках (WorkManager).
 * Работает офлайн: данные берутся из локальной базы Room.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val orderRepository: OrderRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        val orders = orderRepository.getAllOnce()
        val unfinished = orders.filter {
            it.status == com.yamaster.manager.domain.model.OrderStatus.NEW ||
                it.status == com.yamaster.manager.domain.model.OrderStatus.IN_PROGRESS
        }
        if (unfinished.isNotEmpty()) {
            NotificationHelper(appContext).showUnfinished(
                count = unfinished.size,
                sum = unfinished.sumOf { it.total }
            )
        }
        Result.success()
    }.getOrDefault(Result.success())

    companion object {
        private const val WORK_NAME = "yamaster_reminders"
        private const val NOTIFICATION_ID = 2001
    }
}

/** Планировщик периодических напоминаний. */
object ReminderScheduler {

    fun enable(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(8, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "yamaster_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("yamaster_reminders")
    }
}

/** Локальные уведомления приложения. */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_REMINDERS = "yamaster_reminders"
        const val CHANNEL_STATUS = "yamaster_status"
        private const val ID_UNFINISHED = 2001
        private const val ID_STATUS = 2002
    }

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.notification_channel_reminders_desc) }
        val status = NotificationChannel(
            CHANNEL_STATUS,
            "Статусы заявок",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(status)
    }

    fun showUnfinished(count: Int, sum: Double) {
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notification_unfinished_title))
            .setContentText(
                "В работе: ${Formatters.plural(count, "заявка", "заявки", "заявок")} " +
                    "на сумму ${Formatters.moneyShort(sum)}"
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        notifySafe(ID_UNFINISHED, notification)
    }

    fun showStatusChanged(number: String, statusTitle: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Заявка №$number")
            .setContentText("Статус изменён: $statusTitle")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        notifySafe(ID_STATUS, notification)
    }

    private fun notifySafe(id: Int, notification: android.app.Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                androidx.core.content.PermissionChecker.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == androidx.core.content.PermissionChecker.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(id, notification)
            }
        }
    }
}
