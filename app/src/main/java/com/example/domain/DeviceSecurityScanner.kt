package com.example.domain

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.data.model.ActiveThreatItem
import com.example.data.model.PermissionAuditItem
import com.example.data.model.ThreatDetails
import com.example.data.model.ThreatLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceSecurityScanner(private val context: Context) {

    fun generateRealTimeThreatReport(): ActiveThreatItem {
        val pm = context.packageManager

        // WE USE SETS HERE TO CAPTURE THE ACTUAL APP NAMES!
        val locationApps = mutableSetOf<String>()
        val micApps = mutableSetOf<String>()
        val cameraApps = mutableSetOf<String>()
        val smsApps = mutableSetOf<String>()

        // 1. Audit Installed Applications for Granted Permissions
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        for (pkg in packages) {
            val appInfo = pkg.applicationInfo
            // Skip system apps to avoid inflating numbers unnecessarily
            if (appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue
            }

            val perms = pkg.requestedPermissions
            val flags = pkg.requestedPermissionsFlags

            if (perms != null && flags != null) {
                // Get the readable app name (e.g., "WhatsApp") instead of the package name
                val appName = appInfo?.loadLabel(pm)?.toString() ?: pkg.packageName

                for (i in perms.indices) {
                    if ((flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) {
                        when (perms[i]) {
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_BACKGROUND_LOCATION -> locationApps.add(appName)
                            Manifest.permission.RECORD_AUDIO -> micApps.add(appName)
                            Manifest.permission.CAMERA -> cameraApps.add(appName)
                            Manifest.permission.RECEIVE_SMS,
                            Manifest.permission.READ_SMS -> smsApps.add(appName)
                        }
                    }
                }
            }
        }

        // 2. Check Device Security States
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager?
        val isScreenLockActive = keyguardManager?.isDeviceSecure == true

        val isDeveloperOptionsEnabled = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0
        } catch (_: Exception) {
            false
        }

        val isUnknownSourcesBlocked = try {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 0
        } catch (_: Exception) {
            true
        }

        // 3. Calculate Dynamic Score
        var score = 100
        if (!isScreenLockActive) score -= 30
        if (!isUnknownSourcesBlocked) score -= 15
        if (isDeveloperOptionsEnabled) score -= 5

        if (locationApps.size > 10) score -= 5
        if (smsApps.size > 2) score -= 10

        score = score.coerceIn(0, 100)

        // 4. Map to your existing UI Models - NOW PASSING THE APPS LIST!
        val auditItems = listOf(
            PermissionAuditItem(
                permissionName = "Background Location",
                appsCount = locationApps.size,
                riskLevel = if (locationApps.size > 5) "High Attention" else "Normal",
                isCritical = locationApps.size > 5,
                appsList = locationApps.toList().sorted() // <-- Passing the real list!
            ),
            PermissionAuditItem(
                permissionName = "Microphone & Audio",
                appsCount = micApps.size,
                riskLevel = "Normal",
                isCritical = false,
                appsList = micApps.toList().sorted() // <-- Passing the real list!
            ),
            PermissionAuditItem(
                permissionName = "Camera Access",
                appsCount = cameraApps.size,
                riskLevel = "Normal",
                isCritical = false,
                appsList = cameraApps.toList().sorted() // <-- Passing the real list!
            ),
            PermissionAuditItem(
                permissionName = "SMS & Phone Call",
                appsCount = smsApps.size,
                riskLevel = if (smsApps.isNotEmpty()) "Monitor Closely" else "Protected",
                isCritical = smsApps.size > 2,
                appsList = smsApps.toList().sorted() // <-- Passing the real list!
            )
        )

        val severity = when {
            score >= 90 -> ThreatLevel.LOW
            score >= 70 -> ThreatLevel.MODERATE
            score >= 40 -> ThreatLevel.HIGH
            else -> ThreatLevel.EXTREME
        }

        val details = ThreatDetails.CyberSecurityDetails(
            sensitivePermissionsGranted = auditItems,
            vulnerableAppsDetected = emptyList(),
            deviceSecurityScore = score,
            screenLockProtected = isScreenLockActive,
            developerOptionsEnabled = isDeveloperOptionsEnabled,
            unknownSourcesBlocked = isUnknownSourcesBlocked,
            recommendations = listOf("Review background location permissions in Android Settings.")
        )

        val timeString = SimpleDateFormat("h:mm a, MMM d", Locale.getDefault()).format(Date())

        return ActiveThreatItem(
            id = "real_time_cyber_scan",
            title = "Cyber Threat & Device Security",
            subtitle = "Live Device Audit",
            level = severity,
            category = "CYBER",
            summary = "Audited ${locationApps.size} apps with location access and ${smsApps.size} apps with SMS access.\n\nChecked at $timeString",
            updatedAt = "Audited Just Now",
            details = details
        )
    }
}