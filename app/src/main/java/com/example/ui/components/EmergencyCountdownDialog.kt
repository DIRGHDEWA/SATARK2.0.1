package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.R

@Composable
fun EmergencyCountdownDialog(
    secondsRemaining: Int,
    triggerMethod: String,
    onCancel: () -> Unit,
    onDispatchNow: () -> Unit
) {
    // Total countdown basis (defaults to 5 or higher based on settings)
    val totalSeconds = remember(secondsRemaining) { maxOf(5, secondsRemaining).toFloat() }
    val progressFraction = (secondsRemaining.toFloat() / totalSeconds).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "countdown_progress"
    )

    // Debounce state to prevent duplicate immediate dispatches
    var isDispatchTriggered by remember { mutableStateOf(false) }

    // Infinite spinner rotation for the small card status rings
    val infiniteTransition = rememberInfiniteTransition(label = "status_spin")
    val spinnerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner_rotation"
    )

    Dialog(
        onDismissRequest = { /* Modal: Cannot dismiss by tapping outside */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { win ->
                WindowCompat.setDecorFitsSystemWindows(win, false)
            }
        }
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomMargin = maxOf(navBarBottom, 28.dp) + 8.dp

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("emergency_countdown_dialog"),
            color = Color(0xFF040E17) // Dark cinematic navy theme matching Reference Image 1
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                // Scrollable Upper Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(androidx.compose.foundation.rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                        .padding(bottom = 152.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                // -------------------------------------------------------------
                // TOP BRANDING: SATARK + PROTECTION ACTIVE
                // -------------------------------------------------------------
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.satark_logo),
                            contentDescription = "SATARK Logo",
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row {
                            Text(
                                text = "SAT",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "ARK",
                                color = Color(0xFF38BDF8),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PROTECTION ACTIVE",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // -------------------------------------------------------------
                // EMERGENCY PILL + HEADINGS
                // -------------------------------------------------------------
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // EMERGENCY SOS Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color(0x28FF2A4D))
                            .border(BorderStroke(1.dp, Color(0xFF8B1D2C)), RoundedCornerShape(30.dp))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Emergency,
                                contentDescription = "Emergency Alarm",
                                tint = Color(0xFFFF304F),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "EMERGENCY SOS",
                                color = Color(0xFFFF304F),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Sending SOS Alert",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (triggerMethod.isNotBlank()) triggerMethod else "In-app dashboard SOS",
                        color = Color(0xFF8E9CA8),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // -------------------------------------------------------------
                // CIRCULAR COUNTDOWN TIMER WITH GLOW & ARC (180dp Proportional)
                // -------------------------------------------------------------
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle background radial glow
                    Box(
                        modifier = Modifier
                            .size(170.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x30FF304F),
                                        Color(0x10FF1744),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Arc canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidthPx = 6.5.dp.toPx()
                        val glowWidthPx = 14.dp.toPx()
                        val arcPadding = 10.dp.toPx()
                        val diameter = size.minDimension - arcPadding * 2
                        val arcTopLeft = Offset(
                            (size.width - diameter) / 2,
                            (size.height - diameter) / 2
                        )
                        val arcSize = Size(diameter, diameter)

                        // 1. Dark red track ring
                        drawArc(
                            color = Color(0xFF380C14),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                        )

                        // 2. Glowing outer arc
                        val sweepAngle = animatedProgress * 360f
                        if (sweepAngle > 0f) {
                            drawArc(
                                color = Color(0x40FF304F),
                                startAngle = -90f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = glowWidthPx, cap = StrokeCap.Round)
                            )

                            // 3. Crisp vibrant red foreground progress arc
                            drawArc(
                                color = Color(0xFFFF2A4D),
                                startAngle = -90f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Number and SECONDS label inside ring
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$secondsRemaining",
                            color = Color.White,
                            fontSize = 58.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 60.sp
                        )
                        Text(
                            text = "SECONDS",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // -------------------------------------------------------------
                // SEGMENTED PROGRESS STATUS CARDS
                // -------------------------------------------------------------
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusCard(
                        icon = Icons.Default.LocationOn,
                        title = "Sharing live location",
                        filledSegments = 3,
                        totalSegments = 4,
                        spinnerRotation = spinnerAngle
                    )

                    StatusCard(
                        icon = Icons.Default.People,
                        title = "Alerting emergency contacts",
                        filledSegments = 3,
                        totalSegments = 4,
                        spinnerRotation = spinnerAngle
                    )
                }

                }

                // -------------------------------------------------------------
                // PINNED ACTION BUTTONS: CANCEL ALERT & SEND SOS NOW
                // Guaranteed clearance from system navigation bars / gesture nav
                // -------------------------------------------------------------
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xEA040E17),
                                    Color(0xFF040E17)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp)
                        .padding(top = 10.dp, bottom = bottomMargin),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Large White Button: I'M SAFE · CANCEL ALERT
                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFFDC2626)
                        ),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cancel_sos_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel Alert",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "I'M SAFE · CANCEL ALERT",
                                color = Color(0xFFDC2626),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Red Outlined Button: SEND SOS NOW
                    OutlinedButton(
                        onClick = {
                            if (!isDispatchTriggered) {
                                isDispatchTriggered = true
                                onDispatchNow()
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color(0xFFFF304F)
                        ),
                        border = BorderStroke(1.5.dp, Color(0xFFFF304F)),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("dispatch_now_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send SOS Now",
                                tint = Color(0xFFFF304F),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SEND SOS NOW",
                                color = Color(0xFFFF304F),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    icon: ImageVector,
    title: String,
    filledSegments: Int,
    totalSegments: Int,
    spinnerRotation: Float
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF081827),
        border = BorderStroke(1.dp, Color(0xFF132B40)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular icon container with cyan tint
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B2538)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    // 4 horizontal progress segment pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until totalSegments) {
                            val isFilled = i < filledSegments
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isFilled) Color(0xFFFF4D6D) else Color(0xFF1E3345)
                                    )
                            )
                        }
                    }
                }
            }

            // Right mini circular spinner with red arc
            Canvas(modifier = Modifier.size(24.dp)) {
                val strokeWidth = 2.5.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2
                val centerOffset = Offset(size.width / 2, size.height / 2)

                // Track ring
                drawCircle(
                    color = Color(0xFF1E3345),
                    radius = radius,
                    center = centerOffset,
                    style = Stroke(width = strokeWidth)
                )

                // Spinning red active arc
                drawArc(
                    color = Color(0xFFFF304F),
                    startAngle = spinnerRotation,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(centerOffset.x - radius, centerOffset.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
    }
}
