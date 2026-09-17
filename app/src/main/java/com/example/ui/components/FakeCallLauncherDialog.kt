package com.example.ui.components

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties


data class CallerPreset(
    val id: String,
    val displayName: String,
    val callerName: String,
    val relation: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * Fast, one-hand friendly launcher dialog for Fake Call (Escape Call).
 * Allows commuters to choose presets (Dad, Mom, Boss, Police, Custom)
 * and delay options (Now, 15s, 30s, 1m).
 */
@Composable
fun FakeCallLauncherDialog(
    onTriggerCall: (delaySeconds: Int, callerName: String, relation: String) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = remember {
        listOf(
            CallerPreset("dad", "Dad", "Dad (Family)", "Parent", Icons.Default.FamilyRestroom),
            CallerPreset("mom", "Mom", "Mom (Home)", "Parent", Icons.Default.FamilyRestroom),
            CallerPreset("boss", "Boss", "Boss (Office Lead)", "Work", Icons.Default.Business),
            CallerPreset("police", "Police", "Inspector Sharma (Patrol PCR)", "Police Control", Icons.Default.LocalPolice),
            CallerPreset("custom", "Custom", "", "Personal", Icons.Default.Edit)
        )
    }

    var selectedPresetId by remember { mutableStateOf("dad") }
    var customCallerName by remember { mutableStateOf("") }
    var selectedDelay by remember { mutableIntStateOf(0) } // 0s, 15s, 30s, 60s

    val delayOptions = listOf(
        Pair("Now", 0),
        Pair("15s", 15),
        Pair("30s", 30),
        Pair("1 min", 60)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("fake_call_launcher_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = LocalSatarkColors.current.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LocalSatarkColors.current.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.PhoneInTalk,
                                    contentDescription = null,
                                    tint = LocalSatarkColors.current.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Escape Call Simulator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LocalSatarkColors.current.primaryText
                            )
                            Text(
                                text = "Realistic call to gracefully deter unwanted attention",
                                fontSize = 11.5.sp,
                                color = LocalSatarkColors.current.tertiaryText
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_fake_call_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = LocalSatarkColors.current.tertiaryText)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Presets
                Text(
                    text = "SELECT CALLER PRESET",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.tertiaryText,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = selectedPresetId == preset.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPresetId = preset.id },
                            label = { Text(preset.displayName, fontSize = 11.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            leadingIcon = {
                                Icon(preset.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LocalSatarkColors.current.primary.copy(alpha = 0.15f),
                                selectedLabelColor = LocalSatarkColors.current.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Custom caller input if "custom" selected
                if (selectedPresetId == "custom") {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customCallerName,
                        onValueChange = { customCallerName = it },
                        label = { Text("Caller Display Name") },
                        placeholder = { Text("e.g. Brother, Roommate, Driver") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_caller_name_input"),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Trigger Delay
                Text(
                    text = "TRIGGER DELAY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalSatarkColors.current.tertiaryText,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    delayOptions.forEach { (label, seconds) ->
                        val isSelected = selectedDelay == seconds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LocalSatarkColors.current.primary else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (isSelected) LocalSatarkColors.current.primary else Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDelay = seconds }
                                .padding(vertical = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else LocalSatarkColors.current.primaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else LocalSatarkColors.current.primaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Action button
                Button(
                    onClick = {
                        val activePreset = presets.firstOrNull { it.id == selectedPresetId }
                        val callerName = if (selectedPresetId == "custom" && customCallerName.isNotBlank()) {
                            customCallerName.trim()
                        } else {
                            activePreset?.callerName ?: "Dad (Family)"
                        }
                        val relation = activePreset?.relation ?: "Family"
                        onTriggerCall(selectedDelay, callerName, relation)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_fake_call_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary)
                ) {
                    Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedDelay == 0) "Trigger Fake Call Now" else "Schedule Call ($selectedDelay seconds)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
