package com.yamaster.manager.core.util

import android.content.Context
import android.os.Build
import com.yamaster.manager.BuildConfig
import com.yamaster.manager.shared.util.Formatters
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Отчёт о состоянии приложения для поддержки (Standard Operating Procedure,
 * раздел 06 «Поддержка»).
 *
 * Содержит только технические данные: версия, устройство, объёмы данных.
 * Персональные данные заказчиков (ФИО, телефоны, адреса) в отчёт НЕ попадают.
 */
@Singleton
class DiagnosticsReporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun buildReport(
        ordersTotal: Int,
        ordersUnfinished: Int,
        servicesCount: Int,
        profilesCount: Int,
        photosCount: Int,
        photosSizeBytes: Long,
        databaseSizeBytes: Long
    ): String = buildString {
        appendLine("=== Ямастер · диагностический отчёт ===")
        appendLine("Сформирован: ${Formatters.dateTime(System.currentTimeMillis())}")
        appendLine()
        appendLine("[Приложение]")
        appendLine("Версия: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Сборка: ${BuildConfig.BUILD_TIMESTAMP}")
        appendLine("Application ID: ${BuildConfig.APPLICATION_ID}")
        appendLine("Тип сборки: ${if (BuildConfig.DEBUG) "debug" else "release"}")
        appendLine("Офлайн-режим: ${BuildConfig.OFFLINE_ONLY}")
        appendLine("API: ${BuildConfig.API_BASE_URL}")
        appendLine()
        appendLine("[Устройство]")
        appendLine("Модель: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        appendLine()
        appendLine("[Данные]")
        appendLine("Заявок всего: $ordersTotal (в работе: $ordersUnfinished)")
        appendLine("Услуг в каталоге: $servicesCount")
        appendLine("Профилей: $profilesCount")
        appendLine("Фотографий: $photosCount, объём: ${photosSizeBytes / 1024} КБ")
        appendLine("Размер БД: ${databaseSizeBytes / 1024} КБ")
        appendLine("Свободно на диске: ${freeSpaceMb()} МБ")
        appendLine()
        appendLine("=== конец отчёта ===")
    }

    /** Сохраняет отчёт в cache/export и возвращает файл для шаринга. */
    fun writeReport(report: String): File {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val file = File(dir, "yamaster_diagnostics_${Formatters.date(System.currentTimeMillis(), "yyyyMMdd_HHmm")}.txt")
        file.writeText(report, Charsets.UTF_8)
        return file
    }

    private fun freeSpaceMb(): Long = context.filesDir.usableSpace / (1024 * 1024)
}
