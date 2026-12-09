package com.yamaster.manager.presentation.theme

import android.app.Activity
import com.yamaster.manager.domain.model.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Светлая цветовая схема в фирменной гамме. */
private val LightColors = lightColorScheme(
    primary = Brand.Orange,
    onPrimary = Brand.White,
    primaryContainer = Brand.OrangeSoft,
    onPrimaryContainer = Brand.OrangeDeep,
    secondary = Brand.Black,
    onSecondary = Brand.White,
    secondaryContainer = Color(0xFFEDEDED),
    onSecondaryContainer = Brand.Black,
    tertiary = Brand.OrangeAccent,
    onTertiary = Brand.Black,
    background = Brand.LightGray,
    onBackground = Brand.Black,
    surface = Brand.White,
    onSurface = Brand.Black,
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Brand.DarkGray,
    outline = Color(0xFFDDDDDD),
    error = Brand.Danger,
    onError = Brand.White
)

/** Тёмная цветовая схема в фирменной гамме. */
private val DarkColors = darkColorScheme(
    primary = Brand.Orange,
    onPrimary = Brand.White,
    primaryContainer = Brand.OrangeSoftDark,
    onPrimaryContainer = Brand.OrangeSoft,
    secondary = Brand.OrangeAccent,
    onSecondary = Brand.Black,
    secondaryContainer = Brand.DarkGray,
    onSecondaryContainer = Brand.White,
    tertiary = Brand.OrangeAccent,
    onTertiary = Brand.Black,
    background = Brand.BlackDeep,
    onBackground = Brand.White,
    surface = Brand.SurfaceDark,
    onSurface = Brand.White,
    surfaceVariant = Brand.SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFCCCCCC),
    outline = Color(0xFF3A3A3A),
    error = Brand.Danger,
    onError = Brand.White
)

/**
 * Корневая тема приложения.
 *
 * @param themeMode режим, выбранный пользователем (системный по умолчанию)
 */
@Composable
fun YamasterTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
