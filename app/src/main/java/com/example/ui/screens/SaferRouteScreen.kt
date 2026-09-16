package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RouteOption
import com.example.data.model.RouteVerdict
import com.example.ui.SatarkViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaferRouteScreen(
    viewModel: SatarkViewModel,
    onNavigateToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val destinationQuery by viewModel.destinationQuery.collectAsState()
    val routes by viewModel.candidateRoutes.collectAsState()
    val selectedRoute by viewModel.selectedRoute.collectAsState()
    val aiExplanation by viewModel.aiRouteExplanation.collectAsState()
    val isExplaining by viewModel.isExplainingRoute.collectAsState()

    var searchQuery by remember { mutableStateOf(destinationQuery) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("safer_route_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header
            Text(
                text = "Risk-Aware Route Guidance",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Compare transit corridors using multi-factor safety metrics rather than pure distance.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Search Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Destination") },
                    leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("destination_search_input"),
                    singleLine = true
                )
                Button(
                    onClick = { viewModel.updateDestination(searchQuery) },
                    modifier = Modifier.testTag("calculate_routes_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Plan")
                }
            }
        }

        // Transparent Scoring Formula Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Functions,
                            contentDescription = null,
                            tint = SatarkCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Transparent Risk Scoring Formula",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SatarkCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Risk Score = 0.40(I) + 0.25(L) + 0.20(T) + 0.15(A)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Where I = Incident risk from community reports, L = Street lighting index, T = Nocturnal time factor, A = Lack of emergency assistance.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Notice: SATARK provides risk-mitigation estimations. No route can be scientifically guaranteed 100% safe.",
                        fontSize = 10.sp,
                        color = SatarkWarningAmber
                    )
                }
            }
        }

        // Route Options Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Candidate Route Options (${routes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onNavigateToMap,
                    modifier = Modifier.testTag("view_route_on_map_button")
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View on Map")
                }
            }
        }

        // Candidate Route Cards
        items(routes) { route ->
            val isSelected = selectedRoute?.id == route.id
            val verdictColor = when (route.verdict) {
                RouteVerdict.RECOMMENDED_SAFE -> SatarkSafeGreen
                RouteVerdict.MODERATE_CAUTION -> SatarkWarningAmber
                RouteVerdict.HIGH_RISK_AVOID -> SatarkDangerRed
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectRoute(route) }
                    .border(
                        width = if (isSelected) 2.dp else 0.dp,
                        color = if (isSelected) verdictColor else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .testTag("route_option_${route.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(verdictColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${route.calculatedRiskScore}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = verdictColor,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = route.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${route.distanceKm} km • ~${route.durationMinutes} mins walk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SuggestionChip(
                            onClick = { viewModel.selectRoute(route) },
                            label = {
                                Text(
                                    text = when (route.verdict) {
                                        RouteVerdict.RECOMMENDED_SAFE -> "Recommended"
                                        RouteVerdict.MODERATE_CAUTION -> "Caution"
                                        RouteVerdict.HIGH_RISK_AVOID -> "High Risk"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = verdictColor
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = route.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Safety factor progress meters
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Safety Factor Breakdown:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FactorProgress(title = "Incident (40%)", value = route.incidentRisk, modifier = Modifier.weight(1f))
                        FactorProgress(title = "Lighting (25%)", value = route.lightingRisk, modifier = Modifier.weight(1f))
                        FactorProgress(title = "Time (20%)", value = route.timeRisk, modifier = Modifier.weight(1f))
                        FactorProgress(title = "Help (15%)", value = route.assistanceLackRisk, modifier = Modifier.weight(1f))
                    }

                    if (route.hazardWarnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        route.hazardWarnings.forEach { warning ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = SatarkDangerRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = warning,
                                    fontSize = 11.sp,
                                    color = SatarkDangerRed,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gemini AI Route Explainer Button & Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("gemini_route_explainer_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = SatarkCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Gemini AI Route Comparison",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.explainCurrentRouteWithAi() },
                            enabled = !isExplaining,
                            colors = ButtonDefaults.buttonColors(containerColor = SatarkCyan),
                            modifier = Modifier.testTag("explain_route_button")
                        ) {
                            if (isExplaining) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                            } else {
                                Text("Explain Risk", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }

                    if (aiExplanation != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = aiExplanation!!,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap 'Explain Risk' to have Gemini analyze the comparative differences between the safe arterial corridor and the unlit shortcut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(115.dp)) }
    }
}

@Composable
fun FactorProgress(title: String, value: Float, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { value },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = when {
                value < 0.35f -> SatarkSafeGreen
                value < 0.65f -> SatarkWarningAmber
                else -> SatarkDangerRed
            }
        )
    }
}
