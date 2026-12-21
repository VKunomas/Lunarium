package app.lunarium.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure-Kotlin CPU mirror of TELESCOPE_REFRACTION_AGSL verifying all 4 physical invariants across 60s. */
class TelescopeSeeingPhysicsTest {
    private data class V2(val x: Float, val y: Float)
    private data class V3(val x: Float, val y: Float, val z: Float)
    private data class RGBA(val r: Float, val g: Float, val b: Float, val a: Float)
    private data class FieldSample(val dxDp: Float, val dyDp: Float, val magDp: Float, val focus: Float, val blurPx: Float)

    private fun fract(x: Float): Float = x - floor(x)
    private fun clamp(x: Float, lo: Float, hi: Float): Float = x.coerceIn(lo, hi)
    private fun smoothstep(e0: Float, e1: Float, x: Float): Float = clamp((x - e0) / (e1 - e0), 0f, 1f).let { it * it * (3f - 2f * it) }
    private fun hash22(px: Float, py: Float): V2 {
        var x = fract(px * 0.1031f); var y = fract(py * 0.1030f); var z = fract(px * 0.0973f)
        val d = x * (y + 33.33f) + y * (z + 33.33f) + z * (x + 33.33f)
        x += d; y += d; z += d
        val gx = fract((x + y) * z) * 2f - 1f; val gy = fract((x + z) * y) * 2f - 1f
        val inv = 1f / max(hypot(gx, gy), 0.001f); return V2(gx * inv, gy * inv)
    }
    private fun gnoiseGrad(px: Float, py: Float): V3 {
        val ix = floor(px); val iy = floor(py); val fx = px - ix; val fy = py - iy
        val ux = fx * fx * fx * (fx * (fx * 6f - 15f) + 10f); val uy = fy * fy * fy * (fy * (fy * 6f - 15f) + 10f)
        val dux = 30f * fx * fx * (fx * (fx - 2f) + 1f); val duy = 30f * fy * fy * (fy * (fy - 2f) + 1f)
        val ga = hash22(ix, iy); val gb = hash22(ix + 1f, iy)
        val gc = hash22(ix, iy + 1f); val gd = hash22(ix + 1f, iy + 1f)
        val va = ga.x * fx + ga.y * fy; val vb = gb.x * (fx - 1f) + gb.y * fy
        val vc = gc.x * fx + gc.y * (fy - 1f); val vd = gd.x * (fx - 1f) + gd.y * (fy - 1f)
        val k1 = vb - va; val k2 = vc - va; val k3 = va - vb - vc + vd
        val val0 = va + k1 * ux + k2 * uy + k3 * ux * uy
        val gx = ga.x + (gb.x - ga.x) * ux + (gc.x - ga.x) * uy + (ga.x - gb.x - gc.x + gd.x) * ux * uy + dux * (k1 + k3 * uy)
        val gy = ga.y + (gb.y - ga.y) * ux + (gc.y - ga.y) * uy + (ga.y - gb.y - gc.y + gd.y) * ux * uy + duy * (k2 + k3 * ux)
        return V3(val0, gx, gy)
    }

    private fun plumeScalar(ux: Float, uy: Float, sx: Float, sy: Float, rise: Float, c: Float, s: Float, ox: Float, oy: Float): Float {
        val wx = ux * sx; val wy = uy * sy + rise
        return gnoiseGrad(c * wx - s * wy + ox, s * wx + c * wy + oy).x
    }

    private fun plumeGrad(ux: Float, uy: Float, sc: Float, rise: Float, c: Float, s: Float, ox: Float, oy: Float): V2 {
        val wx = ux * (sc * 1.12f); val wy = uy * (sc * 0.90f) + rise
        val g = gnoiseGrad(c * wx - s * wy + ox, s * wx + c * wy + oy)
        return V2(c * g.y + s * g.z, -s * g.y + c * g.z)
    }

    private fun evalField(ux: Float, uy: Float, timeSec: Float, u: TelescopeRefractionUniforms, density: Float = 1f): FieldSample {
        var t = max(timeSec, 0f); t -= 4096f * floor(t * 0.000244140625f)
        val fineGain = 0.88f + 0.24f * clamp(u.zoomNorm, 0f, 1f)
        val s1 = max(u.waveScale * 1.65f, 3.0f)
        val env1 = plumeScalar(ux, uy, 2.05f, 1.55f, t * 0.96f, 0.882353f, 0.470588f, 5.7f, 13.1f)
        val env2 = plumeScalar(ux, uy, 3.35f, 2.50f, t * 1.54f, 0.923077f, -0.384615f, 23.4f, 7.9f)
        val plumeEnv = 0.26f + 0.74f * smoothstep(-0.22f, 0.24f, 0.62f * env1 + 0.38f * env2)
        val g1 = plumeGrad(ux, uy, s1, t * 5.4f, 0.970143f, 0.242536f, 3.1f, 7.3f)
        val g2 = plumeGrad(ux, uy, s1 * 2.25f, t * 11.2f, 0.600000f, -0.800000f, 17.9f, 29.3f)
        val g3 = plumeGrad(ux, uy, s1 * 4.85f, t * 18.2f, 0.514496f, 0.857493f, 41.7f, 11.3f)
        val g4 = plumeGrad(ux, uy, s1 * 5.53f, t * 21.4f, 0.980581f, -0.196116f, 59.1f, 37.7f)
        val k = 1.32f * plumeEnv
        val rx = (g1.x * 0.34f + g2.x * 0.46f + g3.x * 0.30f * fineGain + g4.x * 0.26f * fineGain) * k
        val ry = (g1.y * 0.34f + g2.y * 0.46f + g3.y * 0.30f * fineGain + g4.y * 0.26f * fineGain) * k
        val inv = 1f / sqrt(1f + rx * rx + ry * ry); val nx = rx * inv; val ny = ry * inv
        val ampDp = u.amplitudePx / density; val focus = smoothstep(0.36f, 0.92f, plumeEnv)
        return FieldSample(nx * ampDp, ny * ampDp, hypot(nx, ny) * ampDp, focus, u.blurPx * focus)
    }

    private fun evalPsf(sx: Float, sy: Float, maxCoord: Float, focus: Float, blurRad: Float, tex: (Float, Float) -> RGBA): RGBA {
        val c0 = tex(clamp(sx, 0f, maxCoord), clamp(sy, 0f, maxCoord))
        if (blurRad <= 0.08f || c0.a <= 0.96f) return c0
        val y0 = 0.2126f * c0.r + 0.7152f * c0.g + 0.0722f * c0.b
        if (y0 <= 0.13f) return c0
        val d = blurRad * 0.70710678f
        val c1 = tex(clamp(sx + d, 0f, maxCoord), clamp(sy + d, 0f, maxCoord))
        val c2 = tex(clamp(sx - d, 0f, maxCoord), clamp(sy + d, 0f, maxCoord))
        val c3 = tex(clamp(sx + d, 0f, maxCoord), clamp(sy - d, 0f, maxCoord))
        val c4 = tex(clamp(sx - d, 0f, maxCoord), clamp(sy - d, 0f, maxCoord))
        val minA = min(min(c1.a, c2.a), min(c3.a, c4.a))
        if (minA <= 0.96f) return c0
        val y1 = 0.2126f * c1.r + 0.7152f * c1.g + 0.0722f * c1.b; val y2 = 0.2126f * c2.r + 0.7152f * c2.g + 0.0722f * c2.b
        val y3 = 0.2126f * c3.r + 0.7152f * c3.g + 0.0722f * c3.b; val y4 = 0.2126f * c4.r + 0.7152f * c4.g + 0.0722f * c4.b
        val minY = min(y0, min(min(y1, y2), min(y3, y4))); val maxY = max(y0, max(max(y1, y2), max(y3, y4)))
        val gate = smoothstep(0.96f, 0.999f, min(c0.a, minA)) * smoothstep(0.13f, 0.24f, minY) * (1f - smoothstep(0.24f, 0.42f, maxY - minY))
        val mixW = 0.62f * focus * gate
        fun ch(v0: Float, v1: Float, v2: Float, v3: Float, v4: Float) =
            v0 + (sqrt(max(v0 * v0 * 0.28f + (v1 * v1 + v2 * v2 + v3 * v3 + v4 * v4) * 0.18f, 0f)) - v0) * mixW
        return RGBA(ch(c0.r, c1.r, c2.r, c3.r, c4.r), ch(c0.g, c1.g, c2.g, c3.g, c4.g), ch(c0.b, c1.b, c2.b, c3.b, c4.b), c0.a)
    }

    private fun crownVelocity(cx: Float, cy: Float, u: TelescopeRefractionUniforms): V2 {
        val dt = 0.025f; val step = 0.005f; val nx = 15; val ny = 15
        fun grid(t: Float) = FloatArray(nx * ny) { idx -> evalField(cx + (idx % nx - 7) * step, cy + (idx / nx - 7) * step, t, u).dxDp }
        var sumVx = 0.0; var sumVy = 0.0; var valid = 0
        for (k in 0 until 120) {
            val a = grid(k * 0.5f); val b = grid(k * 0.5f + dt)
            val ma = a.average().toFloat(); val mb = b.average().toFloat()
            var bestR = -2.0; var bestSx = 0; var bestSy = 0
            for (sy in -5..5) for (sx in -5..5) {
                var num = 0.0; var da = 0.0; var db = 0.0
                for (y in 5 until ny - 5) for (x in 5 until nx - 5) {
                    val va = a[y * nx + x] - ma; val vb = b[(y + sy) * nx + (x + sx)] - mb
                    num += va * vb; da += va * va; db += vb * vb
                }
                if (da * db > 1e-12) {
                    val r = num / sqrt(da * db)
                    if (r > bestR) { bestR = r; bestSx = sx; bestSy = sy }
                }
            }
            if (bestR > 0.5) { sumVx += bestSx * step / dt; sumVy += bestSy * step / dt; valid++ }
        }
        assertTrue("Expected >= 100 valid cross-correlation frames, got $valid", valid >= 100)
        return V2((sumVx / valid).toFloat(), (sumVy / valid).toFloat())
    }

    @Test
    fun `invariant 1 - strict upward-only flow and zero crown splitting across 60s`() {
        val u5 = computeTelescopeRefractionUniforms(0f, 5f, 1080f, 1080f, 1f, true, false)
        val ul = crownVelocity(-0.22f, -0.22f, u5); val ur = crownVelocity(0.22f, -0.22f, u5)
        println("PHYSICS_FLOW ul=(vx=${"%.4f".format(ul.x)}, vy=${"%.4f".format(ul.y)}) ur=(vx=${"%.4f".format(ur.x)}, vy=${"%.4f".format(ur.y)}) isoUv/s")
        assertTrue("Upper-left vy must rise in [-1.15, -0.40], got ${ul.y}", ul.y in -1.15f..-0.40f)
        assertTrue("Upper-right vy must rise in [-1.15, -0.40], got ${ur.y}", ur.y in -1.15f..-0.40f)
        assertTrue("Upper-left |vx| must be < 0.05, got ${ul.x}", abs(ul.x) < 0.05f)
        assertTrue("Upper-right |vx| must be < 0.05, got ${ur.x}", abs(ur.x) < 0.05f)
    }

    @Test
    fun `invariant 2 - zoom visibility 6-13Hz cadence lucky seeing and anti-freeze across 60s`() {
        val density = 2.75f; val frames = 3600; val dt = 1f / 60f
        listOf(1.0f, 1.5f).forEach { z ->
            val uz = computeTelescopeRefractionUniforms(10f, z, 1080f, 2400f, density, true, false)
            assertEquals(0f, evalField(0.1f, -0.1f, 10f, uz, density).magDp, 0f)
        }
        val u3 = computeTelescopeRefractionUniforms(0f, 3f, 1080f, 2400f, density, true, false)
        val u5 = computeTelescopeRefractionUniforms(0f, 5f, 1080f, 2400f, density, true, false)
        val mags3 = FloatArray(frames); val mags5 = FloatArray(frames); val win = FloatArray(30)
        var prevDy = 0f; var zeroCrossings = 0; var minRms05 = Float.MAX_VALUE; var winSumSq = 0.0
        for (i in 0 until frames) {
            val t = i * dt
            val s3 = evalField(0.08f, -0.06f, t, u3, density); val s5 = evalField(0.08f, -0.06f, t, u5, density)
            mags3[i] = s3.magDp; mags5[i] = s5.magDp
            if (i > 0 && ((prevDy < 0f && s5.dyDp >= 0f) || (prevDy > 0f && s5.dyDp <= 0f))) zeroCrossings++
            prevDy = s5.dyDp
            val sq = s5.magDp * s5.magDp; val idx = i % 30
            if (i >= 30) winSumSq -= win[idx]
            win[idx] = sq; winSumSq += sq
            if (i >= 29) minRms05 = min(minRms05, sqrt((winSumSq / 30.0).toFloat()))
        }
        var luckyCount = 0; var totalGrid = 0
        for (i in 0 until 600) for (ux in arrayOf(-0.25f, 0f, 0.25f)) for (uy in arrayOf(-0.25f, 0f, 0.25f)) {
            if (evalField(ux, uy, i * 0.1f, u5, density).blurPx <= 0.08f) luckyCount++
            totalGrid++
        }
        mags3.sort(); mags5.sort()
        val p95_3 = mags3[(frames * 0.95).toInt()]; val p95_5 = mags5[(frames * 0.95).toInt()]
        val domHz = zeroCrossings / (2f * 60f); val luckyFrac = luckyCount.toFloat() / totalGrid
        println("PHYSICS_STATS p95_3x=${"%.3f".format(p95_3)}dp p95_5x=${"%.3f".format(p95_5)}dp freq=${"%.2f".format(domHz)}Hz lucky=${"%.3f".format(luckyFrac)} minRms05=${"%.3f".format(minRms05)}dp")
        assertTrue("3x p95 must be in 0.55..0.75 dp, got $p95_3", p95_3 in 0.55f..0.75f)
        assertTrue("5x p95 must be in 0.95..1.22 dp, got $p95_5", p95_5 in 0.95f..1.22f)
        assertTrue("Dominant frequency must be in 6.0..13.5 Hz, got $domHz", domHz in 6.0f..13.5f)
        assertTrue("Lucky seeing (blurRad<=0.08) must be 10%..30%, got $luckyFrac", luckyFrac in 0.10f..0.30f)
        assertTrue("Sliding 0.5s RMS must stay >= 0.08 dp, got $minRms05", minRms05 >= 0.08f)
    }

    @Test
    fun `invariant 3 - zero terminator dark-bleed and night brightening at 5x`() {
        val density = 2.75f; val u5 = computeTelescopeRefractionUniforms(0f, 5f, 1080f, 1080f, density, true, false)
        val night = RGBA(0.082f, 0.090f, 0.114f, 1f); val sunlit = RGBA(0.820f, 0.812f, 0.790f, 1f)
        val tex: (Float, Float) -> RGBA = { x, _ -> if (x < 540f) night else sunlit }
        var maxDark = 0f; var maxBright = 0f
        for (i in 0 until 200) {
            val s = evalField(0.02f, -0.04f, i * 0.3f, u5, density)
            val oL = evalPsf(539.5f, 540f, 1079f, s.focus, s.blurPx, tex); val oR = evalPsf(540.5f, 540f, 1079f, s.focus, s.blurPx, tex)
            maxBright = max(maxBright, maxOf(oL.r - night.r, oL.g - night.g, oL.b - night.b))
            maxDark = max(maxDark, maxOf(sunlit.r - oR.r, sunlit.g - oR.g, sunlit.b - oR.b))
        }
        println("PHYSICS_TERM maxDark=${"%.5f".format(maxDark)} maxBright=${"%.5f".format(maxBright)}")
        assertTrue("Sunlit terminator darkening <= 0.0001, got $maxDark", maxDark <= 0.0001f)
        assertTrue("Night terminator brightening <= 0.0001, got $maxBright", maxBright <= 0.0001f)
    }

    @Test
    fun `invariant 4 - zero limb alpha-notch bleed and crater PSF linear radiance conservation`() {
        val density = 2.75f; val u5 = computeTelescopeRefractionUniforms(0f, 5f, 1080f, 1080f, density, true, false)
        val disk = RGBA(0.84f, 0.83f, 0.80f, 1f); var maxLimbShift = 0f
        for (bg in listOf(RGBA(0f, 0f, 0f, 0f), RGBA(0.02f, 0.02f, 0.03f, 0.03f))) {
            val limbTex: (Float, Float) -> RGBA = { x, _ -> if (x < 540f) disk else bg }
            for (i in 0 until 200) {
                val s = evalField(0.03f, -0.02f, i * 0.3f, u5, density)
                val out = evalPsf(539.5f, 540f, 1079f, s.focus, s.blurPx, limbTex)
                assertEquals(1f, out.a, 0f)
                maxLimbShift = max(maxLimbShift, maxOf(abs(out.r - disk.r), abs(out.g - disk.g), abs(out.b - disk.b)))
            }
        }
        val crater: (Float, Float) -> RGBA = { x, _ -> val w = 0.68f + 0.08f * sin(x * (Math.PI.toFloat() / 2f)); RGBA(w, w, w, 1f) }
        var linIn = 0.0; var linOut = 0.0; var minIn = 1f; var maxIn = 0f; var minOut = 1f; var maxOut = 0f
        for (x in 0 until 32) {
            val fx = 500f + x * 0.5f; val cIn = crater(fx, 500f); val cOut = evalPsf(fx, 500f, 1079f, 1f, u5.blurPx, crater)
            linIn += cIn.r * cIn.r; linOut += cOut.r * cOut.r
            minIn = min(minIn, cIn.r); maxIn = max(maxIn, cIn.r); minOut = min(minOut, cOut.r); maxOut = max(maxOut, cOut.r)
        }
        val radErr = abs(linOut - linIn) / linIn
        println("PHYSICS_LIMB_CRATER maxLimbShift=${"%.5f".format(maxLimbShift)} craterSpan=${"%.4f".format(maxIn - minIn)}->${"%.4f".format(maxOut - minOut)} radErr=${"%.4f".format(radErr * 100)}%")
        assertTrue("Opaque limb RGB shift <= 0.0001, got $maxLimbShift", maxLimbShift <= 0.0001f)
        assertTrue("Active plume must soften crater contrast meaningfully", (maxOut - minOut) < (maxIn - minIn) * 0.50f)
        assertTrue("Linear radiance E[rgb^2] must conserve within +-1.0%, got ${radErr * 100}%", radErr <= 0.01)
    }
}
