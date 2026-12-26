package com.visentastudio.fichat.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs

data class SensorData(
    val compassHeading: Float,
    val pressureHpa: Float,
    val altitudeMeters: Int
)

class OutdoorSensorManager(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun getSensorDataFlow(): Flow<SensorData> = callbackFlow {
        val rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val pressureSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)
        val useRotationVector = rotationVectorSensor != null

        var hasHeading = false
        var filteredHeading = 0f
        var filteredPressure = 1013.25f
        var hasPressure = false
        var currentAltitude = 0

        var hasEmitted = false
        var lastEmitMs = 0L
        var lastEmittedHeading = 0f
        var lastEmittedPressure = 1013.25f
        var lastEmittedAltitude = 0

        val rotationMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        fun updateHeading(rawAzimuthDeg: Float) {
            val normalized = normalizeDegrees(rawAzimuthDeg)
            if (!hasHeading) {
                filteredHeading = normalized
                hasHeading = true
            } else {
                val delta = shortestAngleDelta(filteredHeading, normalized)
                filteredHeading = normalizeDegrees(filteredHeading + HEADING_ALPHA * delta)
            }
        }

        fun maybeEmit() {
            val now = SystemClock.elapsedRealtime()
            if (hasEmitted && (now - lastEmitMs) < MIN_EMIT_INTERVAL_MS) return

            val headingChanged = !hasEmitted ||
                abs(shortestAngleDelta(lastEmittedHeading, filteredHeading)) >= HEADING_DEADBAND_DEG
            val pressureChanged = !hasEmitted ||
                abs(lastEmittedPressure - filteredPressure) >= PRESSURE_DEADBAND_HPA
            val altitudeChanged = !hasEmitted || lastEmittedAltitude != currentAltitude

            if (!headingChanged && !pressureChanged && !altitudeChanged) return

            lastEmitMs = now
            lastEmittedHeading = filteredHeading
            lastEmittedPressure = filteredPressure
            lastEmittedAltitude = currentAltitude
            hasEmitted = true

            trySend(
                SensorData(
                    compassHeading = filteredHeading,
                    pressureHpa = filteredPressure,
                    altitudeMeters = currentAltitude
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return

                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        updateHeading(azimuthDeg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (!useRotationVector) {
                            if (!hasGravity) {
                                System.arraycopy(event.values, 0, gravity, 0, 3)
                                hasGravity = true
                            } else {
                                for (i in 0..2) {
                                    gravity[i] += FALLBACK_ALPHA * (event.values[i] - gravity[i])
                                }
                            }
                            if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientation)
                                val azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                                updateHeading(azimuthDeg)
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (!useRotationVector) {
                            if (!hasGeomagnetic) {
                                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                                hasGeomagnetic = true
                            } else {
                                for (i in 0..2) {
                                    geomagnetic[i] += FALLBACK_ALPHA * (event.values[i] - geomagnetic[i])
                                }
                            }
                            if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientation)
                                val azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                                updateHeading(azimuthDeg)
                            }
                        }
                    }
                    Sensor.TYPE_PRESSURE -> {
                        val rawPressure = event.values[0]
                        if (!hasPressure) {
                            filteredPressure = rawPressure
                            hasPressure = true
                        } else {
                            filteredPressure += PRESSURE_ALPHA * (rawPressure - filteredPressure)
                        }
                        val altitude = SensorManager.getAltitude(
                            SensorManager.PRESSURE_STANDARD_ATMOSPHERE,
                            filteredPressure
                        ).toInt()
                        if (altitude in -500..9000) {
                            currentAltitude = altitude
                        }
                    }
                }

                maybeEmit()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (useRotationVector) {
            sensorManager?.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            accelSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }
            magSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }
        }
        pressureSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }

        awaitClose {
            sensorManager?.unregisterListener(listener)
        }
    }

    private companion object {
        const val HEADING_ALPHA = 0.15f
        const val FALLBACK_ALPHA = 0.12f
        const val PRESSURE_ALPHA = 0.2f
        const val HEADING_DEADBAND_DEG = 1.5f
        const val PRESSURE_DEADBAND_HPA = 0.3f
        const val MIN_EMIT_INTERVAL_MS = 250L

        fun normalizeDegrees(deg: Float): Float {
            val mod = deg % 360f
            return if (mod < 0f) mod + 360f else mod
        }

        fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
            var delta = (toDeg - fromDeg) % 360f
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            return delta
        }
    }
}
