package com.yamaster.manager.presentation.theme

import androidx.compose.ui.graphics.Color

/**
 * Фирменная палитра приложения «Ямастер».
 * Основной цвет — оранжевый, вторичный — чёрный, акцент — светло-оранжевый.
 */
object Brand {
    // Оранжевая гамма
    val Orange = Color(0xFFF57C00)          // основной
    val OrangeDeep = Color(0xFFE65100)      // тёмно-оранжевый (primaryVariant)
    val OrangeBright = Color(0xFFFF6D00)    // насыщенный
    val OrangeAccent = Color(0xFFFFAB00)    // акцент/подсветка
    val OrangeSoft = Color(0xFFFFE0B2)      // светлая заливка
    val OrangeSoftDark = Color(0xFF4A2C0A)  // светлая заливка для тёмной темы

    // Нейтральные
    val Black = Color(0xFF1A1A1A)           // вторичный / фон тёмной темы
    val BlackDeep = Color(0xFF121212)       // фон тёмной темы (Material)
    val DarkGray = Color(0xFF333333)
    val Gray = Color(0xFF888888)
    val LightGray = Color(0xFFF5F5F5)       // фон светлой темы
    val White = Color(0xFFFFFFFF)

    // Поверхности тёмной темы
    val SurfaceDark = Color(0xFF1E1E1E)
    val SurfaceVariantDark = Color(0xFF2A2A2A)

    // Служебные
    val Success = Color(0xFF43A047)
    val SuccessSoft = Color(0xFFE8F5E9)
    val Danger = Color(0xFFE53935)
    val DangerSoft = Color(0xFFFFEBEE)
    val Info = Color(0xFF1E88E5)
    val InfoSoft = Color(0xFFE3F2FD)
    val Warning = Color(0xFFFB8C00)
    val WarningSoft = Color(0xFFFFF3E0)

    /** Цвета статусов заявки. */
    object Status {
        val New = Info
        val NewBg = InfoSoft
        val InProgress = Orange
        val InProgressBg = Color(0xFFFFF3E0)
        val Done = Success
        val DoneBg = SuccessSoft
        val Cancelled = Gray
        val CancelledBg = Color(0xFFEEEEEE)
    }
}
