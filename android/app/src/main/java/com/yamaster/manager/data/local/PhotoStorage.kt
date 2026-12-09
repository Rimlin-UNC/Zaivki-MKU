package com.yamaster.manager.data.local

import android.content.Context
import android.net.Uri
import android.util.Log
import com.yamaster.manager.core.util.ImageCompressor
import com.yamaster.manager.domain.model.WorkPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Хранилище фотографий работ во внутренней директории приложения.
 * Сжатые JPEG лежат в filesDir/photos/<orderId>/, в БД хранится только путь.
 */
@Singleton
class PhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val root: File
        get() = File(context.filesDir, "photos").apply { mkdirs() }

    /** Сохраняет (со сжатием) фото и возвращает доменную модель. */
    suspend fun save(orderId: String, workItemId: String, uri: Uri): WorkPhoto? {
        val bytes = ImageCompressor.compress(context, uri) ?: return null
        val dir = File(root, orderId).apply { mkdirs() }
        val file = File(dir, "${workItemId}_${UUID.randomUUID()}.jpg")
        return runCatching {
            file.writeBytes(bytes)
            WorkPhoto(
                id = UUID.randomUUID().toString(),
                workItemId = workItemId,
                orderId = orderId,
                path = file.absolutePath,
                createdAt = System.currentTimeMillis()
            )
        }.onFailure {
            Log.e(TAG, "Ошибка сохранения фото: ${it.message}", it)
        }.getOrNull()
    }

    fun fileOf(path: String): File = File(path)

    /** Удаляет файлы фотографий конкретной заявки. */
    suspend fun deleteOrderPhotos(orderId: String) {
        runCatching { File(root, orderId).deleteRecursively() }
    }

    suspend fun deleteFile(path: String) {
        runCatching { File(path).delete() }
    }

    /** Размер кэша фотографий (для экрана настроек). */
    fun photosSizeBytes(): Long = runCatching { root.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)

    private companion object {
        const val TAG = "PhotoStorage"
    }
}
