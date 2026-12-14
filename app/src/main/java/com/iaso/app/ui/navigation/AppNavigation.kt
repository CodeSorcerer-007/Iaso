package com.iaso.app.ui.navigation

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.iaso.app.IasoApplication
import com.iaso.app.R
import com.iaso.app.core.backup.BackupManager
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.feature.diagnostics.DiagnosticsScreen
import com.iaso.app.feature.help.HelpScreen
import com.iaso.app.feature.history.HistoryScreen
import com.iaso.app.feature.history.HistoryViewModel
import com.iaso.app.feature.medicines.AddEditMedicineScreen
import com.iaso.app.feature.medicines.MedicineDetailScreen
import com.iaso.app.feature.medicines.MedicineListScreen
import com.iaso.app.feature.medicines.MedicineViewModel
import com.iaso.app.feature.onboarding.OnboardingScreen
import com.iaso.app.feature.refills.RefillsScreen
import com.iaso.app.feature.refills.RefillsViewModel
import com.iaso.app.feature.settings.SettingsScreen
import com.iaso.app.feature.settings.SettingsViewModel
import com.iaso.app.feature.today.TodayScreen
import com.iaso.app.feature.today.TodayViewModel

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Today : Screen("today")
    data object Medicines : Screen("medicines")
    data object History : Screen("history")
    data object Settings : Screen("settings")
    data object AddMedicine : Screen("add_medicine")
    data object EditMedicine : Screen("edit_medicine/{medicineId}") {
        fun createRoute(medicineId: String) = "edit_medicine/$medicineId"
    }
    data object MedicineDetail : Screen("medicine_detail/{medicineId}") {
        fun createRoute(medicineId: String) = "medicine_detail/$medicineId"
    }
    data object Diagnostics : Screen("diagnostics")
    data object Help : Screen("help")
    data object Refills : Screen("refills")
}

data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val topLevelDestinations = listOf(
    TopLevelDestination(Screen.Today.route, R.string.nav_today, Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(Screen.Medicines.route, R.string.nav_medicines, Icons.Filled.Medication, Icons.Outlined.Medication),
    TopLevelDestination(Screen.History.route, R.string.nav_history, Icons.Filled.DateRange, Icons.Outlined.DateRange),
    TopLevelDestination(Screen.Settings.route, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun AppNavigation(
    app: IasoApplication,
    hasCompletedOnboarding: Boolean,
    pendingDestination: String? = null,
    onConsumePendingDestination: () -> Unit = {},
    onCompleteOnboarding: () -> Unit
) {
    val navController = rememberNavController()
    val startDestination = remember {
        if (hasCompletedOnboarding) Screen.Today.route else Screen.Onboarding.route
    }
    val configuration = LocalConfiguration.current
    val useRail = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp >= 600

    val todayViewModel = remember { TodayViewModel(app.repository, app.preferencesRepository) }
    val medicineViewModel = remember { MedicineViewModel(app.repository) }
    val historyViewModel = remember { HistoryViewModel(app.repository, app.preferencesRepository) }
    val refillsViewModel = remember { RefillsViewModel(app.repository) }
    val settingsViewModel = remember {
        SettingsViewModel(
            preferencesRepository = app.preferencesRepository,
            backupManager = BackupManager(app.database),
            repository = app.repository
        )
    }

    LaunchedEffect(pendingDestination, hasCompletedOnboarding) {
        if (!pendingDestination.isNullOrBlank() && hasCompletedOnboarding) {
            when (pendingDestination) {
                "refills" -> navController.navigate(Screen.Refills.route)
                "diagnostics" -> navController.navigate(Screen.Diagnostics.route)
                else -> {
                    navController.navigate(Screen.Today.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
            }
            onConsumePendingDestination()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevel = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val barColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val railColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isTopLevel && !useRail) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = IasoThemeTokens.extended.hairlineBorder)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                selected = selected,
                                colors = barColors,
                                onClick = { navigateTopLevel(dest.route) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isTopLevel && useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationRailItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                            selected = selected,
                            colors = railColors,
                            onClick = { navigateTopLevel(dest.route) }
                        )
                    }
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = IasoThemeTokens.extended.hairlineBorder,
                    modifier = Modifier.fillMaxHeight()
                )
            }

            androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable(Screen.Onboarding.route) {
                        OnboardingScreen(
                            onSendTestNotification = {
                                app.notificationHelper.showTestNotification()
                            },
                            onFinishOnboarding = { addMedicineFirst ->
                                onCompleteOnboarding()
                                navController.navigate(Screen.Today.route) {
                                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                                }
                                if (addMedicineFirst) {
                                    navController.navigate(Screen.AddMedicine.route)
                                }
                            }
                        )
                    }

                    composable(Screen.Today.route) {
                        TodayScreen(
                            viewModel = todayViewModel,
                            onAddMedicineClick = { navController.navigate(Screen.AddMedicine.route) },
                            onOpenRefills = { navController.navigate(Screen.Refills.route) }
                        )
                    }

                    composable(Screen.Medicines.route) {
                        MedicineListScreen(
                            viewModel = medicineViewModel,
                            onAddMedicineClick = { navController.navigate(Screen.AddMedicine.route) },
                            onMedicineClick = { medId ->
                                navController.navigate(Screen.MedicineDetail.createRoute(medId))
                            },
                            onOpenRefills = { navController.navigate(Screen.Refills.route) }
                        )
                    }

                    composable(Screen.History.route) {
                        HistoryScreen(viewModel = historyViewModel)
                    }

                    composable(Screen.Settings.route) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateToDiagnostics = { navController.navigate(Screen.Diagnostics.route) },
                            onNavigateToRefills = { navController.navigate(Screen.Refills.route) },
                            onNavigateToHelp = { navController.navigate(Screen.Help.route) }
                        )
                    }

                    composable(Screen.AddMedicine.route) {
                        AddEditMedicineScreen(
                            viewModel = medicineViewModel,
                            preferencesRepository = app.preferencesRepository,
                            editMedicineId = null,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Screen.EditMedicine.route,
                        arguments = listOf(navArgument("medicineId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val medId = backStackEntry.arguments?.getString("medicineId")
                        AddEditMedicineScreen(
                            viewModel = medicineViewModel,
                            preferencesRepository = app.preferencesRepository,
                            editMedicineId = medId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Screen.MedicineDetail.route,
                        arguments = listOf(navArgument("medicineId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val medId = backStackEntry.arguments?.getString("medicineId") ?: return@composable
                        MedicineDetailScreen(
                            medicineId = medId,
                            repository = app.repository,
                            preferencesRepository = app.preferencesRepository,
                            onEditClick = { navController.navigate(Screen.EditMedicine.createRoute(medId)) },
                            onOpenRefills = { navController.navigate(Screen.Refills.route) },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Diagnostics.route) {
                        DiagnosticsScreen(
                            alarmScheduler = app.alarmScheduler,
                            preferencesRepository = app.preferencesRepository,
                            onTestNotification = { app.notificationHelper.showTestNotification() },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Help.route) {
                        HelpScreen(onNavigateBack = { navController.popBackStack() })
                    }

                    composable(Screen.Refills.route) {
                        RefillsScreen(
                            viewModel = refillsViewModel,
                            preferencesRepository = app.preferencesRepository,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
