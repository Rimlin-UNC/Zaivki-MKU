package com.yamaster.manager.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Сжатие изображений для фотофиксации работ.
 * Цель — не более [TARGET_BYTES] (150 КБ) на фото при сохранении читаемости.
 */
object ImageCompressor {

    private const val TAG = "ImageCompressor"
    const val TARGET_BYTES = 150 * 1024
    private const val MAX_DIMENSION = 1600

    /**
     * Читает изображение из [uri], масштабирует и сжимает в JPEG.
     * @return JPEG-байты либо null при ошибке.
     */
    suspend fun compress(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val source = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null

            // 1. Узнаём размеры без загрузки в память целиком
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(source, 0, source.size, bounds)

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
            val decoded = BitmapFactory.decodeByteArray(
                source, 0, source.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return@withContext null

            // 2. Дожимаем по качеству до нужного размера файла
            var quality = 90
            var bytes: ByteArray
            do {
                val stream = ByteArrayOutputStream()
                decoded.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                bytes = stream.toByteArray()
                quality -= 10
            } while (bytes.size > TARGET_BYTES && quality > 20)

            if (decoded.isRecycled.not()) decoded.recycle()
            bytes
        }.onFailure {
            Log.e(TAG, "Не удалось сжать изображение: ${it.message}", it)
        }.getOrNull()
    }

    /** Степень прореживания: чтобы большая сторона была не больше [MAX_DIMENSION]. */
    private fun calculateInSampleSize(width: Int, height: Int): Int {
        val largest = max(width, height)
        if (largest <= MAX_DIMENSION) return 1
        val ratio = largest.toFloat() / MAX_DIMENSION
        return min(8, max(1, ratio.roundToInt()))
    }
}
