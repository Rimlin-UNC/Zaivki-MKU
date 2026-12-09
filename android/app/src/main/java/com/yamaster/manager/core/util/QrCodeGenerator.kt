package com.yamaster.manager.core.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import javax.inject.Inject
import javax.inject.Singleton

/** Генерация QR-кодов (ZXing) для заявок и реквизитов оплаты. */
@Singleton
class QrCodeGenerator @Inject constructor() {

    /**
     * @param content содержимое кода (например, yamaster://order/0007)
     * @param size сторона итогового Bitmap в пикселях
     */
    fun generate(content: String, size: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bitmap = createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap[x, y] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        bitmap
    }.getOrNull()

    /** Ссылка на заявку — содержимое QR-кода. */
    fun orderLink(orderId: String, invoiceNumber: String?): String =
        if (invoiceNumber.isNullOrBlank()) "yamaster://order/$orderId" else "yamaster://invoice/$invoiceNumber"

    /** Строка для оплаты по реквизитам (понимают многие банковские приложения). */
    fun paymentPayload(
        profileName: String,
        inn: String,
        bik: String,
        account: String,
        amount: Double,
        purpose: String
    ): String = buildString {
        append("ST00012|Name=").append(profileName.take(160))
        append("|PersonalAcc=").append(account.filter { it.isDigit() })
        append("|BankName=").append("Ямастер")
        append("|BIC=").append(bik.filter { it.isDigit() })
        append("|CorrespAcc=").append("30101810145250000974")
        append("|PayeeINN=").append(inn.filter { it.isDigit() })
        append("|Sum=").append((amount * 100).toLong())
        append("|Purpose=").append(purpose.take(210))
    }
}
