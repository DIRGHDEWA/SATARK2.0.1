package com.example.domain.ml

import java.util.ArrayDeque

/**
 * Temporal risk smoothing using a hybrid Exponential Moving Average (EMA)
 * and sliding window buffer.
 *
 * Prevents erratic jitter from transient sensor spikes (e.g. bumping the phone
 * while walking), while remaining responsive to sustained emergencies.
 */
class TemporalRiskSmoother(
    private val windowSize: Int = 8,
    private val defaultAlpha: Float = 0.35f
) {
    private val history = ArrayDeque<Float>()
    private var lastSmoothedScore: Float? = null

    @Synchronized
    fun addSample(rawScore: Float): Float {
        val clamped = rawScore.coerceIn(0f, 100f)
        if (history.size >= windowSize) {
            history.removeFirst()
        }
        history.addLast(clamped)

        val previous = lastSmoothedScore
        val smoothed = if (previous == null) {
            clamped
        } else {
            // Adaptive alpha: if raw score is critically elevated (> 75), adaptively
            // respond faster to avoid delaying emergency protection
            val alpha = if (clamped > 75f && clamped > previous) 0.65f else defaultAlpha
            (alpha * clamped) + ((1f - alpha) * previous)
        }

        lastSmoothedScore = smoothed
        return smoothed
    }

    @Synchronized
    fun getSmoothedScore(): Float = lastSmoothedScore ?: 15f

    @Synchronized
    fun getRecentHistory(): List<Float> = history.toList()

    @Synchronized
    fun reset() {
        history.clear()
        lastSmoothedScore = null
    }
}
