package app.lunarium.domain.astronomy

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin port of `moon.js` spherical Lambertian terminator lighting and `app.js` scrub curves.
 */
object MoonLighting {
    const val DISK_RADIUS_RATIO = 0.965
    const val TERMINATOR_SOFTNESS = 0.07
    const val EARTHSHINE_FLOOR = 0.17
    const val SHADOW_R = 5
    const val SHADOW_G = 7
    const val SHADOW_B = 15

    const val PX_PER_DAY_DP = 10f
    const val SCRUB_HOLD_MS = 1000L
    const val SCRUB_RETURN_MS = 2300L

    data class LightVector(val lx: Double, val lz: Double)

    class SphereGeometry(
        val size: Int,
        val nx: FloatArray,
        val nz: FloatArray,
        val kind: ByteArray,
        val edge: FloatArray,
        val rimAlpha: FloatArray,
    )

    fun lightDirection(phase: Double, illum: Double): LightVector {
        val k = illum.coerceIn(0.0, 1.0)
        val ci = 2.0 * k - 1.0
        val si = sqrt(max(0.0, 1.0 - ci * ci))
        val normPhase = ((phase % 1.0) + 1.0) % 1.0
        val side = if (normPhase < 0.5) 1.0 else -1.0
        return LightVector(lx = side * si, lz = ci)
    }

    fun shadowAlphaAt(nx: Double, nz: Double, edgeFactor: Double, lx: Double, lz: Double): Double {
        val mu = nx * lx + nz * lz
        val rawT = ((mu + TERMINATOR_SOFTNESS) / (2.0 * TERMINATOR_SOFTNESS)).coerceIn(0.0, 1.0)
        val t = rawT * rawT * (3.0 - 2.0 * rawT)
        val bright = EARTHSHINE_FLOOR + (1.0 - EARTHSHINE_FLOOR) * t
        val alpha = 1.0 - bright
        return if (edgeFactor > 0.0) {
            val e = edgeFactor.coerceIn(0.0, 1.0)
            alpha + (1.0 - alpha) * e
        } else alpha
    }

    fun createSphereGeometry(size: Int): SphereGeometry {
        val n = size * size
        val r = size / 2.0 * DISK_RADIUS_RATIO
        val c = (size - 1) / 2.0
        val nxArr = FloatArray(n)
        val nzArr = FloatArray(n)
        val kindArr = ByteArray(n)
        val edgeArr = FloatArray(n)
        val rimArr = FloatArray(n)

        for (y in 0 until size) {
            val ny = (y - c) / r
            val row = y * size
            for (x in 0 until size) {
                val nx = (x - c) / r
                val rr = nx * nx + ny * ny
                val i = row + x
                if (rr >= 1.02) { kindArr[i] = 0; rimArr[i] = 0f; continue }
                nxArr[i] = nx.toFloat()
                nzArr[i] = sqrt(max(0.0, 1.0 - rr)).toFloat()
                val edge = (sqrt(rr) - 0.985) / 0.02
                if (edge > 0.0) {
                    val clamped = edge.coerceIn(0.0, 1.0)
                    kindArr[i] = 2
                    edgeArr[i] = clamped.toFloat()
                    rimArr[i] = (1.0 - clamped).toFloat()
                } else {
                    kindArr[i] = 1; edgeArr[i] = 0f; rimArr[i] = 1f
                }
            }
        }
        return SphereGeometry(size, nxArr, nzArr, kindArr, edgeArr, rimArr)
    }

    fun renderCompositeDisk(
        geometry: SphereGeometry,
        basePixels: IntArray,
        outPixels: IntArray,
        phase: Double,
        illum: Double,
    ) {
        val light = lightDirection(phase, illum)
        val n = geometry.size * geometry.size
        for (i in 0 until n) {
            val kind = geometry.kind[i].toInt()
            if (kind == 0) { outPixels[i] = 0; continue }
            val edgeFactor = if (kind == 2) geometry.edge[i].toDouble() else 0.0
            val shadowAlpha = shadowAlphaAt(
                geometry.nx[i].toDouble(), geometry.nz[i].toDouble(), edgeFactor, light.lx, light.lz,
            )
            val litFrac = 1.0 - shadowAlpha
            val base = basePixels[i]
            val r = (((base ushr 16) and 0xFF) * litFrac + SHADOW_R * shadowAlpha).roundToInt().coerceIn(0, 255)
            val g = (((base ushr 8) and 0xFF) * litFrac + SHADOW_G * shadowAlpha).roundToInt().coerceIn(0, 255)
            val b = ((base and 0xFF) * litFrac + SHADOW_B * shadowAlpha).roundToInt().coerceIn(0, 255)
            val a = (255f * geometry.rimAlpha[i]).roundToInt().coerceIn(0, 255)
            outPixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    fun cubicEaseInOut(t: Double): Double {
        val k = t.coerceIn(0.0, 1.0)
        return if (k < 0.5) 4.0 * k * k * k else 1.0 - (-2.0 * k + 2.0).pow(3.0) / 2.0
    }

    fun dragDeltaToDays(dragPx: Float, pxPerDay: Float): Double =
        if (pxPerDay <= 0f) 0.0 else (-dragPx / pxPerDay).toDouble()

    fun quantizePhaseKey(phase: Double, illum: Double): Int {
        val normPhase = ((phase % 1.0) + 1.0) % 1.0
        val pBucket = (normPhase * 720.0).roundToInt().coerceIn(0, 720)
        val iBucket = (illum.coerceIn(0.0, 1.0) * 500.0).roundToInt().coerceIn(0, 500)
        return pBucket * 1000 + iBucket
    }
}
