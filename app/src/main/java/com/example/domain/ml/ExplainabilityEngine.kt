package com.example.domain.ml

import com.example.data.model.FactorExplanation
import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureId
import com.example.data.model.FeatureVector15
import com.example.data.model.RiskConfidence
import com.example.data.model.RiskLevel

data class ExplanationResult(
    val topRiskFactors: List<FactorExplanation>,
    val protectiveFactors: List<FactorExplanation>,
    val primaryHeadline: String,
    val statusDescription: String,
    val recommendedAction: String,
    val confidence: RiskConfidence,
    val confidenceScore: Int
)

/**
 * Generates transparent, verifiable explanations and protective factors for SATARK predictions.
 *
 * Rules:
 * 1. Only features that are genuinely elevated (normalizedValue >= 0.45) can be cited as risk factors.
 * 2. If the environment is safe, the engine highlights protective factors (e.g. well-lit area, safe daytime window).
 * 3. Never produces contradictory headlines (e.g. reporting "Extreme Low Illumination" when lighting is normal).
 */
class ExplainabilityEngine {

    // Feature significance weights for factor ranking
    private val featureWeights = mapOf(
        FeatureId.ACCELERATION_ANOMALY to 0.16f,
        FeatureId.GYROSCOPE_ANOMALY to 0.10f,
        FeatureId.MOTION_INTENSITY to 0.14f,
        FeatureId.AMBIENT_NOISE_LEVEL to 0.10f,
        FeatureId.DISTRESS_AUDIO_INDICATOR to 0.14f,
        FeatureId.AMBIENT_LIGHT_LEVEL to 0.12f,
        FeatureId.TIME_OF_DAY_RISK to 0.12f,
        FeatureId.LOCATION_RISK to 0.16f,
        FeatureId.BATTERY_STATE to 0.08f,
        FeatureId.NETWORK_AVAILABILITY to 0.06f,
        FeatureId.MOVEMENT_CONTEXT to 0.15f,
        FeatureId.AIR_QUALITY_RISK to 0.05f,
        FeatureId.WEATHER_RISK to 0.06f,
        FeatureId.REGIONAL_SAFETY_RISK to 0.10f,
        FeatureId.CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR to 0.08f
    )

    fun explain(vector: FeatureVector15, finalScore: Int, riskLevel: RiskLevel): ExplanationResult {
        val elevatedRiskFactors = mutableListOf<FactorExplanation>()
        val activeProtectiveFactors = mutableListOf<FactorExplanation>()

        for (feature in vector.features) {
            val weight = featureWeights[feature.id] ?: 0.08f
            val contribution = feature.normalizedValue * weight

            if (feature.normalizedValue >= 0.45f && feature.availability != FeatureAvailability.UNAVAILABLE) {
                elevatedRiskFactors.add(
                    FactorExplanation(
                        featureId = feature.id,
                        factorName = getFeatureDisplayName(feature.id),
                        description = getRiskDescription(feature.id, feature.normalizedValue),
                        normalizedScore = feature.normalizedValue,
                        weightContribution = contribution,
                        isRiskFactor = true
                    )
                )
            } else if (feature.normalizedValue <= 0.25f) {
                activeProtectiveFactors.add(
                    FactorExplanation(
                        featureId = feature.id,
                        factorName = getFeatureDisplayName(feature.id),
                        description = getProtectiveDescription(feature.id),
                        normalizedScore = feature.normalizedValue,
                        weightContribution = contribution,
                        isRiskFactor = false
                    )
                )
            }
        }

        // Sort risk factors descending by weight contribution
        val sortedRiskFactors = elevatedRiskFactors.sortedByDescending { it.weightContribution }.take(3)
        // Sort protective factors ascending by normalized value (safest first)
        val sortedProtectiveFactors = activeProtectiveFactors.sortedBy { it.normalizedScore }.take(3)

        // Generate contextually coherent headlines and descriptions
        val (headline, description) = when (riskLevel) {
            RiskLevel.LOW_SAFE -> {
                val primaryProtective = sortedProtectiveFactors.firstOrNull()?.description
                    ?: "Surrounding environmental and motion signals are within nominal safe parameters."
                Pair("SURROUNDINGS LOOK SAFE", primaryProtective)
            }
            RiskLevel.MEDIUM_ELEVATED -> {
                val primaryRisk = sortedRiskFactors.firstOrNull()
                val headlineText = when (primaryRisk?.featureId) {
                    FeatureId.AMBIENT_LIGHT_LEVEL -> "Low Ambient Lighting Area"
                    FeatureId.TIME_OF_DAY_RISK -> "Late-Night Solo Transit Window"
                    FeatureId.LOCATION_RISK -> "Elevated Community Incident Zone"
                    FeatureId.ACCELERATION_ANOMALY, FeatureId.MOVEMENT_CONTEXT -> "Unusual Movement Cadence"
                    FeatureId.AIR_QUALITY_RISK -> "Adverse Air Quality Advisory"
                    FeatureId.BATTERY_STATE -> "Low Device Battery Warning"
                    else -> "Contextual Risk Elevated"
                }
                val desc = primaryRisk?.description ?: "Some contextual signals require your situational awareness."
                Pair(headlineText, desc)
            }
            RiskLevel.HIGH_CRITICAL -> {
                val primaryRisk = sortedRiskFactors.firstOrNull()
                val headlineText = when (primaryRisk?.featureId) {
                    FeatureId.ACCELERATION_ANOMALY, FeatureId.MOVEMENT_CONTEXT -> "Potential Physical Distress / Struggle"
                    FeatureId.DISTRESS_AUDIO_INDICATOR -> "Elevated Acoustic Distress Alert"
                    FeatureId.LOCATION_RISK -> "Active High Danger Cluster"
                    else -> "High Critical Threat Signals"
                }
                val desc = primaryRisk?.description
                    ?: "Multiple severe environmental and sensor indicators detected simultaneously."
                Pair(headlineText, desc)
            }
        }

        val recommendation = when (riskLevel) {
            RiskLevel.LOW_SAFE -> "Silent Monitoring Active • Normal Safe Transit"
            RiskLevel.MEDIUM_ELEVATED -> "Stay alert • Consider well-lit arterial route • Share location with guardians"
            RiskLevel.HIGH_CRITICAL -> "High Threat Alert • Ready 112 SOS Dispatch • Move to public safe zone"
        }

        // Calculate Data Quality / Confidence
        val availableCount = vector.features.count { it.availability == FeatureAvailability.AVAILABLE }
        val estimatedCount = vector.features.count { it.availability == FeatureAvailability.ESTIMATED }
        val confidenceScore = ((availableCount * 1.0f + estimatedCount * 0.6f) / 15.0f * 100f).toInt().coerceIn(0, 100)

        val confidence = when {
            confidenceScore >= 80 -> RiskConfidence.HIGH
            confidenceScore >= 50 -> RiskConfidence.MEDIUM
            else -> RiskConfidence.LIMITED
        }

        return ExplanationResult(
            topRiskFactors = sortedRiskFactors,
            protectiveFactors = sortedProtectiveFactors,
            primaryHeadline = headline,
            statusDescription = description,
            recommendedAction = recommendation,
            confidence = confidence,
            confidenceScore = confidenceScore
        )
    }

    private fun getFeatureDisplayName(id: FeatureId): String {
        return when (id) {
            FeatureId.ACCELERATION_ANOMALY -> "Motion Anomaly"
            FeatureId.GYROSCOPE_ANOMALY -> "Angular Tilt Rate"
            FeatureId.MOTION_INTENSITY -> "Movement Intensity"
            FeatureId.AMBIENT_NOISE_LEVEL -> "Ambient Noise Level"
            FeatureId.DISTRESS_AUDIO_INDICATOR -> "Acoustic Distress Signal"
            FeatureId.AMBIENT_LIGHT_LEVEL -> "Ambient Lighting"
            FeatureId.TIME_OF_DAY_RISK -> "Time of Day"
            FeatureId.LOCATION_RISK -> "Location Proximity Risk"
            FeatureId.BATTERY_STATE -> "Device Battery"
            FeatureId.NETWORK_AVAILABILITY -> "Network Connectivity"
            FeatureId.MOVEMENT_CONTEXT -> "Transit Context"
            FeatureId.AIR_QUALITY_RISK -> "Air Quality (AQI)"
            FeatureId.WEATHER_RISK -> "Weather Hazard"
            FeatureId.REGIONAL_SAFETY_RISK -> "Regional Advisory"
            FeatureId.CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR -> "Security & Threat Audit"
        }
    }

    private fun getRiskDescription(id: FeatureId, norm: Float): String {
        return when (id) {
            FeatureId.ACCELERATION_ANOMALY -> "Sudden abrupt acceleration or physical struggle detected"
            FeatureId.GYROSCOPE_ANOMALY -> "Erratic phone rotation or orientation instability"
            FeatureId.MOTION_INTENSITY -> "High physical activity pace or sudden running"
            FeatureId.AMBIENT_NOISE_LEVEL -> "Elevated surrounding environmental decibel level"
            FeatureId.DISTRESS_AUDIO_INDICATOR -> "Acoustic pattern matching raised distress decibels"
            FeatureId.AMBIENT_LIGHT_LEVEL -> "Low illumination corridor (dark or unlit walkway)"
            FeatureId.TIME_OF_DAY_RISK -> "Late-night nocturnal travel window with reduced foot traffic"
            FeatureId.LOCATION_RISK -> "Proximity to reported community hazard or distant from police kiosks"
            FeatureId.BATTERY_STATE -> "Critical low battery (<15%) limiting emergency reachability"
            FeatureId.NETWORK_AVAILABILITY -> "Weak or zero cellular signal reducing dispatch reliability"
            FeatureId.MOVEMENT_CONTEXT -> "Atypical movement pattern detected compared to normal transit"
            FeatureId.AIR_QUALITY_RISK -> "Unhealthy air pollution index requiring transit caution"
            FeatureId.WEATHER_RISK -> "Severe meteorological or rain conditions affecting visibility"
            FeatureId.REGIONAL_SAFETY_RISK -> "Active regional security advisory recorded in this sector"
            FeatureId.CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR -> "Device security flag or unverified network hazard"
        }
    }

    private fun getProtectiveDescription(id: FeatureId): String {
        return when (id) {
            FeatureId.AMBIENT_LIGHT_LEVEL -> "Well-illuminated corridor with active visibility"
            FeatureId.TIME_OF_DAY_RISK -> "Daytime transit window with active foot traffic"
            FeatureId.ACCELERATION_ANOMALY, FeatureId.MOTION_INTENSITY -> "Normal, steady walking motion"
            FeatureId.BATTERY_STATE -> "Healthy battery level (>40%)"
            FeatureId.NETWORK_AVAILABILITY -> "Strong cellular network connectivity"
            FeatureId.LOCATION_RISK -> "Verified safe zone or emergency assistance within reach"
            FeatureId.DISTRESS_AUDIO_INDICATOR -> "Normal ambient background acoustics"
            else -> "Signal within safe baseline parameters"
        }
    }
}
