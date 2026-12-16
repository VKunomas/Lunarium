package app.lunarium.ui.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import app.lunarium.R
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class EarthOrbitPose(
    val offsetXFrac: Float,
    val offsetYFrac: Float,
    val depthZ: Float,
    val scale: Float,
    val spinLonDeg: Double,
    val inFront: Boolean,
    val visible: Boolean = true,
    val alpha: Float = 1f,
    val moonBaryX: Float = 0f,
    val moonBaryY: Float = 0f,
)

const val EARTH_SYNODIC_MONTH_DAYS = 29.530588
private const val EARTH_VISIBLE_ARC = 0.76
private const val EARTH_REST_U0 = 0.54

private fun positiveMod(value: Double, modulus: Double): Double =
    ((value % modulus) + modulus) % modulus

fun oppositeEarthPhase(moonPhase: Double): Double =
    positiveMod(moonPhase + 0.5, 1.0)

fun oppositeEarthIllum(moonIllum: Double): Double =
    (1.0 - moonIllum).coerceIn(0.0, 1.0)

fun computeEarthOrbitPose(scrubOffsetDays: Double, moonPhase: Double, idleSec: Float): EarthOrbitPose {
    val u = positiveMod(EARTH_REST_U0 + scrubOffsetDays / EARTH_SYNODIC_MONTH_DAYS, 1.0)
    val phaseMod = positiveMod(moonPhase, 1.0)
    val spinLonDeg = positiveMod(-20.0 + phaseMod * 12.0 + scrubOffsetDays * 18.0 + idleSec * 1.6, 360.0)
    if (u > EARTH_VISIBLE_ARC) {
        return EarthOrbitPose(
            offsetXFrac = if (u < 0.88) 0.66f else -0.66f,
            offsetYFrac = -0.16f,
            depthZ = -1f,
            scale = 0.88f,
            spinLonDeg = spinLonDeg,
            inFront = false,
            visible = false,
            alpha = 0f,
            moonBaryX = 0f,
            moonBaryY = 0f,
        )
    }
    val p = (u / EARTH_VISIBLE_ARC).coerceIn(0.0, 1.0)
    val sweep = p - 0.08 * sin(2.0 * PI * p)
    val x = (-0.64 + 1.28 * sweep).toFloat()
    val arcSin = sin(PI * p)
    val y = (-0.16 - 0.10 * arcSin + 0.06 * (2.0 * p - 1.0)).toFloat()
    val depthZ = arcSin.toFloat()
    val scale = (0.88 + 0.16 * arcSin).toFloat().coerceIn(0.88f, 1.04f)
    val alpha = (smoothstep(0.0, 0.10, p) * smoothstep(0.0, 0.10, 1.0 - p)).toFloat()
    val baryX = (sin(2.0 * PI * p) * arcSin).toFloat()
    val baryY = (arcSin * arcSin).toFloat()
    return EarthOrbitPose(
        offsetXFrac = x,
        offsetYFrac = y,
        depthZ = depthZ,
        scale = scale,
        spinLonDeg = spinLonDeg,
        inFront = false,
        visible = true,
        alpha = alpha,
        moonBaryX = baryX,
        moonBaryY = baryY,
    )
}

private class EarthTextureSet(val width: Int, val height: Int, val day: IntArray, val night: IntArray)

private class EarthSphereLut(
    val sizePx: Int,
    val nx: FloatArray,
    val ny: FloatArray,
    val nz: FloatArray,
    val lat: FloatArray,
    val baseLon: FloatArray,
    val edgeAlpha: FloatArray,
    val valid: BooleanArray,
)

private object NasaEarthCache {
    private const val AXIAL_TILT_RAD = 23.4 * PI / 180.0
    private val lock = Any()
    private var textures: EarthTextureSet? = null
    private val lutCache = HashMap<Int, EarthSphereLut>(4)

    fun textures(context: Context): EarthTextureSet {
        synchronized(lock) { textures?.let { return it } }
        val appCtx = context.applicationContext
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val dayBmp = BitmapFactory.decodeResource(appCtx.resources, R.drawable.earth_day, opts)
            ?: error("Missing R.drawable.earth_day")
        val nightBmp = BitmapFactory.decodeResource(appCtx.resources, R.drawable.earth_night, opts)
            ?: error("Missing R.drawable.earth_night")
        val w = dayBmp.width
        val h = dayBmp.height
        val dayPx = IntArray(w * h).also { dayBmp.getPixels(it, 0, w, 0, 0, w, h) }
        val nightSrc = if (nightBmp.width == w && nightBmp.height == h) nightBmp else Bitmap.createScaledBitmap(nightBmp, w, h, true)
        val nightPx = IntArray(w * h).also { nightSrc.getPixels(it, 0, w, 0, 0, w, h) }
        if (nightSrc !== nightBmp) nightSrc.recycle()
        dayBmp.recycle()
        nightBmp.recycle()
        val created = EarthTextureSet(w, h, dayPx, nightPx)
        synchronized(lock) {
            textures?.let { return it }
            textures = created
            return created
        }
    }

    fun sphereLut(sizePx: Int): EarthSphereLut {
        synchronized(lock) { lutCache[sizePx]?.let { return it } }
        val n = sizePx * sizePx
        val nxA = FloatArray(n); val nyA = FloatArray(n); val nzA = FloatArray(n)
        val latA = FloatArray(n); val lonA = FloatArray(n); val edgeA = FloatArray(n)
        val validA = BooleanArray(n)
        val c = (sizePx - 1) * 0.5
        val radius = sizePx * 0.455
        val cosTilt = cos(AXIAL_TILT_RAD); val sinTilt = sin(AXIAL_TILT_RAD)
        for (py in 0 until sizePx) {
            val ny = (py - c) / radius
            val row = py * sizePx
            for (px in 0 until sizePx) {
                val nx = (px - c) / radius
                val rr = nx * nx + ny * ny
                if (rr >= 1.0) continue
                val i = row + px
                val nz = sqrt(max(0.0, 1.0 - rr))
                val tx = nx * cosTilt - ny * sinTilt
                val ty = nx * sinTilt + ny * cosTilt
                validA[i] = true
                nxA[i] = nx.toFloat(); nyA[i] = ny.toFloat(); nzA[i] = nz.toFloat()
                latA[i] = asin((-ty).coerceIn(-1.0, 1.0)).toFloat()
                lonA[i] = atan2(tx, nz).toFloat()
                val r = sqrt(rr)
                edgeA[i] = if (r > 0.965) ((1.0 - r) / 0.035).coerceIn(0.0, 1.0).toFloat() else 1f
            }
        }
        val lut = EarthSphereLut(sizePx, nxA, nyA, nzA, latA, lonA, edgeA, validA)
        synchronized(lock) {
            lutCache[sizePx]?.let { return it }
            lutCache[sizePx] = lut
            return lut
        }
    }
}

private fun smoothstep(edge0: Double, edge1: Double, x: Double): Double {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)
}

private fun sampleBilinear(pixels: IntArray, w: Int, h: Int, u: Double, v: Double): Int {
    val fx = ((u % 1.0 + 1.0) % 1.0) * w
    val fy = (v.coerceIn(0.0, 0.9999) * (h - 1))
    val x0 = fx.toInt() % w; val x1 = (x0 + 1) % w
    val y0 = fy.toInt().coerceIn(0, h - 1); val y1 = (y0 + 1).coerceAtMost(h - 1)
    val tx = fx - fx.toInt(); val ty = fy - y0
    val c00 = pixels[y0 * w + x0]; val c10 = pixels[y0 * w + x1]
    val c01 = pixels[y1 * w + x0]; val c11 = pixels[y1 * w + x1]
    fun interp(shift: Int): Int {
        val v0 = ((c00 ushr shift) and 0xFF) * (1.0 - tx) + ((c10 ushr shift) and 0xFF) * tx
        val v1 = ((c01 ushr shift) and 0xFF) * (1.0 - tx) + ((c11 ushr shift) and 0xFF) * tx
        return (v0 * (1.0 - ty) + v1 * ty).roundToInt().coerceIn(0, 255)
    }
    return (interp(16) shl 16) or (interp(8) shl 8) or interp(0)
}

fun renderNasaEarthBitmap(
    context: Context,
    sizePx: Int = 160,
    earthPhase: Double,
    spinLonDeg: Double,
    outPixels: IntArray? = null,
): ImageBitmap {
    val tex = NasaEarthCache.textures(context)
    val lut = NasaEarthCache.sphereLut(sizePx)
    val buf = if (outPixels != null && outPixels.size >= sizePx * sizePx) outPixels else IntArray(sizePx * sizePx)
    val phaseRad = earthPhase * 2.0 * PI
    val rawLx = sin(phaseRad); val rawLy = -0.16; val rawLz = -cos(phaseRad)
    val lLen = sqrt(rawLx * rawLx + rawLy * rawLy + rawLz * rawLz)
    val lx = rawLx / lLen; val ly = rawLy / lLen; val lz = rawLz / lLen
    val hx = lx; val hy = ly; val hz = lz + 1.0
    val hLen = sqrt(hx * hx + hy * hy + hz * hz).coerceAtLeast(1e-6)
    val nhx = hx / hLen; val nhy = hy / hLen; val nhz = hz / hLen
    val spinRad = spinLonDeg * (PI / 180.0)
    val invTwoPi = 1.0 / (2.0 * PI)
    val invPi = 1.0 / PI

    for (i in 0 until sizePx * sizePx) {
        if (!lut.valid[i]) { buf[i] = 0; continue }
        val nx = lut.nx[i].toDouble(); val ny = lut.ny[i].toDouble(); val nz = lut.nz[i].toDouble()
        val u = (lut.baseLon[i] - spinRad) * invTwoPi + 0.5
        val v = 0.5 - lut.lat[i] * invPi
        val dayC = sampleBilinear(tex.day, tex.width, tex.height, u, v)
        val nightC = sampleBilinear(tex.night, tex.width, tex.height, u, v)
        val dr = ((dayC ushr 16) and 0xFF).toDouble()
        val dg = ((dayC ushr 8) and 0xFF).toDouble()
        val db = (dayC and 0xFF).toDouble()
        val nr = ((nightC ushr 16) and 0xFF).toDouble()
        val ng = ((nightC ushr 8) and 0xFF).toDouble()

        val ndotl = nx * lx + ny * ly + nz * lz
        val lit = smoothstep(-0.08, 0.14, ndotl)
        val lambert = (0.28 + 0.84 * sqrt(ndotl.coerceAtLeast(0.0))) * (0.80 + 0.20 * nz)
        val isOcean = db > dr + 14.0 && db > dg + 4.0
        val ldr = if (isOcean) (dr * 1.18).coerceAtMost(255.0) else ((dr / 255.0).pow(0.88) * 295.8).coerceAtMost(255.0)
        val ldg = if (isOcean) (dg * 1.32 + 10.0).coerceAtMost(255.0) else ((dg / 255.0).pow(0.88) * 300.9).coerceAtMost(255.0)
        val ldb = if (isOcean) (db * 1.56 + 16.0).coerceAtMost(255.0) else ((db / 255.0).pow(0.88) * 306.0).coerceAtMost(255.0)
        val spec = if (isOcean && ndotl > 0.0) (nx * nhx + ny * nhy + nz * nhz).coerceAtLeast(0.0).pow(16.0) * 68.0 else 0.0

        val city = (max(nr, ng) / 255.0).pow(0.85) * 1.45
        val nightGlow = (1.0 - lit)
        val baseNightR = 4.0 + city * 255.0 * 1.05
        val baseNightG = 8.0 + city * 205.0 * 0.95
        val baseNightB = 18.0 + city * 115.0 * 0.70

        val rim = (1.0 - nz).coerceIn(0.0, 1.0).pow(2.9) * (0.20 + 0.80 * smoothstep(-0.22, 0.45, ndotl))
        val r = (ldr * lambert * lit + spec * lit + baseNightR * nightGlow + rim * 120.0).roundToInt().coerceIn(0, 255)
        val g = (ldg * lambert * lit + spec * 0.98 * lit + baseNightG * nightGlow + rim * 196.0).roundToInt().coerceIn(0, 255)
        val b = (ldb * lambert * lit + spec * 0.96 * lit + baseNightB * nightGlow + rim * 255.0).roundToInt().coerceIn(0, 255)
        val a = (lut.edgeAlpha[i] * 255f).roundToInt().coerceIn(0, 255)
        buf[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    return Bitmap.createBitmap(buf, sizePx, sizePx, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
fun NasaEarthOrb(
    moonPhase: Double,
    spinLonDeg: Double,
    orbSize: Dp,
    modifier: Modifier = Modifier,
    fixedSunLeft: Boolean = false,
) {
    val context = LocalContext.current
    val renderPx = 160
    val earthPhase = if (fixedSunLeft) 0.75 else oppositeEarthPhase(moonPhase)
    val normSpin = positiveMod(spinLonDeg, 360.0)
    val phaseKey = ((earthPhase * 720.0).roundToInt()).coerceIn(0, 720)
    val spinKey = ((normSpin * 1.25).roundToInt()) % 450
    val workPixels = remember { IntArray(renderPx * renderPx) }
    val earthBmp = remember(context, phaseKey, spinKey) {
        renderNasaEarthBitmap(context, renderPx, earthPhase, normSpin, workPixels)
    }

    Box(modifier = modifier.size(orbSize)) {
        Canvas(Modifier.fillMaxSize()) {
            val haloR = size.minDimension * 0.66f
            drawCircle(
                brush = Brush.radialGradient(
                    0.50f to Color(0x5288CCFF),
                    0.78f to Color(0x2060B2FF),
                    1.00f to Color.Transparent,
                    center = center,
                    radius = haloR,
                ),
                radius = haloR,
                center = center,
            )
            drawImage(
                image = earthBmp,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High,
            )
        }
    }
}
