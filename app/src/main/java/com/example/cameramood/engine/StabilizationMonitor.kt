package com.example.cameramood.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class StabilityTelemetry(
    val shakeMagnitude: Float = 0f, // Combined angular + linear shake score (lower = steadier)
    val isSteady: Boolean = true,
    val hasHardwareSensor: Boolean = false
)

/**
 * Real hardware Gyroscope + Accelerometer stabilization telemetry & Smart Steady-Moment guard.
 * Zero simulated values and zero extra Android permissions needed.
 */
class StabilizationMonitor(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val linearAccelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val fallbackAccel: Sensor? = if (linearAccelSensor == null) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } else null

    private var lastGyroMag = 0f
    private var lastAccelMag = 0f
    private var prevGravity = floatArrayOf(0f, 0f, 0f)
    private var running = false

    private val _telemetry = MutableStateFlow(
        StabilityTelemetry(
            shakeMagnitude = 0f,
            isSteady = true,
            hasHardwareSensor = gyroSensor != null || linearAccelSensor != null || fallbackAccel != null
        )
    )
    val telemetry: StateFlow<StabilityTelemetry> = _telemetry.asStateFlow()

    fun start() {
        if (running) return
        running = true
        gyroSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        linearAccelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        if (linearAccelSensor == null) {
            fallbackAccel?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
    }

    fun stop() {
        if (!running) return
        running = false
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                val wx = event.values[0]
                val wy = event.values[1]
                val wz = event.values[2]
                val mag = sqrt(wx * wx + wy * wy + wz * wz) // rad/s
                lastGyroMag = lastGyroMag * 0.55f + mag * 0.45f
            }

            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val mag = sqrt(ax * ax + ay * ay + az * az) // m/s^2
                lastAccelMag = lastAccelMag * 0.55f + mag * 0.45f
            }

            Sensor.TYPE_ACCELEROMETER -> {
                // Simple high-pass filter isolates hand-shake from gravity
                val alpha = 0.8f
                prevGravity[0] = alpha * prevGravity[0] + (1f - alpha) * event.values[0]
                prevGravity[1] = alpha * prevGravity[1] + (1f - alpha) * event.values[1]
                prevGravity[2] = alpha * prevGravity[2] + (1f - alpha) * event.values[2]
                val lx = abs(event.values[0] - prevGravity[0])
                val ly = abs(event.values[1] - prevGravity[1])
                val lz = abs(event.values[2] - prevGravity[2])
                val mag = sqrt(lx * lx + ly * ly + lz * lz)
                lastAccelMag = lastAccelMag * 0.55f + mag * 0.45f
            }
        }

        val combined = lastGyroMag * 1.4f + lastAccelMag * 0.65f
        val steady = combined < 0.24f
        _telemetry.value = StabilityTelemetry(
            shakeMagnitude = combined,
            isSteady = steady,
            hasHardwareSensor = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /**
     * Waits briefly for a natural micro-steady moment right as the user presses the shutter,
     * reducing motion blur just like flagship camera "Lucky Shot" anti-shake capture.
     */
    suspend fun waitForSteadyMoment(maxWaitMs: Long = 520L) {
        if (!_telemetry.value.hasHardwareSensor || _telemetry.value.isSteady) return
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            if (_telemetry.value.isSteady) return
            delay(35)
        }
    }
}
