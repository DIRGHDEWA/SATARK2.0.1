package com.example.domain

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import com.example.data.model.RiskLevel
import com.example.data.model.SafetyRiskScore
import com.example.data.model.SensorVector15
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.sqrt

class SensorFusionManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val riskEngine = RiskEngine()

    // Live state flows
    private val _currentRiskScore = MutableStateFlow<SafetyRiskScore>(
        riskEngine.evaluateRisk(createDefaultVector())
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
    private var motionVarianceValue = 0.08f
    private var ambientLuxValue = 250f // standard room/street lighting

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
                val delta = sqrt((x - lastAccX) * (x - lastAccX) + (y - lastAccY) * (y - lastAccY) + (z - lastAccZ) * (z - lastAccZ))
                lastAccX = x
                lastAccY = y
                lastAccZ = z
                motionVarianceValue = (delta / 20.0f).coerceIn(0.05f, 0.95f)
                reevaluate()
            }
            Sensor.TYPE_LIGHT -> {
                ambientLuxValue = event.values[0]
                reevaluate()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun getBatteryLevel(): Float {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 80
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
        return if (scale > 0) (level.toFloat() / scale.toFloat()) else 0.80f
    }

    private fun getTimeRisk(): Float {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 23..24, in 0..4 -> 0.88f
            in 20..22 -> 0.60f
            in 5..6 -> 0.35f
            else -> 0.10f
        }
    }

    private fun createDefaultVector(): SensorVector15 {
        val battery = getBatteryLevel()
        val batteryCrit = if (battery < 0.20f) 0.85f else 0.15f
        val invertedLux = (1.0f - (ambientLuxValue / 500f)).coerceIn(0.05f, 0.95f)

        return SensorVector15(
            motionVariance = motionVarianceValue,
            angularShift = 0.08f,
            ambientLuxNormalized = invertedLux,
            noiseDistressLevel = 0.12f,
            timeOfDayRisk = getTimeRisk(),
            hotspotProximityRisk = 0.10f,
            assistanceDistanceRisk = 0.12f,
            batteryCriticality = batteryCrit,
            networkVulnerability = 0.05f,
            movementAnomaly = 0.05f,
            headingInstability = 0.04f,
            areaCrimeDensity = 0.12f,
            streetLightingIndex = 0.15f,
            isolationIndex = 0.10f,
            profileSensitivity = 0.20f
        )
    }

    fun reevaluate() {
        val vector = createDefaultVector()
        _currentRiskScore.value = riskEngine.evaluateRisk(vector)
    }

    /**
     * Simulation triggers for live presentation and testing as described in the SATARK synopsis.
     */
    fun applySimulationPreset(preset: String) {
        _activeSimulationPreset.value = preset
        val base = createDefaultVector()
        val simulatedVector = when (preset) {
            "Sudden Struggle / Shake" -> base.copy(
                motionVariance = 0.92f,
                angularShift = 0.88f,
                movementAnomaly = 0.95f,
                noiseDistressLevel = 0.78f,
                headingInstability = 0.85f
            )
            "Entering Dark Unlit Alley" -> base.copy(
                ambientLuxNormalized = 0.95f,
                streetLightingIndex = 0.92f,
                isolationIndex = 0.85f,
                hotspotProximityRisk = 0.75f,
                assistanceDistanceRisk = 0.70f
            )
            "Late-Night Solo Vulnerability" -> base.copy(
                timeOfDayRisk = 0.92f,
                isolationIndex = 0.80f,
                batteryCriticality = 0.85f,
                hotspotProximityRisk = 0.65f,
                streetLightingIndex = 0.70f
            )
            "High Critical Threat (SOS Level)" -> base.copy(
                motionVariance = 0.95f,
                movementAnomaly = 0.98f,
                noiseDistressLevel = 0.90f,
                ambientLuxNormalized = 0.90f,
                hotspotProximityRisk = 0.95f,
                assistanceDistanceRisk = 0.88f,
                isolationIndex = 0.92f
            )
            else -> {
                // "Normal Safe Transit"
                base.copy(
                    motionVariance = 0.08f,
                    angularShift = 0.06f,
                    ambientLuxNormalized = 0.20f,
                    noiseDistressLevel = 0.10f,
                    hotspotProximityRisk = 0.10f,
                    assistanceDistanceRisk = 0.15f,
                    isolationIndex = 0.10f
                )
            }
        }
        _currentRiskScore.value = riskEngine.evaluateRisk(simulatedVector)
    }
}
