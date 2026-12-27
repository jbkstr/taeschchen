package com.jbkstr.einkaufsliste

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.ui.catalog.AddItemsScreen
import com.jbkstr.einkaufsliste.ui.detail.ListDetailScreen
import com.jbkstr.einkaufsliste.ui.overview.ListsOverviewScreen
import com.jbkstr.einkaufsliste.ui.theme.EinkaufslisteTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as EinkaufslisteApp

        setContent {
            val themeMode by app.themePreferences.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM
            )
            val scope = rememberCoroutineScope()

            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark }
                )
                onDispose {}
            }

            EinkaufslisteTheme(themeMode = themeMode) {
                EinkaufslisteNavHost(
                    app = app,
                    themeMode = themeMode,
                    onChangeThemeMode = { mode ->
                        scope.launch { app.themePreferences.setThemeMode(mode) }
                    }
                )
            }
        }
    }
}

private val SmoothDecelerate = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

@Composable
private fun EinkaufslisteNavHost(
    app: EinkaufslisteApp,
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "overview",
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(340, easing = SmoothDecelerate),
                initialOffsetX = { fullWidth -> fullWidth / 4 }
            ) + fadeIn(tween(260)) + scaleIn(
                animationSpec = tween(340, easing = SmoothDecelerate),
                initialScale = 0.96f
            )
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(340, easing = SmoothDecelerate),
                targetOffsetX = { fullWidth -> -fullWidth / 7 }
            ) + fadeOut(tween(220)) + scaleOut(
                animationSpec = tween(340, easing = SmoothDecelerate),
                targetScale = 0.96f
            )
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(320, easing = SmoothDecelerate),
                initialOffsetX = { fullWidth -> -fullWidth / 7 }
            ) + fadeIn(tween(240)) + scaleIn(
                animationSpec = tween(320, easing = SmoothDecelerate),
                initialScale = 0.96f
            )
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(320, easing = SmoothDecelerate),
                targetOffsetX = { fullWidth -> fullWidth / 4 }
            ) + fadeOut(tween(200)) + scaleOut(
                animationSpec = tween(320, easing = SmoothDecelerate),
                targetScale = 0.96f
            )
        }
    ) {
        composable("overview") {
            ListsOverviewScreen(
                repository = app.repository,
                themeMode = themeMode,
                onChangeThemeMode = onChangeThemeMode,
                onOpenList = { listId ->
                    navController.navigate("list/$listId")
                }
            )
        }

        composable(
            route = "list/{listId}",
            arguments = listOf(navArgument("listId") { type = NavType.LongType })
        ) { backStackEntry ->
            val listId = backStackEntry.arguments?.getLong("listId") ?: return@composable
            ListDetailScreen(
                listId = listId,
                repository = app.repository,
                onBack = { navController.popBackStack() },
                onOpenAddItems = { navController.navigate("addItems/$listId") }
            )
        }

        composable(
            route = "addItems/{listId}",
            arguments = listOf(navArgument("listId") { type = NavType.LongType }),
            enterTransition = {
                slideInVertically(
                    animationSpec = tween(340, easing = SmoothDecelerate),
                    initialOffsetY = { fullHeight -> fullHeight / 5 }
                ) + fadeIn(tween(240))
            },
            popExitTransition = {
                slideOutVertically(
                    animationSpec = tween(280, easing = SmoothDecelerate),
                    targetOffsetY = { fullHeight -> fullHeight / 5 }
                ) + fadeOut(tween(180))
            }
        ) { backStackEntry ->
            val listId = backStackEntry.arguments?.getLong("listId") ?: return@composable
            AddItemsScreen(
                listId = listId,
                repository = app.repository,
                onDone = { navController.popBackStack() }
            )
        }
    }
}
