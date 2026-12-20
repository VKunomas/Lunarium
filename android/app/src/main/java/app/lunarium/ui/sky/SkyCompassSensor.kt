package app.lunarium.ui.sky

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.SkyDomeMath
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

@Immutable
data class SkyCompassHeading(val azDeg: Double, val altDeg: Double, val rawAltDeg: Double = altDeg)

private const val COMPASS_SAMPLING_PERIOD_US = 10_000
private const val FALLBACK_INPUT_ALPHA = 0.35f
private const val MIN_VECTOR_ALPHA = 0.24f
private const val MAX_VECTOR_ALPHA = 0.72f
private const val FAST_TURN_DELTA = 0.14f
private const val HEADING_CHANGE_EPS_DEG = 0.02

fun isSkyCompassAvailable(context: Context): Boolean {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    if (sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null) return true
    return sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
        sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
}

@Composable
fun rememberSkyCompassHeading(
    enabled: Boolean,
    latDeg: Double,
    lonDeg: Double,
): SkyCompassHeading? {
    val context = LocalContext.current
    var heading by remember { mutableStateOf<SkyCompassHeading?>(null) }

    DisposableEffect(context, enabled, latDeg, lonDeg) {
        if (!enabled) {
            heading = null
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm == null) {
            heading = null
            return@DisposableEffect onDispose {}
        }
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = if (rotSensor == null) sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val magSensor = if (rotSensor == null) sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) else null
        if (rotSensor == null && (accelSensor == null || magSensor == null)) {
            heading = null
            return@DisposableEffect onDispose {}
        }

        val declinationDeg = runCatching {
            GeomagneticField(latDeg.toFloat(), lonDeg.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble()
        }.getOrDefault(0.0)

        val listener = object : SensorEventListener {
            private val rawR = FloatArray(9)
            private val remappedR = FloatArray(9)
            private val accel = FloatArray(3)
            private val mag = FloatArray(3)
            private var hasAccel = false
            private var hasMag = false
            private var hasSmooth = false
            private var smoothE = 0f
            private var smoothN = 1f
            private var smoothU = 0f

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        if (event.values.size < 3) return
                        SensorManager.getRotationMatrixFromVector(rawR, event.values)
                        processRotationMatrix()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size < 3) return
                        lowPassVec(event.values, accel, hasAccel)
                        hasAccel = true
                        if (hasMag && SensorManager.getRotationMatrix(rawR, null, accel, mag)) {
                            processRotationMatrix()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size < 3) return
                        lowPassVec(event.values, mag, hasMag)
                        hasMag = true
                        if (hasAccel && SensorManager.getRotationMatrix(rawR, null, accel, mag)) {
                            processRotationMatrix()
                        }
                    }
                }
            }

            private fun processRotationMatrix() {
                remapForDisplay(context, rawR, remappedR)
                val targetE = -remappedR[2]
                val targetN = -remappedR[5]
                val targetU = -remappedR[8]
                if (!hasSmooth) {
                    smoothE = targetE; smoothN = targetN; smoothU = targetU; hasSmooth = true
                } else {
                    val deltaMag = sqrt(
                        (targetE - smoothE) * (targetE - smoothE) +
                            (targetN - smoothN) * (targetN - smoothN) +
                            (targetU - smoothU) * (targetU - smoothU),
                    )
                    val speedFrac = (deltaMag / FAST_TURN_DELTA).coerceIn(0f, 1f)
                    val alpha = MIN_VECTOR_ALPHA + (MAX_VECTOR_ALPHA - MIN_VECTOR_ALPHA) * speedFrac
                    smoothE += alpha * (targetE - smoothE)
                    smoothN += alpha * (targetN - smoothN)
                    smoothU += alpha * (targetU - smoothU)
                }
                val norm = sqrt(smoothE * smoothE + smoothN * smoothN + smoothU * smoothU).coerceAtLeast(1e-5f)
                val e = smoothE / norm; val n = smoothN / norm; val u = smoothU / norm

                // Fallback to screen vertical axis when camera looks nearly straight up/down (gimbal lock)
                val horizNorm = hypot(e, n)
                val (azE, azN) = if (horizNorm > 0.08f) {
                    e to n
                } else if (u >= 0f) {
                    -remappedR[1] to -remappedR[4]
                } else {
                    remappedR[1] to remappedR[4]
                }
                val azMagDeg = atan2(azE.toDouble(), azN.toDouble()) * 180.0 / PI
                val azTrue = LunarDistanceAndEvents.normalizeDeg(azMagDeg + declinationDeg)
                val rawAltDeg = asin(u.toDouble().coerceIn(-1.0, 1.0)) * 180.0 / PI
                val altDeg = SkyDomeMath.clampCompassSensorAlt(rawAltDeg)

                val prev = heading
                if (prev == null ||
                    abs(SkyDomeMath.shortestAngleDeltaDeg(prev.azDeg, azTrue)) >= HEADING_CHANGE_EPS_DEG ||
                    abs(altDeg - prev.altDeg) >= HEADING_CHANGE_EPS_DEG ||
                    abs(rawAltDeg - prev.rawAltDeg) >= HEADING_CHANGE_EPS_DEG
                ) {
                    heading = SkyCompassHeading(azTrue, altDeg, rawAltDeg)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val ok = runCatching {
            if (rotSensor != null) {
                sm.registerListener(listener, rotSensor, COMPASS_SAMPLING_PERIOD_US)
            } else {
                val aOk = sm.registerListener(listener, accelSensor, COMPASS_SAMPLING_PERIOD_US)
                val mOk = sm.registerListener(listener, magSensor, COMPASS_SAMPLING_PERIOD_US)
                aOk && mOk
            }
        }.getOrDefault(false)
        if (!ok) heading = null

        onDispose { runCatching { sm.unregisterListener(listener) } }
    }

    return if (enabled) heading else null
}

private fun lowPassVec(src: FloatArray, dst: FloatArray, initialized: Boolean) {
    if (!initialized) {
        dst[0] = src[0]; dst[1] = src[1]; dst[2] = src[2]
    } else {
        dst[0] += FALLBACK_INPUT_ALPHA * (src[0] - dst[0])
        dst[1] += FALLBACK_INPUT_ALPHA * (src[1] - dst[1])
        dst[2] += FALLBACK_INPUT_ALPHA * (src[2] - dst[2])
    }
}

private fun remapForDisplay(context: Context, src: FloatArray, dst: FloatArray) {
    when (currentDisplayRotation(context)) {
        Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(src, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, dst)
        Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(src, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, dst)
        Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(src, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, dst)
        else -> src.copyInto(dst)
    }
}

private fun currentDisplayRotation(context: Context): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull() ?: Surface.ROTATION_0
    } else {
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }

@Composable
fun SkyCompassNeedleIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * 0.44f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(color.copy(alpha = 0.72f), r, c, style = Stroke(width = 1.2.dp.toPx()))
        val tipN = Offset(c.x + r * 0.42f, c.y - r * 0.42f); val tipS = Offset(c.x - r * 0.42f, c.y + r * 0.42f)
        val sideL = Offset(c.x - r * 0.16f, c.y - r * 0.16f); val sideR = Offset(c.x + r * 0.16f, c.y + r * 0.16f)
        val needle = Path().apply { moveTo(tipN.x, tipN.y); lineTo(sideL.x, sideL.y); lineTo(tipS.x, tipS.y); lineTo(sideR.x, sideR.y); close() }
        drawPath(needle, color)
    }
}

@Composable
fun SkyOrientationHud(viewAzDeg: Double, viewAltDeg: Double, isRu: Boolean) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    val compassLayouts = remember(isRu, density) {
        val st = TextStyle(color = Color(0xFFD0D8E8), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        SkyDomeMath.compassCardinals().map { (en, ru, az) -> az to textMeasurer.measure(if (isRu) ru else en, st) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier.clip(CircleShape).background(Color(0x88070B16))
                .border(0.75.dp, LunariumColors.Border, CircleShape).padding(horizontal = 11.dp, vertical = 4.dp),
        ) {
            Text(SkyDomeMath.formatCompassHeading(viewAzDeg, viewAltDeg, isRu), color = LunariumColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Canvas(
            modifier = Modifier.widthIn(min = 210.dp, max = 250.dp).height(24.dp).clip(CircleShape)
                .background(Color(0x78070B16)).border(0.75.dp, LunariumColors.Border.copy(alpha = 0.7f), CircleShape),
        ) {
            val cx = size.width * 0.5f; val cy = size.height * 0.5f; val halfSpanDeg = 76.0
            val pxPerDeg = (size.width * 0.5f / halfSpanDeg).toFloat()
            for (step in 0 until 24) {
                val az = step * 15.0
                val delta = ((az - viewAzDeg + 540.0) % 360.0) - 180.0
                if (abs(delta) > halfSpanDeg) continue
                val x = cx + delta.toFloat() * pxPerDeg
                val fade = (1f - (abs(delta) / halfSpanDeg).toFloat().let { it * it }).coerceIn(0f, 1f)
                val major = step % 3 == 0
                drawLine(Color(0xFFD0D8E8).copy(alpha = (if (major) 0.45f else 0.22f) * fade), Offset(x, size.height - (if (major) 5f else 3.5f) * density), Offset(x, size.height), 1.dp.toPx())
            }
            for ((az, layout) in compassLayouts) {
                val delta = ((az - viewAzDeg + 540.0) % 360.0) - 180.0
                if (abs(delta) > halfSpanDeg - 8.0) continue
                val x = cx + delta.toFloat() * pxPerDeg
                val fade = (1f - (abs(delta) / (halfSpanDeg - 6.0)).toFloat().let { it * it }).coerceIn(0f, 1f)
                drawText(layout, alpha = 0.9f * fade, topLeft = Offset(x - layout.size.width * 0.5f, cy - layout.size.height * 0.52f))
            }
            drawLine(LunariumColors.AccentGold, Offset(cx, 0f), Offset(cx, 5.5.dp.toPx()), 1.8.dp.toPx(), StrokeCap.Round)
            drawCircle(LunariumColors.AccentGold, 1.8.dp.toPx(), Offset(cx, size.height - 2.dp.toPx()))
        }
    }
}
