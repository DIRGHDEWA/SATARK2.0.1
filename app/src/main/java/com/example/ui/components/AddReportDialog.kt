package com.example.ui.components

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ai.AiClassifiedReport


data class AttachedMediaEvidence(
    val fileName: String,
    val type: String, // "PHOTO" or "VIDEO"
    val sizeText: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddReportDialog(
    aiClassification: AiClassifiedReport?,
    isClassifying: Boolean,
    onClassify: (String) -> Unit,
    onSubmit: (title: String, category: String, description: String, severity: String, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    // 8 standard report categories mandated by design requirements
    val categories = listOf(
        "Harassment",
        "Physical Threat",
        "Stalking",
        "Suspicious Activity",
        "Poor Lighting / Broken Streetlight",
        "Desolate Area",
        "Road Hazard",
        "Infrastructure Issue"
    )

    val severities = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL")

    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Poor Lighting / Broken Streetlight") }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("Near University North Gate & Crossing") }
    var severity by remember { mutableStateOf("MEDIUM") }

    // Media attachment state
    var attachedMedia by remember { mutableStateOf<AttachedMediaEvidence?>(null) }
    var showMediaPickerOptions by remember { mutableStateOf(false) }

    // When Gemini returns a classification, offer suggestion
    LaunchedEffect(aiClassification) {
        aiClassification?.let {
            val matchingCat = categories.firstOrNull { cat ->
                it.category.contains(cat, ignoreCase = true) || cat.contains(it.category, ignoreCase = true)
            }
            if (matchingCat != null) {
                selectedCategory = matchingCat
            } else if (it.category.contains("Light", ignoreCase = true)) {
                selectedCategory = "Poor Lighting / Broken Streetlight"
            } else if (it.category.contains("Harass", ignoreCase = true) || it.category.contains("Stalk", ignoreCase = true)) {
                selectedCategory = "Harassment"
            }

            if (it.severity in severities) {
                severity = it.severity
            } else if (it.severity.equals("CRITICAL", ignoreCase = true)) {
                severity = "CRITICAL"
            }

            if (title.isBlank()) {
                title = it.summary.take(50)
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
                .fillMaxHeight(0.92f)
                .testTag("add_danger_report_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = LocalSatarkColors.current.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Report Community Hazard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.primaryText
                        )
                        Text(
                            text = "Verified crowd intelligence helps protect solo commuters",
                            fontSize = 11.5.sp,
                            color = LocalSatarkColors.current.tertiaryText
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_report_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LocalSatarkColors.current.tertiaryText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Location / Address
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Precise Location / Landmark") },
                    leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = LocalSatarkColors.current.primary) },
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
                    placeholder = { Text("Describe what you observed (e.g. 2 broken streetlights, aggressive catcalling, deserted dark pathway...)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("report_description_field"),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Gemini AI Assistance Button
                Button(
                    onClick = { onClassify(description) },
                    enabled = description.isNotBlank() && !isClassifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_classify_report_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isClassifying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini AI Analyzing...", color = LocalSatarkColors.current.surface, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze & Structure with Gemini AI", color = LocalSatarkColors.current.surface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                // AI Suggestion Card
                if (aiClassification != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_classification_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F9FF)),
                        border = BorderStroke(1.dp, LocalSatarkColors.current.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = LocalSatarkColors.current.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Suggested by SATARK AI",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = LocalSatarkColors.current.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LocalSatarkColors.current.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${aiClassification.confidence}% AI Match",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalSatarkColors.current.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Suggested Category: ${aiClassification.category} • Severity: ${aiClassification.severity}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = LocalSatarkColors.current.primaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "AI Summary: ${aiClassification.summary}",
                                fontSize = 11.5.sp,
                                color = LocalSatarkColors.current.primaryText.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Safety Tip: ${aiClassification.recommendedAction}",
                                fontSize = 11.5.sp,
                                color = LocalSatarkColors.current.success,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = LocalSatarkColors.current.tertiaryText, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "AI outputs are suggestions. You can edit category & severity below.",
                                    fontSize = 10.5.sp,
                                    color = LocalSatarkColors.current.tertiaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Report Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Incident Title / Headline") },
                    placeholder = { Text("e.g. Broken streetlight creating blindspot") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_title_field"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Category Selection
                Text(
                    text = "INCIDENT CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.tertiaryText,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LocalSatarkColors.current.primary.copy(alpha = 0.12f),
                                selectedLabelColor = LocalSatarkColors.current.primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Severity Selection
                Text(
                    text = "SEVERITY LEVEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.tertiaryText,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    severities.forEach { level ->
                        val isSelected = severity == level
                        val chipColor = when (level) {
                            "CRITICAL" -> LocalSatarkColors.current.danger
                            "HIGH" -> Color(0xFFEA580C)
                            "MEDIUM" -> LocalSatarkColors.current.warning
                            else -> LocalSatarkColors.current.success
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) chipColor else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (isSelected) chipColor else Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { severity = level }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else LocalSatarkColors.current.primaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Media Attachment Support
                Text(
                    text = "EVIDENCE & MEDIA ATTACHMENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.tertiaryText,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (attachedMedia == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LocalSatarkColors.current.background,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    attachedMedia = AttachedMediaEvidence(
                                        fileName = "hazard_evidence_photo.jpg",
                                        type = "PHOTO",
                                        sizeText = "1.8 MB"
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Attach Photo", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LocalSatarkColors.current.primaryText)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LocalSatarkColors.current.background,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    attachedMedia = AttachedMediaEvidence(
                                        fileName = "hazard_clip_evidence.mp4",
                                        type = "VIDEO",
                                        sizeText = "4.2 MB"
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Attach Video", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LocalSatarkColors.current.primaryText)
                            }
                        }
                    }
                } else {
                    // Attached media preview card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (attachedMedia?.type == "PHOTO") LocalSatarkColors.current.primary.copy(alpha = 0.15f) else LocalSatarkColors.current.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (attachedMedia?.type == "PHOTO") Icons.Default.AddPhotoAlternate else Icons.Default.Videocam,
                                            contentDescription = null,
                                            tint = if (attachedMedia?.type == "PHOTO") LocalSatarkColors.current.primary else LocalSatarkColors.current.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = attachedMedia?.fileName.orEmpty(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalSatarkColors.current.primaryText
                                    )
                                    Text(
                                        text = "${attachedMedia?.type} • ${attachedMedia?.sizeText} (Attached)",
                                        fontSize = 10.5.sp,
                                        color = LocalSatarkColors.current.tertiaryText
                                    )
                                }
                            }

                            IconButton(
                                onClick = { attachedMedia = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = LocalSatarkColors.current.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Submit Button
                Button(
                    onClick = {
                        val reportTitle = if (title.isBlank()) "$selectedCategory at $address" else title.trim()
                        onSubmit(reportTitle, selectedCategory, description.trim(), severity, address.trim())
                    },
                    enabled = description.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_report_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish Danger Report", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                }
            }
        }
    }
}
