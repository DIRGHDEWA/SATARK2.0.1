package com.example.data.model

import java.util.Locale

/**
 * Immutable ordering of the 15-dimensional SATARK feature schema.
 * Shared across feature extraction, preprocessing, model inference,
 * explainability, and validation.
 */
enum class FeatureId(val index: Int, val label: String, val category: String) {
    ACCELERATION_ANOMALY(0, "acceleration_anomaly", "Physical / Sensor"),
    GYROSCOPE_ANOMALY(1, "gyroscope_anomaly", "Physical / Sensor"),
    MOTION_INTENSITY(2, "motion_intensity", "Physical / Sensor"),
    AMBIENT_NOISE_LEVEL(3, "ambient_noise_level", "Physical / Sensor"),
    DISTRESS_AUDIO_INDICATOR(4, "distress_audio_indicator", "Physical / Sensor"),
    AMBIENT_LIGHT_LEVEL(5, "ambient_light_level", "Physical / Sensor"),
    TIME_OF_DAY_RISK(6, "time_of_day_risk", "Contextual"),
    LOCATION_RISK(7, "location_risk", "Contextual"),
    BATTERY_STATE(8, "battery_state", "Contextual"),
    NETWORK_AVAILABILITY(9, "network_availability", "Contextual"),
    MOVEMENT_CONTEXT(10, "movement_context", "Contextual"),
    AIR_QUALITY_RISK(11, "air_quality_risk", "External / Environmental"),
    WEATHER_RISK(12, "weather_risk", "External / Environmental"),
    REGIONAL_SAFETY_RISK(13, "regional_safety_risk", "External / Environmental"),
    CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR(14, "cyber_or_environmental_threat_indicator", "External / Environmental");

    companion object {
        val FEATURE_ORDER: List<FeatureId> = values().sortedBy { it.index }
    }
}

enum class FeatureAvailability {
    AVAILABLE,       // Real sensor or live data source actively supplying readings
    ESTIMATED,       // Derived from local system heuristics (e.g. clock, system battery)
    UNAVAILABLE      // Sensor not present, permission denied, or offline without cache
}

enum class FeatureSource {
    ACCELEROMETER,
    GYROSCOPE,
    LIGHT_SENSOR,
    MICROPHONE,
    SYSTEM_BATTERY,
    SYSTEM_CLOCK,
    NETWORK_TELEPHONY,
    ROOM_DATABASE_HOTSPOTS,
    ROOM_DATABASE_SAFE_PLACES,
    AIR_QUALITY_FEED,
    WEATHER_FEED,
    REGIONAL_ADVISORY,
    DEVICE_SECURITY_SCANNER,
    HEURISTIC_ESTIMATE,
    DOCUMENTED_FALLBACK
}

data class FeatureValue(
    val id: FeatureId,
    val rawValue: Float,
    val normalizedValue: Float, // Strictly clamped [0.0f, 1.0f]
    val source: FeatureSource,
    val availability: FeatureAvailability,
    val rawUnit: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class FeatureVector15(
    val features: List<FeatureValue>
) {
    init {
        require(features.size == 15) { "FeatureVector15 must contain exactly 15 features" }
    }

    operator fun get(id: FeatureId): FeatureValue = features[id.index]
    operator fun get(index: Int): FeatureValue = features[index]

    fun toFloatArray(): FloatArray = FloatArray(15) { i -> features[i].normalizedValue }

    val availableCount: Int
        get() = features.count { it.availability != FeatureAvailability.UNAVAILABLE }

    val dataQualityRatio: Float
        get() = availableCount / 15f
}

enum class RiskLevel {
    LOW_SAFE,        // 0 - 34
    MEDIUM_ELEVATED, // 35 - 69
    HIGH_CRITICAL    // 70 - 100
}

enum class RiskConfidence {
    HIGH,     // >= 80% features available and reliable
    MEDIUM,   // 50% - 79% features available
    LIMITED   // < 50% features available (missing sensors/location)
}

data class FactorExplanation(
    val featureId: FeatureId,
    val factorName: String,
    val description: String,
    val normalizedScore: Float, // 0.0 to 1.0
    val weightContribution: Float,
    val isRiskFactor: Boolean // true = elevated risk signal, false = protective/safe factor
)

data class RiskAssessment(
    val rawModelScore: Int,
    val calibratedScore: Int,
    val smoothedScore: Int,
    val riskLevel: RiskLevel,
    val confidence: RiskConfidence,
    val confidenceScore: Int, // 0 - 100
    val topRiskFactors: List<FactorExplanation>,
    val protectiveFactors: List<FactorExplanation>,
    val primaryHeadline: String,
    val statusDescription: String,
    val recommendedAction: String,
    val featureVector: FeatureVector15,
    val isConsistencyAdjusted: Boolean = false,
    val consistencyAdjustmentNote: String? = null,
    val evaluatedAt: Long = System.currentTimeMillis(),
    val modelVersion: String = "2.1.0-neural-15-64-32-1",
    val schemaVersion: String = "15D-2026.1"
)

/**
 * Legacy compatibility adapter for SensorVector15 to ensure existing code
 * continues to compile and function smoothly.
 */
data class SensorVector15(
    val motionVariance: Float,
    val angularShift: Float,
    val ambientLuxNormalized: Float,
    val noiseDistressLevel: Float,
    val timeOfDayRisk: Float,
    val hotspotProximityRisk: Float,
    val assistanceDistanceRisk: Float,
    val batteryCriticality: Float,
    val networkVulnerability: Float,
    val movementAnomaly: Float,
    val headingInstability: Float,
    val areaCrimeDensity: Float,
    val streetLightingIndex: Float,
    val isolationIndex: Float,
    val profileSensitivity: Float
)

/**
 * Legacy compatibility class for SafetyRiskScore.
 */
data class SafetyRiskScore(
    val overallScore: Int,
    val riskLevel: RiskLevel,
    val inferenceTimeMs: Long,
    val vector: SensorVector15,
    val primaryThreatFactor: String,
    val recommendedAction: String,
    val evaluatedAt: Long = System.currentTimeMillis(),
    val assessment: RiskAssessment? = null
)
