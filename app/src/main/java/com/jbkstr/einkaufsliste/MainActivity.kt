package com.jbkstr.einkaufsliste

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.about.AboutScreen
import com.jbkstr.einkaufsliste.ui.catalog.AddItemsScreen
import com.jbkstr.einkaufsliste.ui.detail.ListDetailScreen
import com.jbkstr.einkaufsliste.ui.overview.ListsOverviewScreen
import com.jbkstr.einkaufsliste.ui.settings.SavedListsScreen
import com.jbkstr.einkaufsliste.ui.settings.SettingsScreen
import com.jbkstr.einkaufsliste.ui.theme.EinkaufslisteTheme
import com.jbkstr.einkaufsliste.ui.theme.FabAction
import com.jbkstr.einkaufsliste.ui.theme.PersistentFab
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

            EinkaufslisteTheme(themeMode = themeMode) {
                val backgroundColor = MaterialTheme.colorScheme.background

                DisposableEffect(isDark, backgroundColor) {
                    window.setBackgroundDrawable(ColorDrawable(backgroundColor.toArgb()))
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

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = backgroundColor
                ) {
                    EinkaufslisteNavHost(
                        repository = app.repository,
                        themeMode = themeMode,
                        onChangeThemeMode = { mode ->
                            scope.launch { app.themePreferences.setThemeMode(mode) }
                        }
                    )
                }
            }
        }
    }
}

private val GentleEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)

@Composable
internal fun EinkaufslisteNavHost(
    repository: ShoppingRepository,
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    var showCreateListDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "overview",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(480, easing = GentleEasing)) +
                    slideInHorizontally(
                        animationSpec = tween(520, easing = GentleEasing),
                        initialOffsetX = { fullWidth -> fullWidth / 10 }
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(420, easing = GentleEasing)) +
                    slideOutHorizontally(
                        animationSpec = tween(520, easing = GentleEasing),
                        targetOffsetX = { fullWidth -> -fullWidth / 14 }
                    )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(480, easing = GentleEasing)) +
                    slideInHorizontally(
                        animationSpec = tween(520, easing = GentleEasing),
                        initialOffsetX = { fullWidth -> -fullWidth / 14 }
                    )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(420, easing = GentleEasing)) +
                    slideOutHorizontally(
                        animationSpec = tween(520, easing = GentleEasing),
                        targetOffsetX = { fullWidth -> fullWidth / 10 }
                    )
            }
        ) {
            composable("overview") {
                ListsOverviewScreen(
                    repository = repository,
                    showCreateDialog = showCreateListDialog,
                    onDismissCreateDialog = { showCreateListDialog = false },
                    onOpenList = { listId ->
                        navController.navigate("list/$listId")
                    },
                    onOpenSettings = {
                        navController.navigate("settings")
                    },
                    onOpenAbout = {
                        navController.navigate("about")
                    }
                )
            }

            composable("settings") {
                SettingsScreen(
                    themeMode = themeMode,
                    repository = repository,
                    onChangeThemeMode = onChangeThemeMode,
                    onOpenSavedLists = { navController.navigate("savedLists") },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("savedLists") {
                SavedListsScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onOpenCreatedList = { newListId ->
                        navController.navigate("list/$newListId") {
                            popUpTo("overview") { inclusive = false }
                        }
                    }
                )
            }

            composable("about") {
                AboutScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "list/{listId}",
                arguments = listOf(navArgument("listId") { type = NavType.LongType })
            ) { backStackEntry ->
                val listId = backStackEntry.arguments?.getLong("listId") ?: return@composable
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "addItems/{listId}",
                arguments = listOf(navArgument("listId") { type = NavType.LongType }),
                enterTransition = {
                    fadeIn(animationSpec = tween(460, easing = GentleEasing)) +
                        slideInVertically(
                            animationSpec = tween(500, easing = GentleEasing),
                            initialOffsetY = { fullHeight -> fullHeight / 12 }
                        )
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(400, easing = GentleEasing)) +
                        slideOutVertically(
                            animationSpec = tween(460, easing = GentleEasing),
                            targetOffsetY = { fullHeight -> fullHeight / 12 }
                        )
                }
            ) { backStackEntry ->
                val listId = backStackEntry.arguments?.getLong("listId") ?: return@composable
                AddItemsScreen(
                    listId = listId,
                    repository = repository,
                    onDone = { navController.popBackStack() }
                )
            }
        }

        currentEntry?.let { entry ->
            val action = when (entry.destination.route) {
                "overview" -> FabAction.NewList
                "list/{listId}" -> FabAction.AddItems
                "addItems/{listId}" -> FabAction.Done
                else -> null
            }
            PersistentFab(
                action = action,
                followsKeyboard = action == FabAction.Done,
                onClick = { tapped ->
                    when (tapped) {
                        FabAction.NewList -> showCreateListDialog = true
                        FabAction.AddItems -> {
                            navController.navigate("addItems/${entry.arguments?.getLong("listId")}")
                        }
                        FabAction.Done -> navController.popBackStack()
                    }
                },
                enter = fadeIn(animationSpec = tween(480, easing = GentleEasing)),
                exit = fadeOut(animationSpec = tween(420, easing = GentleEasing)),
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}
