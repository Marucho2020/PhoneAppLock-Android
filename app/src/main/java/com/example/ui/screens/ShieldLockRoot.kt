package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.AppLockViewModel
import com.example.ui.MainUiState

const val ROUTE_SHIELD = "shield"
const val ROUTE_APPS = "apps"
const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun ShieldLockRoot(
    uiState: MainUiState,
    viewModel: AppLockViewModel,
    onBiometricUnlockSelf: () -> Unit,
) {
    if (!uiState.isLoaded) {
        return
    }

    val config = uiState.config
    val needsOnboarding = !config.isOnboardingCompleted || !config.hasPinSet

    if (needsOnboarding) {
        OnboardingScreen(
            permissions = uiState.permissions,
            languageMode = config.languageMode,
            onQuickLanguageToggle = viewModel::cycleQuickLanguage,
            onRefreshPermissions = viewModel::refreshPermissions,
            onComplete = { pin, pinLen, bioEnabled ->
                viewModel.completeOnboarding(pin, pinLen, bioEnabled)
            },
        )
        return
    }

    // Self-Guard: require authentication to enter ShieldLock itself
    val isSelfLocked = config.isSelfGuardEnabled && !uiState.session.isSelfUnlocked
    if (isSelfLocked) {
        LockScreenContent(
            isSelfGuard = true,
            appLabel = stringResource(R.string.app_name),
            targetPackage = null,
            lockMode = config.lockMode,
            pinLength = config.pinLength,
            showBiometricButton = config.isBiometricEnabled && uiState.permissions.isBiometricAvailable,
            verifyPin = viewModel::verifyPin,
            getRemainingLockoutSeconds = viewModel::getRemainingLockoutSeconds,
            onUnlockSuccess = viewModel::onSelfUnlocked,
            onPinFailed = viewModel::onSelfPinFailed,
            onBiometricClick = onBiometricUnlockSelf,
            onBackToHome = null,
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SHIELD

    val destinations = listOf(
        NavDestinationItem(
            route = ROUTE_SHIELD,
            labelRes = R.string.nav_shield,
            selectedIcon = Icons.Rounded.Shield,
            unselectedIcon = Icons.Outlined.Shield,
            testTag = "nav_tab_shield",
        ),
        NavDestinationItem(
            route = ROUTE_APPS,
            labelRes = R.string.nav_apps,
            selectedIcon = Icons.Rounded.Apps,
            unselectedIcon = Icons.Outlined.Apps,
            testTag = "nav_tab_apps",
        ),
        NavDestinationItem(
            route = ROUTE_SETTINGS,
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_tab_settings",
        ),
    )

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_SHIELD,
                    ) {
                        composable(ROUTE_SHIELD) {
                            DashboardScreen(
                                uiState = uiState,
                                onQuickLanguageToggle = viewModel::cycleQuickLanguage,
                                onMasterToggle = viewModel::setMasterEnabled,
                                onLockModeSelect = viewModel::setLockMode,
                                onLockNowClick = viewModel::lockSessionFromDashboard,
                                onLockSettingsApp = viewModel::lockSettingsApp,
                                onDismissSettingsTip = viewModel::dismissSettingsTip,
                                onOpenAppsTab = { navigateTo(ROUTE_APPS) },
                                onRefreshPermissions = viewModel::refreshPermissions,
                            )
                        }

                        composable(ROUTE_APPS) {
                            AppsScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onFilterChange = viewModel::updateFilter,
                                onToggleLock = viewModel::toggleLockedPackage,
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onBiometricToggle = viewModel::setBiometricEnabled,
                                onSelfGuardToggle = viewModel::setSelfGuardEnabled,
                                onBootToggle = viewModel::setStartOnBootEnabled,
                                onThemeChange = viewModel::setThemeMode,
                                onLanguageChange = viewModel::setLanguageMode,
                                onVerifyCurrentPin = viewModel::verifyPin,
                                onSaveNewPin = viewModel::changePin,
                            )
                        }
                    }
                }
            }
        }
    }
}
