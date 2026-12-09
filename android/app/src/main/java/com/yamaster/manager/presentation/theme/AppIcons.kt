package com.yamaster.manager.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Собственные векторные иконки приложения.
 *
 * Почему не `material-icons-extended`: этот пакет содержит ~2500 иконок (~10 тысяч классов),
 * из-за чего этап dexing требует больше 1.5 ГБ памяти и на машинах с 2 ГБ ОЗУ
 * сборка падает с OOM. Здесь определены только те 27 иконок, которые реально
 * используются, — это экономит память при сборке и уменьшает размер APK.
 *
 * Иконки рисуются в координатах 24×24 и окрашиваются параметром `tint`
 * (как и стандартные Material-иконки).
 */
object AppIcons {

    // ---------- Документы и финансы ----------

    /** Сохранить (дискета). */
    val Save: ImageVector by lazy {
        outlined(
            "M3 4h18v16H3V4z",
            "M7 5h10v6H7V5z",
            "M7 15h10v3H7v-3z"
        )
    }

    /** Документ / описание. */
    val Description: ImageVector by lazy {
        outlined(
            "M5 2h9l5 5v15H5V2z",
            "M8 10h8v1.5H8V10z",
            "M8 13.5h8V15H8v-1.5z",
            "M8 17h5v1.5H8V17z"
        )
    }

    /** Чек / счёт. */
    val Receipt: ImageVector by lazy {
        outlined(
            "M5 2h14v20l-2.3-1.7L14.4 22l-2.3-1.7L9.8 22l-2.3-1.7L5.2 22V2z",
            "M8 7h8v1.5H8V7z",
            "M8 10.5h8V12H8v-1.5z",
            "M8 14h5v1.5H8V14z"
        )
    }

    /** Список с пунктами. */
    val ListAlt: ImageVector by lazy {
        outlined(
            "M4 4h16v16H4V4z",
            "M7 8h10v1.5H7V8z",
            "M7 11.5h10V13H7v-1.5z",
            "M7 15h7v1.5H7V15z"
        )
    }

    /** Банковские реквизиты. */
    val AccountBalance: ImageVector by lazy {
        filled(
            "M12 2l10 5H2l10-5z",
            "M5 9h2v8H5V9z",
            "M11 9h2v8h-2V9z",
            "M17 9h2v8h-2V9z",
            "M3 19h18v2H3v-2z"
        )
    }

    /** Деньги. */
    val AttachMoney: ImageVector by lazy {
        outlined(
            "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z",
            "M13 16.5h-2v-1H9.8v-1.6h.4v-4.8h-.4V8.5H11v-1h2v1h1.2v1.6h-.4v4.8h.4v1.6H13v1z"
        )
    }

    // ---------- Графики ----------

    /** Отчёт (столбцы в карточке). */
    val Assessment: ImageVector by lazy {
        outlined(
            "M4 4h16v16H4V4z",
            "M7 15h2v3H7v-3z",
            "M11 11h2v7h-2v-7z",
            "M15 7h2v11h-2V7z"
        )
    }

    /** Столбчатая диаграмма. */
    val BarChart: ImageVector by lazy {
        filled(
            "M4 20h3v-8H4v8z",
            "M10.5 20h3V4h-3v16z",
            "M17 20h3V9h-3v11z",
            "M2 22h20v1H2v-1z"
        )
    }

    /** Рост (тренд вверх). */
    val TrendingUp: ImageVector by lazy {
        filled("M12 4l8 9h-5v7H9v-7H4l8-9z")
    }

    // ---------- Фото и камера ----------

    /** Камера. */
    val PhotoCamera: ImageVector by lazy {
        outlined(
            "M4 7h3.5l1.5-2h6l1.5 2H20v12H4V7z",
            "M12 9.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z"
        )
    }

    /** Галерея. */
    val PhotoLibrary: ImageVector by lazy {
        outlined(
            "M3 4h18v16H3V4z",
            "M5 6h5v4H5V6z",
            "M5 12h5v4H5v-4z",
            "M12 6h8v10h-8V6z"
        )
    }

    /** Добавить фото. */
    val AddAPhoto: ImageVector by lazy {
        outlined(
            "M4 7h3.5l1.5-2h6l1.5 2H20v12H4V7z",
            "M12 9.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z"
        )
    }

    /** Сканирование QR-кода. */
    val QrCodeScanner: ImageVector by lazy {
        filled(
            "M3 3h6v2H5v4H3V3z",
            "M15 3h6v6h-2V5h-4V3z",
            "M3 15h2v4h4v2H3v-6z",
            "M21 15h-2v6h-6v-2h6v-4z",
            "M2 11h20v2H2v-2z"
        )
    }

    // ---------- Данные и резервное копирование ----------

    /** Экспорт / резервная копия. */
    val Backup: ImageVector by lazy {
        filled(
            "M12 3l5 5h-3v7h-4V8H7l5-5z",
            "M5 18h14v2H5v-2z"
        )
    }

    /** Восстановление. */
    val Restore: ImageVector by lazy {
        filled("M12 5V2L7.5 6.5 12 11V8a6 6 0 1 1-6 6H4a8 8 0 1 0 8-8z")
    }

    /** Скачать файл. */
    val FileDownload: ImageVector by lazy {
        filled(
            "M11 3h2v9.2l3-3 1.4 1.4L12 16.4 6.6 11l1.4-1.4 3 3V3z",
            "M5 19h14v2H5v-2z"
        )
    }

    /** Поделиться. */
    val IosShare: ImageVector by lazy {
        filled(
            "M12 3l4 4h-3v8h-2V7H8l4-4z",
            "M4 12h2v7h12v-7h2v9H4v-9z"
        )
    }

    // ---------- Прочее ----------

    /** Организация. */
    val Business: ImageVector by lazy {
        outlined(
            "M3 3h11v18H3V3z",
            "M6 6h2v2H6V6z",
            "M9.5 6h2v2h-2V6z",
            "M6 10h2v2H6v-2z",
            "M9.5 10h2v2h-2v-2z",
            "M6 14h5v7H6v-7z",
            "M16 8h6v13h-6V8z",
            "M18 11h2v2h-2v-2z",
            "M18 15h2v2h-2v-2z"
        )
    }

    /** Тёмная тема. */
    val DarkMode: ImageVector by lazy {
        filled("M12 3a9 9 0 1 0 9 9 7 7 0 0 1-9-9z")
    }

    /** Внешний вид / оформление. */
    val Palette: ImageVector by lazy {
        outlined(
            "M12 3a9 9 0 0 0 0 18c1.1 0 2-.9 2-2 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.2 0-1.1.9-2 2-2H16.5A3.5 3.5 0 0 0 20 12C20 6.6 16.5 3 12 3z",
            "M7.5 10a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z",
            "M12 6.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z",
            "M16.5 7.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z"
        )
    }

    /** Отпечаток пальца (биометрия). */
    val Fingerprint: ImageVector by lazy {
        filled(
            "M12 3a9 9 0 0 0-9 9v2h2v-2a7 7 0 0 1 14 0v1h2v-1a9 9 0 0 0-9-9z",
            "M12 8a4 4 0 0 0-4 4v3h2v-3a2 2 0 0 1 4 0v4h2v-4a4 4 0 0 0-4-4z",
            "M12 15v4h2v-4h-2z"
        )
    }

    /** Вибрация. */
    val Vibration: ImageVector by lazy {
        outlined(
            "M2 9h3v6H2V9z",
            "M19 9h3v6h-3V9z",
            "M7 6h10v12H7V6z",
            "M9 8h6v8H9V8z"
        )
    }

    /** Ручка перетаскивания. */
    val DragHandle: ImageVector by lazy {
        filled(
            "M9 5.5h6v2H9v-2z",
            "M9 11h6v2H9v-2z",
            "M9 16.5h6v2H9v-2z"
        )
    }

    /** Ошибка. */
    val Error: ImageVector by lazy {
        outlined(
            "M12 2L1 21h22L12 2z",
            "M13 16h-2v2h2v-2z",
            "M13 10h-2v4h2v-4z"
        )
    }

    /** Раскрыть (шеврон вниз). */
    val ExpandMore: ImageVector by lazy {
        filled("M7 10l5 5 5-5z")
    }

    /** Сортировка. */
    val Sort: ImageVector by lazy {
        filled(
            "M4 7h11v2H4V7z",
            "M4 12h8v2H4v-2z",
            "M4 17h5v2H4v-2z",
            "M16 3l4 4h-3v8h-2V7h-3l4-4z"
        )
    }

    /** Звезда (контур) — «сделать активным». */
    val StarBorder: ImageVector by lazy {
        outlined(
            "M12 8.6l2.4 4.9 5.4.8-3.9 3.8.9 5.4-4.8-2.5-4.8 2.5.9-5.4L4.2 14.3l5.4-.8L12 8.6m0-2L9.2 12 4 12.8l3.8 3.7-.9 5.2 5.1-2.7 5.1 2.7-.9-5.2L20 12.8 14.8 12 12 6.6z"
        )
    }

    /** Поддержка (наушники с микрофоном). */
    val Support: ImageVector by lazy {
        filled(
            "M4 13v-1a8 8 0 0 1 16 0v1h-2v-1a6 6 0 0 0-12 0v1H4z",
            "M4 13h3v6H4a1 1 0 0 1-1-1v-4a1 1 0 0 1 1-1z",
            "M17 13h3a1 1 0 0 1 1 1v4a1 1 0 0 1-1 1h-3v-6z",
            "M10 20h4v2h-6v-2h2z"
        )
    }
}

// ---------- Вспомогательные построители ----------

/** Иконка из одной или нескольких фигур (заливка NonZero). */
private fun filled(vararg pathData: String): ImageVector = build(PathFillType.NonZero, pathData)

/** Иконка с «дырками»: вложенные контуры вырезаются (EvenOdd). */
private fun outlined(vararg pathData: String): ImageVector = build(PathFillType.EvenOdd, pathData)

private fun build(fillType: PathFillType, pathData: Array<out String>): ImageVector {
    return ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        pathData.forEach { data ->
            // Для каждого контура — свой парсер: PathParser накапливает узлы.
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                pathFillType = fillType,
                fill = SolidColor(Color.Black)
            )
        }
    }.build()
}