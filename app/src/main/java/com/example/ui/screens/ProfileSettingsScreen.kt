package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.model.EmergencyContact
import com.example.ui.SatarkViewModel
import com.example.ui.components.TestShakeDialog
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    viewModel: SatarkViewModel,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val contacts by viewModel.contacts.collectAsState()
    val sosSettings by viewModel.sosSettings.collectAsState()
    val sosEvents by viewModel.allSosEvents.collectAsState()
    val isTestingShake by viewModel.isTestingShake.collectAsState()
    val testShakeCount by viewModel.testShakeCount.collectAsState()
    val testShakeForce by viewModel.testShakeForce.collectAsState()

    var showAddContactDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newRelation by remember { mutableStateOf("Family") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("profile_settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Safety Protocols & Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Configure hardware triggers, bluff calls, trusted contacts, and review SOS event logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // SOS Activation Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("sos_settings_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SatarkEmergencyCrimson.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Emergency, contentDescription = null, tint = SatarkEmergencyCrimson, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SOS Hardware & Gesture Triggers",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Activate emergency response discreetly",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Activation Mode Selector
                    Text("Trigger Mechanism", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        text = "Specify how SOS activates from physical device actions",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val modes = listOf(
                            Triple("SHAKE_AND_BUTTON", "Shake + Hardware Button", "Recommended: SOS triggers ONLY when you shake the phone AND press the selected hardware key. Prevents false alarms."),
                            Triple("SHAKE_ONLY", "Shake Phone Only", "SOS triggers from rapid shaking gesture alone."),
                            Triple("BUTTON_ONLY", "Hardware Button Only", "SOS triggers from rapid hardware button presses alone.")
                        )

                        modes.forEach { (modeKey, title, desc) ->
                            val isSelected = sosSettings.activationMode == modeKey
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) SatarkEmergencyCrimson.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, SatarkEmergencyCrimson) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateSosSettings { it.copy(activationMode = modeKey) }
                                    }
                                    .testTag("mode_$modeKey")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { viewModel.updateSosSettings { it.copy(activationMode = modeKey) } },
                                        colors = RadioButtonDefaults.colors(selectedColor = SatarkEmergencyCrimson)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (sosSettings.activationMode == "SHAKE_AND_BUTTON") {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Select Hardware Trigger Button", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(
                            text = "Which hardware button must be pressed in combination with shake:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = sosSettings.hardwareSosButton == "VOLUME_UP",
                                onClick = { viewModel.updateSosSettings { it.copy(hardwareSosButton = "VOLUME_UP") } },
                                label = { Text("Volume Up (Active & Supported)", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).testTag("button_volume_up")
                            )
                            FilterChip(
                                selected = sosSettings.hardwareSosButton == "POWER_BUTTON",
                                onClick = { viewModel.updateSosSettings { it.copy(hardwareSosButton = "POWER_BUTTON") } },
                                label = { Text("Power Button (Restricted)", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f).testTag("button_power_button")
                            )
                        }

                        if (sosSettings.hardwareSosButton == "POWER_BUTTON") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SatarkWarningAmber.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = SatarkWarningAmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Android OS restricts non-system third-party apps from intercepting the Power Button. We strongly recommend selecting 'Volume Up' for 100% reliable hardware activation.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Shake to SOS Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shake Detection Enabled", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                text = "Detect accelerometer shake (${sosSettings.requiredShakes}x at ${sosSettings.shakeSensitivity} sensitivity)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sosSettings.shakeSosEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.updateSosSettings { it.copy(shakeSosEnabled = isChecked) }
                            },
                            modifier = Modifier.testTag("switch_shake_sos")
                        )
                    }

                    if (sosSettings.shakeSosEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sensitivity:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Low", "Medium", "High").forEach { sens ->
                                    FilterChip(
                                        selected = sosSettings.shakeSensitivity == sens,
                                        onClick = { viewModel.updateSosSettings { it.copy(shakeSensitivity = sens) } },
                                        label = { Text(sens, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = { viewModel.startTestShakeMode() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("test_shake_button")
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Shake Detection (Safe Simulation)", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Volume Up Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hardware Button Enabled", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                text = "Listen to physical Volume Up keypress events",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sosSettings.volumeUpSosEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.updateSosSettings { it.copy(volumeUpSosEnabled = isChecked) }
                            },
                            modifier = Modifier.testTag("switch_volume_sos")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Countdown timer switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Safety Countdown Grace Period", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                text = "Allows cancelling accidental triggers (${sosSettings.countdownDurationSeconds}s countdown)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sosSettings.countdownEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.updateSosSettings { it.copy(countdownEnabled = isChecked) }
                            }
                        )
                    }

                    if (sosSettings.countdownEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Countdown Duration:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 5, 10).forEach { sec ->
                                    FilterChip(
                                        selected = sosSettings.countdownDurationSeconds == sec,
                                        onClick = { viewModel.updateSosSettings { it.copy(countdownDurationSeconds = sec) } },
                                        label = { Text("${sec}s", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Power Button Note Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = SatarkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Note on Power Button: Android OS restricts non-system third-party apps from intercepting the hardware power key. SATARK uses Phone Shake & Volume Up keys for instant, reliable hardware triggers.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // Bluff Call Launcher Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("bluff_call_settings_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SatarkSafetyTeal.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.RingVolume, contentDescription = null, tint = SatarkSafetyTeal, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Bluff Call Disengage System",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Realistic incoming fake call to excuse yourself from danger",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Schedule Incoming Call:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.bluffCallManager.triggerIncomingCall() },
                            modifier = Modifier.weight(1f).height(42.dp).testTag("bluff_call_now"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SatarkSafetyTeal)
                        ) {
                            Text("Trigger Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { viewModel.bluffCallManager.scheduleCall(10) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("In 10 Sec", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.bluffCallManager.scheduleCall(30) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("In 30 Sec", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val bcm = viewModel.bluffCallManager
                    val activeScript by bcm.activeScript.collectAsState()
                    Text("Caller Scenario Persona:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))

                    bcm.availableScripts.forEach { script ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { bcm.selectScript(script) }
                                .background(
                                    if (activeScript.profileName == script.profileName) SatarkSafetyTeal.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = activeScript.profileName == script.profileName,
                                onClick = { bcm.selectScript(script) },
                                colors = RadioButtonDefaults.colors(selectedColor = SatarkSafetyTeal)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(text = script.profileName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = script.phoneFormatted, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // SOS History Log Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("sos_history_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, tint = SatarkPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Emergency Event Audit Log",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (sosEvents.isNotEmpty()) {
                            TextButton(
                                onClick = { viewModel.clearSosHistory() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Clear", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (sosEvents.isEmpty()) {
                        Text(
                            text = "No emergency activations on record. Your safety ledger is clear.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        sosEvents.take(5).forEach { event ->
                            val dateStr = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(event.timestamp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = event.activationMethod,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (event.wasCancelled) SatarkWarningAmber.copy(alpha = 0.15f)
                                                    else SatarkEmergencyCrimson.copy(alpha = 0.15f)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (event.wasCancelled) "CANCELLED" else "DISPATCHED",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (event.wasCancelled) SatarkWarningAmber else SatarkEmergencyCrimson
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$dateStr • Lat: ${event.latitude}, Lng: ${event.longitude}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Guardians List Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trusted Emergency Contacts (${contacts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { showAddContactDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_guardian_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Guardian")
                }
            }
        }

        // Contact Cards
        items(contacts) { contact ->
            Card(
                modifier = Modifier.fillMaxWidth().testTag("guardian_card_${contact.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (contact.isPrimary) SatarkPrimary else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = if (contact.isPrimary) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (contact.isPrimary) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "PRIMARY",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SatarkSafeGreen
                                    )
                                }
                            }
                            Text(
                                text = "${contact.relationship} • ${contact.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { viewModel.triggerDialer(context, contact.phone) },
                            modifier = Modifier.testTag("dial_guardian_${contact.id}")
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = "Dial", tint = SatarkSafeGreen)
                        }
                        IconButton(
                            onClick = { viewModel.deleteContact(contact) },
                            modifier = Modifier.testTag("delete_guardian_${contact.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Official Helplines Directory
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "National Emergency Helplines (1-Tap Dial)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val helplines = listOf(
                        Triple("112", "National Emergency Unified Number", "Universal Emergency"),
                        Triple("1091", "Women's Helpline (24x7)", "Women Safety"),
                        Triple("108", "Ambulance & Medical Trauma", "Medical Emergency"),
                        Triple("101", "Fire & Rescue Operations", "Fire Services"),
                        Triple("1078", "NDRF Disaster Relief Response", "Natural Calamity")
                    )

                    helplines.forEach { (num, desc, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "$num — $label", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalButton(
                                onClick = { viewModel.triggerDialer(context, num) },
                                modifier = Modifier.testTag("helpline_dial_$num")
                            ) {
                                Text("Dial $num", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Data Locality & Privacy Audit
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("privacy_audit_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SatarkSafeGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Data Locality & Privacy Compliance",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• On-Device Processing: Sensor evaluation, shake detection, and bluff calls operate 100% locally on your device without transmitting raw sensor data.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Deterministic SOS Guarantee: Emergency dispatch relies on standard Android telephony and SMS intents, ensuring reachability even during network degradation.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (isTestingShake) {
        TestShakeDialog(
            shakeCount = testShakeCount,
            shakeForce = testShakeForce,
            currentSensitivity = sosSettings.shakeSensitivity,
            requiredShakes = sosSettings.requiredShakes,
            onSensitivityChanged = { sens ->
                viewModel.updateSosSettings { it.copy(shakeSensitivity = sens) }
            },
            onDismiss = { viewModel.stopTestShakeMode() }
        )
    }

    if (showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("Add Guardian Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Contact Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_name")
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = { Text("Phone Number") },
                        placeholder = { Text("+91 98765 43210") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_phone")
                    )
                    OutlinedTextField(
                        value = newRelation,
                        onValueChange = { newRelation = it },
                        label = { Text("Relationship") },
                        placeholder = { Text("Family, Friend, Campus Guard") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_relation")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && newPhone.isNotBlank()) {
                            viewModel.addEmergencyContact(newName, newPhone, newRelation)
                            newName = ""
                            newPhone = ""
                            showAddContactDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_guardian_button")
                ) {
                    Text("Save Guardian")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

