package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Message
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EmergencyContact
import com.example.domain.SmsDispatchResult
import com.example.ui.SatarkViewModel

private val SatarkNavy = Color(0xFF0F172A)
private val SatarkText = Color(0xFF1E293B)
private val SatarkMuted = Color(0xFF64748B)
private val SatarkCard = Color(0xFFFFFFFF)
private val SatarkBorder = Color(0xFFE2E8F0)
private val SatarkBlue = Color(0xFF2563EB)
private val SatarkEmergencyCrimson = Color(0xFFDC2626)
private val SatarkSafeGreen = Color(0xFF16A34A)
private val SatarkWarningAmber = Color(0xFFD97706)
private val SatarkSafetyTeal = Color(0xFF0891B2)

@Composable
fun SosDialog(
    viewModel: SatarkViewModel,
    contacts: List<EmergencyContact>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sosSettings by viewModel.sosSettings.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val dispatchState by viewModel.emergencyDispatchState.collectAsState()

    var showMessagePreview by remember { mutableStateOf(false) }

    val loc = dispatchState?.location
    val lat = loc?.latitude ?: 28.6139
    val lng = loc?.longitude ?: 77.2090
    val coordinatesText = loc?.readableCoordinates ?: String.format("%.5f° N, %.5f° E", lat, lng)
    val mapsUrl = loc?.mapsUrl ?: "https://maps.google.com/?q=$lat,$lng"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("sos_emergency_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.5.dp, SatarkEmergencyCrimson.copy(alpha = 0.4f)),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Emergency Alert Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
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
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = SatarkEmergencyCrimson
                            )
                            Text(
                                text = "Automated Emergency Response Dispatched",
                                fontSize = 11.sp,
                                color = SatarkMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_sos_button")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close SOS",
                            tint = SatarkNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. AUTOMATED EMERGENCY SMS STATUS CARD
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_automated_sms_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SatarkCard),
                    border = BorderStroke(
                        1.dp,
                        when {
                            dispatchState?.directSmsSuccess == true -> SatarkSafeGreen.copy(alpha = 0.5f)
                            dispatchState?.fallbackIntent != null -> SatarkWarningAmber.copy(alpha = 0.5f)
                            dispatchState?.isDispatching == true -> SatarkBlue.copy(alpha = 0.4f)
                            else -> SatarkBorder
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                dispatchState?.directSmsSuccess == true -> SatarkSafeGreen.copy(alpha = 0.15f)
                                                dispatchState?.fallbackIntent != null -> SatarkWarningAmber.copy(alpha = 0.15f)
                                                dispatchState?.isDispatching == true -> SatarkBlue.copy(alpha = 0.15f)
                                                else -> SatarkBorder
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            dispatchState?.directSmsSuccess == true -> Icons.Default.CheckCircle
                                            dispatchState?.fallbackIntent != null -> Icons.Default.Info
                                            dispatchState?.isDispatching == true -> Icons.Default.Sync
                                            else -> Icons.AutoMirrored.Filled.Message
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            dispatchState?.directSmsSuccess == true -> SatarkSafeGreen
                                            dispatchState?.fallbackIntent != null -> SatarkWarningAmber
                                            dispatchState?.isDispatching == true -> SatarkBlue
                                            else -> SatarkMuted
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "AUTOMATED EMERGENCY SMS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        color = SatarkNavy
                                    )
                                    Text(
                                        text = when {
                                            dispatchState?.directSmsSuccess == true -> "DIRECT DISPATCH SUCCESSFUL"
                                            dispatchState?.fallbackIntent != null -> "SYSTEM SMS COMPOSER READY"
                                            dispatchState?.isDispatching == true -> "TRANSMITTING TELEMETRY..."
                                            else -> "AUTOMATED DISPATCH IDLE"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            dispatchState?.directSmsSuccess == true -> SatarkSafeGreen
                                            dispatchState?.fallbackIntent != null -> SatarkWarningAmber
                                            else -> SatarkBlue
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Status explanation text
                        Text(
                            text = dispatchState?.smsStatusText ?: if (sosSettings.autoSmsBroadcast) {
                                "Automated emergency dispatch active to registered guardians."
                            } else {
                                "Automated SMS broadcast is currently disabled in Settings."
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SatarkText
                        )

                        // 1-Tap Fallback Action Button when OS requires user confirmation
                        dispatchState?.fallbackIntent?.let { intent ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Could not open messaging app: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("launch_fallback_sms_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SatarkWarningAmber),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Send via System SMS (Pre-Filled)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Expand/collapse message preview
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMessagePreview = !showMessagePreview },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (showMessagePreview) "Hide Message Details" else "View Dispatched Message Content",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SatarkBlue
                            )
                            Icon(
                                imageVector = if (showMessagePreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = SatarkBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        AnimatedVisibility(visible = showMessagePreview) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = dispatchState?.messageSent?.ifBlank { null }
                                        ?: "EMERGENCY ALERT — SATARK SOS ACTIVATED.\nUser: ${userProfile.fullName}\nLocation: $mapsUrl\nTime: Immediate",
                                    fontSize = 11.sp,
                                    color = SatarkText,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. LIVE GPS LOCATION CARD
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_gps_location_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SatarkCard),
                    border = BorderStroke(1.dp, SatarkBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(SatarkSafetyTeal.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.GpsFixed,
                                        contentDescription = null,
                                        tint = SatarkSafetyTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "LIVE GPS COORDINATES",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SatarkNavy,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SatarkSafeGreen.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (loc != null) "HIGH-ACCURACY LOCK" else "BEACON ACTIVE",
                                    fontSize = 9.sp,
                                    color = SatarkSafeGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = coordinatesText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SatarkNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mapsUrl,
                            fontSize = 12.sp,
                            color = SatarkBlue,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Location Link", mapsUrl))
                                    Toast.makeText(context, "Location URL copied to clipboard", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. PRIMARY EMERGENCY DIALERS
                Button(
                    onClick = { viewModel.triggerDialer(context, "112") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("dial_112_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkEmergencyCrimson),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call 112", tint = Color.White)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "CALL 112 (NATIONAL POLICE & RESCUE)",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SatarkEmergencyCrimson),
                        border = BorderStroke(1.dp, SatarkEmergencyCrimson.copy(alpha = 0.4f))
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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SatarkBlue),
                        border = BorderStroke(1.dp, SatarkBlue.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("108 Medical", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Broadcast Location via External Apps (WhatsApp, Telegram, etc.)
                Button(
                    onClick = {
                        val msg = dispatchState?.messageSent?.ifBlank { null }
                            ?: "EMERGENCY ALERT — SATARK SOS ACTIVATED. My live location: $mapsUrl"
                        viewModel.shareLiveLocation(context, msg)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("broadcast_location_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SatarkBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ShareLocation, contentDescription = "Share Location", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share Live Location via Installed Apps",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. GUARDIANS LIST & DIRECT CALLING
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SatarkCard),
                    border = BorderStroke(1.dp, SatarkBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Emergency Guardians (${contacts.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SatarkNavy
                            )
                            if (contacts.any { it.isPrimary }) {
                                Text(
                                    text = "Primary Configured",
                                    fontSize = 11.sp,
                                    color = SatarkSafeGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (contacts.isEmpty()) {
                            Text(
                                text = "No guardians registered. Add emergency contacts in Settings to enable automated broadcasts.",
                                fontSize = 12.sp,
                                color = SatarkMuted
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
                                                fontSize = 13.sp,
                                                color = SatarkNavy
                                            )
                                            if (contact.isPrimary) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = SatarkBlue.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        "PRIMARY",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SatarkBlue,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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
                                    IconButton(
                                        onClick = { viewModel.triggerDialer(context, contact.phone) },
                                        modifier = Modifier.testTag("call_contact_${contact.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Call,
                                            contentDescription = "Call ${contact.name}",
                                            tint = SatarkSafeGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Safe Deactivation Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SatarkNavy,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("deactivate_sos_button")
                ) {
                    Text("Deactivate / I am Safe Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
