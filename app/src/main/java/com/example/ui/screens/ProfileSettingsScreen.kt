package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.EmergencyContact
import com.example.ui.SatarkViewModel
import com.example.ui.components.TestShakeDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Unified SATARK Light Theme Tokens matching DashboardScreen
private val SatarkNavy = Color(0xFF0F172A)
private val SatarkText = Color(0xFF1E293B)
private val SatarkMuted = Color(0xFF64748B)
private val SatarkCard = Color(0xFFFFFFFF)
private val SatarkPage = Color(0xFFF8FAFC)
private val SatarkBorder = Color(0xFFE2E8F0)
private val SatarkLightBlue = Color(0xFFEFF6FF)
private val SatarkBlue = Color(0xFF2563EB)
private val SatarkSafeGreen = Color(0xFF10B981)
private val SatarkWarningAmber = Color(0xFFF59E0B)
private val SatarkEmergencyCrimson = Color(0xFFDC2626)
private val SatarkSafetyTeal = Color(0xFF0EA5E9)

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
    val userProfile by viewModel.userProfile.collectAsState()
    val isTestingShake by viewModel.isTestingShake.collectAsState()
    val testShakeCount by viewModel.testShakeCount.collectAsState()
    val testShakeForce by viewModel.testShakeForce.collectAsState()

    // Real-time Permission Checks
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    val hasSmsPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.SEND_SMS
    ) == PackageManager.PERMISSION_GRANTED

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val hasAccelerometer = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null }

    // Dialog state for adding contact
    var showAddContactDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newRelation by remember { mutableStateOf("Family") }
    var newIsPrimary by remember { mutableStateOf(false) }
    var addContactError by remember { mutableStateOf<String?>(null) }

    // Dialog state for editing contact
    var contactToEdit by remember { mutableStateOf<EmergencyContact?>(null) }
    var editContactName by remember { mutableStateOf("") }
    var editContactPhone by remember { mutableStateOf("") }
    var editContactRelation by remember { mutableStateOf("") }
    var editContactIsPrimary by remember { mutableStateOf(false) }
    var editContactError by remember { mutableStateOf<String?>(null) }

    // Dialog state for deleting contact
    var contactToDelete by remember { mutableStateOf<EmergencyContact?>(null) }

    // Dialog state for clearing history
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    // State for editing personal emergency details
    var isEditingProfile by remember { mutableStateOf(false) }
    var editFullName by remember(userProfile.fullName) { mutableStateOf(userProfile.fullName) }
    var editPhone by remember(userProfile.phoneNumber) { mutableStateOf(userProfile.phoneNumber) }
    var editBloodGroup by remember(userProfile.bloodGroup) { mutableStateOf(userProfile.bloodGroup) }
    var editMedicalNotes by remember(userProfile.medicalNotes) { mutableStateOf(userProfile.medicalNotes) }
    var editHomeAddress by remember(userProfile.homeAddress) { mutableStateOf(userProfile.homeAddress) }
    var editEmergencyNote by remember(userProfile.emergencyNote) { mutableStateOf(userProfile.emergencyNote) }
    var profileSaveNotice by remember { mutableStateOf(false) }
    var profileErrorNotice by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SatarkPage)
            .testTag("profile_settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SatarkCard,
                    border = BorderStroke(1.dp, SatarkBorder),
                    shadowElevation = 1.dp
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = SatarkNavy
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Safety Protocols & Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SatarkNavy
                    )
                    Text(
                        text = "Hardware triggers, automated emergency broadcast & contacts",
                        fontSize = 12.sp,
                        color = SatarkMuted
                    )
                }
            }
        }

        // 1. Personal Emergency Details Card
        item {
            SettingsSectionCard(
                title = "Personal Emergency Details",
                subtitle = "Transmitted with emergency alerts to first responders and guardians",
                icon = Icons.Default.Badge,
                iconTint = SatarkBlue,
                testTag = "personal_details_card"
            ) {
                if (!isEditingProfile) {
                    // Profile Overview Mode
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(SatarkLightBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = SatarkBlue,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = userProfile.fullName.ifBlank { "Personal User" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = SatarkNavy
                                    )
                                    Text(
                                        text = userProfile.phoneNumber.ifBlank { "Phone not set" },
                                        fontSize = 12.sp,
                                        color = SatarkMuted
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SatarkEmergencyCrimson.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Blood Group: ${userProfile.bloodGroup}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = SatarkEmergencyCrimson
                                )
                            }
                        }

                        HorizontalDivider(color = SatarkBorder)

                        DetailRow(label = "Medical & Allergy Notes", value = userProfile.medicalNotes.ifBlank { "None recorded" })
                        DetailRow(label = "Home / Campus Address", value = userProfile.homeAddress.ifBlank { "Not set" })
                        DetailRow(label = "Emergency Broadcast Note", value = userProfile.emergencyNote.ifBlank { "Standard SOS alert" })

                        if (profileSaveNotice) {
                            Text(
                                text = "Emergency profile updated successfully.",
                                fontSize = 11.sp,
                                color = SatarkSafeGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                editFullName = userProfile.fullName
                                editPhone = userProfile.phoneNumber
                                editBloodGroup = userProfile.bloodGroup
                                editMedicalNotes = userProfile.medicalNotes
                                editHomeAddress = userProfile.homeAddress
                                editEmergencyNote = userProfile.emergencyNote
                                profileErrorNotice = null
                                isEditingProfile = true
                                profileSaveNotice = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SatarkBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = SatarkBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Emergency Profile", color = SatarkBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    // Profile Edit Form
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = editFullName,
                            onValueChange = {
                                editFullName = it
                                profileErrorNotice = null
                            },
                            label = { Text("Full Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_full_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SatarkBlue,
                                focusedLabelColor = SatarkBlue
                            )
                        )

                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = {
                                editPhone = it
                                profileErrorNotice = null
                            },
                            label = { Text("Emergency Contact Phone Number *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SatarkBlue,
                                focusedLabelColor = SatarkBlue
                            )
                        )

                        Text("Select Blood Group:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SatarkNavy)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-").chunked(4).forEach { rowList ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                    rowList.forEach { bg ->
                                        FilterChip(
                                            selected = editBloodGroup == bg,
                                            onClick = { editBloodGroup = bg },
                                            label = { Text(bg, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SatarkEmergencyCrimson.copy(alpha = 0.15f),
                                                selectedLabelColor = SatarkEmergencyCrimson
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = editMedicalNotes,
                            onValueChange = { editMedicalNotes = it },
                            label = { Text("Medical Notes & Allergies (Optional)") },
                            placeholder = { Text("e.g. Asthmatic, Diabetic, Penicillin allergy") },
                            modifier = Modifier.fillMaxWidth().testTag("profile_medical_notes_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SatarkBlue,
                                focusedLabelColor = SatarkBlue
                            )
                        )

                        OutlinedTextField(
                            value = editHomeAddress,
                            onValueChange = { editHomeAddress = it },
                            label = { Text("Home / Campus Address (Optional)") },
                            modifier = Modifier.fillMaxWidth().testTag("profile_address_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SatarkBlue,
                                focusedLabelColor = SatarkBlue
                            )
                        )

                        OutlinedTextField(
                            value = editEmergencyNote,
                            onValueChange = { editEmergencyNote = it },
                            label = { Text("Custom Dispatch Instructions (Optional)") },
                            placeholder = { Text("e.g. Please notify parents and hostel warden immediately") },
                            modifier = Modifier.fillMaxWidth().testTag("profile_dispatch_note_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SatarkBlue,
                                focusedLabelColor = SatarkBlue
                            )
                        )

                        profileErrorNotice?.let { err ->
                            Text(text = err, color = SatarkEmergencyCrimson, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (editFullName.trim().length < 2) {
                                        profileErrorNotice = "Full name must be at least 2 characters long."
                                        return@Button
                                    }
                                    if (editPhone.trim().filter { it.isDigit() }.length < 7) {
                                        profileErrorNotice = "Please enter a valid phone number (at least 7 digits)."
                                        return@Button
                                    }
                                    viewModel.updateUserProfile {
                                        it.copy(
                                            fullName = editFullName.trim(),
                                            phoneNumber = editPhone.trim(),
                                            bloodGroup = editBloodGroup,
                                            medicalNotes = editMedicalNotes.trim(),
                                            homeAddress = editHomeAddress.trim(),
                                            emergencyNote = editEmergencyNote.trim()
                                        )
                                    }
                                    isEditingProfile = false
                                    profileSaveNotice = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SatarkBlue),
                                modifier = Modifier.weight(1f).testTag("save_profile_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Profile", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { isEditingProfile = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // 2. SOS Hardware & Gesture Configuration Card
        item {
            SettingsSectionCard(
                title = "SOS Hardware & Gesture Configuration",
                subtitle = "Calibrated emergency triggers with duplicate activation debounce lock",
                icon = Icons.Default.Emergency,
                iconTint = SatarkEmergencyCrimson,
                testTag = "sos_settings_card"
            ) {
                // Trigger Mechanism Selector
                Text("Activation Mode", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                Text(
                    text = "Configure which physical actions activate the automated emergency broadcast",
                    fontSize = 11.sp,
                    color = SatarkMuted
                )
                Spacer(modifier = Modifier.height(8.dp))

                val modes = listOf(
                    Triple("SHAKE_AND_BUTTON", "Shake + Hardware Button", "Recommended: Requires both shaking phone AND pressing Volume Up. Eliminates false alarms."),
                    Triple("SHAKE_ONLY", "Shake Phone Only", "Activates from rapid shaking motion alone."),
                    Triple("BUTTON_ONLY", "Hardware Button Only", "Activates from hardware Volume Up button presses.")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    modes.forEach { (modeKey, title, desc) ->
                        val isSelected = sosSettings.activationMode == modeKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) SatarkEmergencyCrimson.copy(alpha = 0.06f) else SatarkPage,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) SatarkEmergencyCrimson else SatarkBorder
                            ),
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
                                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                                    Text(text = desc, fontSize = 11.sp, color = SatarkMuted)
                                }
                            }
                        }
                    }
                }

                if (sosSettings.activationMode == "SHAKE_AND_BUTTON") {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = SatarkBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Select Hardware Trigger Button", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                    Text(
                        text = "Physical button used in tandem with phone shake:",
                        fontSize = 11.sp,
                        color = SatarkMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sosSettings.hardwareSosButton == "VOLUME_UP",
                            onClick = { viewModel.updateSosSettings { it.copy(hardwareSosButton = "VOLUME_UP") } },
                            label = { Text("Volume Up (Active)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SatarkBlue.copy(alpha = 0.12f),
                                selectedLabelColor = SatarkBlue
                            ),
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SatarkWarningAmber.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, SatarkWarningAmber.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = SatarkWarningAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Android OS Security Notice: Non-system apps are prohibited from intercepting the physical power button without system-level privileges. 'Volume Up' is the active, fully supported hardware trigger.",
                                    fontSize = 11.sp,
                                    color = SatarkNavy
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SatarkBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Shake Detection Enabled Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shake Detection Enabled", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = "Detect accelerometer shake (${sosSettings.requiredShakes}x at ${sosSettings.shakeSensitivity} sensitivity)",
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.shakeSosEnabled,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(shakeSosEnabled = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkEmergencyCrimson
                        ),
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
                        Text("Sensitivity:", fontSize = 12.sp, color = SatarkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Low", "Medium", "High").forEach { sens ->
                                FilterChip(
                                    selected = sosSettings.shakeSensitivity == sens,
                                    onClick = { viewModel.updateSosSettings { it.copy(shakeSensitivity = sens) } },
                                    label = { Text(sens, fontSize = 10.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SatarkBlue.copy(alpha = 0.12f),
                                        selectedLabelColor = SatarkBlue
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { viewModel.startTestShakeMode() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SatarkBlue),
                        modifier = Modifier.fillMaxWidth().testTag("test_shake_button")
                    ) {
                        Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(16.dp), tint = SatarkBlue)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Shake Detection (Safe Simulation)", fontSize = 12.sp, color = SatarkBlue, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SatarkBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Hardware Button Enabled Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hardware Volume Trigger", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = "Listen to rapid Volume Up keypress events",
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.volumeUpSosEnabled,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(volumeUpSosEnabled = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkBlue
                        ),
                        modifier = Modifier.testTag("switch_volume_sos")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SatarkBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Safety Countdown Grace Period
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Safety Countdown Grace Period", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = if (sosSettings.countdownEnabled) {
                                "Provides a ${sosSettings.countdownDurationSeconds}s grace window to cancel accidental triggers"
                            } else {
                                "Instant Dispatch: Emergency broadcast fires immediately with 0 delay"
                            },
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.countdownEnabled,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(countdownEnabled = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkBlue
                        )
                    )
                }

                if (sosSettings.countdownEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Grace Duration:", fontSize = 12.sp, color = SatarkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 10).forEach { sec ->
                                FilterChip(
                                    selected = sosSettings.countdownDurationSeconds == sec,
                                    onClick = { viewModel.updateSosSettings { it.copy(countdownDurationSeconds = sec) } },
                                    label = { Text("${sec}s", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SatarkBlue.copy(alpha = 0.12f),
                                        selectedLabelColor = SatarkBlue
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Debounce Notice
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SatarkPage,
                    border = BorderStroke(1.dp, SatarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LockClock, contentDescription = null, tint = SatarkSafeGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "15-Second Duplicate Protection: Rapid shaking or multiple button taps are debounced automatically to guarantee exactly one emergency broadcast is executed.",
                            fontSize = 11.sp,
                            color = SatarkText
                        )
                    }
                }
            }
        }

        // 3. Emergency SMS Broadcast & Telemetry Card
        item {
            SettingsSectionCard(
                title = "Emergency SMS Broadcast",
                subtitle = "Automated high-priority alerts dispatched directly to guardians",
                icon = Icons.AutoMirrored.Filled.Message,
                iconTint = SatarkBlue,
                testTag = "emergency_sms_broadcast_card"
            ) {
                // Auto SMS Broadcast switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automated SMS Broadcast on SOS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = "Immediately sends alert SMS to registered guardians with 0 additional taps",
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.autoSmsBroadcast,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(autoSmsBroadcast = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkBlue
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = SatarkBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // GPS Location Attachment switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Embed Live GPS Navigation Link", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = "Includes high-precision Google Maps URL in emergency SMS",
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.autoShareLocation,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(autoShareLocation = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkSafeGreen
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = SatarkBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Medical Info Attachment switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include Medical Info & Blood Group", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                        Text(
                            text = "Appends blood group (${userProfile.bloodGroup}) and medical notes to SMS",
                            fontSize = 11.sp,
                            color = SatarkMuted
                        )
                    }
                    Switch(
                        checked = sosSettings.includeMedicalInfo,
                        onCheckedChange = { isChecked ->
                            viewModel.updateSosSettings { it.copy(includeMedicalInfo = isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SatarkBlue
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // SMS Template Live Preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SatarkPage,
                    border = BorderStroke(1.dp, SatarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = SatarkBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Live SMS Payload Preview", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SatarkNavy)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "EMERGENCY ALERT: ${userProfile.fullName} triggered SOS! Urgent assistance required.\n" +
                                    (if (sosSettings.autoShareLocation) "Live Location: https://maps.google.com/?q=28.613900,77.209000\n" else "") +
                                    (if (sosSettings.includeMedicalInfo) "Blood Group: ${userProfile.bloodGroup}. Medical: ${userProfile.medicalNotes.ifBlank { "None" }}\n" else "") +
                                    "Sent via SATARK Safety System",
                            fontSize = 11.sp,
                            color = SatarkText,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Telephony Architecture Explanation
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasSmsPermission) SatarkSafeGreen.copy(alpha = 0.08f) else SatarkWarningAmber.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (hasSmsPermission) SatarkSafeGreen.copy(alpha = 0.3f) else SatarkWarningAmber.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (hasSmsPermission) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (hasSmsPermission) SatarkSafeGreen else SatarkWarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasSmsPermission) {
                                "Cellular Telephony Dispatch Active: SEND_SMS permission is granted. Emergency alerts dispatch directly in the background over cellular networks."
                            } else {
                                "SEND_SMS Permission Required for Background Dispatch: If not granted, SATARK automatically opens the native system SMS composer pre-filled with all recipients and coordinates for 1-tap transmission."
                            },
                            fontSize = 11.sp,
                            color = SatarkNavy
                        )
                    }
                }
            }
        }

        // 4. Trusted Emergency Contacts (Guardians) Header + List
        item {
            SettingsSectionCard(
                title = "Emergency Contacts (${contacts.size})",
                subtitle = "Dispatched automatically via SMS and directly dialable during distress",
                icon = Icons.Default.Phone,
                iconTint = SatarkSafeGreen,
                testTag = "emergency_contacts_section_card"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Registered Guardians",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SatarkNavy
                    )
                    Button(
                        onClick = {
                            newName = ""
                            newPhone = ""
                            newRelation = "Family"
                            newIsPrimary = contacts.isEmpty()
                            addContactError = null
                            showAddContactDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SatarkBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_guardian_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Contact", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (contacts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SatarkWarningAmber.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, SatarkWarningAmber.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = SatarkWarningAmber, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "No trusted contacts configured. Add at least 1 contact to receive automated emergency SMS.",
                                fontSize = 11.sp,
                                color = SatarkNavy
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        contacts.forEach { contact ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SatarkPage,
                                border = BorderStroke(
                                    1.dp,
                                    if (contact.isPrimary) SatarkSafeGreen else SatarkBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guardian_card_${contact.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (contact.isPrimary) SatarkSafeGreen.copy(alpha = 0.15f)
                                                    else SatarkLightBlue
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = null,
                                                tint = if (contact.isPrimary) SatarkSafeGreen else SatarkBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = contact.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = SatarkNavy
                                                )
                                                if (contact.isPrimary) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(SatarkSafeGreen.copy(alpha = 0.12f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = "PRIMARY",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = SatarkSafeGreen
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${contact.relationship} • ${contact.phone}",
                                                fontSize = 11.sp,
                                                color = SatarkMuted
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Edit Button
                                        IconButton(
                                            onClick = {
                                                contactToEdit = contact
                                                editContactName = contact.name
                                                editContactPhone = contact.phone
                                                editContactRelation = contact.relationship
                                                editContactIsPrimary = contact.isPrimary
                                                editContactError = null
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("edit_guardian_${contact.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit Contact",
                                                tint = SatarkBlue,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        // Set Primary Button
                                        if (!contact.isPrimary) {
                                            IconButton(
                                                onClick = { viewModel.setPrimaryContact(contact.id) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = "Set Primary",
                                                    tint = SatarkMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        // Call Button
                                        IconButton(
                                            onClick = { viewModel.triggerDialer(context, contact.phone) },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("dial_guardian_${contact.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Call,
                                                contentDescription = "Call",
                                                tint = SatarkSafeGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        // Delete Button
                                        IconButton(
                                            onClick = { contactToDelete = contact },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("delete_guardian_${contact.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = SatarkEmergencyCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. System Permissions & Readiness State Card
        item {
            SettingsSectionCard(
                title = "System Readiness & Hardware Status",
                subtitle = "Verifies real Android OS capabilities and active sensors",
                icon = Icons.Default.Shield,
                iconTint = SatarkSafeGreen,
                testTag = "permissions_status_card"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PermissionStatusRow(
                        title = "High-Precision GPS Location",
                        subtitle = if (hasLocationPermission) "Locked and ready for emergency telemetry" else "Permission required to attach live map coordinates",
                        isGranted = hasLocationPermission,
                        icon = Icons.Default.LocationOn
                    )
                    PermissionStatusRow(
                        title = "Cellular SMS Telephony",
                        subtitle = if (hasSmsPermission) "Direct background cellular SMS sending active" else "System SMS composer fallback mode active",
                        isGranted = hasSmsPermission,
                        icon = Icons.AutoMirrored.Filled.Message
                    )
                    PermissionStatusRow(
                        title = "Hardware Accelerometer",
                        subtitle = if (hasAccelerometer) "Hardware sensor detected and calibrated" else "Motion sensor unavailable on this device",
                        isGranted = hasAccelerometer,
                        icon = Icons.Default.Sensors
                    )
                    PermissionStatusRow(
                        title = "Emergency Guardians Configured",
                        subtitle = if (contacts.isNotEmpty()) "${contacts.size} guardian(s) registered for SOS alert" else "Add at least 1 guardian contact",
                        isGranted = contacts.isNotEmpty(),
                        icon = Icons.Default.People
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                // Ignore
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage App Permissions in Android Settings", fontSize = 12.sp)
                    }
                }
            }
        }

        // 6. Bluff Call Disengage System Card
        item {
            SettingsSectionCard(
                title = "Bluff Call Disengage System",
                subtitle = "Simulated incoming call to gracefully excuse yourself from an uncomfortable situation",
                icon = Icons.Default.RingVolume,
                iconTint = SatarkSafetyTeal,
                testTag = "bluff_call_settings_card"
            ) {
                Text("Launch Simulated Incoming Call:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.bluffCallManager.triggerIncomingCall() },
                        modifier = Modifier.weight(1f).height(40.dp).testTag("bluff_call_now"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SatarkSafetyTeal)
                    ) {
                        Text("Trigger Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { viewModel.bluffCallManager.scheduleCall(10) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SatarkSafetyTeal)
                    ) {
                        Text("In 10 Sec", fontSize = 12.sp, color = SatarkSafetyTeal)
                    }

                    OutlinedButton(
                        onClick = { viewModel.bluffCallManager.scheduleCall(30) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SatarkSafetyTeal)
                    ) {
                        Text("In 30 Sec", fontSize = 12.sp, color = SatarkSafetyTeal)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val bcm = viewModel.bluffCallManager
                val activeScript by bcm.activeScript.collectAsState()
                Text("Caller Persona Scenario:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bcm.availableScripts.forEach { script ->
                        val isSelected = activeScript.profileName == script.profileName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SatarkSafetyTeal.copy(alpha = 0.08f) else SatarkPage,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) SatarkSafetyTeal else SatarkBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { bcm.selectScript(script) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { bcm.selectScript(script) },
                                    colors = RadioButtonDefaults.colors(selectedColor = SatarkSafetyTeal)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(text = script.profileName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SatarkNavy)
                                    Text(text = script.phoneFormatted, fontSize = 11.sp, color = SatarkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. SOS History Log Section Card
        item {
            SettingsSectionCard(
                title = "Emergency Event Audit Log",
                subtitle = "Cryptographically verifiable ledger of emergency dispatches",
                icon = Icons.Default.History,
                iconTint = SatarkNavy,
                testTag = "sos_history_card"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Event Log Entries (${sosEvents.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SatarkNavy
                    )
                    if (sosEvents.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearHistoryDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Clear History", fontSize = 11.sp, color = SatarkEmergencyCrimson)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (sosEvents.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SatarkPage,
                        border = BorderStroke(1.dp, SatarkBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No emergency activations on record. Your safety ledger is clear.",
                            fontSize = 12.sp,
                            color = SatarkMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sosEvents.take(5).forEach { event ->
                            val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(event.timestamp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SatarkPage,
                                border = BorderStroke(1.dp, SatarkBorder),
                                modifier = Modifier.fillMaxWidth()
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
                                            fontSize = 12.sp,
                                            color = SatarkNavy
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
                                        color = SatarkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Official National Helplines Directory Card
        item {
            SettingsSectionCard(
                title = "National Emergency Helplines (1-Tap Dial)",
                subtitle = "Direct access to emergency response networks in India",
                icon = Icons.Default.Call,
                iconTint = SatarkEmergencyCrimson,
                testTag = "helplines_directory_card"
            ) {
                val helplines = listOf(
                    Triple("112", "National Emergency Unified Number", "Universal Emergency"),
                    Triple("1091", "Women's Helpline (24x7)", "Women Safety"),
                    Triple("108", "Ambulance & Medical Trauma", "Medical Emergency"),
                    Triple("101", "Fire & Rescue Operations", "Fire Services"),
                    Triple("1078", "NDRF Disaster Relief Response", "Natural Calamity")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    helplines.forEach { (num, desc, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SatarkPage,
                            border = BorderStroke(1.dp, SatarkBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "$num — $label", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SatarkNavy)
                                    Text(text = desc, fontSize = 11.sp, color = SatarkMuted)
                                }
                                FilledTonalButton(
                                    onClick = { viewModel.triggerDialer(context, num) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = SatarkBlue.copy(alpha = 0.12f),
                                        contentColor = SatarkBlue
                                    ),
                                    modifier = Modifier.testTag("helpline_dial_$num")
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Dial $num", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. About SATARK & Privacy Guarantee Card
        item {
            SettingsSectionCard(
                title = "About SATARK & Privacy Guarantee",
                subtitle = "Built on zero-trust and 100% on-device deterministic processing",
                icon = Icons.Default.VerifiedUser,
                iconTint = SatarkSafeGreen,
                testTag = "about_satark_card"
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SatarkLightBlue,
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Text(
                            text = "v9.0.0 Production",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SatarkBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Citizen Safety & Distress Broadcast Network",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SatarkNavy
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "• 100% On-Device Sensor Evaluation: Accelerometer, motion recognition, and shake evaluation run strictly in local device memory without sending telemetric data to third-party servers.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = SatarkText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Deterministic Hardware SOS: Emergency dispatch uses native Android Telephony and SMS intents, guaranteeing reliable delivery even when mobile cellular data is unavailable.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = SatarkText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Privacy by Design: Secure local Room database holds your medical profiles and guardian contacts. Zero commercial tracking, ads, or secondary monetization.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = SatarkText
                )
            }
        }
    }

    // Dialog: Test Shake Detection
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

    // Dialog: Add Guardian Contact
    if (showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            containerColor = SatarkCard,
            title = {
                Text("Add Guardian Contact", fontWeight = FontWeight.Bold, color = SatarkNavy)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it
                            addContactError = null
                        },
                        label = { Text("Contact Name *") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_name")
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = {
                            newPhone = it
                            addContactError = null
                        },
                        label = { Text("Phone Number *") },
                        placeholder = { Text("+91 98765 43210") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_phone")
                    )
                    OutlinedTextField(
                        value = newRelation,
                        onValueChange = { newRelation = it },
                        label = { Text("Relationship") },
                        placeholder = { Text("Family, Friend, Campus Guard") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("new_guardian_relation")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = newIsPrimary,
                            onCheckedChange = { newIsPrimary = it },
                            colors = CheckboxDefaults.colors(checkedColor = SatarkSafeGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set as Primary SOS Recipient", fontSize = 12.sp, color = SatarkNavy)
                    }

                    addContactError?.let { err ->
                        Text(text = err, color = SatarkEmergencyCrimson, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = newName.trim()
                        val cleanPhone = newPhone.trim()
                        if (cleanName.length < 2) {
                            addContactError = "Please enter a valid contact name."
                            return@Button
                        }
                        if (cleanPhone.filter { it.isDigit() }.length < 7) {
                            addContactError = "Please enter a valid phone number (at least 7 digits)."
                            return@Button
                        }

                        viewModel.addEmergencyContact(cleanName, cleanPhone, newRelation.trim().ifBlank { "Guardian" })
                        newName = ""
                        newPhone = ""
                        showAddContactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkBlue),
                    modifier = Modifier.testTag("save_guardian_button")
                ) {
                    Text("Save Guardian")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel", color = SatarkMuted)
                }
            }
        )
    }

    // Dialog: Edit Guardian Contact
    contactToEdit?.let { contact ->
        AlertDialog(
            onDismissRequest = { contactToEdit = null },
            containerColor = SatarkCard,
            title = {
                Text("Edit Guardian Contact", fontWeight = FontWeight.Bold, color = SatarkNavy)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editContactName,
                        onValueChange = {
                            editContactName = it
                            editContactError = null
                        },
                        label = { Text("Contact Name *") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("edit_guardian_name")
                    )
                    OutlinedTextField(
                        value = editContactPhone,
                        onValueChange = {
                            editContactPhone = it
                            editContactError = null
                        },
                        label = { Text("Phone Number *") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("edit_guardian_phone")
                    )
                    OutlinedTextField(
                        value = editContactRelation,
                        onValueChange = { editContactRelation = it },
                        label = { Text("Relationship") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SatarkBlue,
                            focusedLabelColor = SatarkBlue
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("edit_guardian_relation")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = editContactIsPrimary,
                            onCheckedChange = { editContactIsPrimary = it },
                            colors = CheckboxDefaults.colors(checkedColor = SatarkSafeGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set as Primary SOS Recipient", fontSize = 12.sp, color = SatarkNavy)
                    }

                    editContactError?.let { err ->
                        Text(text = err, color = SatarkEmergencyCrimson, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = editContactName.trim()
                        val cleanPhone = editContactPhone.trim()
                        if (cleanName.length < 2) {
                            editContactError = "Please enter a valid contact name."
                            return@Button
                        }
                        if (cleanPhone.filter { it.isDigit() }.length < 7) {
                            editContactError = "Please enter a valid phone number (at least 7 digits)."
                            return@Button
                        }

                        val updated = contact.copy(
                            name = cleanName,
                            phone = cleanPhone,
                            relationship = editContactRelation.trim().ifBlank { "Guardian" },
                            isPrimary = editContactIsPrimary
                        )
                        viewModel.updateEmergencyContact(updated)
                        if (editContactIsPrimary) {
                            viewModel.setPrimaryContact(contact.id)
                        }
                        contactToEdit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkBlue),
                    modifier = Modifier.testTag("update_guardian_button")
                ) {
                    Text("Update Contact")
                }
            },
            dismissButton = {
                TextButton(onClick = { contactToEdit = null }) {
                    Text("Cancel", color = SatarkMuted)
                }
            }
        )
    }

    // Dialog: Delete Guardian Contact Confirmation
    contactToDelete?.let { contact ->
        AlertDialog(
            onDismissRequest = { contactToDelete = null },
            containerColor = SatarkCard,
            title = {
                Text("Remove Emergency Contact?", fontWeight = FontWeight.Bold, color = SatarkNavy)
            },
            text = {
                Text(
                    text = "Are you sure you want to remove ${contact.name} (${contact.phone}) from your emergency guardians list? They will no longer receive automated emergency SMS broadcasts.",
                    fontSize = 13.sp,
                    color = SatarkText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteContact(contact)
                        contactToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkEmergencyCrimson)
                ) {
                    Text("Remove Guardian")
                }
            },
            dismissButton = {
                TextButton(onClick = { contactToDelete = null }) {
                    Text("Cancel", color = SatarkMuted)
                }
            }
        )
    }

    // Dialog: Clear SOS History Confirmation
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = SatarkCard,
            title = {
                Text("Clear Incident History?", fontWeight = FontWeight.Bold, color = SatarkNavy)
            },
            text = {
                Text(
                    text = "Are you sure you want to clear your local emergency audit log? This will remove all previous activation entries from local storage.",
                    fontSize = 13.sp,
                    color = SatarkText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearSosHistory()
                        showClearHistoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkEmergencyCrimson)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", color = SatarkMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    testTag: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SatarkCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, SatarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SatarkNavy
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SatarkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SatarkBorder)
            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, fontSize = 11.sp, color = SatarkMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SatarkNavy)
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SatarkPage,
        border = BorderStroke(1.dp, SatarkBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isGranted) SatarkSafeGreen.copy(alpha = 0.12f) else SatarkWarningAmber.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) SatarkSafeGreen else SatarkWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SatarkNavy)
                    Text(text = subtitle, fontSize = 10.sp, color = SatarkMuted)
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isGranted) SatarkSafeGreen.copy(alpha = 0.12f) else SatarkWarningAmber.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isGranted) SatarkSafeGreen else SatarkWarningAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isGranted) "READY" else "ACTION NEEDED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isGranted) SatarkSafeGreen else SatarkWarningAmber
                    )
                }
            }
        }
    }
}
