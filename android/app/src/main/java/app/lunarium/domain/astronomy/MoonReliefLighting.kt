package app.lunarium.domain.astronomy

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin 3D normal-mapped lunar relief lighting layered over [MoonLighting] spherical parity.
 */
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

    fun renderReliefDisk(
        geometry: MoonLighting.SphereGeometry,
        albedoPixels: IntArray,
        normalPixels: IntArray,
        outPixels: IntArray,
        phase: Double,
        illum: Double,
        subsolarLatDeg: Double = 0.0,
        reliefStrength: Float = 1.0f,
    ) {
        val n = geometry.size * geometry.size
        require(albedoPixels.size >= n && normalPixels.size >= n && outPixels.size >= n) {
            "Pixel buffer too small for ${geometry.size}x${geometry.size} disk"
        }

        val light = MoonLighting.lightDirection(phase, illum)
        val latRad = subsolarLatDeg * DEG_TO_RAD
        val cosLat = cos(latRad)
        val lx = (light.lx * cosLat).toFloat()
        val ly = sin(latRad).toFloat()
        val lz = (light.lz * cosLat).toFloat()

        val opp = if (lz > 0f) lz else 0f
        val oppWeight = opp * opp
        val oppBlend = 0.65f * oppWeight
        val grazing = 1f - 0.75f * oppWeight
        val strength = reliefStrength.coerceAtLeast(0f)

        val nxArr = geometry.nx
        val nzArr = geometry.nz
        val kindArr = geometry.kind
        val edgeArr = geometry.edge
        val rimArr = geometry.rimAlpha

        for (i in 0 until n) {
            val kind = kindArr[i].toInt()
            if (kind == 0) {
                outPixels[i] = 0
                continue
            }

            val sx = nxArr[i]
            val sz = nzArr[i]
            val muMacro = sx * lx + sz * lz

            val nPx = normalPixels[i]
            val rx = ((nPx ushr 16) and 0xFF) * UNPACK_SCALE - 1f
            val ry = ((nPx ushr 8) and 0xFF) * UNPACK_SCALE - 1f
            val rz = (nPx and 0xFF) * UNPACK_SCALE - 1f
            val len2 = rx * rx + ry * ry + rz * rz
            val invLen = if (len2 > 1e-6f) 1f / sqrt(len2) else 1f
            val pnx = rx * invLen
            val pny = ry * invLen
            val pnz = rz * invLen

            val muRaw = pnx * lx + pny * ly + pnz * lz
            val muRelief = muMacro + (muRaw - muMacro) * strength

            val macroHorizon = smoothstep(-0.07f, 0.07f, muMacro)
            val rimReach = smoothstep(-0.11f, 0.03f, muMacro)
            val reliefGate = smoothstep(-0.03f, 0.08f, muRelief)
            val effectiveGate = reliefGate + (macroHorizon - reliefGate) * oppBlend

            val horizonCap = if (muRelief > 0.02f) rimReach else macroHorizon
            val combinedLit = horizonCap * effectiveGate
            val reliefDelta = (muRelief - muMacro).coerceIn(0f, 0.75f)
            val highlight = reliefDelta * 0.38f * horizonCap * grazing
            val bright = (EARTHSHINE_FLOOR_F + ONE_MINUS_FLOOR_F * combinedLit + highlight).coerceIn(
                EARTHSHINE_FLOOR_F,
                1.22f,
            )

            val edge = if (kind == 2) edgeArr[i] else 0f
            val litFrac: Float
            val shadowAlpha: Float
            if (bright <= 1f) {
                val baseShadow = 1f - bright
                shadowAlpha = if (edge > 0f) baseShadow + (1f - baseShadow) * edge else baseShadow
                litFrac = 1f - shadowAlpha
            } else {
                shadowAlpha = edge
                litFrac = bright * (1f - edge)
            }

            val base = albedoPixels[i]
            val r = (((base ushr 16) and 0xFF) * litFrac + SHADOW_R_F * shadowAlpha).roundToInt().coerceIn(0, 255)
            val g = (((base ushr 8) and 0xFF) * litFrac + SHADOW_G_F * shadowAlpha).roundToInt().coerceIn(0, 255)
            val b = ((base and 0xFF) * litFrac + SHADOW_B_F * shadowAlpha).roundToInt().coerceIn(0, 255)
            val a = (255f * rimArr[i]).roundToInt().coerceIn(0, 255)
            outPixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}
