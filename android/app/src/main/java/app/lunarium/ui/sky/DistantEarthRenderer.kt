package app.lunarium.ui.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import app.lunarium.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

data class EarthOrbitPose(
    val offsetXFrac: Float, val offsetYFrac: Float, val depthZ: Float, val scale: Float,
    val spinLonDeg: Double, val inFront: Boolean, val visible: Boolean = true,
    val alpha: Float = 1f, val moonBaryX: Float = 0f, val moonBaryY: Float = 0f,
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
        return EarthOrbitPose(if (u < 0.88) 0.66f else -0.66f, -0.16f, -1f, 0.88f, spinLonDeg, false, false, 0f, 0f, 0f)
    }
    val p = (u / EARTH_VISIBLE_ARC).coerceIn(0.0, 1.0)
    val sweep = p - 0.08 * sin(2.0 * PI * p)
    val x = (-0.64 + 1.28 * sweep).toFloat()
    val arcSin = sin(PI * p)
    val y = (-0.16 - 0.10 * arcSin + 0.06 * (2.0 * p - 1.0)).toFloat()
    val scale = (0.88 + 0.16 * arcSin).toFloat().coerceIn(0.88f, 1.04f)
    val alpha = (smoothstep(0.0, 0.10, p) * smoothstep(0.0, 0.10, 1.0 - p)).toFloat()
    return EarthOrbitPose(x, y, arcSin.toFloat(), scale, spinLonDeg, false, true, alpha, (sin(2.0 * PI * p) * arcSin).toFloat(), (arcSin * arcSin).toFloat())
}

private class EarthTextureSet(val width: Int, val height: Int, val day: IntArray, val night: IntArray, val cloudW: Int, val cloudH: Int, val clouds: FloatArray)

private class EarthSphereLut(
    val sizePx: Int, val nx: FloatArray, val ny: FloatArray, val nz: FloatArray,
    val tx: FloatArray, val ty: FloatArray, val edgeAlpha: FloatArray, val valid: BooleanArray,
)

private object NasaEarthCache {
    private const val AXIAL_TILT_RAD = 23.4 * PI / 180.0
    private const val CLOUD_MAP_W = 384
    private const val CLOUD_MAP_H = 192
    private const val SPIN_RING_FRAMES = 60
    private val lock = Any()
    private var textures: EarthTextureSet? = null
    private val lutCache = HashMap<Int, EarthSphereLut>(4)
    private val spinRingCache = HashMap<Long, List<ImageBitmap>>(2)

    fun textures(context: Context): EarthTextureSet {
        synchronized(lock) { textures?.let { return it } }
        val appCtx = context.applicationContext
        val opts = BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val dayBmp = BitmapFactory.decodeResource(appCtx.resources, R.drawable.earth_day, opts) ?: error("Missing R.drawable.earth_day")
        val nightBmp = BitmapFactory.decodeResource(appCtx.resources, R.drawable.earth_night, opts) ?: error("Missing R.drawable.earth_night")
        val w = dayBmp.width; val h = dayBmp.height
        val dayPx = IntArray(w * h).also { dayBmp.getPixels(it, 0, w, 0, 0, w, h) }
        val nightSrc = if (nightBmp.width == w && nightBmp.height == h) nightBmp else Bitmap.createScaledBitmap(nightBmp, w, h, true)
        val nightPx = IntArray(w * h).also { nightSrc.getPixels(it, 0, w, 0, 0, w, h) }
        if (nightSrc !== nightBmp) nightSrc.recycle()
        dayBmp.recycle(); nightBmp.recycle()
        val created = EarthTextureSet(w, h, dayPx, nightPx, CLOUD_MAP_W, CLOUD_MAP_H, bakeCloudMap(CLOUD_MAP_W, CLOUD_MAP_H))
        synchronized(lock) { textures?.let { return it }; textures = created; return created }
    }

    fun sphereLut(sizePx: Int): EarthSphereLut {
        synchronized(lock) { lutCache[sizePx]?.let { return it } }
        val n = sizePx * sizePx
        val nxA = FloatArray(n); val nyA = FloatArray(n); val nzA = FloatArray(n)
        val txA = FloatArray(n); val tyA = FloatArray(n); val edgeA = FloatArray(n); val validA = BooleanArray(n)
        val c = (sizePx - 1) * 0.5; val radius = sizePx * 0.455
        val cosTilt = cos(AXIAL_TILT_RAD); val sinTilt = sin(AXIAL_TILT_RAD)
        for (py in 0 until sizePx) {
            val ny = (py - c) / radius; val row = py * sizePx
            for (px in 0 until sizePx) {
                val nx = (px - c) / radius; val rr = nx * nx + ny * ny
                if (rr >= 1.0) continue
                val i = row + px; val nz = sqrt(max(0.0, 1.0 - rr))
                validA[i] = true; nxA[i] = nx.toFloat(); nyA[i] = ny.toFloat(); nzA[i] = nz.toFloat()
                txA[i] = (nx * cosTilt - ny * sinTilt).toFloat(); tyA[i] = (nx * sinTilt + ny * cosTilt).toFloat()
                val r = sqrt(rr)
                edgeA[i] = if (r > 0.965) ((1.0 - r) / 0.035).coerceIn(0.0, 1.0).toFloat() else 1f
            }
        }
        val lut = EarthSphereLut(sizePx, nxA, nyA, nzA, txA, tyA, edgeA, validA)
        synchronized(lock) { lutCache[sizePx]?.let { return it }; lutCache[sizePx] = lut; return lut }
    }

    fun peekSpinRing(sizePx: Int, phaseKey: Int): List<ImageBitmap>? =
        synchronized(lock) { spinRingCache[(sizePx.toLong() shl 16) or phaseKey.toLong()] }

    fun getOrCreateSpinRing(context: Context, sizePx: Int, earthPhase: Double, phaseKey: Int): List<ImageBitmap> {
        val key = (sizePx.toLong() shl 16) or phaseKey.toLong()
        synchronized(lock) { spinRingCache[key]?.let { return it } }
        val work = IntArray(sizePx * sizePx)
        val ring = List(SPIN_RING_FRAMES) { idx -> renderNasaEarthBitmap(context, sizePx, earthPhase, idx * (360.0 / SPIN_RING_FRAMES), work) }
        synchronized(lock) {
            spinRingCache[key]?.let { return it }
            if (spinRingCache.size >= 2) spinRingCache.clear()
            spinRingCache[key] = ring
            return ring
        }
    }
}

private fun smoothstep(edge0: Double, edge1: Double, x: Double): Double {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)
}

private fun hash3(ix: Int, iy: Int, iz: Int): Double {
    var h = ix * 374761393 + iy * 668265263 + iz * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535.0
}

private fun noise3(x: Double, y: Double, z: Double): Double {
    val ix = floor(x).toInt(); val iy = floor(y).toInt(); val iz = floor(z).toInt()
    val fx = x - ix; val fy = y - iy; val fz = z - iz
    val ux = fx * fx * (3.0 - 2.0 * fx); val uy = fy * fy * (3.0 - 2.0 * fy); val uz = fz * fz * (3.0 - 2.0 * fz)
    val c000 = hash3(ix, iy, iz); val c100 = hash3(ix + 1, iy, iz)
    val c010 = hash3(ix, iy + 1, iz); val c110 = hash3(ix + 1, iy + 1, iz)
    val c001 = hash3(ix, iy, iz + 1); val c101 = hash3(ix + 1, iy, iz + 1)
    val c011 = hash3(ix, iy + 1, iz + 1); val c111 = hash3(ix + 1, iy + 1, iz + 1)
    val x00 = c000 + (c100 - c000) * ux; val x10 = c010 + (c110 - c010) * ux
    val x01 = c001 + (c101 - c001) * ux; val x11 = c011 + (c111 - c011) * ux
    val y0 = x00 + (x10 - x00) * uy; val y1 = x01 + (x11 - x01) * uy
    return y0 + (y1 - y0) * uz
}

private fun cloudFbm(x: Double, y: Double, z: Double): Double =
    noise3(x, y, z) * 0.52 +
        noise3(x * 2.06 + 13.7, y * 2.06 - 7.3, z * 2.06 + 4.1) * 0.27 +
        noise3(x * 4.18 - 5.2, y * 4.18 + 11.4, z * 4.18 - 8.6) * 0.14 +
        noise3(x * 8.35 + 3.9, y * 8.35 - 4.7, z * 8.35 + 9.2) * 0.07

private fun sampleEarthClouds(ex: Double, ey: Double, ez: Double): Double {
    val sx = ex * 2.35; val sy = ey * 3.70; val sz = ez * 2.35
    val wx = noise3(sx * 1.15 + 4.2, sy * 1.15 - 1.8, sz * 1.15 + 6.4) * 0.65 + noise3(sx * 2.30 - 3.1, sy * 2.30 + 5.7, sz * 2.30 - 2.4) * 0.35 - 0.50
    val wy = noise3(sx * 1.15 - 7.5, sy * 1.15 + 3.9, sz * 1.15 - 4.8) * 0.65 + noise3(sx * 2.30 + 2.4, sy * 2.30 - 6.2, sz * 2.30 + 3.8) * 0.35 - 0.50
    val wz = noise3(sx * 1.15 + 1.9, sy * 1.15 + 8.3, sz * 1.15 - 3.2) * 0.65 + noise3(sx * 2.30 - 5.6, sy * 2.30 - 2.1, sz * 2.30 + 7.1) * 0.35 - 0.50
    val field = cloudFbm(sx + wx * 1.35, sy + wy * 0.95, sz + wz * 1.35)
    val absLat = abs(ey)
    val stormBand = 0.03 * smoothstep(0.30, 0.65, absLat) - 0.025 * smoothstep(0.14, 0.28, absLat) * (1.0 - smoothstep(0.28, 0.44, absLat))
    return smoothstep(0.515, 0.695, field + stormBand) * 0.88
}

private fun bakeCloudMap(w: Int, h: Int): FloatArray {
    val out = FloatArray(w * h)
    for (py in 0 until h) {
        val v = (py + 0.5) / h
        val lat = (0.5 - v) * PI
        val ey = sin(lat); val cosLat = cos(lat)
        val row = py * w
        for (px in 0 until w) {
            val lon = ((px + 0.5) / w - 0.5) * 2.0 * PI
            out[row + px] = sampleEarthClouds(cosLat * sin(lon), ey, cosLat * cos(lon)).toFloat()
        }
    }
    return out
}

private fun sampleBilinear(pixels: IntArray, w: Int, h: Int, u: Double, v: Double): Int {
    val fx = ((u % 1.0 + 1.0) % 1.0) * w; val fy = (v.coerceIn(0.0, 0.9999) * (h - 1))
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

private fun sampleCloudBilinear(clouds: FloatArray, w: Int, h: Int, u: Double, v: Double): Double {
    val fx = ((u % 1.0 + 1.0) % 1.0) * w; val fy = (v.coerceIn(0.0, 0.9999) * (h - 1))
    val x0 = fx.toInt() % w; val x1 = (x0 + 1) % w
    val y0 = fy.toInt().coerceIn(0, h - 1); val y1 = (y0 + 1).coerceAtMost(h - 1)
    val tx = fx - fx.toInt(); val ty = fy - y0
    val v0 = clouds[y0 * w + x0] * (1.0 - tx) + clouds[y0 * w + x1] * tx
    val v1 = clouds[y1 * w + x0] * (1.0 - tx) + clouds[y1 * w + x1] * tx
    return v0 * (1.0 - ty) + v1 * ty
}

fun renderNasaEarthBitmap(
    context: Context,
    sizePx: Int = 144,
    earthPhase: Double,
    spinLonDeg: Double,
    outPixels: IntArray? = null,
    fixedSunLeft: Boolean = true,
): ImageBitmap {
    val tex = NasaEarthCache.textures(context); val lut = NasaEarthCache.sphereLut(sizePx)
    val buf = if (outPixels != null && outPixels.size >= sizePx * sizePx) outPixels else IntArray(sizePx * sizePx)
    val phaseRad = earthPhase * 2.0 * PI
    val rawLx = sin(phaseRad); val rawLy = -0.16; val rawLz = -cos(phaseRad) + if (fixedSunLeft) 0.24 else 0.0
    val lLen = sqrt(rawLx * rawLx + rawLy * rawLy + rawLz * rawLz)
    val lx = rawLx / lLen; val ly = rawLy / lLen; val lz = rawLz / lLen
    val hx = lx; val hy = ly; val hz = lz + 1.0
    val hLen = sqrt(hx * hx + hy * hy + hz * hz).coerceAtLeast(1e-6)
    val nhx = hx / hLen; val nhy = hy / hLen; val nhz = hz / hLen
    val spinRad = spinLonDeg * (PI / 180.0); val cosSpin = cos(spinRad); val sinSpin = sin(spinRad)
    val invTwoPi = 1.0 / (2.0 * PI); val invPi = 1.0 / PI

    for (i in 0 until sizePx * sizePx) {
        if (!lut.valid[i]) { buf[i] = 0; continue }
        val nx = lut.nx[i].toDouble(); val ny = lut.ny[i].toDouble(); val nz = lut.nz[i].toDouble()
        val tx = lut.tx[i].toDouble(); val ty = lut.ty[i].toDouble()
        val ex = tx * cosSpin - nz * sinSpin; val ey = -ty; val ez = nz * cosSpin + tx * sinSpin
        val u = atan2(ex, ez) * invTwoPi + 0.5; val v = 0.5 - asin(ey.coerceIn(-1.0, 1.0)) * invPi
        val dayC = sampleBilinear(tex.day, tex.width, tex.height, u, v)
        val nightC = sampleBilinear(tex.night, tex.width, tex.height, u, v)
        val dr = ((dayC ushr 16) and 0xFF).toDouble(); val dg = ((dayC ushr 8) and 0xFF).toDouble(); val db = (dayC and 0xFF).toDouble()
        val nr = ((nightC ushr 16) and 0xFF).toDouble(); val ng = ((nightC ushr 8) and 0xFF).toDouble()

        val ndotl = nx * lx + ny * ly + nz * lz; val nd = ndotl.coerceAtLeast(0.0)
        val lit = smoothstep(-0.08, 0.14, ndotl)
        val surfaceLight = (0.14 + 0.86 * nd.pow(0.75)) * (0.89 + 0.11 * nz)
        val cloudLight = (0.20 + 0.80 * nd.pow(0.62)) * (0.92 + 0.08 * nz)
        val isOcean = db > dr + 14.0 && db > dg + 4.0

        val ldr: Double; val ldg: Double; val ldb: Double
        if (isOcean) {
            val oceanLift = ((db - 40.0) / 80.0).coerceIn(0.0, 1.0)
            ldr = (17.0 + dr * 0.42 + oceanLift * 14.0).coerceIn(16.0, 46.0)
            ldg = (54.0 + dg * 0.56 + oceanLift * 21.0).coerceIn(52.0, 98.0)
            ldb = (118.0 + db * 0.49 + oceanLift * 19.0).coerceIn(114.0, 168.0)
        } else {
            val lum = 0.299 * dr + 0.587 * dg + 0.114 * db
            val sr = lum + (dr - lum) * 0.86; val sg = lum + (dg - lum) * 0.86; val sb = lum + (db - lum) * 0.86
            ldr = (sr * 1.09 + 6.0).coerceIn(0.0, 245.0)
            ldg = (sg * 1.09 + 6.0).coerceIn(0.0, 243.0)
            ldb = (sb * 1.10 + 7.0).coerceIn(0.0, 245.0)
        }

        val cloudCov = sampleCloudBilinear(tex.clouds, tex.cloudW, tex.cloudH, u, v)
        val spec = if (isOcean && ndotl > 0.0) (nx * nhx + ny * nhy + nz * nhz).coerceAtLeast(0.0).pow(22.0) * 34.0 * (1.0 - cloudCov) else 0.0
        val surfShade = surfaceLight * (1.0 - cloudCov * 0.16)
        var dayR = (ldr * surfShade + spec) * (1.0 - cloudCov) + 246.0 * cloudLight * cloudCov
        var dayG = (ldg * surfShade + spec * 0.98) * (1.0 - cloudCov) + 249.0 * cloudLight * cloudCov
        var dayB = (ldb * surfShade + spec * 0.96) * (1.0 - cloudCov) + 253.0 * cloudLight * cloudCov

        val dayMask = smoothstep(-0.14, 0.22, ndotl)
        val haze = (0.04 * dayMask).coerceIn(0.0, 0.06)
        dayR = dayR * (1.0 - haze) + 136.0 * haze
        dayG = dayG * (1.0 - haze) + 196.0 * haze
        dayB = dayB * (1.0 - haze) + 252.0 * haze

        val city = (max(nr, ng) / 255.0).pow(0.88) * 1.25 * (1.0 - cloudCov * 0.65)
        val nightGlow = 1.0 - lit
        val baseR = (dayR * lit + (15.0 + dayR * 0.05 + city * 245.0) * nightGlow).coerceIn(0.0, 255.0)
        val baseG = (dayG * lit + (24.0 + dayG * 0.06 + city * 190.0) * nightGlow).coerceIn(0.0, 255.0)
        val baseB = (dayB * lit + (42.0 + dayB * 0.08 + city * 80.0) * nightGlow).coerceIn(0.0, 255.0)
        val limb = (1.0 - nz).coerceIn(0.0, 1.0).pow(2.30) * (0.27 + 0.73 * smoothstep(-0.20, 0.35, ndotl))
        val r = (255.0 - (255.0 - baseR) * (1.0 - limb * 0.20)).roundToInt().coerceIn(0, 255)
        val g = (255.0 - (255.0 - baseG) * (1.0 - limb * 0.36)).roundToInt().coerceIn(0, 255)
        val b = (255.0 - (255.0 - baseB) * (1.0 - limb * 0.59)).roundToInt().coerceIn(0, 255)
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
    val renderPx = 144
    val earthPhase = if (fixedSunLeft) 0.75 else oppositeEarthPhase(moonPhase)
    val normSpin = positiveMod(spinLonDeg, 360.0)
    val phaseKey = ((earthPhase * 720.0).roundToInt()).coerceIn(0, 720)
    val spinKey = ((normSpin * 1.25).roundToInt()) % 450
    val spinRing by produceState<List<ImageBitmap>?>(
        initialValue = if (fixedSunLeft) NasaEarthCache.peekSpinRing(renderPx, phaseKey) else null,
        key1 = context, key2 = fixedSunLeft, key3 = phaseKey,
    ) {
        if (fixedSunLeft && value == null) {
            value = withContext(Dispatchers.Default) { NasaEarthCache.getOrCreateSpinRing(context, renderPx, earthPhase, phaseKey) }
        }
    }
    val workPixels = remember { IntArray(renderPx * renderPx) }
    val singleBmp by produceState<ImageBitmap?>(initialValue = null, context, fixedSunLeft, phaseKey, spinKey) {
        if (!fixedSunLeft) {
            value = withContext(Dispatchers.Default) { renderNasaEarthBitmap(context, renderPx, earthPhase, normSpin, workPixels, fixedSunLeft = false) }
        }
    }

    Box(modifier = modifier.size(orbSize)) {
        Canvas(Modifier.fillMaxSize()) {
            val haloR = size.minDimension * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    0.64f to Color(0x568AD4FF),
                    0.72f to Color(0x3C7CC6FA),
                    0.81f to Color(0x2064B0F2),
                    0.91f to Color(0x0B4E96E2),
                    1.00f to Color.Transparent,
                    center = center,
                    radius = haloR,
                ),
                radius = haloR, center = center,
            )
            if ((fixedSunLeft && spinRing == null) || (!fixedSunLeft && singleBmp == null)) {
                drawCircle(Color(0xFF0F182A), radius = size.minDimension * 0.455f, center = center)
            }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
            val ring = spinRing
            if (fixedSunLeft && ring != null && ring.isNotEmpty()) {
                val exact = (normSpin / 360.0) * ring.size
                val idx0 = exact.toInt().coerceIn(0, ring.size - 1)
                val idx1 = (idx0 + 1) % ring.size
                val frac = (exact - exact.toInt()).toFloat().coerceIn(0f, 1f)
                drawImage(ring[idx0], dstSize = dst, alpha = 1f - frac, filterQuality = FilterQuality.High)
                if (frac > 0.002f) drawImage(ring[idx1], dstSize = dst, alpha = frac, blendMode = BlendMode.Plus, filterQuality = FilterQuality.High)
            } else {
                singleBmp?.let { drawImage(it, dstSize = dst, filterQuality = FilterQuality.High) }
            }
        }
    }
}
