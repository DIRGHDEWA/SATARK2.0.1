package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EmergencyContact
import com.example.domain.SmsDispatchResult
import com.example.ui.SatarkViewModel
import com.example.ui.components.SatarkCenteredHeader
import com.example.ui.components.TestShakeDialog
import com.example.ui.theme.LocalSatarkColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- Internal Navigation Enum ---
enum class SettingsMenu {
    MAIN, PROFILE, ACCOUNT, SOS_HARDWARE, SMS_BROADCAST, CONTACTS,
    BLUFF_CALL, HISTORY, HELPLINES, READINESS, APPEARANCE, ABOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    viewModel: SatarkViewModel,
    onNavigateBack: () -> Unit = {},
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentMenu by remember { mutableStateOf(SettingsMenu.MAIN) }

    // State Collection
    val contacts by viewModel.contacts.collectAsState()
    val sosSettings by viewModel.sosSettings.collectAsState()
    val sosEvents by viewModel.allSosEvents.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val authSession by viewModel.authSession.collectAsState()
    val isTestingShake by viewModel.isTestingShake.collectAsState()
    val testShakeCount by viewModel.testShakeCount.collectAsState()
    val testShakeForce by viewModel.testShakeForce.collectAsState()

    // Permissions & Hardware
    var hasLocationPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    var hasSmsPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED)
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasSmsPermission = isGranted
        if (isGranted) {
            viewModel.updateSosSettings { it.copy(autoSmsBroadcast = true) }
        } else {
            viewModel.updateSosSettings { it.copy(autoSmsBroadcast = false) }
        }
    }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val hasAccelerometer = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null }

    // Dialog States
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newRelation by remember { mutableStateOf("Family") }
    var newIsPrimary by remember { mutableStateOf(false) }
    var addContactError by remember { mutableStateOf<String?>(null) }

    var contactToEdit by remember { mutableStateOf<EmergencyContact?>(null) }
    var editContactName by remember { mutableStateOf("") }
    var editContactPhone by remember { mutableStateOf("") }
    var editContactRelation by remember { mutableStateOf("") }
    var editContactIsPrimary by remember { mutableStateOf(false) }
    var editContactError by remember { mutableStateOf<String?>(null) }

    var contactToDelete by remember { mutableStateOf<EmergencyContact?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    // Profile Edit States
    var isEditingProfile by remember { mutableStateOf(false) }
    var editFullName by remember(userProfile.fullName) { mutableStateOf(userProfile.fullName) }
    var editPhone by remember(userProfile.phoneNumber) { mutableStateOf(userProfile.phoneNumber) }
    var editBloodGroup by remember(userProfile.bloodGroup) { mutableStateOf(userProfile.bloodGroup) }
    var editMedicalNotes by remember(userProfile.medicalNotes) { mutableStateOf(userProfile.medicalNotes) }
    var editHomeAddress by remember(userProfile.homeAddress) { mutableStateOf(userProfile.homeAddress) }
    var editEmergencyNote by remember(userProfile.emergencyNote) { mutableStateOf(userProfile.emergencyNote) }
    var profileSaveNotice by remember { mutableStateOf(false) }
    var profileErrorNotice by remember { mutableStateOf<String?>(null) }

    // Profile Photo Logic (SharedPreferences)
    val prefs = remember { context.getSharedPreferences("satark_profile_prefs", Context.MODE_PRIVATE) }
    var profileImageUri by remember { mutableStateOf(prefs.getString("profile_image_uri", null)) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flag)
            prefs.edit().putString("profile_image_uri", uri.toString()).apply()
            profileImageUri = uri.toString()
        }
    }

    // Custom Back Navigation
    val handleBackPress = {
        if (currentMenu == SettingsMenu.MAIN) {
            onNavigateBack()
        } else {
            currentMenu = SettingsMenu.MAIN
            isEditingProfile = false
            profileSaveNotice = false
        }
    }

    BackHandler(enabled = true, onBack = handleBackPress)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalSatarkColors.current.background)
    ) {
        // Dynamic Top Header
        SatarkCenteredHeader(
            leadingAction = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LocalSatarkColors.current.surface,
                    border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                    shadowElevation = 1.dp
                ) {
                    IconButton(onClick = handleBackPress) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LocalSatarkColors.current.primaryText)
                    }
                }
            },
            subtitle = if (currentMenu == SettingsMenu.MAIN) "SETTINGS & PROFILE" else currentMenu.name.replace("_", " ")
        )

        Crossfade(targetState = currentMenu, label = "SettingsTransition") { menu ->
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                if (menu == SettingsMenu.MAIN) {
                    // --- MASTER MENU ---
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = LocalSatarkColors.current.surface,
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                            modifier = Modifier.fillMaxWidth().clickable { currentMenu = SettingsMenu.PROFILE }
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                LocalProfileAvatar(uriString = profileImageUri, size = 64.dp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = userProfile.fullName.ifBlank { "Setup Profile" }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText)
                                    Text(text = userProfile.phoneNumber.ifBlank { "Tap to add emergency info" }, fontSize = 13.sp, color = LocalSatarkColors.current.tertiaryText)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, tint = LocalSatarkColors.current.tertiaryText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    item { SettingsCategoryTitle("Safety & Emergency") }
                    item { SettingsMenuRow("SOS Hardware & Gestures", Icons.Default.Emergency, LocalSatarkColors.current.danger) { currentMenu = SettingsMenu.SOS_HARDWARE } }
                    item { SettingsMenuRow("Emergency Communication", Icons.AutoMirrored.Filled.Message, LocalSatarkColors.current.primary) { currentMenu = SettingsMenu.SMS_BROADCAST } }
                    item { SettingsMenuRow("Emergency Contacts (${contacts.size})", Icons.Default.People, LocalSatarkColors.current.success) { currentMenu = SettingsMenu.CONTACTS } }
                    item { SettingsMenuRow("Bluff Call Disengage", Icons.Default.RingVolume, LocalSatarkColors.current.primary) { currentMenu = SettingsMenu.BLUFF_CALL } }
                    item { SettingsMenuRow("Emergency Event Log", Icons.Default.History, LocalSatarkColors.current.primaryText) { currentMenu = SettingsMenu.HISTORY } }
                    item { SettingsMenuRow("National Helplines", Icons.Default.Call, LocalSatarkColors.current.danger) { currentMenu = SettingsMenu.HELPLINES } }

                    item { Spacer(Modifier.height(8.dp)); SettingsCategoryTitle("Device & Status") }
                    item { SettingsMenuRow("System Readiness & Permissions", Icons.Default.Shield, LocalSatarkColors.current.success) { currentMenu = SettingsMenu.READINESS } }

                    item { Spacer(Modifier.height(8.dp)); SettingsCategoryTitle("App Preferences") }
                    item { SettingsMenuRow("Appearance & Theme", Icons.Default.Palette, LocalSatarkColors.current.primary) { currentMenu = SettingsMenu.APPEARANCE } }

                    item { Spacer(Modifier.height(8.dp)); SettingsCategoryTitle("Account & Authentication") }
                    item { SettingsMenuRow("Account", Icons.Default.AccountCircle, LocalSatarkColors.current.primary) { currentMenu = SettingsMenu.ACCOUNT } }

                    item { Spacer(Modifier.height(8.dp)); SettingsCategoryTitle("About") }
                    item { SettingsMenuRow("About SATARK", Icons.Default.VerifiedUser, LocalSatarkColors.current.success) { currentMenu = SettingsMenu.ABOUT } }
                }

                // --- DETAIL MENUS ---

                if (menu == SettingsMenu.PROFILE) {
                    item {
                        SettingsSectionCard(title = "Profile Photo", subtitle = "Displayed on your dashboard", icon = Icons.Default.AccountCircle, iconTint = LocalSatarkColors.current.primary, testTag = "photo_card") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LocalProfileAvatar(uriString = profileImageUri, size = 80.dp)
                                Spacer(Modifier.width(20.dp))
                                Column {
                                    Button(onClick = { photoPickerLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Change Photo") }
                                    if (profileImageUri != null) {
                                        TextButton(onClick = { prefs.edit().remove("profile_image_uri").apply(); profileImageUri = null }) { Text("Remove", color = LocalSatarkColors.current.danger) }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "Personal Emergency Details", subtitle = "Transmitted with emergency alerts to first responders", icon = Icons.Default.Badge, iconTint = LocalSatarkColors.current.primary, testTag = "details_card") {
                            if (!isEditingProfile) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DetailRow(label = "Full Name", value = userProfile.fullName.ifBlank { "Not set" })
                                    DetailRow(label = "Phone Number", value = userProfile.phoneNumber.ifBlank { "Not set" })
                                    DetailRow(label = "Blood Group", value = userProfile.bloodGroup)
                                    DetailRow(label = "Medical Notes", value = userProfile.medicalNotes.ifBlank { "None" })
                                    DetailRow(label = "Home Address", value = userProfile.homeAddress.ifBlank { "Not set" })
                                    DetailRow(label = "Emergency Note", value = userProfile.emergencyNote.ifBlank { "Standard SOS alert" })

                                    if (profileSaveNotice) Text("Profile updated successfully.", color = LocalSatarkColors.current.success, fontSize = 12.sp)

                                    OutlinedButton(onClick = { isEditingProfile = true; profileSaveNotice = false }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Edit Details")
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(value = editFullName, onValueChange = { editFullName = it; profileErrorNotice = null }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it; profileErrorNotice = null }, label = { Text("Phone Number *") }, modifier = Modifier.fillMaxWidth())

                                    Text("Blood Group:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                                        listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-").chunked(4).forEach { rowList ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                                rowList.forEach { bg ->
                                                    FilterChip(selected = editBloodGroup == bg, onClick = { editBloodGroup = bg }, label = { Text(bg, fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(value = editMedicalNotes, onValueChange = { editMedicalNotes = it }, label = { Text("Medical Notes (Optional)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = editHomeAddress, onValueChange = { editHomeAddress = it }, label = { Text("Home Address (Optional)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = editEmergencyNote, onValueChange = { editEmergencyNote = it }, label = { Text("Custom Dispatch Note (Optional)") }, modifier = Modifier.fillMaxWidth())

                                    profileErrorNotice?.let { Text(it, color = LocalSatarkColors.current.danger, fontSize = 11.sp) }

                                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (editFullName.trim().length < 2) { profileErrorNotice = "Name required."; return@Button }
                                                if (editPhone.trim().length < 7) { profileErrorNotice = "Valid phone required."; return@Button }
                                                viewModel.updateUserProfile { it.copy(fullName = editFullName.trim(), phoneNumber = editPhone.trim(), bloodGroup = editBloodGroup, medicalNotes = editMedicalNotes.trim(), homeAddress = editHomeAddress.trim(), emergencyNote = editEmergencyNote.trim()) }
                                                isEditingProfile = false; profileSaveNotice = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Save") }
                                        OutlinedButton(onClick = { isEditingProfile = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.SOS_HARDWARE) {
                    item {
                        SettingsSectionCard(title = "SOS Hardware & Gesture Configuration", subtitle = "Calibrated emergency triggers with duplicate activation debounce lock", icon = Icons.Default.Emergency, iconTint = LocalSatarkColors.current.danger, testTag = "sos_settings_card") {
                            Text("Activation Mode", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = LocalSatarkColors.current.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))
                            val modes = listOf(
                                Triple("SHAKE_AND_BUTTON", "Shake + Hardware Button", "Recommended: Requires both shaking phone AND pressing Volume Up."),
                                Triple("SHAKE_ONLY", "Shake Phone Only", "Activates from rapid shaking motion alone."),
                                Triple("BUTTON_ONLY", "Hardware Button Only", "Activates from hardware Volume Up button presses.")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                modes.forEach { (modeKey, title, desc) ->
                                    val isSelected = sosSettings.activationMode == modeKey
                                    Surface(shape = RoundedCornerShape(12.dp), color = if (isSelected) LocalSatarkColors.current.danger.copy(alpha = 0.06f) else LocalSatarkColors.current.background, border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) LocalSatarkColors.current.danger else LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth().clickable { viewModel.updateSosSettings { it.copy(activationMode = modeKey) } }) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = isSelected, onClick = { viewModel.updateSosSettings { it.copy(activationMode = modeKey) } }, colors = RadioButtonDefaults.colors(selectedColor = LocalSatarkColors.current.danger))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column { Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text(text = desc, fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
                                        }
                                    }
                                }
                            }

                            if (sosSettings.activationMode == "SHAKE_AND_BUTTON") {
                                Spacer(modifier = Modifier.height(14.dp)); HorizontalDivider(color = LocalSatarkColors.current.border); Spacer(modifier = Modifier.height(12.dp))
                                Text("Select Hardware Trigger Button", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = sosSettings.hardwareSosButton == "VOLUME_UP", onClick = { viewModel.updateSosSettings { it.copy(hardwareSosButton = "VOLUME_UP") } }, label = { Text("Volume Up") }, modifier = Modifier.weight(1f))
                                    FilterChip(selected = sosSettings.hardwareSosButton == "POWER_BUTTON", onClick = { viewModel.updateSosSettings { it.copy(hardwareSosButton = "POWER_BUTTON") } }, label = { Text("Power Button") }, modifier = Modifier.weight(1f))
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp)); HorizontalDivider(color = LocalSatarkColors.current.border); Spacer(modifier = Modifier.height(12.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) { Text("Shake Detection Enabled", fontWeight = FontWeight.Bold, fontSize = 13.sp); Text("Detect accelerometer shake", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
                                Switch(checked = sosSettings.shakeSosEnabled, onCheckedChange = { isChecked -> viewModel.updateSosSettings { it.copy(shakeSosEnabled = isChecked) } })
                            }
                            if (sosSettings.shakeSosEnabled) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Sensitivity:", fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf("Low", "Medium", "High").forEach { sens ->
                                            FilterChip(selected = sosSettings.shakeSensitivity == sens, onClick = { viewModel.updateSosSettings { it.copy(shakeSensitivity = sens) } }, label = { Text(sens, fontSize = 10.sp) })
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { viewModel.startTestShakeMode() }, modifier = Modifier.fillMaxWidth()) { Text("Test Shake Detection") }
                            }
                            Spacer(modifier = Modifier.height(14.dp)); HorizontalDivider(color = LocalSatarkColors.current.border); Spacer(modifier = Modifier.height(12.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) { Text("Safety Countdown Grace Period", fontWeight = FontWeight.Bold, fontSize = 13.sp); Text("Window to cancel accidental triggers", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
                                Switch(checked = sosSettings.countdownEnabled, onCheckedChange = { isChecked -> viewModel.updateSosSettings { it.copy(countdownEnabled = isChecked) } })
                            }
                            if (sosSettings.countdownEnabled) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Grace Duration:", fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(3, 5, 10).forEach { sec -> FilterChip(selected = sosSettings.countdownDurationSeconds == sec, onClick = { viewModel.updateSosSettings { it.copy(countdownDurationSeconds = sec) } }, label = { Text("${sec}s", fontSize = 11.sp) }) }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.SMS_BROADCAST) {
                    item {
                        SettingsSectionCard(
                            title = "Emergency Communication",
                            subtitle = "Automatic SMS broadcasting upon SOS activation",
                            icon = Icons.AutoMirrored.Filled.Message,
                            iconTint = LocalSatarkColors.current.primary,
                            testTag = "emergency_communication_card"
                        ) {
                            // 1. Automatic Emergency SMS ON/OFF Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Automatic Emergency SMS", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        if (sosSettings.autoSmsBroadcast) "Broadcasts emergency SMS automatically" else "Disabled — manual SOS workflow preserved",
                                        fontSize = 11.sp,
                                        color = LocalSatarkColors.current.tertiaryText
                                    )
                                }
                                Switch(
                                    checked = sosSettings.autoSmsBroadcast,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!hasSmsPermission) {
                                                smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                                            } else {
                                                viewModel.updateSosSettings { it.copy(autoSmsBroadcast = true) }
                                            }
                                        } else {
                                            viewModel.updateSosSettings { it.copy(autoSmsBroadcast = false) }
                                        }
                                    },
                                    modifier = Modifier.testTag("auto_emergency_sms_switch")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            // Mandatory explanation text
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = LocalSatarkColors.current.primary.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "When enabled, SATARK automatically sends an emergency SMS to your selected contacts when you trigger SOS.",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = LocalSatarkColors.current.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = LocalSatarkColors.current.border)
                            Spacer(modifier = Modifier.height(14.dp))

                            // 2. Include Live Location ON/OFF switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Include Live Location", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Attaches valid Google Maps URL when GPS coordinates are available", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText)
                                }
                                Switch(
                                    checked = sosSettings.autoShareLocation,
                                    onCheckedChange = { isChecked ->
                                        viewModel.updateSosSettings { it.copy(autoShareLocation = isChecked) }
                                    },
                                    modifier = Modifier.testTag("include_live_location_switch")
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = LocalSatarkColors.current.border)
                            Spacer(modifier = Modifier.height(14.dp))

                            // 3. Emergency Contacts Selection
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Emergency Contacts (${contacts.count { it.notifyOnSos }}/${contacts.size} Selected)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                TextButton(
                                    onClick = { currentMenu = SettingsMenu.CONTACTS },
                                    modifier = Modifier.testTag("manage_contacts_button")
                                ) {
                                    Text("Manage All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (contacts.isEmpty()) {
                                Text(
                                    "No emergency contacts registered. Please add contacts to receive emergency broadcasts.",
                                    fontSize = 11.sp,
                                    color = LocalSatarkColors.current.warning,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    contacts.forEach { contact ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = LocalSatarkColors.current.background,
                                            border = BorderStroke(1.dp, if (contact.notifyOnSos) LocalSatarkColors.current.primary.copy(alpha = 0.5f) else LocalSatarkColors.current.border),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                viewModel.updateEmergencyContact(contact.copy(notifyOnSos = !contact.notifyOnSos))
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(contact.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        if (contact.isPrimary) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("[Primary]", fontSize = 10.sp, color = LocalSatarkColors.current.success, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    Text("${contact.relationship} • ${contact.phone}", fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText)
                                                }
                                                Checkbox(
                                                    checked = contact.notifyOnSos,
                                                    onCheckedChange = { checked ->
                                                        viewModel.updateEmergencyContact(contact.copy(notifyOnSos = checked))
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = LocalSatarkColors.current.border)
                            Spacer(modifier = Modifier.height(14.dp))

                            // 4. SMS Message Preview
                            Text("SMS Message Preview", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LocalSatarkColors.current.background,
                                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val previewMsg = remember(sosSettings.autoShareLocation) {
                                    "EMERGENCY ALERT — SATARK\n\n" +
                                    "I may need urgent assistance. Please contact me immediately.\n\n" +
                                    (if (sosSettings.autoShareLocation) "My current location: https://maps.google.com/?q=28.6139,77.2090\n\n" else "My current location: Location unavailable\n\n") +
                                    "Time: 09 Oct 2026, 06:30:00 PM\n\n" +
                                    "This message was automatically generated by SATARK."
                                }
                                Text(
                                    text = previewMsg,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = LocalSatarkColors.current.primaryText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 5. Test SMS (Clearly marked as a test)
                            var testSmsNotice by remember { mutableStateOf<String?>(null) }
                            var isSendingTestSms by remember { mutableStateOf(false) }

                            OutlinedButton(
                                onClick = {
                                    val targetContacts = contacts.filter { it.notifyOnSos }.ifEmpty { contacts }
                                    if (targetContacts.isEmpty()) {
                                        testSmsNotice = "Please add and select at least 1 contact before testing."
                                    } else {
                                        isSendingTestSms = true
                                        val testMessage = viewModel.emergencySmsManager.buildEmergencySmsMessage(
                                            location = null,
                                            userProfile = userProfile,
                                            includeLocationLink = sosSettings.autoShareLocation,
                                            isTestDrill = true
                                        )
                                        val result = viewModel.emergencySmsManager.sendEmergencySms(
                                            contacts = targetContacts,
                                            messageText = testMessage,
                                            sosEventId = "TEST-DRILL"
                                        )
                                        isSendingTestSms = false
                                        testSmsNotice = when (result) {
                                            is SmsDispatchResult.Success -> "Test SMS successfully sent to ${result.recipientCount} contact(s)."
                                            is SmsDispatchResult.FallbackIntent -> "Direct SMS permission restricted. System SMS composer opened."
                                            is SmsDispatchResult.Failure -> "Test SMS failed: ${result.errorMessage}"
                                            is SmsDispatchResult.NoContacts -> result.reason
                                        }
                                        if (result is SmsDispatchResult.FallbackIntent) {
                                            try { context.startActivity(result.intent) } catch (e: Exception) {}
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("send_test_sms_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LocalSatarkColors.current.primary)
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Send Test SMS (Marked as Drill)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalSatarkColors.current.primary
                                )
                            }

                            testSmsNotice?.let { notice ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = notice,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (notice.contains("successfully")) LocalSatarkColors.current.success else LocalSatarkColors.current.warning
                                )
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.CONTACTS) {
                    item {
                        SettingsSectionCard(title = "Emergency Contacts (${contacts.size})", subtitle = "Dispatched automatically via SMS", icon = Icons.Default.Phone, iconTint = LocalSatarkColors.current.success, testTag = "contacts_card") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Registered Guardians", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Button(onClick = { showAddContactDialog = true }) { Text("Add Contact", fontSize = 12.sp) }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (contacts.isEmpty()) {
                                Text("No trusted contacts configured. Add at least 1 contact.", fontSize = 11.sp, color = LocalSatarkColors.current.warning)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    contacts.forEach { contact ->
                                        Surface(shape = RoundedCornerShape(14.dp), color = LocalSatarkColors.current.background, border = BorderStroke(1.dp, if (contact.isPrimary) LocalSatarkColors.current.success else LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth()) {
                                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(text = contact.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(text = "${contact.relationship} • ${contact.phone}", fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText)
                                                }
                                                Row {
                                                    IconButton(onClick = { contactToEdit = contact; editContactName = contact.name; editContactPhone = contact.phone; editContactRelation = contact.relationship; editContactIsPrimary = contact.isPrimary }) { Icon(Icons.Default.Edit, null, tint = LocalSatarkColors.current.primary) }
                                                    IconButton(onClick = { contactToDelete = contact }) { Icon(Icons.Default.Delete, null, tint = LocalSatarkColors.current.danger) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.BLUFF_CALL) {
                    item {
                        SettingsSectionCard(title = "Bluff Call Disengage System", subtitle = "Simulated incoming call to gracefully excuse yourself", icon = Icons.Default.RingVolume, iconTint = LocalSatarkColors.current.primary, testTag = "bluff_card") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.bluffCallManager.triggerIncomingCall() }, modifier = Modifier.weight(1f)) { Text("Trigger Now", fontSize = 12.sp) }
                                OutlinedButton(onClick = { viewModel.bluffCallManager.scheduleCall(10) }, modifier = Modifier.weight(1f)) { Text("In 10 Sec", fontSize = 12.sp) }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            val bcm = viewModel.bluffCallManager
                            val activeScript by bcm.activeScript.collectAsState()
                            Text("Caller Persona Scenario:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                bcm.availableScripts.forEach { script ->
                                    val isSelected = activeScript.profileName == script.profileName
                                    Surface(shape = RoundedCornerShape(10.dp), color = if (isSelected) LocalSatarkColors.current.primary.copy(alpha = 0.08f) else LocalSatarkColors.current.background, border = BorderStroke(1.dp, if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth().clickable { bcm.selectScript(script) }) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = isSelected, onClick = { bcm.selectScript(script) })
                                            Column { Text(script.profileName, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(script.phoneFormatted, fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.HISTORY) {
                    item {
                        SettingsSectionCard(title = "Emergency Event Audit Log", subtitle = "Cryptographically verifiable ledger of emergency dispatches", icon = Icons.Default.History, iconTint = LocalSatarkColors.current.primaryText, testTag = "history_card") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Event Log Entries (${sosEvents.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (sosEvents.isNotEmpty()) TextButton(onClick = { showClearHistoryDialog = true }) { Text("Clear History", color = LocalSatarkColors.current.danger) }
                            }
                            if (sosEvents.isEmpty()) {
                                Text("No emergency activations on record.", fontSize = 12.sp, color = LocalSatarkColors.current.tertiaryText)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sosEvents.forEach { event ->
                                        Surface(shape = RoundedCornerShape(12.dp), color = LocalSatarkColors.current.background, border = BorderStroke(1.dp, LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(event.activationMethod, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Text(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(event.timestamp)), fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.HELPLINES) {
                    item {
                        SettingsSectionCard(title = "National Emergency Helplines", subtitle = "1-Tap Dial access", icon = Icons.Default.Call, iconTint = LocalSatarkColors.current.danger, testTag = "helplines_card") {
                            listOf(
                                Triple("112", "National Emergency Unified Number", "Universal"),
                                Triple("1091", "Women's Helpline (24x7)", "Women Safety"),
                                Triple("108", "Ambulance", "Medical"),
                                Triple("101", "Fire Operations", "Fire"),
                                Triple("1078", "NDRF Disaster Relief", "Disaster")
                            ).forEach { (num, desc, label) ->
                                Surface(shape = RoundedCornerShape(12.dp), color = LocalSatarkColors.current.background, border = BorderStroke(1.dp, LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) { Text("$num — $label", fontWeight = FontWeight.Bold, fontSize = 13.sp); Text(desc, fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
                                        FilledTonalButton(onClick = { viewModel.triggerDialer(context, num) }) { Text("Dial $num", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.READINESS) {
                    item {
                        SettingsSectionCard(title = "System Readiness & Permissions", subtitle = "Verifies OS capabilities", icon = Icons.Default.Shield, iconTint = LocalSatarkColors.current.success, testTag = "readiness_card") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PermissionStatusRow("High-Precision GPS", if (hasLocationPermission) "Ready" else "Required", hasLocationPermission, Icons.Default.LocationOn)
                                PermissionStatusRow("Cellular SMS Telephony", if (hasSmsPermission) "Direct SMS active" else "System fallback mode", hasSmsPermission, Icons.AutoMirrored.Filled.Message)
                                PermissionStatusRow("Hardware Accelerometer", if (hasAccelerometer) "Sensor active" else "Unavailable", hasAccelerometer, Icons.Default.Sensors)
                                PermissionStatusRow("Emergency Guardians", if (contacts.isNotEmpty()) "${contacts.size} registered" else "Required", contacts.isNotEmpty(), Icons.Default.People)
                                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.fromParts("package", context.packageName, null) }) }, modifier = Modifier.fillMaxWidth()) { Text("Manage App Permissions") }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.APPEARANCE) {
                    item {
                        SettingsSectionCard(title = "Appearance", subtitle = "Customize visual theme", icon = Icons.Default.Palette, iconTint = LocalSatarkColors.current.primary, testTag = "theme_card") {
                            val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeOptionCard("Light", Icons.Default.LightMode, currentThemeMode == com.example.data.repository.ThemeMode.LIGHT, Modifier.weight(1f)) { viewModel.themeRepo.setThemeMode(com.example.data.repository.ThemeMode.LIGHT) }
                                ThemeOptionCard("Dark", Icons.Default.DarkMode, currentThemeMode == com.example.data.repository.ThemeMode.DARK, Modifier.weight(1f)) { viewModel.themeRepo.setThemeMode(com.example.data.repository.ThemeMode.DARK) }
                                ThemeOptionCard("System", Icons.Default.SettingsBrightness, currentThemeMode == com.example.data.repository.ThemeMode.SYSTEM_DEFAULT, Modifier.weight(1f)) { viewModel.themeRepo.setThemeMode(com.example.data.repository.ThemeMode.SYSTEM_DEFAULT) }
                            }
                        }
                    }
                }

                if (menu == SettingsMenu.ABOUT) {
                    item {
                        SettingsSectionCard(title = "About SATARK", subtitle = "Zero-trust on-device processing", icon = Icons.Default.VerifiedUser, iconTint = LocalSatarkColors.current.success, testTag = "about_card") {
                            Text("v9.0.0 Production\nCitizen Safety & Distress Broadcast Network", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("• 100% On-Device Sensor Evaluation\n• Deterministic Hardware SOS\n• Privacy by Design (No Tracking)", fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                }

                if (menu == SettingsMenu.ACCOUNT) {
                    item {
                        val sessionUser = authSession?.user
                        SettingsSectionCard(
                            title = "Account Details",
                            subtitle = "Local session managed via Android DataStore",
                            icon = Icons.Default.AccountCircle,
                            iconTint = LocalSatarkColors.current.primary,
                            testTag = "account_details_card"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DetailRow(label = "Full Name", value = sessionUser?.name?.ifBlank { userProfile.fullName } ?: userProfile.fullName)
                                DetailRow(label = "Username", value = if (authSession?.username?.isNotBlank() == true) "@${authSession?.username}" else "@active_user")
                                DetailRow(label = "Email", value = sessionUser?.email?.ifBlank { "user@satark.app" } ?: "user@satark.app")
                                DetailRow(label = "Phone Number", value = sessionUser?.phoneNumber?.ifBlank { userProfile.phoneNumber } ?: userProfile.phoneNumber)
                                DetailRow(label = "Date of Birth", value = sessionUser?.dateOfBirth?.ifBlank { "Not set" } ?: "Not set")
                                if ((sessionUser?.age ?: 0) > 0) {
                                    DetailRow(label = "Calculated Age", value = "${sessionUser?.age} years")
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = LocalSatarkColors.current.primaryLight,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = LocalSatarkColors.current.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Session Active (DataStore)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LocalSatarkColors.current.primaryText
                                            )
                                            Text(
                                                text = "Ready to connect with Node.js + MongoDB backend endpoints.",
                                                fontSize = 11.sp,
                                                color = LocalSatarkColors.current.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(
                            title = "Logout",
                            subtitle = "Sign out of your local session",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            iconTint = LocalSatarkColors.current.danger,
                            testTag = "logout_card"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Logging out clears your local login session from DataStore and returns you to the Login screen. Your emergency contacts and local safety settings will remain preserved.",
                                    fontSize = 12.sp,
                                    color = LocalSatarkColors.current.secondaryText
                                )
                                Button(
                                    onClick = { showLogoutDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.danger),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("logout_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Logout", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Keep all existing dialogs active
    if (isTestingShake) TestShakeDialog(testShakeCount, testShakeForce, sosSettings.shakeSensitivity, sosSettings.requiredShakes, { viewModel.updateSosSettings { s -> s.copy(shakeSensitivity = it) } }, { viewModel.stopTestShakeMode() })
    if (showAddContactDialog) AlertDialog(onDismissRequest = { showAddContactDialog = false }, confirmButton = { Button(onClick = { viewModel.addEmergencyContact(newName, newPhone, newRelation); showAddContactDialog = false }) { Text("Save") } }, title = { Text("Add Contact") }, text = { Column { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }); OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Phone") }) } })
    if (showClearHistoryDialog) AlertDialog(onDismissRequest = { showClearHistoryDialog = false }, confirmButton = { Button(onClick = { viewModel.clearSosHistory(); showClearHistoryDialog = false }) { Text("Clear") } }, title = { Text("Clear History") }, text = { Text("Are you sure?") })
    contactToDelete?.let { c -> AlertDialog(onDismissRequest = { contactToDelete = null }, confirmButton = { Button(onClick = { viewModel.deleteContact(c); contactToDelete = null }) { Text("Delete") } }, title = { Text("Delete Contact") }, text = { Text("Remove ${c.name}?") }) }
    contactToEdit?.let { c -> AlertDialog(onDismissRequest = { contactToEdit = null }, confirmButton = { Button(onClick = { viewModel.updateEmergencyContact(c.copy(name = editContactName, phone = editContactPhone)); contactToEdit = null }) { Text("Save") } }, title = { Text("Edit Contact") }, text = { Column { OutlinedTextField(value = editContactName, onValueChange = { editContactName = it }, label = { Text("Name") }); OutlinedTextField(value = editContactPhone, onValueChange = { editContactPhone = it }, label = { Text("Phone") }) } }) }

    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = LocalSatarkColors.current.danger
                    )
                    Text(
                        text = "Log Out",
                        fontWeight = FontWeight.Bold,
                        color = LocalSatarkColors.current.primaryText
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to log out?",
                    fontSize = 15.sp,
                    color = LocalSatarkColors.current.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout {
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.danger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Logout", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("cancel_logout_button")
                ) {
                    Text("Cancel", color = LocalSatarkColors.current.secondaryText)
                }
            }
        )
    }
}

// --- Composable Helpers ---

@Composable
fun LocalProfileAvatar(uriString: String?, size: Dp) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uriString) {
        if (uriString != null) {
            withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(Uri.parse(uriString))
                    bitmap = BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
                } catch (e: Exception) { e.printStackTrace() }
            }
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(LocalSatarkColors.current.primaryLight),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap!!, contentDescription = "Profile Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.Person, contentDescription = "Default Avatar", tint = LocalSatarkColors.current.primary, modifier = Modifier.size(size * 0.6f))
        }
    }
}

@Composable
fun SettingsCategoryTitle(title: String) {
    Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primary, modifier = Modifier.padding(start = 4.dp))
}

@Composable
fun SettingsMenuRow(title: String, icon: ImageVector, iconTint: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LocalSatarkColors.current.surface,
        border = BorderStroke(1.dp, LocalSatarkColors.current.border),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(iconTint.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = LocalSatarkColors.current.primaryText, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, tint = LocalSatarkColors.current.tertiaryText, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(title: String, subtitle: String, icon: ImageVector, iconTint: Color, testTag: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().testTag(testTag), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface), border = BorderStroke(1.dp, LocalSatarkColors.current.border)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(iconTint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp)) }
                Spacer(modifier = Modifier.width(12.dp))
                Column { Text(title, fontWeight = FontWeight.Bold, color = LocalSatarkColors.current.primaryText); Text(subtitle, fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText) }
            }
            Spacer(modifier = Modifier.height(14.dp)); HorizontalDivider(color = LocalSatarkColors.current.border); Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp, color = LocalSatarkColors.current.tertiaryText)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LocalSatarkColors.current.primaryText)
    }
}

@Composable
private fun PermissionStatusRow(title: String, subtitle: String, isGranted: Boolean, icon: ImageVector) {
    Surface(shape = RoundedCornerShape(12.dp), color = LocalSatarkColors.current.background, border = BorderStroke(1.dp, LocalSatarkColors.current.border), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(if (isGranted) LocalSatarkColors.current.success.copy(alpha = 0.12f) else LocalSatarkColors.current.warning.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (isGranted) LocalSatarkColors.current.success else LocalSatarkColors.current.warning, modifier = Modifier.size(18.dp)) }
                Spacer(modifier = Modifier.width(10.dp))
                Column { Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text(subtitle, fontSize = 10.sp, color = LocalSatarkColors.current.tertiaryText) }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(title: String, icon: ImageVector, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = if (isSelected) LocalSatarkColors.current.primaryLight else LocalSatarkColors.current.background, border = BorderStroke(1.dp, if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.border), modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.secondaryText, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.secondaryText)
        }
    }
}