package com.yamaster.manager.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.yamaster.manager.presentation.theme.AppIcons

/** Маршруты приложения. */
object Routes {
    const val ORDERS = "orders"
    const val ORDER_FORM = "order?orderId={orderId}"
    const val CATALOG = "catalog"
    const val PROFILES = "profiles"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val SCAN = "scan"

    fun orderForm(orderId: String? = null): String =
        if (orderId.isNullOrBlank()) "order" else "order?orderId=$orderId"
}

/** Вкладки нижней навигации. */
enum class AppTab(
    val route: String,
    val icon: ImageVector,
    val title: String
) {
    ORDERS(Routes.ORDERS, Icons.Default.Home, "Заявки"),
    CATALOG(Routes.CATALOG, AppIcons.ListAlt, "Услуги"),
    PROFILES(Routes.PROFILES, AppIcons.Business, "Профили"),
    ANALYTICS(Routes.ANALYTICS, AppIcons.Assessment, "Аналитика"),
    SETTINGS(Routes.SETTINGS, Icons.Default.Settings, "Настройки")
}

/** Ссылки, которые понимает приложение (шорткаты и QR-коды). */
object DeepLinks {
    const val NEW_ORDER = "yamaster://order/new"
    const val SCAN = "yamaster://scan"
    const val INVOICE_PREFIX = "yamaster://invoice/"
    const val ORDER_PREFIX = "yamaster://order/"
}
