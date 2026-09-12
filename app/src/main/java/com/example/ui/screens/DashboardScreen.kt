package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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
import com.example.ui.theme.*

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
    val reports by viewModel.reports.collectAsState()
    val aiClassification by viewModel.aiClassification.collectAsState()
    val isClassifying by viewModel.isClassifying.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }

    val statusColor = when (currentRisk.riskLevel) {
        RiskLevel.LOW_SAFE -> SatarkSafeGreen
        RiskLevel.MEDIUM_ELEVATED -> SatarkWarningAmber
        RiskLevel.HIGH_CRITICAL -> SatarkEmergencyCrimson
    }

    val statusTitle = when (currentRisk.riskLevel) {
        RiskLevel.LOW_SAFE -> "SAFE TRANSIT STATUS"
        RiskLevel.MEDIUM_ELEVATED -> "ELEVATED VIGILANCE ADVISORY"
        RiskLevel.HIGH_CRITICAL -> "CRITICAL SAFETY THREAT DETECTED"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            // App Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SATARK",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SuggestionChip(
                            onClick = onNavigateToGuardians,
                            label = { Text("Offline Guard Active", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                    Text(
                        text = "Stay Alert. Stay Connected. Stay SATARK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onNavigateToGuardians,
                    modifier = Modifier.testTag("guardians_icon_button")
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = "Guardians",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Hero Risk Status Card (15-Sensor Autonomous Neural Engine)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_risk_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = statusColor
                            )
                        }
                        Text(
                            text = "Edge NN: ${currentRisk.inferenceTimeMs}ms",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${currentRisk.overallScore}",
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusColor,
                                    lineHeight = 44.sp
                                )
                                Text(
                                    text = " / 100",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Text(
                                text = "Composite Real-Time Threat Score",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Circular or indicator gauge
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (currentRisk.riskLevel) {
                                    RiskLevel.LOW_SAFE -> Icons.Default.CheckCircle
                                    RiskLevel.MEDIUM_ELEVATED -> Icons.Default.Warning
                                    RiskLevel.HIGH_CRITICAL -> Icons.Default.Emergency
                                },
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Primary Factor: ${currentRisk.primaryThreatFactor}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Graduated Protocol: ${currentRisk.recommendedAction}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Threats Section (Crime, AQI, Cyber, Disaster)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = SatarkEmergencyCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Active Threats in Your Area",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Live Feeds",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            val threats by viewModel.activeThreats.collectAsState()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                threats.forEach { threat ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.inspectThreat(threat) }
                            .testTag("threat_card_${threat.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(threat.level.colorHex).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (threat.category) {
                                            "CRIME" -> Icons.Default.Warning
                                            "AQI" -> Icons.Default.Cloud
                                            "CYBER" -> Icons.Default.Security
                                            else -> Icons.Default.Thunderstorm
                                        },
                                        contentDescription = null,
                                        tint = Color(threat.level.colorHex),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = threat.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(threat.level.colorHex).copy(alpha = 0.15f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = threat.level.label,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(threat.level.colorHex)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = threat.summary,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Inspect threat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Prominent Deterministic SOS Dispatch Button
        item {
            Button(
                onClick = { viewModel.triggerEmergencySos("In-App Dashboard SOS") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("dashboard_sos_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SatarkEmergencyCrimson),
                shape = RoundedCornerShape(18.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    Icons.Default.Emergency,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "EMERGENCY SOS DISPATCH",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Triggers: Shake • Vol Up 3x • Or Tap Here",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Quick Actions Grid (2x2 Cards)
        item {
            Text(
                text = "Rapid Safety Tools",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Fake Call Escape
                ActionCard(
                    title = "Fake Call Escape",
                    subtitle = "Simulate incoming call to leave unsafe spots",
                    icon = Icons.AutoMirrored.Filled.PhoneCallback,
                    iconColor = SatarkCyan,
                    modifier = Modifier.weight(1f).testTag("action_fake_call"),
                    onClick = { viewModel.triggerFakeCall("Dad (Family)") }
                )

                // Safer Route Guidance
                ActionCard(
                    title = "Safer Routes",
                    subtitle = "Multi-factor formula & lighting path comparison",
                    icon = Icons.AutoMirrored.Filled.AltRoute,
                    iconColor = SatarkSafeGreen,
                    modifier = Modifier.weight(1f).testTag("action_safe_routes"),
                    onClick = onNavigateToRoutes
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Safety Map
                ActionCard(
                    title = "Safety Map",
                    subtitle = "Nearby police, hospitals & reported hazards",
                    icon = Icons.Default.Map,
                    iconColor = SatarkPrimary,
                    modifier = Modifier.weight(1f).testTag("action_safety_map"),
                    onClick = onNavigateToMap
                )

                // Report Danger (Gemini AI)
                ActionCard(
                    title = "Report Hazard",
                    subtitle = "AI auto-structures broken lights / harassment",
                    icon = Icons.Default.AddLocationAlt,
                    iconColor = SatarkWarningAmber,
                    modifier = Modifier.weight(1f).testTag("action_report_hazard"),
                    onClick = { showReportDialog = true }
                )
            }
        }

        // Interactive 15-Feature Sensor & ML Test Simulator
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("sensor_matrix_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Sensors, contentDescription = null, tint = SatarkCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "15-Feature Edge Risk Sensor Matrix",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = "15-64-32-1 MLP",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SatarkCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Simulate live contextual anomalies for testing or demonstration:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val simulationPresets = listOf(
                        "Normal Safe Transit",
                        "Sudden Struggle / Shake",
                        "Entering Dark Unlit Alley",
                        "Late-Night Solo Vulnerability",
                        "High Critical Threat (SOS Level)"
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(simulationPresets) { preset ->
                            FilterChip(
                                selected = activeSimulationPreset == preset,
                                onClick = { viewModel.applySimulationPreset(preset) },
                                label = { Text(preset, fontSize = 11.sp) },
                                modifier = Modifier.testTag("preset_${preset.replace(" ", "_")}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val v = currentRisk.vector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SensorMetricPill("Motion", String.format("%.2f", v.motionVariance), modifier = Modifier.weight(1f))
                        SensorMetricPill("Darkness", String.format("%.2f", v.ambientLuxNormalized), modifier = Modifier.weight(1f))
                        SensorMetricPill("Night Risk", String.format("%.2f", v.timeOfDayRisk), modifier = Modifier.weight(1f))
                        SensorMetricPill("Hotspot", String.format("%.2f", v.hotspotProximityRisk), modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Nearest Verified Safe Havens Quick List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nearby Verified Safe Havens",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onNavigateToMap) {
                    Text("View All")
                }
            }
        }

        items(safePlaces.take(3)) { place ->
            Card(
                modifier = Modifier.fillMaxWidth().testTag("safe_place_${place.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (place.category == "POLICE") SatarkPrimary.copy(alpha = 0.2f)
                                    else SatarkEmergencyCrimson.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (place.category == "POLICE") Icons.Default.LocalPolice else Icons.Default.LocalHospital,
                                contentDescription = null,
                                tint = if (place.category == "POLICE") SatarkPrimary else SatarkEmergencyCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = place.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${place.verificationStatus} • ${place.distanceMeters}m away",
                                fontSize = 11.sp,
                                color = SatarkSafeGreen
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = { viewModel.triggerDialer(context, place.phone) },
                        modifier = Modifier.height(34.dp).testTag("quick_dial_${place.id}")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call", fontSize = 11.sp)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(28.dp)) }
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
fun ActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(118.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@Composable
fun SensorMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
