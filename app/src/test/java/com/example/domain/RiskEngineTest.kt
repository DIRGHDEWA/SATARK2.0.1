package com.example.domain

import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureId
import com.example.data.model.FeatureSource
import com.example.data.model.FeatureVector15
import com.example.data.model.RiskConfidence
import com.example.data.model.RiskLevel
import com.example.domain.ml.FeaturePreprocessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RiskEngineTest {

    private lateinit var riskEngine: RiskEngine

    @Before
    fun setUp() {
        riskEngine = RiskEngine()
        riskEngine.reset()
    }

    private fun createTestVector(vararg overrides: Pair<FeatureId, Float>): FeatureVector15 {
        val features = FeatureId.FEATURE_ORDER.map { id ->
            val normValue = overrides.find { it.first == id }?.second ?: 0.10f
            FeaturePreprocessor.createFeature(
                id = id,
                rawValue = normValue,
                normalizedValue = normValue,
                source = FeatureSource.HEURISTIC_ESTIMATE,
                availability = FeatureAvailability.AVAILABLE,
                rawUnit = "norm"
            )
        }
        return FeatureVector15(features)
    }

    @Test
    fun test1_normalDaytimeSafeContext_yieldsLowRisk() {
        // Normal daytime + good lighting (lux norm 0.10) + safe location + normal motion
        val vector = createTestVector(
            FeatureId.ACCELERATION_ANOMALY to 0.08f,
            FeatureId.MOTION_INTENSITY to 0.08f,
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.10f, // 250+ lux well-lit
            FeatureId.TIME_OF_DAY_RISK to 0.05f,   // 2 PM daytime
            FeatureId.LOCATION_RISK to 0.08f,
            FeatureId.BATTERY_STATE to 0.08f,
            FeatureId.NETWORK_AVAILABILITY to 0.05f
        )

        val assessment = riskEngine.evaluateRisk(vector)

        assertEquals("Expected LOW_SAFE for normal daytime context", RiskLevel.LOW_SAFE, assessment.riskLevel)
        assertTrue("Risk score should be <= 30", assessment.smoothedScore <= 30)
        // Ensure no false danger headline
        assertEquals("SURROUNDINGS LOOK SAFE", assessment.primaryHeadline)
        // Ensure protective factors are populated
        assertTrue("Protective factors should be active", assessment.protectiveFactors.isNotEmpty())
        // Top risk factors should be empty because no factor is elevated
        assertTrue("No risk factors should be cited when sensors are nominal", assessment.topRiskFactors.isEmpty())
    }

    @Test
    fun test2_nightLowIlluminationAlone_doesNotBecomeHighRisk() {
        // Night + low illumination alone, but safe location, normal movement, good battery
        val vector = createTestVector(
            FeatureId.ACCELERATION_ANOMALY to 0.08f,
            FeatureId.MOTION_INTENSITY to 0.08f,
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.85f, // dark unlit street
            FeatureId.TIME_OF_DAY_RISK to 0.70f,   // 11:30 PM
            FeatureId.LOCATION_RISK to 0.12f,      // safe district
            FeatureId.BATTERY_STATE to 0.10f,
            FeatureId.NETWORK_AVAILABILITY to 0.05f
        )

        val assessment = riskEngine.evaluateRisk(vector)

        // Risk should increase above safe daytime, but MUST NOT automatically become HIGH_CRITICAL (below 70)
        assertTrue("Score should be elevated compared to daytime but not HIGH emergency", assessment.smoothedScore in 15..69)
        assertFalse("Darkness alone must not trigger HIGH_CRITICAL", assessment.riskLevel == RiskLevel.HIGH_CRITICAL)
    }

    @Test
    fun test3_nightLowIlluminationHighLocationRiskAbnormalMovement_yieldsElevatedThreat() {
        // Compound multi-signal threat
        val vector = createTestVector(
            FeatureId.ACCELERATION_ANOMALY to 0.90f,
            FeatureId.MOVEMENT_CONTEXT to 0.90f,
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.95f,
            FeatureId.TIME_OF_DAY_RISK to 0.85f,
            FeatureId.LOCATION_RISK to 0.85f,
            FeatureId.DISTRESS_AUDIO_INDICATOR to 0.75f
        )

        val assessment = riskEngine.evaluateRisk(vector)

        assertTrue(
            "Compound threat should trigger elevated or critical risk",
            assessment.riskLevel == RiskLevel.MEDIUM_ELEVATED || assessment.riskLevel == RiskLevel.HIGH_CRITICAL
        )
        assertTrue("Score should be >= 60 for compound severe risk", assessment.smoothedScore >= 60)
        assertTrue("Top risk factors should be extracted", assessment.topRiskFactors.isNotEmpty())
    }

    @Test
    fun test4_suddenAbnormalMovement_decaysWhenSignalDisappears() {
        // Step 1: Normal baseline
        val normalVector = createTestVector()
        repeat(5) { riskEngine.evaluateRisk(normalVector) }
        val baselineScore = riskEngine.evaluateRisk(normalVector).smoothedScore

        // Step 2: Sudden spike (abrupt struggle)
        val spikeVector = createTestVector(
            FeatureId.ACCELERATION_ANOMALY to 0.95f,
            FeatureId.MOTION_INTENSITY to 0.95f
        )
        val spikeScore = riskEngine.evaluateRisk(spikeVector).smoothedScore
        assertTrue("Spike score should rise above baseline", spikeScore > baselineScore)

        // Step 3: Signal disappears (returns to normal baseline)
        repeat(8) { riskEngine.evaluateRisk(normalVector) }
        val decayedScore = riskEngine.evaluateRisk(normalVector).smoothedScore

        assertTrue("Smoothed score must decay back towards baseline", decayedScore < spikeScore)
    }

    @Test
    fun test5_highAqiAlone_doesNotTriggerEmergency() {
        // Severe AQI (0.85), but safe physical movement and nominal lighting
        val vector = createTestVector(
            FeatureId.AIR_QUALITY_RISK to 0.85f,
            FeatureId.ACCELERATION_ANOMALY to 0.08f,
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.10f,
            FeatureId.TIME_OF_DAY_RISK to 0.05f
        )

        val assessment = riskEngine.evaluateRisk(vector)

        assertEquals("High AQI alone must remain LOW_SAFE", RiskLevel.LOW_SAFE, assessment.riskLevel)
        assertTrue("Score must not exceed 34 for environmental signal alone", assessment.smoothedScore < 35)
    }

    @Test
    fun test6_missingLocationData_operatesSmoothlyWithReducedConfidence() {
        // Location feature marked UNAVAILABLE
        val features = FeatureId.FEATURE_ORDER.map { id ->
            if (id == FeatureId.LOCATION_RISK) {
                FeaturePreprocessor.createMissingFeature(id, 0.20f, "risk_idx")
            } else {
                FeaturePreprocessor.createFeature(
                    id = id,
                    rawValue = 0.10f,
                    normalizedValue = 0.10f,
                    source = FeatureSource.HEURISTIC_ESTIMATE,
                    availability = FeatureAvailability.AVAILABLE,
                    rawUnit = "norm"
                )
            }
        }
        val vector = FeatureVector15(features)

        val assessment = riskEngine.evaluateRisk(vector)

        assertNotNull("Assessment must not be null when location is missing", assessment)
        assertTrue("Prediction operates without crash", assessment.smoothedScore in 0..100)
        assertTrue("Confidence score should be strictly bounded", assessment.confidenceScore in 0..100)
    }

    @Test
    fun test7_noInternet_localInferenceContinues() {
        // Network unavailable (offline)
        val vector = createTestVector(
            FeatureId.NETWORK_AVAILABILITY to 0.75f // Offline cellular risk
        )

        val assessment = riskEngine.evaluateRisk(vector)

        assertNotNull("Local inference must succeed 100% offline", assessment)
        assertTrue("Assessment timestamp is recorded", assessment.evaluatedAt > 0)
    }

    @Test
    fun test8_noSupportedSensor_systemDoesNotCrash() {
        // Every single physical sensor missing / unavailable
        val features = FeatureId.FEATURE_ORDER.map { id ->
            FeaturePreprocessor.createMissingFeature(id, 0.20f, "unit")
        }
        val emptyVector = FeatureVector15(features)

        val assessment = riskEngine.evaluateRisk(emptyVector)

        assertNotNull("System must not crash when all sensors are unavailable", assessment)
        assertEquals("Confidence should be LIMITED when sensors are missing", RiskConfidence.LIMITED, assessment.confidence)
        assertTrue("Score remains bounded in [0, 100]", assessment.smoothedScore in 0..100)
    }

    @Test
    fun test9_repeatedIdenticalSafeInputs_scoreIsStableWithoutRandomFluctuations() {
        val safeVector = createTestVector(
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.10f,
            FeatureId.ACCELERATION_ANOMALY to 0.05f
        )

        val scores = (1..10).map {
            riskEngine.evaluateRisk(safeVector).smoothedScore
        }

        val lastScore = scores.last()
        val secondLastScore = scores[scores.size - 2]
        assertEquals("Repeated identical inputs must converge to a rock-stable score", lastScore, secondLastScore)
    }

    @Test
    fun test10_repeatedIdenticalRiskyInputs_scoreIsStableWithConsistentExplanation() {
        val riskyVector = createTestVector(
            FeatureId.ACCELERATION_ANOMALY to 0.90f,
            FeatureId.MOVEMENT_CONTEXT to 0.88f,
            FeatureId.AMBIENT_LIGHT_LEVEL to 0.92f,
            FeatureId.TIME_OF_DAY_RISK to 0.85f
        )

        // Warm up through temporal smoothing and hysteresis into stable state
        repeat(3) { riskEngine.evaluateRisk(riskyVector) }
        val assessmentWarm = riskEngine.evaluateRisk(riskyVector)
        repeat(5) { riskEngine.evaluateRisk(riskyVector) }
        val assessmentFinal = riskEngine.evaluateRisk(riskyVector)

        assertEquals("Risk level should remain consistent", assessmentWarm.riskLevel, assessmentFinal.riskLevel)
        assertTrue("Top risk factors must remain populated", assessmentFinal.topRiskFactors.isNotEmpty())
        assertEquals(
            "Primary headline should be consistent",
            assessmentWarm.primaryHeadline,
            assessmentFinal.primaryHeadline
        )
    }
}
