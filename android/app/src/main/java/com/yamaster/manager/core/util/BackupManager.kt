package com.yamaster.manager.core.util

import android.content.Context
import com.google.gson.Gson
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.ServiceItem
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Полный архив данных приложения для резервного копирования. */
data class BackupPayload(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val orders: List<Order> = emptyList(),
    val services: List<ServiceItem> = emptyList(),
    val profiles: List<CompanyProfile> = emptyList()
)

/**
 * Резервное копирование и восстановление данных в JSON.
 * Файл можно сохранить в любое место через системный шаринг (Google Drive, почта и т.д.).
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson
) {

    /** Создаёт файл бэкапа во внутренней директории. */
    fun createBackup(
        orders: List<Order>,
        services: List<ServiceItem>,
        profiles: List<CompanyProfile>
    ): File {
        val dir = File(context.filesDir, "backup").apply { mkdirs() }
        val file = File(dir, "yamaster_backup_${Formatters.date(System.currentTimeMillis(), "yyyyMMdd_HHmm")}.json")
        val payload = BackupPayload(orders = orders, services = services, profiles = profiles)
        file.writeText(gson.toJson(payload), Charsets.UTF_8)
        return file
    }

    /** Читает бэкап из файла. */
    fun readBackup(uri: android.net.Uri): BackupPayload? = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return null
        gson.fromJson(text, BackupPayload::class.java)
    }.getOrNull()
}
