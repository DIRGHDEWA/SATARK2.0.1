package com.example.data.repository

import com.example.data.model.ActiveThreatItem
import com.example.data.model.IncidentSnippet
import com.example.data.model.PermissionAuditItem
import com.example.data.model.ThreatDetails
import com.example.data.model.ThreatLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThreatsRepository {

    private val _threats = MutableStateFlow(getInitialThreats())
    val threats: StateFlow<List<ActiveThreatItem>> = _threats.asStateFlow()

    private fun getInitialThreats(): List<ActiveThreatItem> {
        return listOf(
            ActiveThreatItem(
                id = "crime_alert_01",
                title = "Crime & Harassment Alerts",
                subtitle = "Active vigilance recommended within 1.5 km",
                level = ThreatLevel.HIGH,
                category = "CRIME",
                summary = "2 verified incident reports flagged in the past 3 hours near industrial crossings and unlit corridors.",
                updatedAt = "Updated 12m ago",
                details = ThreatDetails.CrimeDetails(
                    recentIncidents = listOf(
                        IncidentSnippet(
                            title = "Harassment & Group Stalking Reported",
                            distance = "420m away",
                            timeAgo = "2h ago",
                            severity = "High Threat"
                        ),
                        IncidentSnippet(
                            title = "Pitch-black High-Mast Streetlight Outage",
                            distance = "650m away",
                            timeAgo = "35m ago",
                            severity = "Environmental Risk"
                        ),
                        IncidentSnippet(
                            title = "Desolate Pedestrian Subway with Broken Lamps",
                            distance = "1.1 km away",
                            timeAgo = "5h ago",
                            severity = "Caution"
                        )
                    ),
                    highRiskHours = "20:30 - 05:00 IST",
                    nearestPolicePost = "Sector 4 Metro Police Outpost (350m)",
                    patrolStatus = "PCR Van Eagle-6 dispatched for roving patrol"
                )
            ),
            ActiveThreatItem(
                id = "aqi_alert_02",
                title = "High AQI Respiratory Zone",
                subtitle = "AQI 184 — Unhealthy for Sensitive Groups",
                level = ThreatLevel.MODERATE,
                category = "AQI",
                summary = "Elevated particulate pollution in current transit corridor. Outdoor exertion not recommended.",
                updatedAt = "Live Sensor Feed",
                details = ThreatDetails.AqiDetails(
                    currentAqi = 184,
                    rating = "Unhealthy (Orange)",
                    pm25 = 118.4,
                    pm10 = 214.2,
                    advisory = "Wear N95/FFP2 protective mask if walking or using two-wheeler transit along main traffic arterial roads. Keep vehicle windows rolled up.",
                    maskRequired = true
                )
            ),
            ActiveThreatItem(
                id = "cyber_security_03",
                title = "Cyber Threat & Device Security",
                subtitle = "Security Score: 88/100 • 4 Sensitive Permissions Active",
                level = ThreatLevel.MODERATE,
                category = "CYBER",
                summary = "No malicious sideloaded APKs detected. 4 background apps possess active location tracking permissions.",
                updatedAt = "Audited Just Now",
                details = ThreatDetails.CyberSecurityDetails(
                    sensitivePermissionsGranted = listOf(
                        PermissionAuditItem("Background Location", 4, "High Attention", isCritical = true),
                        PermissionAuditItem("Microphone & Audio", 3, "Normal", isCritical = false),
                        PermissionAuditItem("Camera Access", 5, "Normal", isCritical = false),
                        PermissionAuditItem("SMS & Phone Call", 1, "Protected (SATARK)", isCritical = true)
                    ),
                    vulnerableAppsDetected = emptyList(),
                    deviceSecurityScore = 88,
                    screenLockProtected = true,
                    developerOptionsEnabled = false,
                    unknownSourcesBlocked = true,
                    recommendations = listOf(
                        "Review background location access for social/advertising apps",
                        "Maintain biometrics / PIN lock for emergency device security",
                        "Ensure SATARK has uninterrupted vibration and alert notification permissions"
                    )
                )
            ),
            ActiveThreatItem(
                id = "disaster_alert_04",
                title = "Natural Disaster & Weather Advisory",
                subtitle = "Low-Lying Waterlogging & Thunderstorm Warning",
                level = ThreatLevel.MODERATE,
                category = "DISASTER",
                summary = "Heavy localized rainfall forecast with severe underpass waterlogging risk. Railway Underpass 3 prone to flash pooling.",
                updatedAt = "Met Department Bulletin",
                details = ThreatDetails.DisasterDetails(
                    alertType = "Urban Waterlogging & Flash Flood Advisory",
                    forecastWarning = "Moderate to heavy rain bands expected in next 2 hours. Potential 1.5ft waterlogging at Railway Underpass 3 and Ring Road low points.",
                    affectedAreas = listOf("Railway Underpass 3", "Ring Road South Dip", "College Canal By-pass"),
                    emergencySheltersNearby = listOf(
                        "Sector 4 Community Relief Hall (550m)",
                        "Civil Hospital Emergency Ward (620m)"
                    ),
                    helpline = "Disaster Management Cell: 1078 / NDRF: 011-24363260"
                )
            )
        )
    }
}
