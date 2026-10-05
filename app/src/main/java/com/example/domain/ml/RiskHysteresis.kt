package com.example.domain.ml

import com.example.data.model.RiskLevel

/**
 * Hysteresis state machine for smooth risk level transitions.
 *
 * Prevents constant oscillation between LOW and MEDIUM or MEDIUM and HIGH
 * when the risk score hovers near threshold boundaries.
 */
class RiskHysteresis(
    val lowToMediumThreshold: Float = 40.0f,
    val mediumToLowThreshold: Float = 30.0f,
    val mediumToHighThreshold: Float = 75.0f,
    val highToMediumThreshold: Float = 60.0f
) {
    private var currentLevel: RiskLevel = RiskLevel.LOW_SAFE

    @Synchronized
    fun evaluate(score: Float): RiskLevel {
        val nextLevel = when (currentLevel) {
            RiskLevel.LOW_SAFE -> {
                if (score >= lowToMediumThreshold) RiskLevel.MEDIUM_ELEVATED
                else RiskLevel.LOW_SAFE
            }
            RiskLevel.MEDIUM_ELEVATED -> {
                when {
                    score >= mediumToHighThreshold -> RiskLevel.HIGH_CRITICAL
                    score <= mediumToLowThreshold -> RiskLevel.LOW_SAFE
                    else -> RiskLevel.MEDIUM_ELEVATED
                }
            }
            RiskLevel.HIGH_CRITICAL -> {
                if (score <= highToMediumThreshold) RiskLevel.MEDIUM_ELEVATED
                else RiskLevel.HIGH_CRITICAL
            }
        }
        currentLevel = nextLevel
        return currentLevel
    }

    @Synchronized
    fun getCurrentLevel(): RiskLevel = currentLevel

    @Synchronized
    fun reset(initialLevel: RiskLevel = RiskLevel.LOW_SAFE) {
        currentLevel = initialLevel
    }
}
