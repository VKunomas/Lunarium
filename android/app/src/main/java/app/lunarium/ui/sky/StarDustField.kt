package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private class DeepStar(
    val xDp: Float,
    val yDp: Float,
    val rDp: Float,
    val baseAlpha: Float,
    val color: Color,
    val phase: Float,
    val speed: Float,
)

private class GalacticStar(
    val uAlong: Float,
    val vPerp: Float,
    val rDp: Float,
    val alpha: Float,
    val color: Color,
)

private class VeilPatch(
    val uOffset: Float,
    val vOffset: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val color: Color,
    val rotDeg: Float = 0f,
)

object StarDustField {
    private const val FAR_TILE_DP = 460f
    private const val MID_TILE_DP = 360f
    private const val MILKY_WAY_ANGLE_DEG = -34f
    private const val MILKY_WAY_PARALLAX_DP = 16f

    private val FAR_PALETTE = arrayOf(
        Color(0xFFF4F6FF),
        Color(0xFFC8D7FF),
        Color(0xFFF6E7C8),
    )

    private val MID_PALETTE = arrayOf(
        Color(0xFFFFFFFF),
        Color(0xFFC9DBFF),
        Color(0xFFF4E4C6),
        Color(0xFFE3DCFF),
    )

    private val GALACTIC_PALETTE = arrayOf(
        Color(0xFFBBD0FF),
        Color(0xFFEEF3FF),
        Color(0xFFF7E6C4),
        Color(0xFFD6E2FF),
    )

    private val FAR_STARS: Array<DeepStar> = buildStars(
        seed = 1097, count = 56, tileDp = FAR_TILE_DP,
        minR = 0.42f, maxR = 0.92f, minA = 0.16f, maxA = 0.50f, palette = FAR_PALETTE,
    )
    private val MID_STARS: Array<DeepStar> = buildStars(
        seed = 2473, count = 36, tileDp = MID_TILE_DP,
        minR = 0.65f, maxR = 1.25f, minA = 0.24f, maxA = 0.64f, palette = MID_PALETTE,
    )
    private val GALACTIC_STARS: Array<GalacticStar> = buildGalacticRiver(seed = 4099, count = 290)

    private val GALACTIC_CLOUDS = arrayOf(
        VeilPatch(-0.56f, -0.05f, 0.26f, 0.11f, Color(0xFF7A9BE8).copy(alpha = 0.046f), -6f),
        VeilPatch(-0.34f, 0.04f, 0.24f, 0.13f, Color(0xFFF4DFB8).copy(alpha = 0.072f), 5f),
        VeilPatch(-0.14f, -0.03f, 0.18f, 0.09f, Color(0xFF8E92E4).copy(alpha = 0.036f), -4f),
        VeilPatch(0.06f, 0.015f, 0.30f, 0.14f, Color(0xFFF4DFB8).copy(alpha = 0.088f), 3f),
        VeilPatch(0.18f, -0.055f, 0.22f, 0.10f, Color(0xFF7A9BE8).copy(alpha = 0.058f), -7f),
        VeilPatch(0.36f, 0.05f, 0.25f, 0.12f, Color(0xFF8E92E4).copy(alpha = 0.048f), 6f),
        VeilPatch(0.49f, -0.02f, 0.20f, 0.11f, Color(0xFFF4DFB8).copy(alpha = 0.064f), -3f),
        VeilPatch(0.68f, 0.035f, 0.24f, 0.10f, Color(0xFF7A9BE8).copy(alpha = 0.032f), 4f),
    )

    private val DUST_RIFTS = arrayOf(
        VeilPatch(-0.52f, 0.012f, 0.21f, 0.050f, Color(0xFF02040A).copy(alpha = 0.46f), -9f),
        VeilPatch(-0.30f, -0.014f, 0.23f, 0.058f, Color(0xFF02040A).copy(alpha = 0.58f), 7f),
        VeilPatch(-0.10f, 0.018f, 0.19f, 0.046f, Color(0xFF02040A).copy(alpha = 0.44f), -5f),
        VeilPatch(0.08f, -0.008f, 0.26f, 0.062f, Color(0xFF02040A).copy(alpha = 0.64f), 8f),
        VeilPatch(0.26f, 0.015f, 0.20f, 0.052f, Color(0xFF02040A).copy(alpha = 0.52f), -6f),
        VeilPatch(0.45f, -0.012f, 0.22f, 0.048f, Color(0xFF02040A).copy(alpha = 0.56f), 5f),
        VeilPatch(0.64f, 0.010f, 0.18f, 0.044f, Color(0xFF02040A).copy(alpha = 0.42f), -4f),
    )

    fun DrawScope.drawDeepStarField(
        tabProgress: Float,
        density: Float,
        timeSec: Float,
        reducedMotion: Boolean,
    ) {
        drawTiledStars(FAR_STARS, FAR_TILE_DP, parallaxDp = 8f, tabProgress, density, timeSec, reducedMotion, shimmer = true)
        drawMilkyWayBand(tabProgress, density)
        drawTiledStars(MID_STARS, MID_TILE_DP, parallaxDp = 28f, tabProgress, density, timeSec, reducedMotion, shimmer = false)
    }

    private fun DrawScope.drawMilkyWayBand(tabProgress: Float, density: Float) {
        val diag = hypot(size.width, size.height)
        val minDim = min(size.width, size.height)
        val bandHalfLen = diag * 0.72f + 120f * density
        val veilHalfW = minDim * 0.28f
        val riverHalfW = minDim * 0.28f
        val shift = -tabProgress * MILKY_WAY_PARALLAX_DP * density

        withTransform({
            translate(size.width * 0.5f + shift, size.height * 0.5f)
            rotate(MILKY_WAY_ANGLE_DEG, pivot = Offset.Zero)
        }) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.28f to Color(0xFF4C68B4).copy(alpha = 0.011f),
                    0.50f to Color(0xFF7B98E2).copy(alpha = 0.025f),
                    0.72f to Color(0xFF4C68B4).copy(alpha = 0.011f),
                    1f to Color.Transparent,
                    startY = -veilHalfW,
                    endY = veilHalfW,
                ),
                topLeft = Offset(-bandHalfLen, -veilHalfW),
                size = Size(bandHalfLen * 2f, veilHalfW * 2f),
            )
            for (cloud in GALACTIC_CLOUDS) {
                drawEllipticalPatch(cloud, bandHalfLen, minDim)
            }
            for (rift in DUST_RIFTS) {
                drawEllipticalPatch(rift, bandHalfLen, minDim)
            }
            for (star in GALACTIC_STARS) {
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
                brush = Brush.radialGradient(listOf(patch.color, Color.Transparent), Offset.Zero, ry),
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
        shimmer: Boolean,
    ) {
        val tilePx = tileDp * density
        val cols = ceil(size.width / tilePx).toInt() + 2
        val rows = ceil(size.height / tilePx).toInt() + 1
        val shift = -tabProgress * parallaxDp * density
        val wrappedShift = ((shift % tilePx) + tilePx) % tilePx - tilePx

        for (ty in 0 until rows) {
            val baseY = ty * tilePx
            for (tx in 0 until cols) {
                val baseX = tx * tilePx + wrappedShift
                for (star in stars) {
                    val x = baseX + star.xDp * density
                    val y = baseY + star.yDp * density
                    if (x < -4f || x > size.width + 4f || y < -4f || y > size.height + 4f) continue
                    val alpha = if (shimmer && !reducedMotion) {
                        val wave = 0.78f + 0.22f * sin(timeSec * star.speed + star.phase)
                        (star.baseAlpha * wave).coerceIn(0.10f, 0.75f)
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
                speed = 0.45f + rng.nextFloat() * 0.65f,
            )
        }
    }

    private fun buildGalacticRiver(seed: Int, count: Int): Array<GalacticStar> {
        val rng = Random(seed)
        val knotCenters = floatArrayOf(-0.36f, 0.07f, 0.48f)
        return Array(count) { idx ->
            val u1 = rng.nextFloat().coerceAtLeast(1e-4f)
            val u2 = rng.nextFloat()
            val gauss = sqrt(-2f * ln(u1)) * cos(2f * PI.toFloat() * u2)
            val uAlong = if (idx % 5 < 3) {
                val gAlong = sqrt(-2f * ln(rng.nextFloat().coerceAtLeast(1e-4f))) * cos(2f * PI.toFloat() * rng.nextFloat())
                (knotCenters[idx % knotCenters.size] + gAlong * 0.14f).coerceIn(-1f, 1f)
            } else {
                rng.nextFloat() * 2f - 1f
            }
            val spreadScale = if (idx % 5 == 0) 0.70f else 0.40f
            GalacticStar(
                uAlong = uAlong,
                vPerp = (gauss * spreadScale).coerceIn(-1.45f, 1.45f),
                rDp = 0.35f + rng.nextFloat() * 0.70f,
                alpha = 0.16f + rng.nextFloat() * 0.52f,
                color = GALACTIC_PALETTE[(idx + rng.nextInt(GALACTIC_PALETTE.size)) % GALACTIC_PALETTE.size],
            )
        }
    }
}
