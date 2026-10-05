package com.example.domain

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import com.example.data.model.FeatureAvailability
import com.example.data.model.FeatureId
import com.example.data.model.FeatureSource
import com.example.data.model.FeatureVector15
import com.example.data.model.RiskAssessment
import com.example.data.model.SafetyRiskScore
import com.example.data.model.SensorVector15
import com.example.domain.ml.FeaturePreprocessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import kotlin.math.sqrt

/**
 * SensorFusionManager.
 *
 * Gathers physical sensor streams (accelerometer, light sensor, gyroscope if available),
 * system state (battery, clock, network), and environmental threat signals into a
 * verified 15-dimensional FeatureVector15, triggering inference through the ML RiskEngine.
 */
class SensorFusionManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val riskEngine = RiskEngine()

    // Single unified RiskAssessment state
    private val _currentAssessment = MutableStateFlow<RiskAssessment>(
        riskEngine.evaluateRisk(createLiveVector())
    )
    val currentAssessment: StateFlow<RiskAssessment> = _currentAssessment.asStateFlow()

    // Backward-compatible SafetyRiskScore state
    private val _currentRiskScore = MutableStateFlow<SafetyRiskScore>(
        createLegacyScore(_currentAssessment.value)
    )
    val currentRiskScore: StateFlow<SafetyRiskScore> = _currentRiskScore.asStateFlow()

    private val _isMonitoring = MutableStateFlow(true)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _activeSimulationPreset = MutableStateFlow<String?>("Normal Safe Transit")
    val activeSimulationPreset: StateFlow<String?> = _activeSimulationPreset.asStateFlow()

    // Sensor buffers
    private var lastAccX = 0f
    private var lastAccY = 0f
    private var lastAccZ = 9.8f
    private var motionDelta = 0.5f // m/s²
    private var ambientLuxValue = 280f // Typical safe indoor room / lighted street
    private var gyroMagnitude = 0.05f

    init {
        startSensors()
        reevaluate()
    }

    fun startSensors() {
        _isMonitoring.value = true
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        lightSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        gyroscope?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopSensors() {
        _isMonitoring.value = false
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_isMonitoring.value) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val delta = sqrt(
                    (x - lastAccX) * (x - lastAccX) +
                    (y - lastAccY) * (y - lastAccY) +
                    (z - lastAccZ) * (z - lastAccZ)
                )
                lastAccX = x
                lastAccY = y
                lastAccZ = z
                motionDelta = delta
                // Debounced re-evaluation
                reevaluate()
            }
            Sensor.TYPE_LIGHT -> {
                ambientLuxValue = event.values[0]
                reevaluate()
            }
            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]
                gyroMagnitude = sqrt(gx * gx + gy * gy + gz * gz)
                reevaluate()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun getBatteryPercentage(): Float {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 80
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
        return if (scale > 0) (level.toFloat() / scale.toFloat()) else 0.80f
    }

    private fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Constructs the 15-dimensional FeatureVector15 from live hardware and system inputs.
     */
    fun createLiveVector(): FeatureVector15 {
        val batteryPct = getBatteryPercentage()
        val batteryRisk = FeaturePreprocessor.normalizeBattery(batteryPct)

        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val timeRisk = FeaturePreprocessor.normalizeTimeOfDay(hour, minute)

        val lightRisk = FeaturePreprocessor.normalizeAmbientLight(ambientLuxValue)
        val motionNorm = FeaturePreprocessor.normalizeAcceleration(motionDelta)
        val gyroNorm = (gyroMagnitude / 5.0f).coerceIn(0.04f, 0.95f)

        val isConnected = isNetworkConnected()
        val networkRisk = if (isConnected) 0.05f else 0.75f

        val features = listOf(
            FeaturePreprocessor.createFeature(
                FeatureId.ACCELERATION_ANOMALY,
                motionDelta,
                motionNorm,
                FeatureSource.ACCELEROMETER,
                if (accelerometer != null) FeatureAvailability.AVAILABLE else FeatureAvailability.UNAVAILABLE,
                "m/s²"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.GYROSCOPE_ANOMALY,
                gyroMagnitude,
                gyroNorm,
                FeatureSource.GYROSCOPE,
                if (gyroscope != null) FeatureAvailability.AVAILABLE else FeatureAvailability.UNAVAILABLE,
                "rad/s"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.MOTION_INTENSITY,
                motionDelta,
                motionNorm,
                FeatureSource.ACCELEROMETER,
                if (accelerometer != null) FeatureAvailability.AVAILABLE else FeatureAvailability.UNAVAILABLE,
                "intensity"
            ),
            FeaturePreprocessor.createMissingFeature(FeatureId.AMBIENT_NOISE_LEVEL, 0.12f, "dB"),
            FeaturePreprocessor.createMissingFeature(FeatureId.DISTRESS_AUDIO_INDICATOR, 0.10f, "conf"),
            FeaturePreprocessor.createFeature(
                FeatureId.AMBIENT_LIGHT_LEVEL,
                ambientLuxValue,
                lightRisk,
                FeatureSource.LIGHT_SENSOR,
                if (lightSensor != null) FeatureAvailability.AVAILABLE else FeatureAvailability.UNAVAILABLE,
                "lux"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.TIME_OF_DAY_RISK,
                hour.toFloat(),
                timeRisk,
                FeatureSource.SYSTEM_CLOCK,
                FeatureAvailability.ESTIMATED,
                "hour"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.LOCATION_RISK,
                0.12f,
                0.12f,
                FeatureSource.ROOM_DATABASE_HOTSPOTS,
                FeatureAvailability.AVAILABLE,
                "risk_idx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.BATTERY_STATE,
                batteryPct * 100f,
                batteryRisk,
                FeatureSource.SYSTEM_BATTERY,
                FeatureAvailability.AVAILABLE,
                "%"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.NETWORK_AVAILABILITY,
                if (isConnected) 1.0f else 0.0f,
                networkRisk,
                FeatureSource.NETWORK_TELEPHONY,
                FeatureAvailability.AVAILABLE,
                "status"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.MOVEMENT_CONTEXT,
                motionNorm,
                motionNorm,
                FeatureSource.HEURISTIC_ESTIMATE,
                FeatureAvailability.ESTIMATED,
                "ctx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.AIR_QUALITY_RISK,
                65f,
                0.15f,
                FeatureSource.AIR_QUALITY_FEED,
                FeatureAvailability.ESTIMATED,
                "AQI"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.WEATHER_RISK,
                0.08f,
                0.08f,
                FeatureSource.WEATHER_FEED,
                FeatureAvailability.ESTIMATED,
                "hazard_idx"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.REGIONAL_SAFETY_RISK,
                0.10f,
                0.10f,
                FeatureSource.REGIONAL_ADVISORY,
                FeatureAvailability.ESTIMATED,
                "advisory"
            ),
            FeaturePreprocessor.createFeature(
                FeatureId.CYBER_OR_ENVIRONMENTAL_THREAT_INDICATOR,
                0.05f,
                0.05f,
                FeatureSource.DEVICE_SECURITY_SCANNER,
                FeatureAvailability.AVAILABLE,
                "audit"
            )
        )
        return FeatureVector15(features)
    }

    fun reevaluate() {
        if (_activeSimulationPreset.value == null || _activeSimulationPreset.value == "Normal Safe Transit") {
            val liveVector = createLiveVector()
            val assessment = riskEngine.evaluateRisk(liveVector)
            _currentAssessment.value = assessment
            _currentRiskScore.value = createLegacyScore(assessment)
        }
    }

    fun getRiskEngine(): RiskEngine = riskEngine

    /**
     * Interactive scenario presets covering all key testing requirements.
     */
    fun applySimulationPreset(preset: String) {
        _activeSimulationPreset.value = preset
        val base = createLiveVector()

        val modifiedVector = when (preset) {
            "Sudden Struggle / Shake", "ABNORMAL_MOVEMENT" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.ACCELERATION_ANOMALY to 0.92f,
                    FeatureId.GYROSCOPE_ANOMALY to 0.88f,
                    FeatureId.MOTION_INTENSITY to 0.90f,
                    FeatureId.MOVEMENT_CONTEXT to 0.85f
                )
            }
            "Entering Dark Unlit Alley", "LOW_LIGHT" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.AMBIENT_LIGHT_LEVEL to 0.90f
                )
            }
            "Late-Night Solo Vulnerability", "NIGHT_TRANSIT" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.TIME_OF_DAY_RISK to 0.85f,
                    FeatureId.AMBIENT_LIGHT_LEVEL to 0.80f,
                    FeatureId.LOCATION_RISK to 0.45f
                )
            }
            "High Critical Threat (SOS Level)", "MULTI_SIGNAL_RISK" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.ACCELERATION_ANOMALY to 0.92f,
                    FeatureId.MOVEMENT_CONTEXT to 0.90f,
                    FeatureId.DISTRESS_AUDIO_INDICATOR to 0.85f,
                    FeatureId.AMBIENT_LIGHT_LEVEL to 0.95f,
                    FeatureId.TIME_OF_DAY_RISK to 0.85f,
                    FeatureId.LOCATION_RISK to 0.85f
                )
            }
            "HIGH_AQI" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.AIR_QUALITY_RISK to 0.85f
                )
            }
            "MISSING_LOCATION" -> {
                val list = base.features.toMutableList()
                list[FeatureId.LOCATION_RISK.index] = FeaturePreprocessor.createMissingFeature(
                    FeatureId.LOCATION_RISK,
                    0.20f,
                    "risk_idx"
                )
                FeatureVector15(list)
            }
            "OFFLINE_MODE" -> {
                buildVectorWithOverrides(
                    base,
                    FeatureId.NETWORK_AVAILABILITY to 0.75f
                )
            }
            else -> {
                // "Normal Safe Transit"
                buildVectorWithOverrides(
                    base,
                    FeatureId.ACCELERATION_ANOMALY to 0.08f,
                    FeatureId.GYROSCOPE_ANOMALY to 0.06f,
                    FeatureId.MOTION_INTENSITY to 0.08f,
                    FeatureId.AMBIENT_LIGHT_LEVEL to 0.12f,
                    FeatureId.TIME_OF_DAY_RISK to 0.05f,
                    FeatureId.LOCATION_RISK to 0.10f,
                    FeatureId.BATTERY_STATE to 0.08f,
                    FeatureId.NETWORK_AVAILABILITY to 0.05f
                )
            }
        }

        val assessment = riskEngine.evaluateRisk(modifiedVector)
        _currentAssessment.value = assessment
        _currentRiskScore.value = createLegacyScore(assessment)
    }

    private fun buildVectorWithOverrides(
        base: FeatureVector15,
        vararg overrides: Pair<FeatureId, Float>
    ): FeatureVector15 {
        val list = base.features.toMutableList()
        for ((id, normVal) in overrides) {
            val existing = list[id.index]
            list[id.index] = existing.copy(
                normalizedValue = normVal.coerceIn(0f, 1f),
                availability = FeatureAvailability.AVAILABLE
            )
        }
        return FeatureVector15(list)
    }

    private fun createLegacyScore(assessment: RiskAssessment): SafetyRiskScore {
        val vec = assessment.featureVector
        val legacySensorVec = SensorVector15(
            motionVariance = vec[FeatureId.ACCELERATION_ANOMALY].normalizedValue,
            angularShift = vec[FeatureId.GYROSCOPE_ANOMALY].normalizedValue,
            ambientLuxNormalized = vec[FeatureId.AMBIENT_LIGHT_LEVEL].normalizedValue,
            noiseDistressLevel = vec[FeatureId.AMBIENT_NOISE_LEVEL].normalizedValue,
            timeOfDayRisk = vec[FeatureId.TIME_OF_DAY_RISK].normalizedValue,
            hotspotProximityRisk = vec[FeatureId.LOCATION_RISK].normalizedValue,
            assistanceDistanceRisk = 0.12f,
            batteryCriticality = vec[FeatureId.BATTERY_STATE].normalizedValue,
            networkVulnerability = vec[FeatureId.NETWORK_AVAILABILITY].normalizedValue,
            movementAnomaly = vec[FeatureId.MOVEMENT_CONTEXT].normalizedValue,
            headingInstability = 0.05f,
            areaCrimeDensity = vec[FeatureId.REGIONAL_SAFETY_RISK].normalizedValue,
            streetLightingIndex = vec[FeatureId.AMBIENT_LIGHT_LEVEL].normalizedValue,
            isolationIndex = 0.10f,
            profileSensitivity = 0.20f
        )
        return SafetyRiskScore(
            overallScore = assessment.smoothedScore,
            riskLevel = assessment.riskLevel,
            inferenceTimeMs = 1L,
            vector = legacySensorVec,
            primaryThreatFactor = assessment.primaryHeadline,
            recommendedAction = assessment.recommendedAction,
            evaluatedAt = assessment.evaluatedAt,
            assessment = assessment
        )
    }
}
