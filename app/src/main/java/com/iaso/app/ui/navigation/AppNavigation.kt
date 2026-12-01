package com.iaso.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.iaso.app.IasoApplication
import com.iaso.app.core.backup.BackupManager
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

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    data object Onboarding : Screen("onboarding", "Onboarding")
    data object Today : Screen("today", "Today", Icons.Default.CalendarToday)
    data object Medicines : Screen("medicines", "Medicines", Icons.Default.Medication)
    data object History : Screen("history", "History", Icons.Default.History)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    data object AddMedicine : Screen("add_medicine", "Add Medicine")
    data object MedicineDetail : Screen("medicine_detail/{id}", "Medicine Detail") {
        fun createRoute(id: String) = "medicine_detail/$id"
    }
    data object Diagnostics : Screen("diagnostics", "Diagnostics")
    data object Help : Screen("help", "Help & FAQ")
    data object Refills : Screen("refills", "Refills")
}

@Composable
fun AppNavigation(
    app: IasoApplication,
    hasCompletedOnboarding: Boolean,
    onCompleteOnboarding: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomBarScreens = listOf(
        Screen.Today,
        Screen.Medicines,
        Screen.History,
        Screen.Settings
    )

    val showBottomBar = currentRoute in bottomBarScreens.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomBarScreens.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon ?: Icons.Default.CalendarToday, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (hasCompletedOnboarding) Screen.Today.route else Screen.Onboarding.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    notificationHelper = app.notificationHelper,
                    onCompleteOnboarding = {
                        onCompleteOnboarding()
                        navController.navigate(Screen.Today.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Today.route) {
                val viewModel = remember { TodayViewModel(app.repository) }
                TodayScreen(
                    viewModel = viewModel,
                    onNavigateToAddMedicine = { navController.navigate(Screen.AddMedicine.route) }
                )
            }

            composable(Screen.Medicines.route) {
                val viewModel = remember { MedicineViewModel(app.repository) }
                MedicineListScreen(
                    viewModel = viewModel,
                    onNavigateToAddMedicine = { navController.navigate(Screen.AddMedicine.route) },
                    onNavigateToMedicineDetail = { id ->
                        navController.navigate(Screen.MedicineDetail.createRoute(id))
                    }
                )
            }

            composable(Screen.History.route) {
                val viewModel = remember { HistoryViewModel(app.repository) }
                HistoryScreen(viewModel = viewModel)
            }

            composable(Screen.Settings.route) {
                val viewModel = remember {
                    SettingsViewModel(
                        app.preferencesRepository,
                        BackupManager(app.database),
                        app.repository
                    )
                }
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateToDiagnostics = { navController.navigate(Screen.Diagnostics.route) },
                    onNavigateToHelp = { navController.navigate(Screen.Help.route) }
                )
            }

            composable(Screen.AddMedicine.route) {
                val viewModel = remember { MedicineViewModel(app.repository) }
                AddEditMedicineScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.MedicineDetail.route) { backStackEntry ->
                val medId = backStackEntry.arguments?.getString("id") ?: ""
                MedicineDetailScreen(
                    medicineId = medId,
                    repository = app.repository,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Diagnostics.route) {
                DiagnosticsScreen(
                    alarmScheduler = app.alarmScheduler,
                    notificationHelper = app.notificationHelper,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Help.route) {
                HelpScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Refills.route) {
                val viewModel = remember { RefillsViewModel(app.repository) }
                RefillsScreen(viewModel = viewModel)
            }
        }
    }
}
