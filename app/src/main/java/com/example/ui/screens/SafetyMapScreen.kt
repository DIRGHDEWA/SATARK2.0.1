package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DangerReport
import com.example.data.model.SafePlace
import com.example.ui.SatarkViewModel
import com.example.ui.theme.*
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyMapScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reports by viewModel.reports.collectAsState()
    val safePlaces by viewModel.safePlaces.collectAsState()
    val inspectedReport by viewModel.inspectedReport.collectAsState()
    val inspectedSafePlace by viewModel.inspectedSafePlace.collectAsState()
    val selectedRoute by viewModel.selectedRoute.collectAsState()

    var activeFilter by remember { mutableStateOf("ALL") } // ALL, DANGER, POLICE, HOSPITAL
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // User reference coordinate (e.g. 28.6139, 77.2090)
    val centerLat = 28.6150
    val centerLng = 77.2100

    Box(modifier = modifier.fillMaxSize().testTag("safety_map_screen")) {
        // Interactive Canvas Map
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(0.6f, 3.5f)
                        panOffset = Offset(
                            x = panOffset.x + pan.x,
                            y = panOffset.y + pan.y
                        )
                    }
                }
                .pointerInput(reports, safePlaces) {
                    detectTapGestures { tapOffset ->
                        val w = size.width
                        val h = size.height

                        // Helper to project lat/lng to canvas point
                        fun toPoint(lat: Double, lng: Double): Offset {
                            val x = w / 2f + ((lng - centerLng) * 35000f * zoomScale).toFloat() + panOffset.x
                            val y = h / 2f - ((lat - centerLat) * 35000f * zoomScale).toFloat() + panOffset.y
                            return Offset(x, y)
                        }

                        // Check safe places first
                        var hitSafePlace: SafePlace? = null
                        for (sp in safePlaces) {
                            val p = toPoint(sp.latitude, sp.longitude)
                            if ((tapOffset - p).getDistance() < 36f) {
                                hitSafePlace = sp
                                break
                            }
                        }

                        if (hitSafePlace != null) {
                            viewModel.inspectSafePlace(hitSafePlace)
                            return@detectTapGestures
                        }

                        // Check danger reports
                        var hitReport: DangerReport? = null
                        for (r in reports) {
                            val p = toPoint(r.latitude, r.longitude)
                            if ((tapOffset - p).getDistance() < 36f) {
                                hitReport = r
                                break
                            }
                        }

                        if (hitReport != null) {
                            viewModel.inspectReport(hitReport)
                        } else {
                            viewModel.clearInspection()
                        }
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height

            fun project(lat: Double, lng: Double): Offset {
                val px = canvasW / 2f + ((lng - centerLng) * 35000f * zoomScale).toFloat() + panOffset.x
                val py = canvasH / 2f - ((lat - centerLat) * 35000f * zoomScale).toFloat() + panOffset.y
                return Offset(px, py)
            }

            // Draw Road Grid & Geometry Lines
            val gridColor = Color.Gray.copy(alpha = 0.15f)
            val roadColor = Color(0xFF334155).copy(alpha = 0.4f)
            val mainAvenueColor = Color(0xFF475569).copy(alpha = 0.6f)

            // Background subtle grid
            val step = 80f * zoomScale
            var gx = (panOffset.x % step)
            while (gx < canvasW) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, canvasH), strokeWidth = 1f)
                gx += step
            }
            var gy = (panOffset.y % step)
            while (gy < canvasH) {
                drawLine(gridColor, Offset(0f, gy), Offset(canvasW, gy), strokeWidth = 1f)
                gy += step
            }

            // Road segments
            val road1Start = project(28.6100, 77.2020)
            val road1End = project(28.6220, 77.2180)
            drawLine(mainAvenueColor, road1Start, road1End, strokeWidth = 14f * zoomScale)

            val road2Start = project(28.6210, 77.2020)
            val road2End = project(28.6110, 77.2190)
            drawLine(roadColor, road2Start, road2End, strokeWidth = 10f * zoomScale)

            val road3Start = project(28.6140, 77.2000)
            val road3End = project(28.6140, 77.2220)
            drawLine(mainAvenueColor, road3Start, road3End, strokeWidth = 12f * zoomScale)

            // Draw Active Selected Route Polyline if present
            selectedRoute?.let { route ->
                if (route.pathCoordinates.size >= 2) {
                    val polyPath = Path()
                    val startP = project(route.pathCoordinates.first().lat, route.pathCoordinates.first().lng)
                    polyPath.moveTo(startP.x, startP.y)

                    for (i in 1 until route.pathCoordinates.size) {
                        val pt = project(route.pathCoordinates[i].lat, route.pathCoordinates[i].lng)
                        polyPath.lineTo(pt.x, pt.y)
                    }

                    val routeColor = when (route.verdict) {
                        com.example.data.model.RouteVerdict.RECOMMENDED_SAFE -> SatarkSafeGreen
                        com.example.data.model.RouteVerdict.MODERATE_CAUTION -> SatarkWarningAmber
                        com.example.data.model.RouteVerdict.HIGH_RISK_AVOID -> SatarkDangerRed
                    }
                    drawPath(
                        path = polyPath,
                        color = routeColor,
                        style = Stroke(width = 8f * zoomScale)
                    )
                }
            }

            // Draw Danger Hotspot Zones & Radii
            if (activeFilter == "ALL" || activeFilter == "DANGER") {
                reports.forEach { report ->
                    val pos = project(report.latitude, report.longitude)
                    val bubbleColor = when (report.severity) {
                        "HIGH" -> SatarkDangerRed.copy(alpha = 0.22f)
                        "MEDIUM" -> SatarkWarningAmber.copy(alpha = 0.20f)
                        else -> Color(0xFFCBD5E1).copy(alpha = 0.15f)
                    }
                    val strokeColor = when (report.severity) {
                        "HIGH" -> SatarkDangerRed
                        "MEDIUM" -> SatarkWarningAmber
                        else -> Color.Gray
                    }

                    // Risk buffer circle
                    drawCircle(bubbleColor, radius = 45f * zoomScale, center = pos)
                    drawCircle(strokeColor, radius = 45f * zoomScale, center = pos, style = Stroke(width = 2f))

                    // Center Pin
                    drawCircle(Color.White, radius = 10f * zoomScale, center = pos)
                    drawCircle(strokeColor, radius = 7f * zoomScale, center = pos)
                }
            }

            // Draw Safe Places Markers
            if (activeFilter == "ALL" || activeFilter == "POLICE" || activeFilter == "HOSPITAL") {
                safePlaces.forEach { place ->
                    if (activeFilter == "POLICE" && place.category != "POLICE" && place.category != "METRO_SECURITY") return@forEach
                    if (activeFilter == "HOSPITAL" && place.category != "HOSPITAL") return@forEach

                    val pos = project(place.latitude, place.longitude)
                    val pinColor = when (place.category) {
                        "POLICE", "METRO_SECURITY" -> SatarkPrimary
                        "HOSPITAL" -> SatarkEmergencyCrimson
                        "HELP_CENTER" -> SatarkSecondary
                        else -> SatarkCyan
                    }

                    // Safe Sanctuary Halo
                    drawCircle(pinColor.copy(alpha = 0.25f), radius = 28f * zoomScale, center = pos)
                    drawCircle(Color.White, radius = 11f * zoomScale, center = pos)
                    drawCircle(pinColor, radius = 8f * zoomScale, center = pos)
                }
            }

            // Draw Current User Location with Radar Beacon
            val userPos = project(28.6139, 77.2090)
            drawCircle(SatarkCyan.copy(alpha = 0.20f), radius = 32f * zoomScale, center = userPos)
            drawCircle(Color.White, radius = 10f * zoomScale, center = userPos)
            drawCircle(SatarkCyan, radius = 7f * zoomScale, center = userPos)
        }

        // Top Controls: Filter Chips & Search Context
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = SatarkCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Live Safe Map • Active Tracking",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sector 4 Campus Crossing (GPS Active)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SuggestionChip(
                        onClick = {
                            panOffset = Offset.Zero
                            zoomScale = 1.0f
                        },
                        label = { Text("Recenter", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeFilter == "ALL",
                    onClick = { activeFilter = "ALL" },
                    label = { Text("All (${reports.size + safePlaces.size})", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = activeFilter == "DANGER",
                    onClick = { activeFilter = "DANGER" },
                    label = { Text("Danger Zones (${reports.size})", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = activeFilter == "POLICE",
                    onClick = { activeFilter = "POLICE" },
                    label = { Text("Police & CISF", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = activeFilter == "HOSPITAL",
                    onClick = { activeFilter = "HOSPITAL" },
                    label = { Text("Hospitals", fontSize = 11.sp) }
                )
            }
        }

        // Floating Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FloatingActionButton(
                onClick = { zoomScale = (zoomScale * 1.25f).coerceAtMost(3.5f) },
                modifier = Modifier.size(44.dp).testTag("zoom_in_button"),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In")
            }
            FloatingActionButton(
                onClick = { zoomScale = (zoomScale * 0.8f).coerceAtLeast(0.6f) },
                modifier = Modifier.size(44.dp).testTag("zoom_out_button"),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
            }
        }

        // Inspection Bottom Sheet Card (When marker tapped)
        if (inspectedReport != null) {
            val report = inspectedReport!!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .testTag("report_inspection_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                                    .background(
                                        if (report.severity == "HIGH") SatarkDangerRed else SatarkWarningAmber
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = report.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${report.category} • ${report.verificationStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.clearInspection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = report.description,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp
                    )

                    report.aiSummary?.let { ai ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "AI Safety Note: $ai",
                            style = MaterialTheme.typography.bodySmall,
                            color = SatarkCyan,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Confidence: ${report.confidenceScore}% • ${report.upvotes} Upvotes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { viewModel.upvoteReport(report.id) },
                            modifier = Modifier.testTag("upvote_button_${report.id}")
                        ) {
                            Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upvote / Confirm")
                        }
                    }
                }
            }
        } else if (inspectedSafePlace != null) {
            val place = inspectedSafePlace!!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .testTag("safe_place_inspection_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                                    .background(SatarkPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = place.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${place.verificationStatus} • ${place.distanceMeters}m away",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SatarkSafeGreen
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.clearInspection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Address: ${place.address}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.triggerDialer(context, place.phone) },
                            modifier = Modifier.weight(1f).testTag("call_safe_place_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SatarkPrimary)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Direct Call (${place.phone})")
                        }
                    }
                }
            }
        }
    }
}
