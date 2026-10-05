package com.example.domain.ml

import com.example.data.model.FeatureId
import com.example.data.model.FeatureVector15

data class ConsistencyResult(
    val adjustedScore: Float,
    val isAdjusted: Boolean,
    val reason: String?
)

/**
 * Secondary safety consistency layer for SATARK.
 *
 * Validates that the ML model's raw numerical prediction does not contradict
 * clear multi-signal physical realities. Ensures conservative user safety without
 * overriding valid subtle predictions.
 */
class SafetyConsistencyValidator {

    private fun logWarning(msg: String) {
        try {
            android.util.Log.w("SafetyConsistency", msg)
        } catch (_: Throwable) {
            println("[SafetyConsistency] $msg")
        }
    }

    fun validateAndAdjust(vector: FeatureVector15, rawModelScore: Float): ConsistencyResult {
        val motionAnomaly = vector[FeatureId.ACCELERATION_ANOMALY].normalizedValue
        val movementContext = vector[FeatureId.MOVEMENT_CONTEXT].normalizedValue
        val ambientDarkness = vector[FeatureId.AMBIENT_LIGHT_LEVEL].normalizedValue
        val timeRisk = vector[FeatureId.TIME_OF_DAY_RISK].normalizedValue
        val locationRisk = vector[FeatureId.LOCATION_RISK].normalizedValue
        val distressAudio = vector[FeatureId.DISTRESS_AUDIO_INDICATOR].normalizedValue

        // Compound critical threat check:
        // High motion anomaly + night context + low light + high location risk
        val isPhysicalStruggleContext = (motionAnomaly > 0.75f || movementContext > 0.75f) &&
                (timeRisk > 0.50f || ambientDarkness > 0.70f || locationRisk > 0.60f)

        if (isPhysicalStruggleContext && rawModelScore < 45f) {
            logWarning("Multi-signal high risk detected (struggle/night/location) but model underpredicted ($rawModelScore). Applying safety consistency floor.")
            return ConsistencyResult(
                adjustedScore = 72.0f,
                isAdjusted = true,
                reason = "ML + Safety Consistency Adjustment (Physical Struggle & Nocturnal Context Confirmed)"
            )
        }

        // Multi-signal isolated night risk check:
        // Night + low illumination + high location risk
        val isIsolatedNightRisk = timeRisk > 0.65f && ambientDarkness > 0.80f && locationRisk > 0.65f
        if (isIsolatedNightRisk && rawModelScore < 40f) {
            logWarning("High nocturnal environmental hazard detected but model underpredicted ($rawModelScore). Adjusting to MEDIUM baseline.")
            return ConsistencyResult(
                adjustedScore = 58.0f,
                isAdjusted = true,
                reason = "ML + Safety Consistency Adjustment (Compound Darkness & High Location Risk)"
            )
        }

        // False alarm prevention check:
        // If ALL primary physical and contextual inputs are demonstrably benign (< 0.22),
        // model should not randomly output > 40.
        val maxInput = vector.features.maxOf { it.normalizedValue }
        if (maxInput < 0.22f && rawModelScore > 40f) {
            logWarning("All sensor inputs are completely nominal (<0.22) but model overpredicted ($rawModelScore). Normalizing.")
            return ConsistencyResult(
                adjustedScore = 18.0f,
                isAdjusted = true,
                reason = "ML + Safety Consistency Adjustment (Nominal Baseline Confirmed)"
            )
        }

        return ConsistencyResult(
            adjustedScore = rawModelScore,
            isAdjusted = false,
            reason = null
        )
    }
}
