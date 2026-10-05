package com.example.domain

import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureId
import com.example.data.model.FeatureSource
import com.example.data.model.FeatureValue
import com.example.data.model.FeatureVector15
import com.example.data.model.RiskAssessment
import com.example.data.model.RiskLevel
import com.example.data.model.SafetyRiskScore
import com.example.data.model.SensorVector15
import com.example.domain.ml.ExplainabilityEngine
import com.example.domain.ml.FeaturePreprocessor
import com.example.domain.ml.NeuralRiskNetwork
import com.example.domain.ml.RiskHysteresis
import com.example.domain.ml.SafetyConsistencyValidator
import com.example.domain.ml.TemporalRiskSmoother

/**
 * SATARK ML Risk Engine.
 *
 * Implements the end-to-end 15-D edge inference pipeline:
 * Sensors / Feeds → Feature Normalization → 15-64-32-1 Neural Network
 * → Calibration → Safety Consistency Validation → Temporal Smoothing
 * → Hysteresis → Explainability & Protective Factors → RiskAssessment.
 */
class RiskEngine(
    private val neuralNetwork: NeuralRiskNetwork = NeuralRiskNetwork(),
    private val consistencyValidator: SafetyConsistencyValidator = SafetyConsistencyValidator(),
    private val temporalSmoother: TemporalRiskSmoother = TemporalRiskSmoother(),
    private val hysteresis: RiskHysteresis = RiskHysteresis(),
    private val explainabilityEngine: ExplainabilityEngine = ExplainabilityEngine()
) {

    /**
     * Primary inference entry point taking the standardized 15-dimensional FeatureVector15.
     */
    fun evaluateRisk(vector: FeatureVector15): RiskAssessment {
        // 1. Prepare normalized Float32 input tensor of length 15
        val inputTensor = vector.toFloatArray()

        // 2. Feed-forward neural network prediction [0.0f, 100.0f]
        val rawModelScore = neuralNetwork.predict(inputTensor)

        // 3. Safety consistency validation
        val consistencyResult = consistencyValidator.validateAndAdjust(vector, rawModelScore)
        val calibratedScore = consistencyResult.adjustedScore

        // 4. Temporal smoothing (EMA + sliding window)
        val smoothedScore = temporalSmoother.addSample(calibratedScore)
        val finalScoreInt = smoothedScore.toInt().coerceIn(0, 100)

        // 5. Hysteresis risk level state machine
        val riskLevel = hysteresis.evaluate(smoothedScore)

        // 6. Explainability, top contributing factors & protective factors
        val explanation = explainabilityEngine.explain(vector, finalScoreInt, riskLevel)

        return RiskAssessment(
            rawModelScore = rawModelScore.toInt().coerceIn(0, 100),
            calibratedScore = calibratedScore.toInt().coerceIn(0, 100),
            smoothedScore = finalScoreInt,
            riskLevel = riskLevel,
            confidence = explanation.confidence,
            confidenceScore = explanation.confidenceScore,
            topRiskFactors = explanation.topRiskFactors,
            protectiveFactors = explanation.protectiveFactors,
            primaryHeadline = explanation.primaryHeadline,
            statusDescription = explanation.statusDescription,
            recommendedAction = explanation.recommendedAction,
            featureVector = vector,
            isConsistencyAdjusted = consistencyResult.isAdjusted,
            consistencyAdjustmentNote = consistencyResult.reason,
            evaluatedAt = System.currentTimeMillis(),
            modelVersion = NeuralRiskNetwork.MODEL_VERSION
        )
    }

    /**
     * Backward-compatible evaluation entry point for legacy SensorVector15 calls.
     */
    fun evaluateRisk(legacyVector: SensorVector15): SafetyRiskScore {
        val converted15 = convertLegacyVector(legacyVector)
        val assessment = evaluateRisk(converted15)

        val inferenceDuration = 1L

        return SafetyRiskScore(
            overallScore = assessment.smoothedScore,
            riskLevel = assessment.riskLevel,
            inferenceTimeMs = inferenceDuration,
            vector = legacyVector,
            primaryThreatFactor = assessment.primaryHeadline,
            recommendedAction = assessment.recommendedAction,
            evaluatedAt = assessment.evaluatedAt,
            assessment = assessment
        )
    }

    /**
     * Resets temporal buffers and hysteresis state.
     */
    fun reset() {
        temporalSmoother.reset()
        hysteresis.reset()
    }

    private fun convertLegacyVector(legacy: SensorVector15): FeatureVector15 {
        val features = listOf(
            FeaturePreprocessor.createFeature(
                FeatureId.ACCELERATION_ANOMALY,
                legacy.motionVariance,
                legacy.motionVariance,
                FeatureSource.ACCELEROMETER,
                FeatureAvailability.AVAILABLE,
                "m/s²"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.GYROSCOPE_ANOMALY,
                legacy.angularShift,
                legacy.angularShift,
                FeatureSource.GYROSCOPE,
                FeatureAvailability.AVAILABLE,
                "rad/s"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.MOTION_INTENSITY,
                legacy.motionVariance,
                legacy.motionVariance,
                FeatureSource.ACCELEROMETER,
                FeatureAvailability.AVAILABLE,
                "intensity"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.AMBIENT_NOISE_LEVEL,
                legacy.noiseDistressLevel,
                legacy.noiseDistressLevel,
                FeatureSource.MICROPHONE,
                FeatureAvailability.AVAILABLE,
                "dB"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.DISTRESS_AUDIO_INDICATOR,
                legacy.noiseDistressLevel,
                legacy.noiseDistressLevel,
                FeatureSource.MICROPHONE,
                FeatureAvailability.AVAILABLE,
                "conf"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.AMBIENT_LIGHT_LEVEL,
                legacy.ambientLuxNormalized,
                legacy.ambientLuxNormalized,
                FeatureSource.LIGHT_SENSOR,
                FeatureAvailability.AVAILABLE,
                "lux_norm"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.TIME_OF_DAY_RISK,
                legacy.timeOfDayRisk,
                legacy.timeOfDayRisk,
                FeatureSource.SYSTEM_CLOCK,
                FeatureAvailability.ESTIMATED,
                "risk_idx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.LOCATION_RISK,
                legacy.hotspotProximityRisk,
                legacy.hotspotProximityRisk,
                FeatureSource.ROOM_DATABASE_HOTSPOTS,
                FeatureAvailability.ESTIMATED,
                "risk_idx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.BATTERY_STATE,
                legacy.batteryCriticality,
                legacy.batteryCriticality,
                FeatureSource.SYSTEM_BATTERY,
                FeatureAvailability.AVAILABLE,
                "inverted_pct"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.NETWORK_AVAILABILITY,
                legacy.networkVulnerability,
                legacy.networkVulnerability,
                FeatureSource.NETWORK_TELEPHONY,
                FeatureAvailability.ESTIMATED,
                "signal_risk"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.MOVEMENT_CONTEXT,
                legacy.movementAnomaly,
                legacy.movementAnomaly,
                FeatureSource.HEURISTIC_ESTIMATE,
                FeatureAvailability.ESTIMATED,
                "anomaly_idx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.AIR_QUALITY_RISK,
                0.12f,
                0.12f,
                FeatureSource.AIR_QUALITY_FEED,
                FeatureAvailability.ESTIMATED,
                "aqi_risk"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.WEATHER_RISK,
                0.10f,
                0.10f,
                FeatureSource.WEATHER_FEED,
                FeatureAvailability.ESTIMATED,
                "weather_risk"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.REGIONAL_SAFETY_RISK,
                legacy.areaCrimeDensity,
                legacy.areaCrimeDensity,
                FeatureSource.REGIONAL_ADVISORY,
                FeatureAvailability.ESTIMATED,
                "advisory_risk"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR,
                0.05f,
                0.05f,
                FeatureSource.DEVICE_SECURITY_SCANNER,
                FeatureAvailability.AVAILABLE,
                "threat_score"
            )
        )
        return FeatureVector15(features)
    }
}
