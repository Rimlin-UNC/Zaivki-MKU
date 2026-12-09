package com.yamaster.manager.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yamaster.manager.presentation.analytics.AnalyticsScreen
import com.yamaster.manager.presentation.catalog.CatalogScreen
import com.yamaster.manager.presentation.orderform.OrderFormScreen
import com.yamaster.manager.presentation.orders.OrdersScreen
import com.yamaster.manager.presentation.profiles.ProfilesScreen
import com.yamaster.manager.presentation.qr.QrScanScreen
import com.yamaster.manager.presentation.settings.SettingsScreen

private const val ANIM_MS = 300

/** Граф навигации приложения с плавными переходами (300 мс). */
@Composable
fun AppNavGraph(startDestination: String = Routes.ORDERS) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(animationSpec = tween(ANIM_MS)) },
        exitTransition = { fadeOut(animationSpec = tween(ANIM_MS)) }
    ) {
        composable(
            route = Routes.ORDERS,
            enterTransition = { slideInHorizontally(animationSpec = tween(ANIM_MS)) { it / 6 } + fadeIn(tween(ANIM_MS)) },
            exitTransition = { slideOutHorizontally(animationSpec = tween(ANIM_MS)) { -it / 6 } + fadeOut(tween(ANIM_MS)) }
        ) {
            OrdersScreen(
                onOpenOrder = { navController.navigate(Routes.orderForm(it)) },
                onCreateOrder = { navController.navigate(Routes.orderForm()) },
                onOpenScan = { navController.navigate(Routes.SCAN) },
                onOpenTab = { tab -> navController.navigate(tab.route) { launchSingleTop = true } }
            )
        }

        composable(
            route = Routes.ORDER_FORM,
            arguments = listOf(
                navArgument("orderId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(ANIM_MS)) },
            exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(ANIM_MS)) }
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId")
            OrderFormScreen(
                orderId = orderId,
                onBack = { navController.popBackStack() },
                onOpenCatalog = { navController.navigate(Routes.CATALOG) }
            )
        }

        composable(
            route = Routes.CATALOG,
            enterTransition = { slideInHorizontally(animationSpec = tween(ANIM_MS)) { it / 6 } + fadeIn(tween(ANIM_MS)) },
            exitTransition = { slideOutHorizontally(animationSpec = tween(ANIM_MS)) { -it / 6 } + fadeOut(tween(ANIM_MS)) }
        ) {
            CatalogScreen(onOpenTab = { tab -> navController.navigate(tab.route) { launchSingleTop = true } })
        }

        composable(
            route = Routes.PROFILES,
            enterTransition = { slideInHorizontally(animationSpec = tween(ANIM_MS)) { it / 6 } + fadeIn(tween(ANIM_MS)) },
            exitTransition = { slideOutHorizontally(animationSpec = tween(ANIM_MS)) { -it / 6 } + fadeOut(tween(ANIM_MS)) }
        ) {
            ProfilesScreen(onOpenTab = { tab -> navController.navigate(tab.route) { launchSingleTop = true } })
        }

        composable(
            route = Routes.ANALYTICS,
            enterTransition = { slideInHorizontally(animationSpec = tween(ANIM_MS)) { it / 6 } + fadeIn(tween(ANIM_MS)) },
            exitTransition = { slideOutHorizontally(animationSpec = tween(ANIM_MS)) { -it / 6 } + fadeOut(tween(ANIM_MS)) }
        ) {
            AnalyticsScreen(onOpenTab = { tab -> navController.navigate(tab.route) { launchSingleTop = true } })
        }

        composable(
            route = Routes.SETTINGS,
            enterTransition = { slideInHorizontally(animationSpec = tween(ANIM_MS)) { it / 6 } + fadeIn(tween(ANIM_MS)) },
            exitTransition = { slideOutHorizontally(animationSpec = tween(ANIM_MS)) { -it / 6 } + fadeOut(tween(ANIM_MS)) }
        ) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenTab = { tab -> navController.navigate(tab.route) { launchSingleTop = true } }
            )
        }

        composable(route = Routes.SCAN) {
            QrScanScreen(
                onBack = { navController.popBackStack() },
                onOrderFound = { orderId ->
                    navController.navigate(Routes.orderForm(orderId)) {
                        popUpTo(Routes.ORDERS) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
