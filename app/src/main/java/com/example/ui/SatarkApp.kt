package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ActiveThreatDetailDialog
import com.example.ui.components.EmergencyCountdownDialog
import com.example.ui.components.FloatingBottomBar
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
    val isScanningSecurity by viewModel.isScanningSecurity.collectAsState()

    val isFakeCallActive by viewModel.isFakeCallActive.collectAsState()
    val isCallIncoming by viewModel.bluffCallManager.isCallIncoming.collectAsState()
    val isCallAnswered by viewModel.bluffCallManager.isCallAnswered.collectAsState()
    val contacts by viewModel.contacts.collectAsState()

    if (isFakeCallActive || isCallIncoming || isCallAnswered) {
        FakeCallScreen(
            viewModel = viewModel,
            onDismiss = { viewModel.dismissFakeCall() }
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize().testTag("satark_main_scaffold"),
            containerColor = Color(0xFFF8FAFC),
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Dashboard.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Screen.Dashboard.route) {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToMap = { navController.navigate(Screen.Map.route) },
                            onNavigateToAlerts = { navController.navigate(Screen.Alerts.route) },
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

                    composable(Screen.Alerts.route) {
                        LiveAlertsScreen(
                            viewModel = viewModel,
                            onNavigateBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Screen.Dashboard.route)
                                }
                            }
                        )
                    }

                    composable(Screen.Profile.route) {
                        ProfileSettingsScreen(
                            viewModel = viewModel,
                            onNavigateBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Screen.Dashboard.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(Screen.FakeCall.route) {
                        FakeCallScreen(
                            viewModel = viewModel,
                            onDismiss = { navController.popBackStack() }
                        )
                    }
                }

                // Floating Bottom Bar with 4 tabs and center SOS button
                FloatingBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { targetScreen ->
                        if (currentRoute != targetScreen.route) {
                            navController.navigate(targetScreen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onSosClick = {
                        viewModel.triggerEmergencySos("Center Floating SOS Button")
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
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
            onDismiss = { viewModel.clearInspectedThreat() },
            onRescan = { viewModel.rescanCyberThreat() },
            isRescanning = isScanningSecurity
        )
    }
}
