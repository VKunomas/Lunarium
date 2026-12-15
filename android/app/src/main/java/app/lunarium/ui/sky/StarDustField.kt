package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sin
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

private class NebulaWisp(
    val xFrac: Float,
    val yFrac: Float,
    val radiusFrac: Float,
    val colors: List<Color>,
)

object StarDustField {
    private const val FAR_TILE_DP = 460f
    private const val MID_TILE_DP = 360f
    private const val DUST_TILE_DP = 440f

    private val FAR_PALETTE = arrayOf(
        Color(0xFFF4F6FF),
        Color(0xFFC8D7FF),
        Color(0xFFF6E7C8),
    )

    private val MID_PALETTE = arrayOf(
        Color(0xFFFFFFFF),
        Color(0xFFD5E0FF),
        Color(0xFFEEE2C8),
    )

    private val DUST_PALETTE = arrayOf(
        Color(0xFFD6E0FF),
        Color(0xFFB9C8F2),
        Color(0xFFE7DAF5),
    )

    private val FAR_STARS: Array<DeepStar> = buildStars(seed = 1097, count = 48, tileDp = FAR_TILE_DP, minR = 0.45f, maxR = 0.95f, minA = 0.18f, maxA = 0.52f, palette = FAR_PALETTE)
    private val MID_STARS: Array<DeepStar> = buildStars(seed = 2473, count = 28, tileDp = MID_TILE_DP, minR = 0.65f, maxR = 1.25f, minA = 0.24f, maxA = 0.62f, palette = MID_PALETTE)
    private val DUST_SPECKS: Array<DeepStar> = buildMilkyWayDust(seed = 4099, count = 72, tileDp = DUST_TILE_DP)

    private val NEBULA_WISPS: Array<NebulaWisp> = arrayOf(
        NebulaWisp(0.22f, 0.24f, 0.44f, listOf(Color(0xFF4F66B2).copy(alpha = 0.055f), Color.Transparent)),
        NebulaWisp(0.52f, 0.48f, 0.50f, listOf(Color(0xFF9FB4E8).copy(alpha = 0.048f), Color.Transparent)),
        NebulaWisp(0.80f, 0.72f, 0.46f, listOf(Color(0xFF7B67B0).copy(alpha = 0.062f), Color.Transparent)),
    )

    fun DrawScope.drawDeepStarField(
        tabProgress: Float,
        density: Float,
        timeSec: Float,
        reducedMotion: Boolean,
    ) {
        drawNebulaAndDust(tabProgress, density)
        drawTiledStars(FAR_STARS, FAR_TILE_DP, parallaxDp = 6f, tabProgress, density, timeSec, reducedMotion, shimmer = true)
        drawTiledStars(MID_STARS, MID_TILE_DP, parallaxDp = 11f, tabProgress, density, timeSec, reducedMotion, shimmer = false)
    }

    private fun DrawScope.drawNebulaAndDust(tabProgress: Float, density: Float) {
        val maxDim = max(size.width, size.height)
        val wispShift = -tabProgress * 9f * density
        for (wisp in NEBULA_WISPS) {
            val center = Offset(size.width * wisp.xFrac + wispShift, size.height * wisp.yFrac)
            val radius = maxDim * wisp.radiusFrac
            drawCircle(
                brush = Brush.radialGradient(colors = wisp.colors, center = center, radius = radius),
                radius = radius,
                center = center,
            )
        }
        drawTiledStars(DUST_SPECKS, DUST_TILE_DP, parallaxDp = 9f, tabProgress, density, 0f, reducedMotion = true, shimmer = false)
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

    private fun buildMilkyWayDust(seed: Int, count: Int, tileDp: Float): Array<DeepStar> {
        val rng = Random(seed)
        return Array(count) { idx ->
            val along = rng.nextFloat()
            val bandSpread = (rng.nextFloat() + rng.nextFloat() - 1f) * 0.26f
            val u = ((along + bandSpread * 0.45f) % 1f + 1f) % 1f
            val v = ((along - bandSpread * 0.55f) % 1f + 1f) % 1f
            DeepStar(
                xDp = u * tileDp,
                yDp = v * tileDp,
                rDp = 0.30f + rng.nextFloat() * 0.35f,
                baseAlpha = 0.10f + rng.nextFloat() * 0.22f,
                color = DUST_PALETTE[idx % DUST_PALETTE.size],
                phase = 0f,
                speed = 0f,
            )
        }
    }
}
