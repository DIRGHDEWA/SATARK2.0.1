package com.example.domain

import com.example.data.model.ThreatLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityRiskEngineTest {

    private val engine = SecurityRiskEngine()

    @Test
    fun `evaluate safe device yields score 100 and LOW threat level`() {
        val input = SecurityEvaluationInput(
            isScreenLockActive = true,
            isRooted = false,
            isDeveloperOptionsEnabled = false,
            isAdbEnabled = false,
            isUnknownSourcesBlocked = true,
            isVpnActive = true,
            isWifiSecure = true,
            locationAppsCount = 0,
            smsAppsCount = 0,
            micAppsCount = 0,
            cameraAppsCount = 0,
            highPrivilegeApps = emptyList()
        )

        val result = engine.evaluate(input)

        assertEquals(100, result.score)
        assertEquals(ThreatLevel.LOW, result.threatLevel)
        assertEquals(0, result.issues.size)
        assertTrue(result.recommendations.any { it.contains("solid", ignoreCase = true) })
    }

    @Test
    fun `evaluate rooted and unsecured device deductions`() {
        val input = SecurityEvaluationInput(
            isScreenLockActive = false,
            isRooted = true,
            isDeveloperOptionsEnabled = true,
            isAdbEnabled = true,
            isUnknownSourcesBlocked = false,
            isVpnActive = false,
            isWifiSecure = false,
            locationAppsCount = 3,
            smsAppsCount = 3,
            micAppsCount = 1,
            cameraAppsCount = 2,
            highPrivilegeApps = listOf("SuspiciousTrackerApp")
        )

        val result = engine.evaluate(input)

        // Root (-35), No screen lock (-25), Unknown sources (-15), ADB (-10), Insecure wifi (-10), SMS > 2 (-10), High privilege (-5) = -110 -> 0
        assertEquals(0, result.score)
        assertEquals(ThreatLevel.EXTREME, result.threatLevel)
        assertTrue(result.issues.any { it.title.contains("Root", ignoreCase = true) })
        assertTrue(result.issues.any { it.title.contains("Screen Lock", ignoreCase = true) })
        assertTrue(result.issues.any { it.title.contains("ADB", ignoreCase = true) })
        assertTrue(result.issues.any { it.title.contains("Sideloading", ignoreCase = true) })
        assertTrue(result.issues.any { it.title.contains("Network", ignoreCase = true) })
    }

    @Test
    fun `evaluate moderate risk when developer options and insecure wifi`() {
        val input = SecurityEvaluationInput(
            isScreenLockActive = true,
            isRooted = false,
            isDeveloperOptionsEnabled = true,
            isAdbEnabled = false,
            isUnknownSourcesBlocked = true,
            isVpnActive = false,
            isWifiSecure = false,
            locationAppsCount = 1,
            smsAppsCount = 0,
            micAppsCount = 0,
            cameraAppsCount = 0,
            highPrivilegeApps = emptyList()
        )

        val result = engine.evaluate(input)

        // Developer options (-5), Insecure wifi (-10) -> Score: 85
        assertEquals(85, result.score)
        assertEquals(ThreatLevel.LOW, result.threatLevel)
        assertEquals(1, result.issues.size)
    }
}
