package com.example.ui.screens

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
import com.example.ui.components.AddReportDialog

private val SatarkNavy = Color(0xFF0F172A)
private val SatarkBlue = Color(0xFF2563EB)
private val SatarkCyan = Color(0xFF0891B2)
private val SatarkLightCyan = Color(0xFFDFF7FA)
private val SatarkPage = Color(0xFFF8FAFC)
private val SatarkCard = Color(0xFFFFFFFF)
private val SatarkText = Color(0xFF1E293B)
private val SatarkMuted = Color(0xFF64748B)
private val SatarkBorder = Color(0xFFE2E8F0)
private val SatarkGreen = Color(0xFF16A34A)
private val SatarkAmber = Color(0xFFF59E0B)
private val SatarkRed = Color(0xFFDC2626)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: SatarkViewModel,
    onNavigateToMap: () -> Unit,
    onNavigateToRoutes: () -> Unit,
    onNavigateToCommunity: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    onNavigateToGuardians: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentRisk by viewModel.currentRiskScore.collectAsState()
    val activeSimulationPreset by viewModel.activeSimulationPreset.collectAsState()
    val safePlaces by viewModel.safePlaces.collectAsState()
    val aiClassification by viewModel.aiClassification.collectAsState()
    val isClassifying by viewModel.isClassifying.collectAsState()
    val threats by viewModel.activeThreats.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }

    val statusColor = when (currentRisk.riskLevel) {
        RiskLevel.LOW_SAFE -> SatarkGreen
        RiskLevel.MEDIUM_ELEVATED -> SatarkAmber
        RiskLevel.HIGH_CRITICAL -> SatarkRed
    }

    val statusTitle = when (currentRisk.riskLevel) {
        RiskLevel.LOW_SAFE -> "AREA LOOKS SAFE"
        RiskLevel.MEDIUM_ELEVATED -> "STAY VIGILANT"
        RiskLevel.HIGH_CRITICAL -> "HIGH RISK DETECTED"
    }

    val statusDescription = when (currentRisk.riskLevel) {
        RiskLevel.LOW_SAFE -> "Your surroundings currently show low-risk signals."
        RiskLevel.MEDIUM_ELEVATED -> "Some environmental signals need your attention."
        RiskLevel.HIGH_CRITICAL -> "Critical signals detected. Consider moving to a safer place."
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SatarkPage)
            .testTag("dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 115.dp)
    ) {
        // Header
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "SATARK",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SatarkNavy,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SatarkGreen)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Protection active", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SatarkGreen)
                    }
                }
                Surface(
                    onClick = onNavigateToGuardians,
                    shape = CircleShape,
                    color = SatarkCard,
                    border = BorderStroke(1.dp, SatarkBorder),
                    modifier = Modifier.testTag("settings_top_bar_button")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings & Emergency Protocols",
                        tint = SatarkBlue,
                        modifier = Modifier.padding(10.dp).size(21.dp)
                    )
                }
            }
        }

        // ML score hero
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("hero_risk_card"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = SatarkCard),
                border = BorderStroke(1.dp, SatarkBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                            Spacer(Modifier.width(8.dp))
                            Text(statusTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor, letterSpacing = 0.6.sp)
                        }
                        Text("LIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SatarkMuted)
                    }

                    Spacer(Modifier.height(15.dp))

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${currentRisk.overallScore}",
                                    fontSize = 56.sp,
                                    lineHeight = 56.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SatarkNavy
                                )
                                Text(" / 100", fontSize = 16.sp, color = SatarkMuted, modifier = Modifier.padding(bottom = 8.dp))
                            }
                            Text("Real-time safety score", fontSize = 12.sp, color = SatarkMuted)
                        }

                        Box(
                            Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (currentRisk.riskLevel) {
                                    RiskLevel.LOW_SAFE -> Icons.Default.CheckCircle
                                    RiskLevel.MEDIUM_ELEVATED -> Icons.Default.Warning
                                    RiskLevel.HIGH_CRITICAL -> Icons.Default.Emergency
                                },
                                null,
                                tint = statusColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(13.dp))
                    LinearProgressIndicator(
                        progress = { currentRisk.overallScore.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        color = statusColor,
                        trackColor = SatarkPage
                    )

                    Spacer(Modifier.height(15.dp))
                    Text(currentRisk.primaryThreatFactor, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SatarkText)
                    Spacer(Modifier.height(4.dp))
                    Text(statusDescription, fontSize = 11.sp, lineHeight = 17.sp, color = SatarkMuted)
                    Spacer(Modifier.height(8.dp))
                    Text("Recommended: ${currentRisk.recommendedAction}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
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
                    Text("Live alerts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                    Surface(shape = RoundedCornerShape(50), color = SatarkRed.copy(alpha = 0.08f)) {
                        Text("${threats.size} active", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SatarkRed)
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
                            colors = CardDefaults.cardColors(containerColor = SatarkCard),
                            border = BorderStroke(1.dp, SatarkBorder)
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
                                    Text(threat.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatarkText, maxLines = 2)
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
                colors = CardDefaults.cardColors(containerColor = SatarkRed)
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
                Text("Quick actions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    item {
                        PremiumActionCard(
                            title = "Fake Call",
                            icon = Icons.AutoMirrored.Filled.PhoneCallback,
                            modifier = Modifier.testTag("action_fake_call"),
                            onClick = { viewModel.triggerFakeCall("Dad (Family)") }
                        )
                    }
                    item {
                        PremiumActionCard(
                            title = "Safer Routes",
                            icon = Icons.AutoMirrored.Filled.AltRoute,
                            modifier = Modifier.testTag("action_safe_routes"),
                            onClick = onNavigateToRoutes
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
                    Text("Nearby safe places", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                    Text("Places you can reach quickly", fontSize = 10.sp, color = SatarkMuted)
                }
                TextButton(onClick = onNavigateToMap, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("View all", color = SatarkBlue, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
        }

        if (safePlaces.isEmpty()) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = SatarkCard),
                    border = BorderStroke(1.dp, SatarkBorder)
                ) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = SatarkBlue, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("Open Safety Map to discover nearby places.", fontSize = 11.sp, color = SatarkMuted)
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
                            colors = CardDefaults.cardColors(containerColor = SatarkCard),
                            border = BorderStroke(1.dp, SatarkBorder)
                        ) {
                            Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(SatarkGreen.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (place.category == "POLICE") Icons.Default.LocalPolice else Icons.Default.LocalHospital,
                                            null,
                                            tint = SatarkGreen,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(place.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SatarkText, maxLines = 2)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${place.distanceMeters}m away", fontSize = 9.sp, color = SatarkGreen, fontWeight = FontWeight.SemiBold)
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
                colors = CardDefaults.cardColors(containerColor = SatarkCard),
                border = BorderStroke(1.dp, SatarkBorder)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { showDiagnostics = !showDiagnostics },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(SatarkLightCyan), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Insights, null, tint = SatarkCyan, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sensor insights", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SatarkText)
                            Text("ML context & testing", fontSize = 10.sp, color = SatarkMuted)
                        }
                        Icon(
                            if (showDiagnostics) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            null,
                            tint = SatarkMuted
                        )
                    }

                    if (showDiagnostics) {
                        Spacer(Modifier.height(13.dp))
                        HorizontalDivider(color = SatarkBorder)
                        Spacer(Modifier.height(12.dp))
                        Text("Testing", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SatarkText)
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
                        val v = currentRisk.vector
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            SensorMetricPill("Motion", String.format("%.2f", v.motionVariance), Modifier.weight(1f))
                            SensorMetricPill("Light", String.format("%.2f", v.ambientLuxNormalized), Modifier.weight(1f))
                            SensorMetricPill("Night", String.format("%.2f", v.timeOfDayRisk), Modifier.weight(1f))
                            SensorMetricPill("Hotspot", String.format("%.2f", v.hotspotProximityRisk), Modifier.weight(1f))
                        }
                    }
                }
            }
        }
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
        colors = CardDefaults.cardColors(containerColor = SatarkLightCyan),
        border = BorderStroke(1.dp, Color(0xFFC5EEF2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = SatarkNavy, modifier = Modifier.size(20.dp))
            }
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SatarkNavy, maxLines = 1)
        }
    }
}

@Composable
private fun SensorMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = SatarkPage,
        border = BorderStroke(1.dp, SatarkBorder)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 8.sp, color = SatarkMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatarkText)
        }
    }
}
