package com.example.domain.ml

import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureId
import com.example.data.model.FeatureSource
import com.example.data.model.FeatureValue
import com.example.data.model.FeatureVector15
import kotlin.math.ln
import kotlin.math.max

/**
 * Robust, shared preprocessing specification for the 15-dimensional SATARK feature schema.
 * Defines explicit raw ranges, valid clipping, and normalized transformation contracts.
 * Guaranteed Float32 bounded in [0.0f, 1.0f] with zero NaN / Infinity outputs.
 */
object FeaturePreprocessor {

    // Default neutral priors for missing features
    const val NEUTRAL_PRIOR_UNAVAILABLE = 0.20f

    /**
     * Validates and cleans any float input, preventing NaN, Infinity, or out-of-bound values.
     */
    fun cleanFloat(value: Float, min: Float = 0f, max: Float = 1f): Float {
        return when {
            value.isNaN() -> min
            value == Float.POSITIVE_INFINITY -> max
            value == Float.NEGATIVE_INFINITY -> min
            else -> value.coerceIn(min, max)
        }
    }

    /**
     * Ambient light normalization:
     * Transforms raw illuminance in Lux (0.0 to 100,000+ lux) into darkness risk [0.0, 1.0].
     * 0 lux = 0.95 (pitch dark)
     * 5 lux = 0.85 (unlit alley)
     * 50 lux = 0.50 (dim street)
     * 250 lux = 0.12 (well-lit indoor room / bright municipal corridor)
     * 1000+ lux = 0.02 (broad daylight)
     */
    fun normalizeAmbientLight(rawLux: Float): Float {
        val safeLux = cleanFloat(rawLux, 0f, 100_000f)
        return when {
            safeLux < 1.0f -> 0.95f
            safeLux < 10.0f -> 0.85f - (safeLux / 10f) * 0.15f
            safeLux < 50.0f -> 0.70f - ((safeLux - 10f) / 40f) * 0.25f
            safeLux < 200.0f -> 0.45f - ((safeLux - 50f) / 150f) * 0.25f
            safeLux < 500.0f -> 0.20f - ((safeLux - 200f) / 300f) * 0.12f
            safeLux < 1000.0f -> 0.08f - ((safeLux - 500f) / 500f) * 0.05f
            else -> 0.02f
        }
    }

    /**
     * Time-of-day risk:
     * Calculates smooth nocturnal contextual risk across 24 hours.
     * Midday (10AM - 5PM): 0.05 (Safe)
     * Evening (5PM - 8PM): 0.20 (Transit rush)
     * Night (8PM - 11PM): 0.45 (Moderate vigilance)
     * Late Night (11PM - 2AM): 0.70 (Elevated isolation)
     * Wee Hours (2AM - 5AM): 0.85 (Critical nocturnal risk)
     * Dawn (5AM - 7AM): 0.30 (Early morning commute)
     * Morning (7AM - 10AM): 0.08
     */
    fun normalizeTimeOfDay(hour: Int, minute: Int = 0): Float {
        val timeFrac = hour + (minute / 60.0f)
        return when {
            timeFrac in 10.0f..17.0f -> 0.05f
            timeFrac in 17.0f..20.0f -> 0.05f + ((timeFrac - 17f) / 3f) * 0.15f
            timeFrac in 20.0f..23.0f -> 0.20f + ((timeFrac - 20f) / 3f) * 0.25f
            timeFrac in 23.0f..24.0f -> 0.45f + ((timeFrac - 23f) / 1f) * 0.25f
            timeFrac in 0.0f..2.0f -> 0.70f
            timeFrac in 2.0f..5.0f -> 0.85f
            timeFrac in 5.0f..7.0f -> 0.85f - ((timeFrac - 5f) / 2f) * 0.55f
            timeFrac in 7.0f..10.0f -> 0.30f - ((timeFrac - 7f) / 3f) * 0.22f
            else -> 0.10f
        }
    }

    /**
     * Battery state risk:
     * Inverted battery health. Low battery diminishes user's ability to call for help.
     * > 35% battery = 0.05 - 0.10 (Healthy)
     * 20% - 35% battery = 0.25 (Advisory)
     * 10% - 20% battery = 0.60 (Vulnerable)
     * < 10% battery = 0.85 (Critical)
     */
    fun normalizeBattery(batteryPct: Float): Float {
        val pct = cleanFloat(batteryPct, 0f, 1f)
        return when {
            pct >= 0.50f -> 0.05f
            pct >= 0.30f -> 0.12f
            pct >= 0.20f -> 0.35f
            pct >= 0.10f -> 0.65f
            else -> 0.88f
        }
    }

    /**
     * Motion intensity & acceleration anomaly:
     * Evaluates vector delta deviation from 9.8 m/s^2.
     * Stationary or gentle walk: 0.05 - 0.15
     * Fast walk / jog: 0.25 - 0.40
     * Sudden running / stumbling: 0.60 - 0.75
     * Violent shake / physical struggle: 0.85 - 0.95
     */
    fun normalizeAcceleration(deltaMps2: Float): Float {
        val safeDelta = cleanFloat(deltaMps2, 0f, 30f)
        return (safeDelta / 12.0f).coerceIn(0.04f, 0.96f)
    }

    /**
     * Air Quality Index (AQI):
     * Standard Central Pollution Control Board (CPCB) / US EPA mapping.
     */
    fun normalizeAqi(aqiValue: Float): Float {
        val safeAqi = cleanFloat(aqiValue, 0f, 500f)
        return when {
            safeAqi <= 50f -> 0.05f
            safeAqi <= 100f -> 0.15f
            safeAqi <= 200f -> 0.35f
            safeAqi <= 300f -> 0.55f
            safeAqi <= 400f -> 0.75f
            else -> 0.90f
        }
    }

    /**
     * Builds a FeatureValue object with validation, range clipping, and provenance.
     */
    fun createFeature(
        id: FeatureId,
        rawValue: Float,
        normalizedValue: Float,
        source: FeatureSource,
        availability: FeatureAvailability,
        rawUnit: String
    ): FeatureValue {
        val cleanNorm = cleanFloat(normalizedValue, 0f, 1f)
        return FeatureValue(
            id = id,
            rawValue = if (rawValue.isNaN()) 0f else rawValue,
            normalizedValue = cleanNorm,
            source = source,
            availability = availability,
            rawUnit = rawUnit
        )
    }

    /**
     * Fallback generator when a sensor is missing or offline.
     */
    fun createMissingFeature(
        id: FeatureId,
        fallbackValue: Float = NEUTRAL_PRIOR_UNAVAILABLE,
        unit: String = "n/a"
    ): FeatureValue {
        return FeatureValue(
            id = id,
            rawValue = fallbackValue,
            normalizedValue = cleanFloat(fallbackValue, 0f, 1f),
            source = FeatureSource.DOCUMENTED_FALLBACK,
            availability = FeatureAvailability.UNAVAILABLE,
            rawUnit = unit
        )
    }
}
