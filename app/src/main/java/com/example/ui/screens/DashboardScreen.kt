package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RiskLevel
import com.example.ui.SatarkViewModel
import com.example.ui.components.ActiveThreatDetailDialog
import com.example.ui.components.AddReportDialog
import com.example.ui.components.DeveloperMlTestDialog
import com.example.ui.components.FakeCallLauncherDialog
import com.example.ui.components.SatarkCenteredHeader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ActiveThreatDetailDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: SatarkViewModel,
    onNavigateToMap: () -> Unit,
    onNavigateToAlerts: () -> Unit,
    onNavigateToCommunity: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    onNavigateToGuardians: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("satark_profile_prefs", Context.MODE_PRIVATE) }
    val profileImageUri by remember { mutableStateOf(prefs.getString("profile_image_uri", null)) }
    val assessment by viewModel.currentAssessment.collectAsState()
    val isMonitoring by viewModel.sensorFusionManager.isMonitoring.collectAsState()
    val currentRisk by viewModel.currentRiskScore.collectAsState()
    val activeSimulationPreset by viewModel.activeSimulationPreset.collectAsState()
    val safePlaces by viewModel.safePlaces.collectAsState()
    val aiClassification by viewModel.aiClassification.collectAsState()
    val isClassifying by viewModel.isClassifying.collectAsState()
    val threats by viewModel.activeThreats.collectAsState()
    val inspectedThreat by viewModel.inspectedThreat.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }
    var showFakeCallLauncher by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showMlTestDialog by remember { mutableStateOf(false) }
    var selectedThreatCategory by remember { mutableStateOf("ALL") }

    val isFakeCallScheduled by viewModel.bluffCallManager.isScheduled.collectAsState()
    val fakeCallSecondsLeft by viewModel.bluffCallManager.secondsUntilCall.collectAsState()
    val activeFakeCallerName by viewModel.fakeCallCallerName.collectAsState()

    val statusColor = when (assessment.riskLevel) {
        RiskLevel.LOW_SAFE -> LocalSatarkColors.current.success
        RiskLevel.MEDIUM_ELEVATED -> LocalSatarkColors.current.warning
        RiskLevel.HIGH_CRITICAL -> LocalSatarkColors.current.danger
    }

    val riskLevelLabel = when (assessment.riskLevel) {
        RiskLevel.LOW_SAFE -> "LOW RISK"
        RiskLevel.MEDIUM_ELEVATED -> "MEDIUM RISK"
        RiskLevel.HIGH_CRITICAL -> "HIGH RISK"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LocalSatarkColors.current.background)
            .testTag("dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp)
    ) {
        // Centered Header with Holographic Watermark
        item {
            SatarkCenteredHeader(
                trailingAction = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {


                        Surface(
                            onClick = onNavigateToGuardians,
                            shape = CircleShape,
                            color = LocalSatarkColors.current.surface,
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                            modifier = Modifier.testTag("profile_top_bar_button")
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                // Calls the avatar component from your Profile screen
                                com.example.ui.screens.LocalProfileAvatar(uriString = profileImageUri, size = 40.dp)
                            }
                        }
                    }
                }
            )
        }

        // Scheduled Fake Call Banner if active
        if (isFakeCallScheduled) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fake_call_scheduled_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.primary.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(LocalSatarkColors.current.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PhoneInTalk,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Escape Call: $activeFakeCallerName",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalSatarkColors.current.primaryText
                                )
                                Text(
                                    text = "Incoming in $fakeCallSecondsLeft seconds",
                                    fontSize = 11.sp,
                                    color = LocalSatarkColors.current.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.dismissFakeCall() },
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.background),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Cancel", fontSize = 11.sp, color = LocalSatarkColors.current.danger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ML score hero - Clean compact design
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("hero_risk_card"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    // Top row: Short status label and LIVE indicator only when monitoring is active
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "SAFETY STATUS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                letterSpacing = 0.6.sp
                            )
                        }
                        if (isMonitoring) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = LocalSatarkColors.current.success.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(LocalSatarkColors.current.success))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "LIVE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalSatarkColors.current.success
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(15.dp))

                    // Main area: Large numerical score, compact risk-level label, and matching icon
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${assessment.smoothedScore}",
                                    fontSize = 54.sp,
                                    lineHeight = 54.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LocalSatarkColors.current.primaryText
                                )
                                Text(
                                    " / 100",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalSatarkColors.current.tertiaryText,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = riskLevelLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (assessment.riskLevel) {
                                    RiskLevel.LOW_SAFE -> Icons.Default.CheckCircle
                                    RiskLevel.MEDIUM_ELEVATED -> Icons.Default.Warning
                                    RiskLevel.HIGH_CRITICAL -> Icons.Default.Emergency
                                },
                                contentDescription = riskLevelLabel,
                                tint = statusColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Clean progress indicator
                    LinearProgressIndicator(
                        progress = { assessment.smoothedScore.coerceIn(0, 100) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = statusColor,
                        trackColor = LocalSatarkColors.current.background
                    )
                }
            }
        }

        // Active threats - horizontal, compact
        if (threats.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Live alerts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                        Surface(shape = RoundedCornerShape(50), color = LocalSatarkColors.current.danger.copy(alpha = 0.08f)) {
                            Text("${threats.size} active", modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.danger)
                        }
                    }
                    TextButton(onClick = onNavigateToAlerts, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("View all", color = LocalSatarkColors.current.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(threats) { threat ->
                        val threatColor = Color(threat.level.colorHex)
                        Card(
                            modifier = Modifier.width(230.dp).height(86.dp).clickable { viewModel.inspectThreat(threat) }.testTag("threat_card_${threat.id}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                        ) {
                            Row(Modifier.fillMaxSize().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(threatColor.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        when (threat.category) {
                                            "CRIME" -> Icons.Default.Warning
                                            "AQI" -> Icons.Default.Cloud
                                            "CYBER" -> Icons.Default.Security
                                            else -> Icons.Default.Thunderstorm
                                        }, null, tint = threatColor, modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(threat.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText, maxLines = 2)
                                    Spacer(Modifier.height(5.dp))
                                    Text(threat.level.label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = threatColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // SOS
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("dashboard_sos_button"),
                shape = RoundedCornerShape(21.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.danger)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.triggerEmergencySos("In-App Dashboard SOS") }
                        .padding(horizontal = 17.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Emergency, null, tint = Color.White, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Emergency SOS", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Tap to dispatch help", fontSize = 10.sp, color = Color.White.copy(alpha = 0.88f))
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White)
                }
            }
        }

        // Quick actions - horizontal carousel
        item {
            Column {
                Text("Quick actions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {


                    item {
                        PremiumActionCard(
                            title = "Fake Call",
                            icon = Icons.AutoMirrored.Filled.PhoneCallback,
                            modifier = Modifier.testTag("action_fake_call"),
                            onClick = { showFakeCallLauncher = true }
                        )
                    }
                    item {
                        PremiumActionCard(
                            title = "Live Alerts",
                            icon = Icons.Default.NotificationsActive,
                            modifier = Modifier.testTag("action_live_alerts"),
                            onClick = onNavigateToAlerts
                        )
                    }
                    item {
                        PremiumActionCard(
                            title = "Safety Map",
                            icon = Icons.Default.Map,
                            modifier = Modifier.testTag("action_safety_map"),
                            onClick = onNavigateToMap
                        )
                    }
                    item {
                        PremiumActionCard(
                            title = "Report Hazard",
                            icon = Icons.Default.AddLocationAlt,
                            modifier = Modifier.testTag("action_report_hazard"),
                            onClick = { showReportDialog = true }
                        )
                    }
                }
            }
        }

        // Nearby safe places - horizontal
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Nearby safe places", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                    Text("Places you can reach quickly", fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText)
                }
                TextButton(onClick = onNavigateToMap, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("View all", color = LocalSatarkColors.current.primary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
        }

        if (safePlaces.isEmpty()) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                ) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("Open Safety Map to discover nearby places.", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText)
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(safePlaces.take(5)) { place ->
                        Card(
                            modifier = Modifier.width(205.dp).height(92.dp).testTag("safe_place_${place.id}"),
                            shape = RoundedCornerShape(17.dp),
                            colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                        ) {
                            Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(LocalSatarkColors.current.success.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (place.category == "POLICE") Icons.Default.LocalPolice else Icons.Default.LocalHospital,
                                            null,
                                            tint = LocalSatarkColors.current.success,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(place.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText, maxLines = 2)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${place.distanceMeters}m away", fontSize = 9.sp, color = LocalSatarkColors.current.success, fontWeight = FontWeight.SemiBold)
                                    TextButton(
                                        onClick = { viewModel.triggerDialer(context, place.phone) },
                                        modifier = Modifier.height(28.dp).testTag("quick_dial_${place.id}"),
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Default.Call, null, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Call", fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ML diagnostics kept functional but out of the way
        item {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                border = BorderStroke(1.dp, LocalSatarkColors.current.border)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { showDiagnostics = !showDiagnostics },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(LocalSatarkColors.current.primaryLight), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Insights, null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sensor insights", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                            Text("ML context & testing", fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText)
                        }
                        Icon(
                            if (showDiagnostics) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            null,
                            tint = LocalSatarkColors.current.tertiaryText
                        )
                    }

                    if (showDiagnostics) {
                        Spacer(Modifier.height(13.dp))
                        HorizontalDivider(color = LocalSatarkColors.current.border)
                        Spacer(Modifier.height(12.dp))
                        Text("Testing", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LocalSatarkColors.current.primaryText)
                        Spacer(Modifier.height(7.dp))
                        val simulationPresets = listOf(
                            "Normal Safe Transit",
                            "Sudden Struggle / Shake",
                            "Entering Dark Unlit Alley",
                            "Late-Night Solo Vulnerability",
                            "High Critical Threat (SOS Level)"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(simulationPresets) { preset ->
                                FilterChip(
                                    selected = activeSimulationPreset == preset,
                                    onClick = { viewModel.applySimulationPreset(preset) },
                                    label = { Text(preset, fontSize = 10.sp) },
                                    modifier = Modifier.testTag("preset_${preset.replace(" ", "_")}")
                                )
                            }
                        }
                        Spacer(Modifier.height(11.dp))
                        val v = assessment.featureVector
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            SensorMetricPill("Motion", String.format("%.2f", v[com.example.data.model.FeatureId.ACCELERATION_ANOMALY].normalizedValue), Modifier.weight(1f))
                            SensorMetricPill("Light", String.format("%.2f", v[com.example.data.model.FeatureId.AMBIENT_LIGHT_LEVEL].normalizedValue), Modifier.weight(1f))
                            SensorMetricPill("Night", String.format("%.2f", v[com.example.data.model.FeatureId.TIME_OF_DAY_RISK].normalizedValue), Modifier.weight(1f))
                            SensorMetricPill("Location", String.format("%.2f", v[com.example.data.model.FeatureId.LOCATION_RISK].normalizedValue), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(11.dp))
                        OutlinedButton(
                            onClick = { showMlTestDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .testTag("launch_ml_inspector_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.primary.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp), tint = LocalSatarkColors.current.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Open ML Diagnostics & 15-D Inspector", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primary)
                        }
                    }
                }
            }
        }
    }
    if (showMlTestDialog) {
        DeveloperMlTestDialog(
            assessment = assessment,
            activePreset = activeSimulationPreset,
            onApplyPreset = { preset -> viewModel.applySimulationPreset(preset) },
            onDismiss = { showMlTestDialog = false }
        )
    }
    if (showReportDialog) {
        AddReportDialog(
            aiClassification = aiClassification,
            isClassifying = isClassifying,
            onClassify = { desc -> viewModel.classifyIncidentDescription(desc) },
            onSubmit = { title, category, description, severity, address ->
                viewModel.submitReport(title, category, description, severity, address)
                showReportDialog = false
            },
            onDismiss = {
                showReportDialog = false
                viewModel.clearClassification()
            }
        )
    }
    if (showFakeCallLauncher) {
        FakeCallLauncherDialog(
            onTriggerCall = { delaySeconds, callerName, relation ->
                viewModel.triggerFakeCall(delaySeconds, callerName, relation)
                showFakeCallLauncher = false
            },
            onDismiss = {
                showFakeCallLauncher = false
            }
        )
    }
}
@Composable
private fun PremiumActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(142.dp)
            .height(104.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.primaryLight),
        border = BorderStroke(1.dp, LocalSatarkColors.current.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(LocalSatarkColors.current.surface.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = LocalSatarkColors.current.primaryText, modifier = Modifier.size(20.dp))
            }
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText, maxLines = 1)
        }
    }
}
@Composable
private fun SensorMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = LocalSatarkColors.current.background,
        border = BorderStroke(1.dp, LocalSatarkColors.current.border)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 8.sp, color = LocalSatarkColors.current.tertiaryText)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
        }
    }
}
