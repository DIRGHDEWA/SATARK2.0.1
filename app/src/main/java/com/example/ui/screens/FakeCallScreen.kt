package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SatarkViewModel
import com.example.ui.theme.SatarkDangerRed
import com.example.ui.theme.SatarkDeepNavy

@Composable
fun FakeCallScreen(
    viewModel: SatarkViewModel,
    onDismiss: () -> Unit
) {
    val bcm = viewModel.bluffCallManager
    val isIncoming by bcm.isCallIncoming.collectAsStateWithLifecycle()
    val isAnswered by bcm.isCallAnswered.collectAsStateWithLifecycle()
    val durationSeconds by bcm.callDurationSeconds.collectAsStateWithLifecycle()
    val script by bcm.activeScript.collectAsStateWithLifecycle()
    val scriptIndex by bcm.currentScriptIndex.collectAsStateWithLifecycle()

    // Handle system back button to cleanly stop ringtone and dismiss fake call
    BackHandler {
        bcm.endCall()
        onDismiss()
    }

    // Ensure audio stops if FakeCallScreen leaves composition
    DisposableEffect(Unit) {
        onDispose {
            bcm.endCall()
        }
    }

    // Pulsing animation for incoming call
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SatarkDeepNavy)
            .testTag("fake_call_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Section: Caller Avatar & Name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(if (!isAnswered) pulseScale else 1f)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                        .border(2.dp, LocalSatarkColors.current.primary.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Caller Avatar",
                        tint = Color.White,
                        modifier = Modifier.size(60.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = script.profileName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = script.phoneFormatted,
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (!isAnswered) "Incoming Call..." else String.format("%02d:%02d", durationSeconds / 60, durationSeconds % 60),
                    fontSize = 16.sp,
                    color = if (!isAnswered) Color(0xFF94A3B8) else LocalSatarkColors.current.success,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Middle Section: Script Speech Card (Provides realistic speech excuses)
            if (isAnswered) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131C2E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, LocalSatarkColors.current.primary.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                        .testTag("simulated_dialogue_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Audio Dialogue Script (${scriptIndex + 1}/${script.lines.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = LocalSatarkColors.current.primary
                                )
                            }
                            if (scriptIndex < script.lines.size - 1) {
                                TextButton(
                                    onClick = { bcm.advanceScript() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Next Line ▶", fontSize = 11.sp, color = LocalSatarkColors.current.primary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "\"${script.lines[scriptIndex]}\"",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Speak naturally into phone to pretend you are being met right now.",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tip: Answer this realistic call to comfortably excuse yourself from any unsafe location or suspicious presence.",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Bottom Section: Call Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                if (!isAnswered) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Decline
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    bcm.endCall()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(SatarkDangerRed)
                                    .testTag("decline_call_button")
                            ) {
                                Icon(Icons.Default.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Decline", color = Color.White, fontSize = 12.sp)
                        }

                        // Answer
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { bcm.answerCall() },
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(LocalSatarkColors.current.success)
                                    .testTag("answer_call_button")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Answer", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Answer", color = Color.White, fontSize = 12.sp)
                        }
                    }
                } else {
                    // In-Call Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (isMuted) Color(0xFF475569) else Color(0xFF1E293B))
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Mute",
                                tint = Color.White
                            )
                        }

                        IconButton(
                            onClick = {
                                bcm.endCall()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(SatarkDangerRed)
                                .testTag("end_active_call_button")
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(32.dp))
                        }

                        IconButton(
                            onClick = { isSpeakerOn = !isSpeakerOn },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (isSpeakerOn) LocalSatarkColors.current.primary.copy(alpha = 0.3f) else Color(0xFF1E293B))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speaker",
                                tint = if (isSpeakerOn) LocalSatarkColors.current.primary else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

