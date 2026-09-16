package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveThreatItem
import com.example.data.model.ThreatLevel
import com.example.ui.SatarkViewModel
import com.example.ui.components.SatarkCenteredHeader


/**
 * Live Alerts Screen matching the updated SATARK design:
 * - Centered SATARK branding header with holographic watermark and "• PROTECTION ACTIVE".
 * - "Live Alerts" heading with active count badge and informative subtitle.
 * - Filter chips: All, Crime, Weather, Hazards, Device.
 * - High-contrast modular alert cards with severity tags, timestamps, icons, and descriptions.
 * - Deep dive into threat intelligence dialog on click.
 */
@Composable
fun LiveAlertsScreen(
    viewModel: SatarkViewModel,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val threats by viewModel.activeThreats.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }

    val filterOptions = listOf("All", "Crime", "Weather", "Hazards", "Device")

    val filteredThreats = remember(threats, selectedFilter) {
        when (selectedFilter) {
            "All" -> threats
            "Crime" -> threats.filter { it.category.equals("CRIME", ignoreCase = true) }
            "Weather" -> threats.filter { it.category.equals("WEATHER", ignoreCase = true) || it.category.equals("AQI", ignoreCase = true) }
            "Hazards" -> threats.filter { it.category.equals("HAZARD", ignoreCase = true) || it.category.equals("INFRASTRUCTURE", ignoreCase = true) }
            "Device" -> threats.filter { it.category.equals("CYBER", ignoreCase = true) || it.category.equals("DEVICE", ignoreCase = true) }
            else -> threats
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LocalSatarkColors.current.background)
            .testTag("live_alerts_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp)
    ) {
        // Centered SATARK Header with Back Button
        item {
            SatarkCenteredHeader(
                leadingAction = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LocalSatarkColors.current.surface,
                        border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                        shadowElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("alerts_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = LocalSatarkColors.current.primaryText
                            )
                        }
                    }
                }
            )
        }

        // Screen Heading and Active Count Badge
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Alerts",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LocalSatarkColors.current.primaryText
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LocalSatarkColors.current.danger.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, LocalSatarkColors.current.danger.copy(alpha = 0.20f))
                    ) {
                        Text(
                            text = "${threats.size} active",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.danger
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Stay informed about safety risks in your area.",
                    fontSize = 13.sp,
                    color = LocalSatarkColors.current.tertiaryText
                )
            }
        }

        // Filter Chips Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(filterOptions) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LocalSatarkColors.current.primary,
                            selectedLabelColor = Color.White,
                            containerColor = LocalSatarkColors.current.surface,
                            labelColor = LocalSatarkColors.current.primaryText
                        ),
                        border = BorderStroke(1.dp, if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.border),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("filter_chip_$filter")
                    )
                }
            }
        }

        // Alert Items List
        if (filteredThreats.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(LocalSatarkColors.current.success.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = LocalSatarkColors.current.success,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Active Alerts in this Category",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = LocalSatarkColors.current.primaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Area status is safe and verified under current environmental conditions.",
                            fontSize = 12.sp,
                            color = LocalSatarkColors.current.tertiaryText,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        } else {
            items(filteredThreats) { threat ->
                LiveAlertCard(
                    threat = threat,
                    onClick = { viewModel.inspectThreat(threat) }
                )
            }
        }
    }
}

@Composable
private fun LiveAlertCard(
    threat: ActiveThreatItem,
    onClick: () -> Unit
) {
    val (badgeBg, badgeColor, iconTint, iconVector, relativeTime) = when (threat.level) {
        ThreatLevel.EXTREME, ThreatLevel.HIGH -> {
            Tuple5(
                LocalSatarkColors.current.danger.copy(alpha = 0.10f),
                LocalSatarkColors.current.danger,
                LocalSatarkColors.current.danger,
                Icons.Default.Warning,
                threat.updatedAt
            )
        }
        ThreatLevel.MODERATE -> {
            Tuple5(
                LocalSatarkColors.current.warning.copy(alpha = 0.12f),
                LocalSatarkColors.current.warning,
                LocalSatarkColors.current.warning,
                Icons.Default.Cloud,
                threat.updatedAt
            )
        }
        ThreatLevel.LOW -> {
            Tuple5(
                LocalSatarkColors.current.success.copy(alpha = 0.12f),
                LocalSatarkColors.current.success,
                LocalSatarkColors.current.success,
                Icons.Default.Security,
                threat.updatedAt
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("live_alert_card_${threat.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
        border = BorderStroke(1.dp, LocalSatarkColors.current.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Severity Circular Icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Top Tag & Timestamp Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = threat.level.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = relativeTime,
                        fontSize = 11.sp,
                        color = LocalSatarkColors.current.tertiaryText,
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = threat.title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.primaryText,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = threat.summary,
                    fontSize = 12.sp,
                    color = LocalSatarkColors.current.tertiaryText,
                    lineHeight = 16.sp,
                    maxLines = 2
                )
            }
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
