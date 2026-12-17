package app.lunarium.domain.astronomy

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure-Kotlin 3D normal-mapped lunar relief lighting layered over [MoonLighting] spherical parity. */
object MoonReliefLighting {
    private const val EARTHSHINE_FLOOR_F = MoonLighting.EARTHSHINE_FLOOR.toFloat()
    private const val ONE_MINUS_FLOOR_F = 1f - EARTHSHINE_FLOOR_F
    private const val SHADOW_R_F = MoonLighting.SHADOW_R.toFloat()
    private const val SHADOW_G_F = MoonLighting.SHADOW_G.toFloat()
    private const val SHADOW_B_F = MoonLighting.SHADOW_B.toFloat()
    private const val UNPACK_SCALE = 2f / 255f
    private const val DEG_TO_RAD = PI / 180.0

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun bilerpCh(c00: Int, c10: Int, c01: Int, c11: Int, tx: Float, ty: Float): Float {
        val top = c00 + (c10 - c00) * tx
        return (top + ((c01 + (c11 - c01) * tx) - top) * ty) * UNPACK_SCALE - 1f
    }

    fun renderReliefDisk(
        geometry: MoonLighting.SphereGeometry,
        albedoPixels: IntArray, normalPixels: IntArray, outPixels: IntArray,
        phase: Double, illum: Double,
        subsolarLatDeg: Double = 0.0, reliefStrength: Float = 1.0f, normalSizePx: Int = geometry.size,
    ) {
        val size = geometry.size
        val n = size * size
        require(normalSizePx > 0 && albedoPixels.size >= n && normalPixels.size >= normalSizePx * normalSizePx && outPixels.size >= n) {
            "Pixel buffer too small for ${size}x${size} disk (normal=${normalSizePx}x${normalSizePx})"
        }
        renderRegion(size, 0, size, geometry, albedoPixels, normalPixels, normalSizePx, outPixels, phase, illum, subsolarLatDeg, reliefStrength)
    }

    fun renderReliefBand(
        size: Int, yStart: Int, yEnd: Int,
        bandPixels: IntArray, normalPixels: IntArray, normalSizePx: Int,
        phase: Double, illum: Double, subsolarLatDeg: Double = 0.0, reliefStrength: Float = 1.0f,
    ) {
        val rows = yEnd - yStart
        require(size > 0 && rows > 0 && normalSizePx > 0 && bandPixels.size >= rows * size && normalPixels.size >= normalSizePx * normalSizePx) {
            "Invalid band buffer for ${size}px rows [$yStart..$yEnd)"
        }
        renderRegion(size, yStart, yEnd, null, bandPixels, normalPixels, normalSizePx, bandPixels, phase, illum, subsolarLatDeg, reliefStrength)
    }

    private fun renderRegion(
        size: Int, yStart: Int, yEnd: Int, geometry: MoonLighting.SphereGeometry?,
        albedoPixels: IntArray, normalPixels: IntArray, normalSizePx: Int, outPixels: IntArray,
        phase: Double, illum: Double, subsolarLatDeg: Double, reliefStrength: Float,
    ) {
        val light = MoonLighting.lightDirection(phase, illum)
        val latRad = subsolarLatDeg * DEG_TO_RAD
        val cosLat = cos(latRad)
        val lx = (light.lx * cosLat).toFloat()
        val ly = sin(latRad).toFloat()
        val lz = (light.lz * cosLat).toFloat()
        val opp = if (lz > 0f) lz else 0f
        val oppWeight = opp * opp
        val oppBlend = 0.34f * oppWeight
        val grazing = 1f - 0.45f * oppWeight
        val strength = reliefStrength.coerceAtLeast(0f)

        val sameSize = normalSizePx == size
        val normScale = normalSizePx.toFloat() / size.toFloat()
        val halfS = (size - 1) * 0.5f
        val halfN = (normalSizePx - 1) * 0.5f
        val maxN = (normalSizePx - 1).toFloat()
        val radius = size * 0.5 * MoonLighting.DISK_RADIUS_RATIO
        val center = (size - 1) * 0.5

        for (y in yStart until yEnd) {
            val bufRowOff = (y - yStart) * size
            val ny = (y - center) / radius
            val ny2 = ny * ny
            val y0: Int; val y1: Int; val ty: Float
            if (sameSize) { y0 = y; y1 = y; ty = 0f } else {
                val fy = (halfN + (y - halfS) * normScale).coerceIn(0f, maxN)
                y0 = fy.toInt(); y1 = if (y0 + 1 < normalSizePx) y0 + 1 else y0; ty = fy - y0
            }
            val nRow0 = y0 * normalSizePx; val nRow1 = y1 * normalSizePx

            for (x in 0 until size) {
                val bi = bufRowOff + x
                val sx: Float; val sz: Float; val edge: Float; val rimAlpha: Float
                if (geometry != null) {
                    val kind = geometry.kind[bi].toInt()
                    if (kind == 0) { outPixels[bi] = 0; continue }
                    sx = geometry.nx[bi]; sz = geometry.nz[bi]
                    edge = if (kind == 2) geometry.edge[bi] else 0f
                    rimAlpha = geometry.rimAlpha[bi]
                } else {
                    val nxD = (x - center) / radius
                    val rr = nxD * nxD + ny2
                    if (rr >= 1.02) { outPixels[bi] = 0; continue }
                    sx = nxD.toFloat(); sz = sqrt(max(0.0, 1.0 - rr)).toFloat()
                    val e = ((sqrt(rr) - 0.985) / 0.02).coerceIn(0.0, 1.0).toFloat()
                    edge = e; rimAlpha = 1f - e
                }

                val rx: Float; val ry: Float; val rz: Float
                if (sameSize) {
                    val nPx = normalPixels[nRow0 + x]
                    rx = ((nPx ushr 16) and 0xFF) * UNPACK_SCALE - 1f
                    ry = ((nPx ushr 8) and 0xFF) * UNPACK_SCALE - 1f
                    rz = (nPx and 0xFF) * UNPACK_SCALE - 1f
                } else {
                    val fx = (halfN + (x - halfS) * normScale).coerceIn(0f, maxN)
                    val x0 = fx.toInt(); val x1 = if (x0 + 1 < normalSizePx) x0 + 1 else x0; val tx = fx - x0
                    val n00 = normalPixels[nRow0 + x0]; val n10 = normalPixels[nRow0 + x1]
                    val n01 = normalPixels[nRow1 + x0]; val n11 = normalPixels[nRow1 + x1]
                    rx = bilerpCh((n00 ushr 16) and 0xFF, (n10 ushr 16) and 0xFF, (n01 ushr 16) and 0xFF, (n11 ushr 16) and 0xFF, tx, ty)
                    ry = bilerpCh((n00 ushr 8) and 0xFF, (n10 ushr 8) and 0xFF, (n01 ushr 8) and 0xFF, (n11 ushr 8) and 0xFF, tx, ty)
                    rz = bilerpCh(n00 and 0xFF, n10 and 0xFF, n01 and 0xFF, n11 and 0xFF, tx, ty)
                }

                val len2 = rx * rx + ry * ry + rz * rz
                val invLen = if (len2 > 1e-6f) 1f / sqrt(len2) else 1f
                val muMacro = sx * lx + sz * lz
                val muRelief = muMacro + ((rx * lx + ry * ly + rz * lz) * invLen - muMacro) * strength

                val macroHorizon = smoothstep(-0.015f, 0.032f, muMacro)
                val rimReach = smoothstep(-0.055f, 0.015f, muMacro)
                val termGate = smoothstep(-0.012f, 0.035f, muRelief)
                val sunlitGate = smoothstep(-0.55f, 0.18f, muRelief)
                val nearTerminator = 1f - smoothstep(0.02f, 0.36f, muMacro)
                val reliefGate = sunlitGate + (termGate - sunlitGate) * nearTerminator
                val sunlitShadowFloor = (0.50f * (1f - nearTerminator) + oppBlend).coerceAtMost(0.74f)
                val horizonCap = if (muRelief > 0.015f) rimReach else macroHorizon
                val combinedLit = horizonCap * (reliefGate + (macroHorizon - reliefGate) * sunlitShadowFloor)
                val reliefDelta = (muRelief - muMacro).coerceIn(-0.65f, 0.75f)
                val reliefShift = if (reliefDelta >= 0f) reliefDelta * 0.40f * horizonCap * grazing else reliefDelta * 0.32f * combinedLit * grazing
                val bright = (EARTHSHINE_FLOOR_F + ONE_MINUS_FLOOR_F * combinedLit + reliefShift).coerceIn(EARTHSHINE_FLOOR_F, 1.22f)

                val litFrac: Float; val shadowAlpha: Float
                if (bright <= 1f) {
                    val baseShadow = 1f - bright
                    shadowAlpha = if (edge > 0f) baseShadow + (1f - baseShadow) * edge else baseShadow
                    litFrac = 1f - shadowAlpha
                } else { shadowAlpha = edge; litFrac = bright * (1f - edge) }

                val base = albedoPixels[bi]
                val r = (((base ushr 16) and 0xFF) * litFrac + SHADOW_R_F * shadowAlpha).roundToInt().coerceIn(0, 255)
                val g = (((base ushr 8) and 0xFF) * litFrac + SHADOW_G_F * shadowAlpha).roundToInt().coerceIn(0, 255)
                val b = ((base and 0xFF) * litFrac + SHADOW_B_F * shadowAlpha).roundToInt().coerceIn(0, 255)
                outPixels[bi] = ((255f * rimAlpha).roundToInt().coerceIn(0, 255) shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }
}
