package com.example.domain

import android.provider.Settings
import com.example.data.model.SecurityActionIssue
import com.example.data.model.ThreatLevel

data class SecurityEvaluationInput(
    val isScreenLockActive: Boolean,
    val isRooted: Boolean,
    val isDeveloperOptionsEnabled: Boolean,
    val isAdbEnabled: Boolean,
    val isUnknownSourcesBlocked: Boolean,
    val isVpnActive: Boolean,
    val isWifiSecure: Boolean,
    val locationAppsCount: Int,
    val smsAppsCount: Int,
    val micAppsCount: Int,
    val cameraAppsCount: Int,
    val highPrivilegeApps: List<String>
)

data class SecurityEvaluationResult(
    val score: Int,
    val threatLevel: ThreatLevel,
    val actionsRequiredCount: Int,
    val issues: List<SecurityActionIssue>,
    val recommendations: List<String>
)

/**
 * Deterministic weighted Security Risk Engine for SATARK on-device device auditing.
 * MongoDB-ready output data structure that can be easily persisted or synchronized.
 */
class SecurityRiskEngine {

    fun evaluate(input: SecurityEvaluationInput): SecurityEvaluationResult {
        var score = 100
        val issues = mutableListOf<SecurityActionIssue>()
        val recommendations = mutableListOf<String>()

        // 1. Root Detection Check
        if (input.isRooted) {
            score -= 35
            issues.add(
                SecurityActionIssue(
                    id = "root_compromised",
                    title = "Root Access Detected",
                    description = "Root binaries or test-keys detected. Kernel and app sandbox guarantees may be compromised.",
                    isCritical = true,
                    settingsAction = null
                )
            )
            recommendations.add("Consider restoring official verified system firmware to protect encrypted credentials.")
        }

        // 2. Screen Lock Protection Check
        if (!input.isScreenLockActive) {
            score -= 25
            issues.add(
                SecurityActionIssue(
                    id = "no_screen_lock",
                    title = "Screen Lock Not Configured",
                    description = "Your device has no PIN, password, or biometric protection. Any finder can access your personal data.",
                    isCritical = true,
                    settingsAction = Settings.ACTION_SECURITY_SETTINGS
                )
            )
            recommendations.add("Configure a secure PIN, pattern, or biometric lock in Device Settings.")
        }

        // 3. Unknown Sources / Sideloading
        if (!input.isUnknownSourcesBlocked) {
            score -= 15
            issues.add(
                SecurityActionIssue(
                    id = "sideloading_allowed",
                    title = "App Sideloading Permitted",
                    description = "Installation of apps from unverified outside sources is allowed, exposing you to rogue packages.",
                    isCritical = false,
                    settingsAction = Settings.ACTION_SECURITY_SETTINGS
                )
            )
            recommendations.add("Disable 'Install unknown apps' in Security Settings for untrusted sources.")
        }

        // 4. ADB & Developer Options
        if (input.isAdbEnabled) {
            score -= 10
            issues.add(
                SecurityActionIssue(
                    id = "adb_debugging_on",
                    title = "USB Debugging (ADB) Active",
                    description = "Developer USB debugging is turned on. An attached computer could control your device without confirmation.",
                    isCritical = false,
                    settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                )
            )
            recommendations.add("Turn off USB Debugging in Developer Options when not in active development.")
        } else if (input.isDeveloperOptionsEnabled) {
            score -= 5
            recommendations.add("Developer Options is enabled. Keep debugging switches off for optimal security.")
        }

        // 5. Network & Wi-Fi Security
        if (!input.isWifiSecure) {
            score -= 10
            issues.add(
                SecurityActionIssue(
                    id = "insecure_network",
                    title = "Unencrypted or Captive Network",
                    description = "Connected to an open/unencrypted Wi-Fi or portal that may expose unencrypted transit traffic.",
                    isCritical = false,
                    settingsAction = Settings.ACTION_WIFI_SETTINGS
                )
            )
            recommendations.add("Use a trusted VPN or switch to cellular data when accessing public unencrypted Wi-Fi.")
        }

        // 6. Permission Over-Privilege
        var permissionRiskDeduction = 0
        if (input.locationAppsCount > 10) {
            permissionRiskDeduction += 10
        } else if (input.locationAppsCount > 5) {
            permissionRiskDeduction += 5
        }

        if (input.smsAppsCount > 2) {
            permissionRiskDeduction += 10
        }

        if (input.highPrivilegeApps.isNotEmpty()) {
            permissionRiskDeduction += 5
            val namesPreview = input.highPrivilegeApps.take(3).joinToString(", ")
            issues.add(
                SecurityActionIssue(
                    id = "high_privilege_apps",
                    title = "High-Privilege Applications Detected",
                    description = "${input.highPrivilegeApps.size} apps hold multiple sensitive permissions (Location, Audio, & SMS): $namesPreview.",
                    isCritical = false,
                    settingsAction = "android.settings.MANAGE_APPLICATIONS_SETTINGS"
                )
            )
            recommendations.add("Audit permissions for background apps in Settings > Apps > Permissions.")
        }

        score -= permissionRiskDeduction
        score = score.coerceIn(0, 100)

        // General recommendations if all is clean
        if (recommendations.isEmpty()) {
            recommendations.add("Your device security configuration is solid. Maintain regular security patch updates.")
        }

        val threatLevel = when {
            score >= 85 -> ThreatLevel.LOW
            score >= 65 -> ThreatLevel.MODERATE
            score >= 40 -> ThreatLevel.HIGH
            else -> ThreatLevel.EXTREME
        }

        return SecurityEvaluationResult(
            score = score,
            threatLevel = threatLevel,
            actionsRequiredCount = issues.size,
            issues = issues,
            recommendations = recommendations
        )
    }
}
