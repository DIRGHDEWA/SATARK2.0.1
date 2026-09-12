package com.example.data.model

data class SensorVector15(
    val motionVariance: Float,         // f1: Accelerometer movement magnitude (0.0 to 1.0)
    val angularShift: Float,           // f2: Gyroscope tilt rate (0.0 to 1.0)
    val ambientLuxNormalized: Float,   // f3: Inverted light level (1.0 = pitch dark, 0.0 = bright daylight)
    val noiseDistressLevel: Float,     // f4: Microphone ambient decibels (0.0 to 1.0)
    val timeOfDayRisk: Float,          // f5: Nocturnal factor (higher between 11PM and 5AM)
    val hotspotProximityRisk: Float,   // f6: Inverse distance to danger report clusters
    val assistanceDistanceRisk: Float, // f7: Distance to nearest police/hospital
    val batteryCriticality: Float,     // f8: Inverted battery percentage (<15% = critical)
    val networkVulnerability: Float,   // f9: Weak or zero signal indicator
    val movementAnomaly: Float,        // f10: Running/sudden sprint or struggle pattern
    val headingInstability: Float,     // f11: Frequent erratic direction changes
    val areaCrimeDensity: Float,       // f12: Historical reported incidents in 500m
    val streetLightingIndex: Float,    // f13: Inverse lighting score from community data
    val isolationIndex: Float,         // f14: Low foot-traffic / desolate zone metric
    val profileSensitivity: Float      // f15: User vigilance state (Standard / Solo Night Travel)
)

data class SafetyRiskScore(
    val overallScore: Int, // 0 - 100
    val riskLevel: RiskLevel,
    val inferenceTimeMs: Long,
    val vector: SensorVector15,
    val primaryThreatFactor: String,
    val recommendedAction: String,
    val evaluatedAt: Long = System.currentTimeMillis()
)

enum class RiskLevel {
    LOW_SAFE,        // 0 - 35
    MEDIUM_ELEVATED, // 36 - 69
    HIGH_CRITICAL    // 70 - 100
}
