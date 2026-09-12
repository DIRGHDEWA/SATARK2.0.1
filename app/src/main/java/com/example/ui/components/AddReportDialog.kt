package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ai.AiClassifiedReport
import com.example.ui.theme.SatarkCyan
import com.example.ui.theme.SatarkSafeGreen
import com.example.ui.theme.SatarkWarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReportDialog(
    aiClassification: AiClassifiedReport?,
    isClassifying: Boolean,
    onClassify: (String) -> Unit,
    onSubmit: (title: String, category: String, description: String, severity: String, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    val categories = listOf(
        "Poor Lighting",
        "Harassment / Stalking",
        "Suspicious Activity",
        "Road Obstruction",
        "Desolate Area",
        "Medical Hazard",
        "Other Hazard"
    )

    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("Near University North Gate & Crossing") }
    var severity by remember { mutableStateOf("MEDIUM") }

    // When Gemini returns a classification, automatically sync category & severity
    LaunchedEffect(aiClassification) {
        aiClassification?.let {
            if (it.category in categories) {
                selectedCategory = it.category
            }
            severity = it.severity
            if (title.isBlank()) {
                title = it.summary.take(45)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .testTag("add_danger_report_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Report Danger / Hazard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_report_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = "Help fellow commuters by reporting unlit areas, harassment hotspots, or safety hazards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Location / Address
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Location / Landmark") },
                    leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_address_field"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Incident Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Incident Description") },
                    placeholder = { Text("e.g. Broken streetlights near the gate, 3 men loitering in darkness") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("report_description_field"),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(10.dp))

                // AI Assist Button
                Button(
                    onClick = { onClassify(description) },
                    enabled = description.isNotBlank() && !isClassifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_classify_report_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkCyan.copy(alpha = 0.9f))
                ) {
                    if (isClassifying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini AI Classifying...", color = Color.White)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Classify & Structure with Gemini AI", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // AI Classification Result Card
                if (aiClassification != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_classification_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "AI Structured Incident Analysis",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = SatarkCyan
                                    )
                                }
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("${aiClassification.confidence}% Confidence", fontSize = 10.sp) }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Category: ${aiClassification.category} • Severity: ${aiClassification.severity}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Summary: ${aiClassification.summary}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Recommended Action: ${aiClassification.recommendedAction}",
                                fontSize = 12.sp,
                                color = SatarkSafeGreen
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Report Title") },
                    placeholder = { Text("Brief headline") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_title_field"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Category Selection
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.chunked(2).forEach { rowCategories ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat, fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Severity Selection
                Text(
                    text = "Estimated Severity",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH").forEach { level ->
                        FilterChip(
                            selected = severity == level,
                            onClick = { severity = level },
                            label = { Text(level, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Submit Button
                Button(
                    onClick = {
                        val reportTitle = if (title.isBlank()) "$selectedCategory at $address" else title
                        onSubmit(reportTitle, selectedCategory, description, severity, address)
                    },
                    enabled = description.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_report_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish Danger Report", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
