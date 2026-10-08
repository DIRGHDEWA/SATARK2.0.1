package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.ActiveThreatDetailDialog
import com.example.ui.components.EmergencyCountdownDialog
import com.example.ui.components.FloatingBottomBar
import com.example.ui.components.SosDialog
import com.example.ui.navigation.Screen
import com.example.ui.screens.*

@Composable
fun SatarkApp(
    viewModel: SatarkViewModel,
    authViewModel: AuthViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Local DataStore Session State
    val authSession by viewModel.authSession.collectAsState()

    // Safety and Emergency States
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

    // When session is still being read from DataStore disk on first launch, display minimal splash
    if (authSession == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.satark_logo),
                    contentDescription = "SATARK Logo",
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(
                    color = Color(0xFF0D9488),
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp
                )
            }
        }
    } else {
        // Determine initial destination: IF logged in -> Dashboard, ELSE -> Login
        val startDestination = remember {
            if (authSession?.isLoggedIn == true) Screen.Dashboard.route else Screen.Login.route
        }

        val isAuthScreen = currentRoute == Screen.Login.route || currentRoute == Screen.Signup.route

        // Handle session termination / logout redirect
        LaunchedEffect(authSession?.isLoggedIn) {
            if (authSession?.isLoggedIn == false && !isAuthScreen && currentRoute != null) {
                try {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                } catch (_: Exception) {
                    navController.navigate(Screen.Login.route)
                }
            }
        }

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
                    startDestination = startDestination,
                    modifier = Modifier.fillMaxSize()
                ) {
                    // ==================== AUTHENTICATION FLOW ====================
                    composable(Screen.Login.route) {
                        LoginScreen(
                            authViewModel = authViewModel,
                            onNavigateToSignup = {
                                navController.navigate(Screen.Signup.route)
                            },
                            onLoginSuccess = {
                                navController.navigate(Screen.Dashboard.route) {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Screen.Signup.route) {
                        SignupScreen(
                            authViewModel = authViewModel,
                            onNavigateToLogin = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Screen.Login.route)
                                }
                            },
                            onSignupSuccess = { _ ->
                                // Navigation requirement: SIGN UP -> Account created -> LOGIN -> SATARK HOME
                                navController.navigate(Screen.Login.route) {
                                    popUpTo(Screen.Signup.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    // ==================== MAIN AUTHENTICATED APP ====================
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
                            },
                            onLogout = {
                                try {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                } catch (_: Exception) {
                                    navController.navigate(Screen.Login.route)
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
                // Suppressed on Login and Signup screens
                if (!isAuthScreen) {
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
