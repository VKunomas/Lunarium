package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal data class DeepStar(
    val xDp: Float,
    val yDp: Float,
    val rDp: Float,
    val baseAlpha: Float,
    val color: Color,
    val phase: Float,
    val speed: Float,
)

internal data class GalacticStar(
    val uAlong: Float,
    val vPerp: Float,
    val rDp: Float,
    val alpha: Float,
    val color: Color,
)

internal data class VeilPatch(
    val uOffset: Float,
    val vOffset: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val color: Color,
    val rotDeg: Float,
)

private class CachedStarfieldDayKey(val dayKey: Long, val dayStartMs: Long, val nextDayStartMs: Long)
@Volatile private var cachedStarfieldDayKey: CachedStarfieldDayKey? = null

internal fun dailyStarfieldDayKey(nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    return cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)
}

internal fun currentStarfieldDayKey(nowMillis: Long = System.currentTimeMillis()): Long {
    val c = cachedStarfieldDayKey
    if (c != null && nowMillis >= c.dayStartMs && nowMillis < c.nextDayStartMs) return c.dayKey
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    val key = cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val startMs = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 1)
    cachedStarfieldDayKey = CachedStarfieldDayKey(key, startMs, cal.timeInMillis)
    return key
}

internal fun dailyStarfieldSeed(baseSeed: Int, dayKey: Long): Int {
    var z = dayKey + baseSeed.toLong() * -7046029254386353131L + -7046029254386353131L
    z = (z xor (z ushr 30)) * -4658895280553007687L
    z = (z xor (z ushr 27)) * -7723592293110705685L
    return (z xor (z ushr 31)).toInt()
}

internal fun dailyStarfieldShiftOffset(baseSeed: Int, layerIdx: Int, dayKey: Long, tileDp: Float): Float =
    (((dailyStarfieldSeed(baseSeed + layerIdx, dayKey) ushr 8) and 0xFFFFFF) / 16777216f) * tileDp

internal class DailyDeepStarField(
    val dayKey: Long,
    val farStars: Array<DeepStar>,
    val midStars: Array<DeepStar>,
    val galacticClouds: Array<VeilPatch>,
    val dustRifts: Array<VeilPatch>,
    val galacticStars: Array<GalacticStar>,
)

object StarDustField {
    private const val FAR_TILE_DP = 460f
    private const val MID_TILE_DP = 360f
    private const val MILKY_WAY_ANGLE_DEG = -34f
    private const val MILKY_WAY_PARALLAX_DP = 18f
    private const val ECLIPTIC_Y_PARALLAX_RATIO = 0.24f

    private val FAR_PALETTE = arrayOf(
        Color(0xFFF4F6FF),
        Color(0xFFC8D7FF),
        Color(0xFFE4E8F0),
        Color(0xFFF9EFE2),
    )

    private val MID_PALETTE = arrayOf(
        Color(0xFFFFFFFF),
        Color(0xFFC9DBFF),
        Color(0xFFE8ECF4),
        Color(0xFFD8DEE8),
    )

    private val GALACTIC_PALETTE = arrayOf(
        Color(0xFFFFFFFF),
        Color(0xFFE8ECF6),
        Color(0xFFC8DAFA),
        Color(0xFFF8EEDB),
        Color(0xFFDCE4F2),
    )

    private val COOL_CLOUD_COLORS = arrayOf(
        Color(0xFFBCCEE8),
        Color(0xFFCEDCF2),
        Color(0xFFD8E4F5),
    )

    private val WARM_CLOUD_COLORS = arrayOf(
        Color(0xFFF5EFE4),
        Color(0xFFFBF3E6),
        Color(0xFFECEFF7),
    )

    @Volatile private var cachedField: DailyDeepStarField? = null

    internal fun buildDailyField(dayKey: Long): DailyDeepStarField = DailyDeepStarField(
        dayKey = dayKey,
        farStars = buildStars(
            seed = dailyStarfieldSeed(1097, dayKey), count = 96, tileDp = FAR_TILE_DP,
            minR = 0.34f, maxR = 0.82f, minA = 0.12f, maxA = 0.44f, palette = FAR_PALETTE,
        ),
        midStars = buildStars(
            seed = dailyStarfieldSeed(2473, dayKey), count = 52, tileDp = MID_TILE_DP,
            minR = 0.52f, maxR = 1.10f, minA = 0.20f, maxA = 0.56f, palette = MID_PALETTE,
        ),
        galacticClouds = buildNebulaClouds(seed = dailyStarfieldSeed(3181, dayKey)),
        dustRifts = buildDustRifts(seed = dailyStarfieldSeed(5113, dayKey)),
        galacticStars = buildGalacticRiver(seed = dailyStarfieldSeed(4099, dayKey), count = 1350),
    )

    private fun resolveDailyField(dayKey: Long = currentStarfieldDayKey()): DailyDeepStarField {
        val current = cachedField
        if (current != null && current.dayKey == dayKey) return current
        return buildDailyField(dayKey).also { cachedField = it }
    }

    fun DrawScope.drawDeepStarField(
        tabProgress: Float,
        density: Float,
        timeSec: Float,
        reducedMotion: Boolean,
    ) {
        val field = resolveDailyField()
        drawTiledStars(field.farStars, FAR_TILE_DP, parallaxDp = 10f, tabProgress, density, timeSec, reducedMotion, shimmerAmp = 0.14f)
        drawMilkyWayBand(field, tabProgress, density)
        drawTiledStars(field.midStars, MID_TILE_DP, parallaxDp = 28f, tabProgress, density, timeSec, reducedMotion, shimmerAmp = 0.09f)
    }

    private fun spineV(uAlong: Float): Float =
        0.048f * sin(uAlong * 3.1f + 0.4f) - 0.024f * cos(uAlong * 5.2f)

    private fun widthProfile(uAlong: Float): Float =
        (1.18f - 0.55f * (uAlong * uAlong)).coerceIn(0.45f, 1.25f)

    private fun DrawScope.drawMilkyWayBand(field: DailyDeepStarField, tabProgress: Float, density: Float) {
        val diag = hypot(size.width, size.height)
        val minDim = min(size.width, size.height)
        val bandHalfLen = diag * 0.72f + 120f * density
        val riverHalfW = minDim * 0.36f
        val shiftX = -tabProgress * MILKY_WAY_PARALLAX_DP * density
        val shiftY = -tabProgress * MILKY_WAY_PARALLAX_DP * ECLIPTIC_Y_PARALLAX_RATIO * density

        withTransform({
            translate(size.width * 0.5f + shiftX, size.height * 0.5f + shiftY)
            rotate(MILKY_WAY_ANGLE_DEG, pivot = Offset.Zero)
        }) {
            for (cloud in field.galacticClouds) {
                drawEllipticalPatch(cloud, bandHalfLen, minDim)
            }
            for (rift in field.dustRifts) {
                drawEllipticalPatch(rift, bandHalfLen, minDim)
            }
            for (star in field.galacticStars) {
                val x = star.uAlong * bandHalfLen
                val y = star.vPerp * riverHalfW
                drawCircle(star.color.copy(alpha = star.alpha), star.rDp * density, Offset(x, y))
            }
        }
    }

    private fun DrawScope.drawEllipticalPatch(patch: VeilPatch, bandHalfLen: Float, minDim: Float) {
        val cx = patch.uOffset * bandHalfLen
        val cy = patch.vOffset * minDim
        val rx = patch.rxFrac * bandHalfLen
        val ry = max(1f, patch.ryFrac * minDim)
        withTransform({
            translate(cx, cy)
            if (patch.rotDeg != 0f) rotate(patch.rotDeg, pivot = Offset.Zero)
            scale(scaleX = rx / ry, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to patch.color,
                    0.36f to patch.color.copy(alpha = patch.color.alpha * 0.52f),
                    0.72f to patch.color.copy(alpha = patch.color.alpha * 0.14f),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = ry,
                ),
                radius = ry,
                center = Offset.Zero,
            )
        }
    }

    private fun DrawScope.drawTiledStars(
        stars: Array<DeepStar>,
        tileDp: Float,
        parallaxDp: Float,
        tabProgress: Float,
        density: Float,
        timeSec: Float,
        reducedMotion: Boolean,
        shimmerAmp: Float,
    ) {
        val tilePx = tileDp * density
        val cols = ceil(size.width / tilePx).toInt() + 2
        val rows = ceil(size.height / tilePx).toInt() + 2
        val shiftX = -tabProgress * parallaxDp * density
        val shiftY = -tabProgress * parallaxDp * ECLIPTIC_Y_PARALLAX_RATIO * density
        val wrappedX = ((shiftX % tilePx) + tilePx) % tilePx - tilePx
        val wrappedY = ((shiftY % tilePx) + tilePx) % tilePx - tilePx

        for (ty in 0 until rows) {
            val baseY = ty * tilePx + wrappedY
            for (tx in 0 until cols) {
                val baseX = tx * tilePx + wrappedX
                for (star in stars) {
                    val x = baseX + star.xDp * density
                    val y = baseY + star.yDp * density
                    if (x < -4f || x > size.width + 4f || y < -4f || y > size.height + 4f) continue
                    val alpha = if (!reducedMotion && shimmerAmp > 0f) {
                        val wave = (1f - shimmerAmp) + shimmerAmp * sin(timeSec * star.speed + star.phase)
                        (star.baseAlpha * wave).coerceIn(0.08f, 0.72f)
                    } else {
                        star.baseAlpha
                    }
                    drawCircle(star.color.copy(alpha = alpha), star.rDp * density, Offset(x, y))
                }
            }
        }
    }

    private fun buildStars(
        seed: Int,
        count: Int,
        tileDp: Float,
        minR: Float,
        maxR: Float,
        minA: Float,
        maxA: Float,
        palette: Array<Color>,
    ): Array<DeepStar> {
        val rng = Random(seed)
        return Array(count) { idx ->
            DeepStar(
                xDp = rng.nextFloat() * tileDp,
                yDp = rng.nextFloat() * tileDp,
                rDp = minR + rng.nextFloat() * (maxR - minR),
                baseAlpha = minA + rng.nextFloat() * (maxA - minA),
                color = palette[(idx + rng.nextInt(palette.size)) % palette.size],
                phase = rng.nextFloat() * 6.283f,
                speed = 0.21f + rng.nextFloat() * 0.33f,
            )
        }
    }

    private fun buildNebulaClouds(seed: Int): Array<VeilPatch> {
        val rng = Random(seed)
        val patches = ArrayList<VeilPatch>(24)
        for (i in 0 until 10) {
            val u = -0.82f + i * 0.18f + (rng.nextFloat() - 0.5f) * 0.08f
            val prof = widthProfile(u)
            val v = spineV(u) + (rng.nextFloat() - 0.5f) * 0.14f * prof
            val alpha = (0.024f + 0.022f * prof) * (0.8f + rng.nextFloat() * 0.4f)
            patches.add(
                VeilPatch(
                    uOffset = u,
                    vOffset = v,
                    rxFrac = (0.18f + rng.nextFloat() * 0.14f) * (0.85f + 0.25f * prof),
                    ryFrac = (0.135f + rng.nextFloat() * 0.125f) * prof,
                    color = COOL_CLOUD_COLORS[i % COOL_CLOUD_COLORS.size].copy(alpha = alpha * 0.94f),
                    rotDeg = (rng.nextFloat() - 0.5f) * 32f,
                ),
            )
        }
        val coreStops = floatArrayOf(-0.54f, -0.36f, -0.18f, -0.02f, 0.10f, 0.22f, 0.38f, 0.52f, 0.68f)
        for ((i, baseU) in coreStops.withIndex()) {
            val u = baseU + (rng.nextFloat() - 0.5f) * 0.06f
            val coreWeight = (1f - min(1f, abs(u - 0.08f) * 1.15f)).coerceIn(0.25f, 1f)
            val v = spineV(u) + (rng.nextFloat() - 0.5f) * 0.09f
            val alpha = 0.032f + 0.044f * coreWeight
            patches.add(
                VeilPatch(
                    uOffset = u,
                    vOffset = v,
                    rxFrac = 0.12f + rng.nextFloat() * 0.11f,
                    ryFrac = (0.082f + rng.nextFloat() * 0.088f) * (0.7f + 0.4f * coreWeight),
                    color = WARM_CLOUD_COLORS[i % WARM_CLOUD_COLORS.size].copy(alpha = alpha * 0.94f),
                    rotDeg = (rng.nextFloat() - 0.5f) * 26f,
                ),
            )
        }
        val knotU = floatArrayOf(-0.34f, -0.06f, 0.14f, 0.34f, 0.50f)
        for ((i, u) in knotU.withIndex()) {
            patches.add(
                VeilPatch(
                    uOffset = u + (rng.nextFloat() - 0.5f) * 0.04f,
                    vOffset = spineV(u) + (rng.nextFloat() - 0.5f) * 0.06f,
                    rxFrac = 0.08f + rng.nextFloat() * 0.06f,
                    ryFrac = 0.045f + rng.nextFloat() * 0.040f,
                    color = WARM_CLOUD_COLORS[(i + 1) % WARM_CLOUD_COLORS.size].copy(alpha = 0.048f + rng.nextFloat() * 0.030f),
                    rotDeg = (rng.nextFloat() - 0.5f) * 24f,
                ),
            )
        }
        return patches.toTypedArray()
    }

    private fun buildDustRifts(seed: Int): Array<VeilPatch> {
        val rng = Random(seed)
        val riftDark = Color(0xFF02040A)
        return Array(14) { i ->
            val u = -0.68f + i * 0.105f + (rng.nextFloat() - 0.5f) * 0.05f
            val branchSign = if (i % 3 == 0) 1f else if (i % 3 == 1) -1f else 0.45f
            val lateralOffset = branchSign * (0.028f + rng.nextFloat() * 0.065f)
            val coreBoost = (1f - min(1f, abs(u) * 0.9f)).coerceIn(0.35f, 1f)
            VeilPatch(
                uOffset = u,
                vOffset = spineV(u) + lateralOffset,
                rxFrac = 0.09f + rng.nextFloat() * 0.13f,
                ryFrac = 0.018f + rng.nextFloat() * 0.036f,
                color = riftDark.copy(alpha = (0.16f + rng.nextFloat() * 0.15f) * (0.75f + 0.35f * coreBoost)),
                rotDeg = branchSign * (7f + rng.nextFloat() * 17f),
            )
        }
    }

    private fun buildGalacticRiver(seed: Int, count: Int): Array<GalacticStar> {
        val rng = Random(seed)
        val knotCenters = floatArrayOf(-0.42f, -0.08f, 0.15f, 0.47f)
        return Array(count) { idx ->
            val u1 = rng.nextFloat().coerceAtLeast(1e-4f)
            val u2 = rng.nextFloat()
            val gauss = sqrt(-2f * ln(u1)) * cos(2f * PI.toFloat() * u2)
            val uAlong = when {
                idx % 7 < 4 -> {
                    val gAlong = sqrt(-2f * ln(rng.nextFloat().coerceAtLeast(1e-4f))) * cos(2f * PI.toFloat() * rng.nextFloat())
                    (knotCenters[idx % knotCenters.size] + gAlong * 0.14f).coerceIn(-1f, 1f)
                }
                else -> rng.nextFloat() * 2f - 1f
            }
            val prof = widthProfile(uAlong)
            val spreadScale = (if (idx % 4 == 0) 0.72f else 0.38f) * prof
            val spurBias = if (idx % 9 == 0) (if (idx % 2 == 0) 0.06f else -0.06f) else 0f
            val vPerp = (spineV(uAlong) * 2.1f + spurBias + gauss * spreadScale).coerceIn(-1.55f, 1.55f)
            GalacticStar(
                uAlong = uAlong,
                vPerp = vPerp,
                rDp = 0.20f + rng.nextFloat().let { it * it } * 0.52f,
                alpha = 0.12f + rng.nextFloat() * 0.46f,
                color = GALACTIC_PALETTE[(idx + rng.nextInt(GALACTIC_PALETTE.size)) % GALACTIC_PALETTE.size],
            )
        }
    }
}
