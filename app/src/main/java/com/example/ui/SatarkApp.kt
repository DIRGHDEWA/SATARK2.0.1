package com.example.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ActiveThreatDetailDialog
import com.example.ui.components.EmergencyCountdownDialog
import com.example.ui.components.SosDialog
import com.example.ui.navigation.Screen
import com.example.ui.screens.*

@Composable
fun SatarkApp(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showSos by viewModel.showSosDialog.collectAsState()
    val isCountdownActive by viewModel.isSosCountdownActive.collectAsState()
    val countdownSeconds by viewModel.sosCountdownSecondsRemaining.collectAsState()
    val activeSosTriggerMethod by viewModel.activeSosTriggerMethod.collectAsState()
    val inspectedThreat by viewModel.inspectedThreat.collectAsState()

    val isFakeCallActive by viewModel.isFakeCallActive.collectAsState()
    val contacts by viewModel.contacts.collectAsState()

    val bottomNavItems = listOf(
        Triple(Screen.Dashboard, Icons.Default.Shield, "Safety Hub"),
        Triple(Screen.Map, Icons.Default.Map, "Map"),
        Triple(Screen.Routes, Icons.AutoMirrored.Filled.AltRoute, "Routes"),
        Triple(Screen.Community, Icons.Default.Warning, "Reports"),
        Triple(Screen.Assistant, Icons.Default.AutoAwesome, "AI Assistant")
    )

    if (isFakeCallActive) {
        FakeCallScreen(
            viewModel = viewModel,
            onDismiss = { viewModel.dismissFakeCall() }
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize().testTag("satark_main_scaffold"),
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    bottomNavItems.forEach { (screen, icon, label) ->
                        val isSelected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("nav_item_${screen.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToMap = { navController.navigate(Screen.Map.route) },
                        onNavigateToRoutes = { navController.navigate(Screen.Routes.route) },
                        onNavigateToCommunity = { navController.navigate(Screen.Community.route) },
                        onNavigateToAssistant = { navController.navigate(Screen.Assistant.route) },
                        onNavigateToGuardians = { navController.navigate(Screen.Profile.route) }
                    )
                }

                composable(Screen.Map.route) {
                    SafetyMapScreen(
                        viewModel = viewModel
                    )
                }

                composable(Screen.Routes.route) {
                    SaferRouteScreen(
                        viewModel = viewModel,
                        onNavigateToMap = { navController.navigate(Screen.Map.route) }
                    )
                }

                composable(Screen.Community.route) {
                    CommunityReportsScreen(
                        viewModel = viewModel
                    )
                }

                composable(Screen.Assistant.route) {
                    AssistantScreen(
                        viewModel = viewModel
                    )
                }

                composable(Screen.Profile.route) {
                    ProfileSettingsScreen(
                        viewModel = viewModel
                    )
                }

                composable(Screen.FakeCall.route) {
                    FakeCallScreen(
                        viewModel = viewModel,
                        onDismiss = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    if (showSos) {
        SosDialog(
            viewModel = viewModel,
            contacts = contacts,
            onDismiss = { viewModel.closeSosDialog() }
        )
    }

    if (isCountdownActive) {
        EmergencyCountdownDialog(
            secondsRemaining = countdownSeconds,
            triggerMethod = activeSosTriggerMethod,
            onCancel = { viewModel.cancelSosCountdown() },
            onDispatchNow = { viewModel.confirmEmergencyDispatch() }
        )
    }

    inspectedThreat?.let { threat ->
        ActiveThreatDetailDialog(
            threat = threat,
            onDismiss = { viewModel.clearInspectedThreat() }
        )
    }
}
