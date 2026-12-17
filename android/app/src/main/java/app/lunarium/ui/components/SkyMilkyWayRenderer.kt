package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import app.lunarium.domain.astronomy.SkyDomeMath
import kotlin.math.*
import kotlin.random.Random

private const val NGP_RA_RAD = 192.85948 * PI / 180.0
private const val NGP_DEC_RAD = 27.12825 * PI / 180.0
private const val L_NCP_RAD = 122.93192 * PI / 180.0
private const val MW_STAR_COUNT = 4400
private const val DEG_TO_RAD_F = (PI / 180.0).toFloat()

private data class StarCloudNode(val lDeg: Float, val bDeg: Float, val radiusDeg: Float, val boost: Float)

private val STAR_CLOUDS = listOf(
    StarCloudNode(1.5f, -3.2f, 6.8f, 1.45f),   // Large Sagittarius Star Cloud
    StarCloudNode(9.0f, -4.5f, 4.8f, 1.18f),   // M24 / Small Sagittarius
    StarCloudNode(27.0f, -2.5f, 5.2f, 1.28f),  // Scutum Star Cloud
    StarCloudNode(65.0f, 2.5f, 6.0f, 1.12f),   // Cygnus / Vulpecula
    StarCloudNode(78.0f, 1.8f, 6.5f, 1.28f),   // Cygnus Star Cloud (Sadr)
    StarCloudNode(118.0f, -1.2f, 5.8f, 1.05f), // Cassiopeia Star Cloud
    StarCloudNode(135.0f, -3.2f, 5.2f, 0.98f), // Perseus Double Cluster
    StarCloudNode(287.5f, -0.8f, 6.2f, 1.28f), // Carina
    StarCloudNode(332.0f, -2.0f, 5.6f, 1.18f), // Norma / Ara
    StarCloudNode(352.0f, 3.0f, 5.2f, 1.10f),  // Scorpius tail
)

private class PuffBuffer(capacity: Int) {
    val ex = FloatArray(capacity)
    val ey = FloatArray(capacity)
    val ez = FloatArray(capacity)
    val rad = FloatArray(capacity)
    val alpha = FloatArray(capacity)
    val color = Array(capacity) { Color.White }
    var count = 0

    fun add(vx: Float, vy: Float, vz: Float, radDeg: Float, a: Float, c: Color) {
        if (count >= ex.size) return
        ex[count] = vx; ey[count] = vy; ez[count] = vz
        rad[count] = radDeg * DEG_TO_RAD_F; alpha[count] = a; color[count] = c
        count++
    }
}

private object MilkyWayStarfieldCache {
    val ex = FloatArray(MW_STAR_COUNT)
    val ey = FloatArray(MW_STAR_COUNT)
    val ez = FloatArray(MW_STAR_COUNT)
    val rDp = FloatArray(MW_STAR_COUNT)
    val alpha = FloatArray(MW_STAR_COUNT)
    val phase = FloatArray(MW_STAR_COUNT)
    val color = Array(MW_STAR_COUNT) { Color.White }

    val haloPuffs = PuffBuffer(120)
    val cloudPuffs = PuffBuffer(128)
    val riftPuffs = PuffBuffer(144)

    init {
        generateStars()
        generateHaloPuffs()
        generateCloudPuffs()
        generateRiftPuffs()
    }

    private fun generateStars() {
        val rng = Random(20261017)
        var i = 0
        while (i < MW_STAR_COUNT) {
            val lDeg = rng.nextFloat() * 360f
            val lRad = lDeg * DEG_TO_RAD_F
            val lonW = lonDensity(lDeg)
            val bulge = bulgeFactor(lDeg)
            val sigmaB = if (rng.nextFloat() < 0.72f) 4.6f + 3.4f * bulge else 10.5f + 4.5f * bulge
            val bDeg = (nextGaussian(rng) * sigmaB).coerceIn(-28f, 28f)

            val cloudBoost = cloudBoostAt(lDeg, bDeg)
            val rift = riftTransmission(lDeg, bDeg, lRad)
            val latFalloff = exp(-(bDeg * bDeg) / (2f * sigmaB * sigmaB * 1.15f))
            val acceptProb = ((lonW * latFalloff + 0.38f * cloudBoost) * rift).coerceIn(0.03f, 1f)
            if (rng.nextFloat() > acceptProb) continue

            val (vx, vy, vz) = galacticToEquatorialVec(lDeg.toDouble(), bDeg.toDouble())
            ex[i] = vx; ey[i] = vy; ez[i] = vz

            val tierRoll = rng.nextFloat()
            val coreRich = (0.42f * bulge + 0.44f * cloudBoost + 0.18f * lonW).coerceIn(0f, 1f)
            val (radius, baseA) = when {
                tierRoll < 0.60f -> (0.32f + rng.nextFloat() * 0.24f) to (0.22f + rng.nextFloat() * 0.24f + 0.10f * coreRich)
                tierRoll < 0.90f -> (0.56f + rng.nextFloat() * 0.32f) to (0.42f + rng.nextFloat() * 0.26f + 0.12f * coreRich)
                else -> (0.88f + rng.nextFloat() * 0.37f) to (0.66f + rng.nextFloat() * 0.26f + 0.08f * coreRich)
            }
            rDp[i] = radius
            alpha[i] = (baseA * (0.50f + 0.50f * rift)).coerceIn(0.16f, 0.96f)
            phase[i] = rng.nextFloat() * 6.283f
            color[i] = pickStarColor(rng.nextFloat(), bulge)
            i++
        }
    }

    private fun generateHaloPuffs() {
        val rng = Random(4419)
        for (step in 0 until 60) {
            val lDeg = step * 6f
            val bulge = bulgeFactor(lDeg)
            val lonW = lonDensity(lDeg)
            val lonNorm = ((lonW - 0.48f) / 0.52f).coerceIn(0f, 1f)

            val bSpine = (rng.nextFloat() - 0.5f) * 2.2f
            val (sx, sy, sz) = galacticToEquatorialVec(lDeg.toDouble(), bSpine.toDouble())
            val radSpine = (16.2f + 2.6f * bulge + rng.nextFloat() * 1.2f).coerceIn(16f, 20f)
            val aSpine = (0.068f + 0.047f * lonNorm).coerceIn(0.065f, 0.115f)
            val cSpine = when {
                bulge > 0.45f -> Color(0xFFE5D7C6)
                bulge > 0.15f -> Color(0xFFC8D5EE)
                else -> Color(0xFFA2C0EC)
            }
            haloPuffs.add(sx, sy, sz, radSpine, aSpine, cSpine)

            val bFlank = (if (step % 2 == 0) 6.0f else -6.0f) + (rng.nextFloat() - 0.5f) * 2.2f
            val (fx, fy, fz) = galacticToEquatorialVec(lDeg.toDouble(), bFlank.toDouble())
            val radFlank = (16.0f + 2.2f * bulge + rng.nextFloat() * 1.2f).coerceIn(16f, 20f)
            val aFlank = (0.065f + 0.032f * lonNorm).coerceIn(0.065f, 0.105f)
            val cFlank = if (bulge > 0.45f) Color(0xFFD5CCE0) else Color(0xFF96B5E4)
            haloPuffs.add(fx, fy, fz, radFlank, aFlank, cFlank)
        }
    }

    private fun generateCloudPuffs() {
        val rng = Random(7183)
        for (step in 0 until 40) {
            val lDeg = step * 9f + (rng.nextFloat() - 0.5f) * 3f
            val bulge = bulgeFactor(lDeg)
            val lonW = lonDensity(lDeg)
            for (side in floatArrayOf(-1f, 1f)) {
                val bDeg = side * (3.6f + rng.nextFloat() * 2.8f)
                val (vx, vy, vz) = galacticToEquatorialVec(lDeg.toDouble(), bDeg.toDouble())
                val radDeg = 7.2f + rng.nextFloat() * 4.2f
                val a = (0.085f + 0.065f * lonW).coerceIn(0.085f, 0.16f)
                val c = when {
                    bulge > 0.42f -> Color(0xFFF6DFC0)
                    rng.nextFloat() < 0.55f -> Color(0xFFE2ECFF)
                    else -> Color(0xFFCBDDFB)
                }
                cloudPuffs.add(vx, vy, vz, radDeg, a, c)
            }
        }
        for (node in STAR_CLOUDS) {
            val dCore = abs(((node.lDeg + 180f) % 360f) - 180f)
            val isCore = dCore < 32f
            val baseColor = if (isCore) Color(0xFFFFE5BF) else Color(0xFFE4EEFF)
            val (bx, by, bz) = galacticToEquatorialVec(node.lDeg.toDouble(), node.bDeg.toDouble())
            cloudPuffs.add(bx, by, bz, node.radiusDeg * 1.45f, (0.105f + 0.055f * node.boost).coerceIn(0.10f, 0.19f), baseColor)
            for (k in 0 until 2) {
                val dl = (rng.nextFloat() - 0.5f) * node.radiusDeg * 0.9f
                val db = (rng.nextFloat() - 0.5f) * 2.6f
                val (kx, ky, kz) = galacticToEquatorialVec((node.lDeg + dl).toDouble(), (node.bDeg + db).toDouble())
                val kColor = if (isCore) Color(0xFFFFEBD0) else Color(0xFFD2E2FF)
                cloudPuffs.add(kx, ky, kz, node.radiusDeg * 0.85f, (0.10f + 0.065f * node.boost).coerceIn(0.10f, 0.20f), kColor)
            }
        }
    }

    private fun generateRiftPuffs() {
        val rng = Random(9317)
        for (step in 0 until 72) {
            val lDeg = step * 5f + (rng.nextFloat() - 0.5f) * 1.8f
            val lRad = lDeg * DEG_TO_RAD_F
            val dRift = abs(((lDeg - 28f + 540f) % 360f) - 180f)
            val riftZone = 0.35f + 0.65f * exp(-(dRift * dRift) / (2f * 68f * 68f))
            val carinaZone = 0.55f * exp(-((lDeg - 308f) * (lDeg - 308f)) / (2f * 26f * 26f))
            val strength = max(riftZone, carinaZone).coerceIn(0.35f, 1.0f)

            val bBase = riftCenterAt(lRad) + (rng.nextFloat() - 0.5f) * 0.65f
            val bMain = bBase.coerceIn(-1.8f, 2.6f)
            val (mx, my, mz) = galacticToEquatorialVec(lDeg.toDouble(), bMain.toDouble())
            val radMain = (2.6f + 1.8f * strength + (rng.nextFloat() - 0.5f) * 0.7f).coerceIn(2.4f, 4.8f)
            val aMain = (0.30f + 0.20f * strength + (rng.nextFloat() - 0.5f) * 0.04f).coerceIn(0.30f, 0.52f)
            riftPuffs.add(mx, my, mz, radMain, aMain, Color.Black)

            if (strength > 0.55f) {
                val bSplit = (bBase + (if (step % 2 == 0) 1.4f else -1.3f)).coerceIn(-1.8f, 2.6f)
                val (sx, sy, sz) = galacticToEquatorialVec((lDeg + 1.8f).toDouble(), bSplit.toDouble())
                val radSplit = (2.4f + rng.nextFloat() * 1.4f).coerceIn(2.4f, 4.2f)
                val aSplit = (0.30f + 0.14f * strength).coerceIn(0.30f, 0.46f)
                riftPuffs.add(sx, sy, sz, radSplit, aSplit, Color.Black)
            }
        }
    }

    private fun pickStarColor(roll: Float, bulge: Float): Color {
        val warmBias = 0.16f + 0.28f * bulge
        return when {
            roll < warmBias * 0.55f -> Color(0xFFFFD89E) // warm gold
            roll < warmBias -> Color(0xFFFFECD0)         // cream-gold
            roll < warmBias + 0.42f -> Color(0xFFF7FAFF) // pearl white
            roll < warmBias + 0.68f -> Color(0xFFD2E2FF) // cool blue-white
            else -> Color(0xFFB7D2FF)                    // crisp icy blue
        }
    }

    private fun lonDensity(lDeg: Float): Float {
        val dCore = abs(((lDeg + 180f) % 360f) - 180f)
        val core = exp(-(dCore * dCore) / (2f * 28f * 28f))
        val cyg = 0.82f * exp(-((lDeg - 75f) * (lDeg - 75f)) / (2f * 28f * 28f))
        val casPer = 0.68f * exp(-((lDeg - 125f) * (lDeg - 125f)) / (2f * 26f * 26f))
        val car = 0.82f * exp(-((lDeg - 310f) * (lDeg - 310f)) / (2f * 30f * 30f))
        return (0.48f + 0.52f * max(max(core, cyg), max(casPer, car))).coerceIn(0.48f, 1.0f)
    }

    private fun bulgeFactor(lDeg: Float): Float {
        val dCore = abs(((lDeg + 180f) % 360f) - 180f)
        return exp(-(dCore * dCore) / (2f * 24f * 24f))
    }

    private fun cloudBoostAt(lDeg: Float, bDeg: Float): Float {
        var best = 0f
        for (c in STAR_CLOUDS) {
            val dl = ((lDeg - c.lDeg + 540f) % 360f) - 180f
            val db = bDeg - c.bDeg
            val d2 = dl * dl + db * db
            val r2 = c.radiusDeg * c.radiusDeg
            if (d2 < r2 * 4f) best = max(best, c.boost * exp(-d2 / (2f * r2)))
        }
        return best
    }

    private fun riftCenterAt(lRad: Float): Float =
        0.4f + 1.45f * sin(2f * lRad + 0.45f) + 0.65f * cos(3f * lRad - 0.6f)

    private fun riftTransmission(lDeg: Float, bDeg: Float, lRad: Float): Float {
        val dCore = abs(((lDeg - 28f + 540f) % 360f) - 180f)
        val zone = 0.28f + 0.72f * exp(-(dCore * dCore) / (2f * 64f * 64f))
        val dist = abs(bDeg - riftCenterAt(lRad))
        val cut = exp(-(dist * dist) / (2f * 2.1f * 2.1f))
        val filament = 0.72f + 0.28f * sin(7f * lRad + bDeg * 0.9f)
        return (1f - zone * cut * filament * 0.80f).coerceIn(0.12f, 1f)
    }

    private fun nextGaussian(rng: Random): Float {
        val u1 = rng.nextDouble().coerceIn(1e-6, 1.0)
        val u2 = rng.nextDouble()
        return (sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)).toFloat()
    }

    private fun galacticToEquatorialVec(lDeg: Double, bDeg: Double): Triple<Float, Float, Float> {
        val lRad = lDeg * PI / 180.0
        val bRad = bDeg * PI / 180.0
        val dl = L_NCP_RAD - lRad
        val sinDec = (sin(NGP_DEC_RAD) * sin(bRad) + cos(NGP_DEC_RAD) * cos(bRad) * cos(dl)).coerceIn(-1.0, 1.0)
        val decRad = asin(sinDec)
        val raRad = NGP_RA_RAD + atan2(cos(bRad) * sin(dl), cos(NGP_DEC_RAD) * sin(bRad) - sin(NGP_DEC_RAD) * cos(bRad) * cos(dl))
        val cosDec = cos(decRad)
        return Triple((cosDec * cos(raRad)).toFloat(), (cosDec * sin(raRad)).toFloat(), sinDec.toFloat())
    }
}

internal fun DrawScope.drawStarryMilkyWay(
    epochMillis: Long,
    latDeg: Double,
    lonDeg: Double,
    viewAzDeg: Double,
    viewAltDeg: Double,
    fovDeg: Double,
    density: Float,
    timeSec: Float,
    reducedMotion: Boolean,
    emphasis: Float,
    blueSpaceBackdrop: Boolean,
) {
    val lstRad = SkyDomeMath.localSiderealDeg(epochMillis, lonDeg) * PI / 180.0
    val latRad = latDeg * PI / 180.0
    val cosLst = cos(lstRad); val sinLst = sin(lstRad)
    val cosLat = cos(latRad); val sinLat = sin(latRad)

    val azRad = viewAzDeg * PI / 180.0
    val altRad = SkyDomeMath.clampAtlasAlt(viewAltDeg) * PI / 180.0
    val cosAlt = cos(altRad); val sinAlt = sin(altRad)
    val cosAz = cos(azRad); val sinAz = sin(azRad)

    val fx = cosAlt * cosAz; val fy = cosAlt * sinAz; val fz = sinAlt
    val rx = -sinAz; val ry = cosAz
    val ux = -sinAlt * cosAz; val uy = -sinAlt * sinAz; val uz = cosAlt
    val rHalf = (2.0 * tan((SkyDomeMath.clampAtlasFov(fovDeg) * 0.5) * PI / 180.0 * 0.5)).toFloat()

    // Equatorial -> Horizontal matrix columns: p = H * e
    val h00 = (-sinLat * cosLst).toFloat(); val h01 = (-sinLat * sinLst).toFloat(); val h02 = cosLat.toFloat()
    val h10 = (-sinLst).toFloat(); val h11 = cosLst.toFloat()
    val h20 = (cosLat * cosLst).toFloat(); val h21 = (cosLat * sinLst).toFloat(); val h22 = sinLat.toFloat()

    // Compose camera basis with H so each point uses only 12 scalar multiplies
    val fEx = (fx * h00 + fy * h10 + fz * h20).toFloat()
    val fEy = (fx * h01 + fy * h11 + fz * h21).toFloat()
    val fEz = (fx * h02 + fz * h22).toFloat()
    val rEx = (rx * h00 + ry * h10).toFloat()
    val rEy = (rx * h01 + ry * h11).toFloat()
    val rEz = (rx * h02).toFloat()
    val uEx = (ux * h00 + uy * h10 + uz * h20).toFloat()
    val uEy = (ux * h01 + uy * h11 + uz * h21).toFloat()
    val uEz = (ux * h02 + uz * h22).toFloat()

    val cx = size.width * 0.5f; val cy = size.height * 0.5f
    val halfSpan = min(size.width, size.height) * 0.5f
    val dim = (1f - 0.22f * emphasis) * (if (blueSpaceBackdrop) 0.94f else 1.0f)
    val veilScale = halfSpan / rHalf

    // 1. Continuous overlapping outer silver-blue halo
    drawPuffLayer(MilkyWayStarfieldCache.haloPuffs, fEx, fEy, fEz, rEx, rEy, rEz, uEx, uEy, uEz, h20, h21, h22, cx, cy, halfSpan, rHalf, veilScale, dim, maxAlpha = 0.14f, overrideColor = null)
    // 2. Multi-scale luminous star clouds (Sagittarius, Scutum, Cygnus, Cassiopeia, Perseus, Carina, Norma)
    drawPuffLayer(MilkyWayStarfieldCache.cloudPuffs, fEx, fEy, fEz, rEx, rEy, rEz, uEx, uEy, uEz, h20, h21, h22, cx, cy, halfSpan, rHalf, veilScale, dim, maxAlpha = 0.22f, overrideColor = null)
    // 3. Organic Dark Dust Lane (Great Rift) between luminous clouds and foreground stardust
    val riftColor = if (blueSpaceBackdrop) Color(0xFF02040A) else Color(0xFF000000)
    drawPuffLayer(MilkyWayStarfieldCache.riftPuffs, fEx, fEy, fEz, rEx, rEy, rEz, uEx, uEy, uEz, h20, h21, h22, cx, cy, halfSpan, rHalf, veilScale, dim = 1f, maxAlpha = 0.54f, overrideColor = riftColor)

    // 4. Dense multi-tier Milky Way stardust
    val pad = 4f
    for (i in 0 until MW_STAR_COUNT) {
        val ex = MilkyWayStarfieldCache.ex[i]
        val ey = MilkyWayStarfieldCache.ey[i]
        val ez = MilkyWayStarfieldCache.ez[i]
        val fDot = fEx * ex + fEy * ey + fEz * ez
        if (fDot <= 0.05f) continue
        val sinA = h20 * ex + h21 * ey + h22 * ez
        if (sinA <= -0.02f) continue
        val k = 2f / (1f + fDot)
        val px = cx + ((rEx * ex + rEy * ey + rEz * ez) * k / rHalf) * halfSpan
        if (px < -pad || px > size.width + pad) continue
        val py = cy - ((uEx * ex + uEy * ey + uEz * ez) * k / rHalf) * halfSpan
        if (py < -pad || py > size.height + pad) continue

        val fade = smoothStep(-0.015f, 0.14f, sinA) * smoothStep(0.05f, 0.24f, fDot)
        val r = MilkyWayStarfieldCache.rDp[i] * density
        val wave = if (reducedMotion || r < 0.72f * density) 1f else 0.88f + 0.12f * sin(timeSec * 0.9f + MilkyWayStarfieldCache.phase[i])
        val a = (MilkyWayStarfieldCache.alpha[i] * fade * dim * wave).coerceIn(0f, 0.96f)
        if (a <= 0.015f) continue
        drawCircle(MilkyWayStarfieldCache.color[i].copy(alpha = a), r, Offset(px, py))
    }
}

private fun DrawScope.drawPuffLayer(
    buf: PuffBuffer,
    fEx: Float, fEy: Float, fEz: Float,
    rEx: Float, rEy: Float, rEz: Float,
    uEx: Float, uEy: Float, uEz: Float,
    h20: Float, h21: Float, h22: Float,
    cx: Float, cy: Float, halfSpan: Float, rHalf: Float, veilScale: Float,
    dim: Float, maxAlpha: Float, overrideColor: Color?,
) {
    for (i in 0 until buf.count) {
        val ex = buf.ex[i]; val ey = buf.ey[i]; val ez = buf.ez[i]
        val fDot = fEx * ex + fEy * ey + fEz * ez
        if (fDot <= 0.04f) continue
        val sinA = h20 * ex + h21 * ey + h22 * ez
        if (sinA <= -0.10f) continue
        val k = 2f / (1f + fDot)
        val px = cx + ((rEx * ex + rEy * ey + rEz * ez) * k / rHalf) * halfSpan
        val py = cy - ((uEx * ex + uEy * ey + uEz * ez) * k / rHalf) * halfSpan
        val radPx = buf.rad[i] * veilScale * k
        if (px < -radPx || px > size.width + radPx || py < -radPx || py > size.height + radPx) continue
        val fade = smoothStep(-0.08f, 0.16f, sinA) * smoothStep(0.04f, 0.28f, fDot)
        val a0 = (buf.alpha[i] * fade * dim).coerceIn(0f, maxAlpha)
        if (a0 <= 0.002f) continue
        val c = overrideColor ?: buf.color[i]
        val center = Offset(px, py)
        drawCircle(
            Brush.radialGradient(
                0.00f to c.copy(alpha = a0),
                0.42f to c.copy(alpha = a0 * 0.48f),
                0.78f to c.copy(alpha = a0 * 0.12f),
                1.00f to Color.Transparent,
                center = center,
                radius = radPx,
            ),
            radius = radPx,
            center = center,
        )
    }
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
