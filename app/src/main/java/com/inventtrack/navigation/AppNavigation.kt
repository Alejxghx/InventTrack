package com.inventtrack.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.inventtrack.di.AppViewModelProvider
import com.inventtrack.ui.analytics.AnalyticsRoute
import com.inventtrack.ui.auth.LoginRoute
import com.inventtrack.ui.auth.RegisterRoute
import com.inventtrack.ui.categories.CategoryRoute
import com.inventtrack.ui.chatbot.ChatRoute
import com.inventtrack.ui.dashboard.DashboardRoute
import com.inventtrack.ui.history.MovementHistoryRoute
import com.inventtrack.ui.movements.MovementRoute
import com.inventtrack.ui.products.ProductFormRoute
import com.inventtrack.ui.products.ProductListRoute
import com.inventtrack.ui.session.SessionViewModel
import com.inventtrack.ui.settings.SettingsRoute
import com.inventtrack.ui.splash.SplashDestination
import com.inventtrack.ui.splash.SplashRoute

@Composable
fun InventTrackApp(
    sessionViewModel: SessionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val navController = rememberNavController()
    val currentUser by sessionViewModel.currentUser.collectAsStateWithLifecycle()
    val userName = currentUser?.nombre.orEmpty()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isSplash = route == Routes.SPLASH
    val authenticated = route != null && route !in listOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER)
    val tabs = listOf(
        Triple(Routes.HOME, "Inicio", Icons.Default.Home),
        Triple(Routes.PRODUCTS, "Productos", Icons.Default.Inventory2),
        Triple(Routes.MOVEMENT_FORM, "Movim.", Icons.Default.SwapVert),
        Triple(Routes.CHATBOT, "Chatbot", Icons.AutoMirrored.Filled.Chat),
        Triple(Routes.SETTINGS, "Más", Icons.Default.MoreHoriz)
    )
    fun go(destination: String) { navController.navigate(destination) { launchSingleTop = true } }
    Scaffold(bottomBar = {
        if (authenticated) NavigationBar {
            tabs.forEach { (destination, label, icon) ->
                val selected = route == destination ||
                    (destination == Routes.PRODUCTS && route?.startsWith(Routes.PRODUCT_FORM) == true) ||
                    (destination == Routes.SETTINGS && route in listOf(Routes.CATEGORIES, Routes.HISTORY, Routes.ANALYTICS))
                NavigationBarItem(selected = selected, onClick = {
                    navController.navigate(destination) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }, icon = { Icon(icon, contentDescription = label) }, label = { Text(label, maxLines = 1) })
            }
        }
    }) { padding ->
        NavHost(
            navController,
            startDestination = Routes.SPLASH,
            modifier = if (isSplash) Modifier else Modifier.padding(padding),
            enterTransition = { fadeIn(animationSpec = tween(300)) + slideInHorizontally(animationSpec = tween(300)) { it / 4 } },
            exitTransition = { fadeOut(animationSpec = tween(300)) + slideOutHorizontally(animationSpec = tween(300)) { -it / 4 } },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) + slideInHorizontally(animationSpec = tween(300)) { -it / 4 } },
            popExitTransition = { fadeOut(animationSpec = tween(300)) + slideOutHorizontally(animationSpec = tween(300)) { it / 4 } }
        ) {
            composable(Routes.SPLASH) {
                SplashRoute(
                    onFinished = { destination ->
                        val next = if (destination == SplashDestination.HOME) Routes.HOME else Routes.LOGIN
                        navController.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
                    }
                )
            }
            composable(Routes.LOGIN) {
                LoginRoute(
                    onLoginSuccess = {
                        navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
                    },
                    onRegisterClick = { go(Routes.REGISTER) }
                )
            }
            composable(Routes.REGISTER) {
                RegisterRoute(
                    onBackClick = { navController.popBackStack() },
                    onRegisterSuccess = {
                        navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
                    }
                )
            }
            composable(Routes.HOME) {
                DashboardRoute(
                    onRegisterMovementClick = { go(Routes.MOVEMENT_FORM) },
                    onAddProductClick = { go(Routes.PRODUCT_FORM) },
                    onOpenChatbotClick = { go(Routes.CHATBOT) }
                )
            }
            composable(Routes.PRODUCTS) {
                ProductListRoute(
                    onNavigateToAdd = { go(Routes.PRODUCT_FORM) },
                    onNavigateToEdit = { id -> go("${Routes.PRODUCT_FORM}?id=$id") }
                )
            }
            composable(
                route = "${Routes.PRODUCT_FORM}?id={id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                ProductFormRoute(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Routes.CATEGORIES) { CategoryRoute() }
            composable(Routes.HISTORY) {
                MovementHistoryRoute(
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(Routes.CHATBOT) { ChatRoute() }
            composable(Routes.MOVEMENT_FORM) { MovementRoute() }
            composable(Routes.ANALYTICS) { AnalyticsRoute() }
            composable(Routes.SETTINGS) {
                SettingsRoute(
                    onCategoriesClick = { go(Routes.CATEGORIES) },
                    onHistoryClick = { go(Routes.HISTORY) },
                    onAnalyticsClick = { go(Routes.ANALYTICS) },
                    onLoggedOut = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
