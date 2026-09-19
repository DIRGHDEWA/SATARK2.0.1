package com.example.data.model

enum class ThreatLevel(val label: String, val colorHex: Long) {
    LOW("Low", 0xFF10B981),
    MODERATE("Moderate", 0xFFF59E0B),
    HIGH("High", 0xFFEF4444),
    EXTREME("Extreme", 0xFFDC2626)
}

data class ActiveThreatItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val level: ThreatLevel,
    val category: String, // "CRIME", "AQI", "CYBER", "DISASTER"
    val summary: String,
    val updatedAt: String,
    val details: ThreatDetails
)

sealed class ThreatDetails {
    data class CrimeDetails(
        val recentIncidents: List<IncidentSnippet>,
        val highRiskHours: String,
        val nearestPolicePost: String,
        val patrolStatus: String
    ) : ThreatDetails()

    data class AqiDetails(
        val currentAqi: Int,
        val rating: String,
        val pm25: Double,
        val pm10: Double,
        val advisory: String,
        val maskRequired: Boolean
    ) : ThreatDetails()

    data class CyberSecurityDetails(
        val sensitivePermissionsGranted: List<PermissionAuditItem>,
        val vulnerableAppsDetected: List<String>,
        val deviceSecurityScore: Int, // e.g. 92/100
        val screenLockProtected: Boolean,
        val developerOptionsEnabled: Boolean,
        val unknownSourcesBlocked: Boolean,
        val recommendations: List<String>,
        val isVpnActive: Boolean = false,
        val wifiSecurityStatus: String = "Protected",
        val isWifiSecure: Boolean = true,
        val isRooted: Boolean = false,
        val isAdbEnabled: Boolean = false,
        val actionsRequiredCount: Int = 0,
        val scannedAppsCount: Int = 0,
        val securityIssues: List<SecurityActionIssue> = emptyList()
    ) : ThreatDetails()

    data class DisasterDetails(
        val alertType: String,
        val forecastWarning: String,
        val affectedAreas: List<String>,
        val emergencySheltersNearby: List<String>,
        val helpline: String
    ) : ThreatDetails()
}

data class IncidentSnippet(
    val title: String,
    val distance: String,
    val timeAgo: String,
    val severity: String
)

data class PermissionAuditItem(
    val permissionName: String,
    val appsCount: Int,
    val riskLevel: String,
    val isCritical: Boolean,
    val appsList: List<String> = emptyList()
)

data class SecurityActionIssue(
    val id: String,
    val title: String,
    val description: String,
    val isCritical: Boolean,
    val settingsAction: String? = null
)
