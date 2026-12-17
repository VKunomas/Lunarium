package app.lunarium.ui.sky

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

@Immutable
data class SkyTiltOffset(val x: Float = 0f, val y: Float = 0f)

private const val TILT_FILTER_ALPHA = 0.085f
private const val TILT_RANGE_MS2 = 4.2f
private const val BASELINE_ADAPT_RATE = 0.003f
private const val CHANGE_EPSILON = 0.003f

@Composable
fun rememberSkyGyroTilt(reducedMotion: Boolean): SkyTiltOffset {
    val context = LocalContext.current
    var tilt by remember { mutableStateOf(SkyTiltOffset()) }

    DisposableEffect(context, reducedMotion) {
        if (reducedMotion) {
            tilt = SkyTiltOffset()
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            tilt = SkyTiltOffset()
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            private var hasBase = false
            private var baseX = 0f
            private var baseY = 0f
            private var smoothX = 0f
            private var smoothY = 0f

            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values.getOrNull(0) ?: return
                val rawY = event.values.getOrNull(1) ?: return
                baseX = (if (!hasBase) rawX else baseX + (rawX - baseX) * BASELINE_ADAPT_RATE).coerceIn(-3.5f, 3.5f)
                baseY = (if (!hasBase) rawY else baseY + (rawY - baseY) * BASELINE_ADAPT_RATE).coerceIn(0f, 9.2f)
                hasBase = true
                val targetX = ((rawX - baseX) / TILT_RANGE_MS2).coerceIn(-1f, 1f)
                val targetY = (-(rawY - baseY) / TILT_RANGE_MS2).coerceIn(-1f, 1f)
                smoothX += TILT_FILTER_ALPHA * (targetX - smoothX)
                smoothY += TILT_FILTER_ALPHA * (targetY - smoothY)
                if (abs(smoothX - tilt.x) > CHANGE_EPSILON || abs(smoothY - tilt.y) > CHANGE_EPSILON) {
                    tilt = SkyTiltOffset(smoothX.coerceIn(-1f, 1f), smoothY.coerceIn(-1f, 1f))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }.getOrDefault(false)
        if (!registered) tilt = SkyTiltOffset()
        onDispose { runCatching { sensorManager.unregisterListener(listener) } }
    }

    return if (reducedMotion) SkyTiltOffset() else tilt
}
