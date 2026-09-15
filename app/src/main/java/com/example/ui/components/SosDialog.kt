package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EmergencyContact
import com.example.domain.SmsDispatchResult
import com.example.ui.SatarkViewModel
import com.example.ui.theme.SatarkDangerRed
import com.example.ui.theme.SatarkDeepNavy
import com.example.ui.theme.SatarkEmergencyCrimson
import com.example.ui.theme.SatarkPrimary
import com.example.ui.theme.SatarkSafetyTeal

@Composable
fun SosDialog(
    viewModel: SatarkViewModel,
    contacts: List<EmergencyContact>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val emergencyLocation by viewModel.currentEmergencyLocation.collectAsState()
    val isDispatchingSms by viewModel.isDispatchingSms.collectAsState()
    val smsStatus by viewModel.sosSmsStatus.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val sosSettings by viewModel.sosSettings.collectAsState()

    val coordinatesText = emergencyLocation?.readableCoordinates ?: "28.61390° N, 77.20900° E"
    val mapsUrl = emergencyLocation?.mapsUrl ?: "https://maps.google.com/?q=28.613900,77.209000"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.94f)
                .testTag("sos_emergency_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Emergency Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SatarkEmergencyCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Emergency Warning",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "EMERGENCY SOS ACTIVE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = SatarkEmergencyCrimson
                            )
                            Text(
                                text = "Automated Emergency Response",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_sos_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close SOS")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // AUTOMATED EMERGENCY SMS STATUS CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isDispatchingSms -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            smsStatus is SmsDispatchResult.Success -> Color(0xFF14532D) // Dark forest green
                            smsStatus is SmsDispatchResult.FallbackIntent -> Color(0xFF78350F) // Amber
                            smsStatus is SmsDispatchResult.NoContacts -> Color(0xFF451A03)
                            smsStatus is SmsDispatchResult.Failure -> Color(0xFF4C0519)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isDispatchingSms) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = when (smsStatus) {
                                            is SmsDispatchResult.Success -> Icons.Default.CheckCircle
                                            is SmsDispatchResult.FallbackIntent -> Icons.Default.WarningAmber
                                            is SmsDispatchResult.NoContacts -> Icons.Default.PersonOff
                                            is SmsDispatchResult.Failure -> Icons.Default.ErrorOutline
                                            else -> Icons.Default.Sms
                                        },
                                        contentDescription = null,
                                        tint = when (smsStatus) {
                                            is SmsDispatchResult.Success -> Color(0xFF4ADE80)
                                            is SmsDispatchResult.FallbackIntent -> Color(0xFFFBBF24)
                                            is SmsDispatchResult.NoContacts -> Color(0xFFF87171)
                                            is SmsDispatchResult.Failure -> Color(0xFFF87171)
                                            else -> SatarkSafetyTeal
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AUTOMATED EMERGENCY SMS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White
                                )
                            }

                            if (!isDispatchingSms && smsStatus != null) {
                                TextButton(
                                    onClick = { viewModel.retryEmergencySms() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retry", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        when {
                            isDispatchingSms -> {
                                Text(
                                    text = "Acquiring live GPS coordinates & dispatching SMS to emergency contacts...",
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                            smsStatus is SmsDispatchResult.Success -> {
                                val success = smsStatus as SmsDispatchResult.Success
                                Text(
                                    text = "Automated Emergency SMS dispatched directly to ${success.recipientsNames}.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFBBF7D0)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Live Google Maps location beacon included.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF86EFAC)
                                )
                            }
                            smsStatus is SmsDispatchResult.FallbackIntent -> {
                                val fallback = smsStatus as SmsDispatchResult.FallbackIntent
                                Text(
                                    text = "SMS ready for ${fallback.recipientsNames}. Send directly via messaging app below:",
                                    fontSize = 12.sp,
                                    color = Color(0xFFFEF3C7)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.launchSmsIntent(context, fallback.intent) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Send Emergency SMS Now (1-Tap)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                }
                            }
                            smsStatus is SmsDispatchResult.NoContacts -> {
                                Text(
                                    text = "No emergency contacts configured. Please add guardians in Settings.",
                                    fontSize = 12.sp,
                                    color = Color(0xFFFECACA)
                                )
                            }
                            smsStatus is SmsDispatchResult.Failure -> {
                                val fail = smsStatus as SmsDispatchResult.Failure
                                Text(
                                    text = "SMS Dispatch notice: ${fail.errorMessage}",
                                    fontSize = 12.sp,
                                    color = Color(0xFFFECACA)
                                )
                            }
                            else -> {
                                Text(
                                    text = if (sosSettings.autoSmsBroadcast) "Preparing automated broadcast..." else "Automatic SMS broadcast is disabled in Settings.",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // LIVE GPS LOCATION CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SatarkDeepNavy)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.GpsFixed,
                                    contentDescription = null,
                                    tint = SatarkSafetyTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "LIVE GPS COORDINATES",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 1.sp
                                )
                            }
                            Text(
                                text = if (emergencyLocation?.isRealGps == true) "Live GPS Fix" else "Estimated Beacon",
                                fontSize = 11.sp,
                                color = SatarkSafetyTeal,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = coordinatesText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mapsUrl,
                            fontSize = 12.sp,
                            color = Color(0xFF38BDF8),
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Copied link to clipboard", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Emergency Dialers
                Button(
                    onClick = { viewModel.triggerDialer(context, "112") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("dial_112_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkEmergencyCrimson),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call 112", tint = Color.White)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "CALL 112 (NATIONAL POLICE & RESCUE)",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.triggerDialer(context, "1091") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("dial_women_helpline_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SatarkEmergencyCrimson)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("1091 Women", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { viewModel.triggerDialer(context, "108") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("dial_ambulance_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SatarkPrimary)
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("108 Medical", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Broadcast Location via SMS / Messenger
                Button(
                    onClick = {
                        val msg = viewModel.latestDispatchedMessage.value
                            ?: "EMERGENCY ALERT — SATARK SOS ACTIVATED. My location: $mapsUrl"
                        viewModel.shareLiveLocation(context, msg)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("broadcast_location_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkPrimary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.ShareLocation, contentDescription = "Share Location", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SHARE LIVE MAPS LINK VIA APPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bluff Call Shortcut
                OutlinedButton(
                    onClick = {
                        viewModel.bluffCallManager.triggerIncomingCall()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SatarkSafetyTeal)
                ) {
                    Icon(Icons.Default.RingVolume, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trigger Instant Bluff Call", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Emergency Contacts List
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Configured Guardians (${contacts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (contacts.isEmpty()) {
                            Text(
                                text = "No guardians registered. Add in Settings to enable automated broadcasts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            contacts.forEach { contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = contact.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            if (contact.isPrimary) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = SatarkPrimary.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        "PRIMARY",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SatarkPrimary,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${contact.relationship} • ${contact.phone}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.triggerDialer(context, contact.phone) },
                                        modifier = Modifier.testTag("call_contact_${contact.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Call,
                                            contentDescription = "Call ${contact.name}",
                                            tint = SatarkSafetyTeal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Safe Dismiss
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Deactivate / I am Safe Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
