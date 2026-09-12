package com.example.domain

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ShakeDetector(
    private val context: Context,
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var isEnabled: Boolean = true
    var sensitivityLevel: String = "Medium" // "Low", "Medium", "High"
    var requiredShakeCount: Int = 3
    var isTestMode: Boolean = false
    var onTestShakeFeedback: ((shakeCount: Int, maxForce: Float) -> Unit)? = null

    private var lastShakeTimestamp: Long = 0L
    private var shakeCount: Int = 0
    private var lastMovementTimestamp: Long = 0L

    companion object {
        private const val SHAKE_WINDOW_MS = 1500L
        private const val COOLDOWN_MS = 3500L
    }

    private fun getThreshold(): Float {
        return when (sensitivityLevel) {
            "High" -> 11.5f
            "Low" -> 18.5f
            else -> 14.0f // Medium
        }
    }

    fun start() {
        if (accelerometer != null && isEnabled) {
            sensorManager?.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        shakeCount = 0
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !isEnabled) return

        val now = System.currentTimeMillis()
        if (now - lastShakeTimestamp < COOLDOWN_MS) {
            return
        }

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Compute total g-force magnitude minus standard gravity (approx 9.81)
        val acceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat() - SensorManager.GRAVITY_EARTH
        val threshold = getThreshold()

        if (acceleration > threshold) {
            if (now - lastMovementTimestamp > SHAKE_WINDOW_MS) {
                shakeCount = 0
            }

            lastMovementTimestamp = now
            shakeCount++

            if (isTestMode) {
                onTestShakeFeedback?.invoke(shakeCount, acceleration)
            }

            if (shakeCount >= requiredShakeCount) {
                lastShakeTimestamp = now
                shakeCount = 0
                onShakeDetected()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
