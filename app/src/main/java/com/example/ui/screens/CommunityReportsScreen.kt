package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.foundation.background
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
import com.example.data.model.DangerReport
import com.example.ui.SatarkViewModel
import com.example.ui.components.AddReportDialog
import com.example.ui.components.SatarkCenteredHeader
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommunityReportsScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val reports by viewModel.reports.collectAsState()
    val aiClassification by viewModel.aiClassification.collectAsState()
    val isClassifying by viewModel.isClassifying.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }

    val filteredReports = remember(reports, selectedCategoryFilter) {
        if (selectedCategoryFilter == "ALL") reports
        else reports.filter { it.category.contains(selectedCategoryFilter, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("community_reports_screen"),
        containerColor = LocalSatarkColors.current.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = LocalSatarkColors.current.primary,
                contentColor = Color.White,
                modifier = Modifier.padding(bottom = 92.dp).testTag("report_danger_fab")
            ) {
                Icon(Icons.Default.AddLocationAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Report Hazard", fontWeight = FontWeight.Bold)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 125.dp)
        ) {
            item {
                SatarkCenteredHeader()
            }

            item {
                Text(
                    text = "Crowdsourced, moderated, and AI-verified incident records. Keep fellow citizens alert.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Filter Chips Row
            item {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "ALL",
                            onClick = { selectedCategoryFilter = "ALL" },
                            label = { Text("All (${reports.size})", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Light",
                            onClick = { selectedCategoryFilter = "Light" },
                            label = { Text("Lighting", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Harass",
                            onClick = { selectedCategoryFilter = "Harass" },
                            label = { Text("Harassment", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Threat",
                            onClick = { selectedCategoryFilter = "Threat" },
                            label = { Text("Physical Threat", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Stalking",
                            onClick = { selectedCategoryFilter = "Stalking" },
                            label = { Text("Stalking", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Suspicious",
                            onClick = { selectedCategoryFilter = "Suspicious" },
                            label = { Text("Suspicious", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Desolate",
                            onClick = { selectedCategoryFilter = "Desolate" },
                            label = { Text("Desolate", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == "Road",
                            onClick = { selectedCategoryFilter = "Road" },
                            label = { Text("Road/Infra", fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Empty State
            if (filteredReports.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LocalSatarkColors.current.success,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Reports in this Category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "All nearby zones in this filter appear clear of recorded incidents.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Reports Feed
            items(filteredReports) { report ->
                val severityColor = when (report.severity) {
                    "HIGH" -> SatarkDangerRed
                    "MEDIUM" -> LocalSatarkColors.current.warning
                    else -> LocalSatarkColors.current.primary
                }

                val timeFormat = remember { SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()) }
                val formattedTime = remember(report.timestamp) { timeFormat.format(Date(report.timestamp)) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_card_${report.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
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
                                        .background(severityColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            report.category.contains("Light", ignoreCase = true) -> Icons.Default.Lightbulb
                                            report.category.contains("Harass", ignoreCase = true) -> Icons.Default.Security
                                            report.category.contains("Obstruction", ignoreCase = true) -> Icons.Default.Traffic
                                            else -> Icons.Default.Warning
                                        },
                                        contentDescription = null,
                                        tint = severityColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = report.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${report.category} • $formattedTime",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = report.verificationStatus,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = report.description,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = report.address,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        report.aiSummary?.let { ai ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = LocalSatarkColors.current.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = ai,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Confidence: ${report.confidenceScore}% • By ${report.reporterId}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = { viewModel.upvoteReport(report.id) },
                                modifier = Modifier.height(34.dp).testTag("upvote_report_${report.id}")
                            ) {
                                Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${report.upvotes} Confirm", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(115.dp)) }
        }
    }

    if (showAddDialog) {
        AddReportDialog(
            aiClassification = aiClassification,
            isClassifying = isClassifying,
            onClassify = { desc -> viewModel.classifyIncidentDescription(desc) },
            onSubmit = { title, category, description, severity, address ->
                viewModel.submitReport(title, category, description, severity, address)
                showAddDialog = false
            },
            onDismiss = {
                showAddDialog = false
                viewModel.clearClassification()
            }
        )
    }
}
