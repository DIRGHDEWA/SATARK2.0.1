package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureValue
import com.example.data.model.RiskAssessment
import com.example.data.model.RiskConfidence
import com.example.data.model.RiskLevel
import com.example.ui.theme.LocalSatarkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperMlTestDialog(
    assessment: RiskAssessment,
    activePreset: String?,
    onApplyPreset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val statusColor = when (assessment.riskLevel) {
        RiskLevel.LOW_SAFE -> LocalSatarkColors.current.success
        RiskLevel.MEDIUM_ELEVATED -> LocalSatarkColors.current.warning
        RiskLevel.HIGH_CRITICAL -> LocalSatarkColors.current.danger
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("developer_ml_test_dialog"),
            color = LocalSatarkColors.current.surface,
            border = BorderStroke(1.dp, LocalSatarkColors.current.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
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
                                .background(LocalSatarkColors.current.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Science,
                                contentDescription = null,
                                tint = LocalSatarkColors.current.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Edge ML Diagnostics",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = LocalSatarkColors.current.primaryText
                            )
                            Text(
                                "15-64-32-1 Neural Risk Engine v${assessment.modelVersion}",
                                fontSize = 10.sp,
                                color = LocalSatarkColors.current.tertiaryText,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_ml_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LocalSatarkColors.current.tertiaryText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = LocalSatarkColors.current.border)
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Test Scenarios Row
                    item {
                        Text(
                            "SCENARIO PRESETS (TEST HARNESS)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.primary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val presets = listOf(
                            "Normal Safe Transit",
                            "Sudden Struggle / Shake",
                            "Entering Dark Unlit Alley",
                            "Late-Night Solo Vulnerability",
                            "High Critical Threat (SOS Level)",
                            "HIGH_AQI",
                            "MISSING_LOCATION",
                            "OFFLINE_MODE"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(presets) { preset ->
                                FilterChip(
                                    selected = activePreset == preset,
                                    onClick = { onApplyPreset(preset) },
                                    label = { Text(preset, fontSize = 10.sp) },
                                    modifier = Modifier.testTag("ml_test_chip_${preset.replace(" ", "_")}")
                                )
                            }
                        }
                    }

                    // Inference Pipeline Summary Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.background),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Smoothed Risk Score", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText)
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                "${assessment.smoothedScore}",
                                                fontSize = 32.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = statusColor
                                            )
                                            Text(" / 100", fontSize = 14.sp, color = LocalSatarkColors.current.tertiaryText, modifier = Modifier.padding(bottom = 4.dp))
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = statusColor.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            assessment.riskLevel.name.replace("_", " "),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = LocalSatarkColors.current.border.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricColumn("Raw Model", "${assessment.rawModelScore}/100")
                                    MetricColumn("Calibrated", "${assessment.calibratedScore}/100")
                                    MetricColumn(
                                        "Confidence",
                                        "${assessment.confidence.name} (${assessment.confidenceScore}%)",
                                        color = when (assessment.confidence) {
                                            RiskConfidence.HIGH -> LocalSatarkColors.current.success
                                            RiskConfidence.MEDIUM -> LocalSatarkColors.current.warning
                                            RiskConfidence.LIMITED -> LocalSatarkColors.current.danger
                                        }
                                    )
                                    MetricColumn("Sensors", "${assessment.featureVector.availableCount} / 15")
                                }

                                if (assessment.isConsistencyAdjusted) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LocalSatarkColors.current.warning.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = LocalSatarkColors.current.warning, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                assessment.consistencyAdjustmentNote ?: "Consistency floor applied",
                                                fontSize = 10.sp,
                                                color = LocalSatarkColors.current.warning,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Contributing Factors (Explainability)
                    item {
                        Text(
                            "TOP CONTRIBUTING FACTORS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.primary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (assessment.topRiskFactors.isEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.success.copy(alpha = 0.06f)),
                                border = BorderStroke(1.dp, LocalSatarkColors.current.success.copy(alpha = 0.2f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = LocalSatarkColors.current.success, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "No elevated risk factors detected. All sensor baselines are nominal.",
                                        fontSize = 11.sp,
                                        color = LocalSatarkColors.current.success,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                assessment.topRiskFactors.forEach { factor ->
                                    FactorCard(
                                        title = factor.factorName,
                                        desc = factor.description,
                                        value = String.format("%.2f", factor.normalizedScore),
                                        isRisk = true
                                    )
                                }
                            }
                        }

                        if (assessment.protectiveFactors.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "ACTIVE PROTECTIVE FACTORS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LocalSatarkColors.current.success,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                assessment.protectiveFactors.forEach { factor ->
                                    FactorCard(
                                        title = factor.factorName,
                                        desc = factor.description,
                                        value = String.format("%.2f", factor.normalizedScore),
                                        isRisk = false
                                    )
                                }
                            }
                        }
                    }

                    // 15-Feature Table
                    item {
                        Text(
                            "15-DIMENSIONAL FEATURE TENSOR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.primary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            assessment.featureVector.features.forEachIndexed { idx, feature ->
                                FeatureRow(idx, feature)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, color: Color = Color.Unspecified) {
    Column {
        Text(label, fontSize = 9.sp, color = LocalSatarkColors.current.tertiaryText)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (color != Color.Unspecified) color else LocalSatarkColors.current.primaryText
        )
    }
}

@Composable
private fun FactorCard(title: String, desc: String, value: String, isRisk: Boolean) {
    val tint = if (isRisk) LocalSatarkColors.current.danger else LocalSatarkColors.current.success
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = LocalSatarkColors.current.background,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                Text(desc, fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText)
            }
            Text(
                "norm: $value",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun FeatureRow(index: Int, feature: FeatureValue) {
    val availColor = when (feature.availability) {
        FeatureAvailability.AVAILABLE -> LocalSatarkColors.current.success
        FeatureAvailability.ESTIMATED -> LocalSatarkColors.current.warning
        FeatureAvailability.UNAVAILABLE -> LocalSatarkColors.current.danger
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = LocalSatarkColors.current.background,
        border = BorderStroke(1.dp, LocalSatarkColors.current.border.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "f$index",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = LocalSatarkColors.current.tertiaryText,
                modifier = Modifier.width(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    feature.id.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalSatarkColors.current.primaryText
                )
                Text(
                    "${feature.source.name} • ${feature.availability.name}",
                    fontSize = 8.sp,
                    color = availColor
                )
            }
            Text(
                "${String.format("%.2f", feature.rawValue)} ${feature.rawUnit}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = LocalSatarkColors.current.tertiaryText,
                modifier = Modifier.padding(end = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = LocalSatarkColors.current.primary.copy(alpha = 0.08f)
            ) {
                Text(
                    String.format("%.2f", feature.normalizedValue),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.primary
                )
            }
        }
    }
}
