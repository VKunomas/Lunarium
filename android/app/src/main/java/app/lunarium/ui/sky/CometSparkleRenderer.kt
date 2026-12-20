package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val COMET_SPARKLE_COUNT = 22

internal data class CometColorSet(
    val comaCore: Color,
    val comaHalo: Color,
    val ionCore: Color,
    val ionOuter: Color,
    val dustInner: Color,
    val dustOuter: Color,
)

internal fun blendCometPalette(
    base: CometPalette,
    shifted: CometPalette?,
    blend: Float,
): CometColorSet {
    val t = blend.coerceIn(0f, 1f)
    if (shifted == null || shifted == base || t <= 0.001f) {
        return CometColorSet(base.comaCore, base.comaHalo, base.ionCore, base.ionOuter, base.dustInner, base.dustOuter)
    }
    return CometColorSet(
        comaCore = lerp(base.comaCore, shifted.comaCore, t),
        comaHalo = lerp(base.comaHalo, shifted.comaHalo, t),
        ionCore = lerp(base.ionCore, shifted.ionCore, t),
        ionOuter = lerp(base.ionOuter, shifted.ionOuter, t),
        dustInner = lerp(base.dustInner, shifted.dustInner, t),
        dustOuter = lerp(base.dustOuter, shifted.dustOuter, t),
    )
}

internal fun blendCometSplitColors(
    base: CometPalette,
    duo: CometSplitDuo,
    blend: Float,
): CometColorSet {
    val t = blend.coerceIn(0f, 1f)
    if (t <= 0.001f) {
        return CometColorSet(base.comaCore, base.comaHalo, base.ionCore, base.ionOuter, base.dustInner, base.dustOuter)
    }
    return CometColorSet(
        comaCore = lerp(base.comaCore, duo.comaCore, t),
        comaHalo = lerp(base.comaHalo, duo.comaHalo, t),
        ionCore = lerp(base.ionCore, duo.ionCore, t),
        ionOuter = lerp(base.ionOuter, duo.ionOuter, t),
        dustInner = lerp(base.dustInner, duo.dustInner, t),
        dustOuter = lerp(base.dustOuter, duo.dustOuter, t),
    )
}

/** Draws a glittering stardust sparkle burst along the comet head and both trails. */
internal fun DrawScope.drawCometSparkles(
    pass: CometPass,
    curve: CometTrailCurve,
    fade: Float,
    sparkProgress: Float,
    sparkSeed: Int,
    colors: CometColorSet = blendCometPalette(pass.palette, null, 0f),
    sparkIntensity: Float = 1f,
    splitActive: Boolean = false,
) {
    val t = sparkProgress.coerceIn(0f, 1f)
    if (fade <= 0.005f || t <= 0f || t >= 1f) return

    val intensity = sparkIntensity.coerceIn(1f, 1.5f)
    val count = (COMET_SPARKLE_COUNT * intensity).toInt()
    val rng = Random(pass.passId * 9973L + sparkSeed * 4099L + 7919L)
    val twoPi = 2f * PI.toFloat()
    val scalePx = pass.scale * density
    val paletteColors = arrayOf(colors.comaCore, colors.comaHalo, colors.ionCore, colors.dustInner)

    for (i in 0 until count) {
        val isHead = i < 6
        val isIon = !isHead && (i % 2 == 0)
        val u = if (isHead) 0f else 0.06f + rng.nextFloat() * 0.84f
        val baseAngle = rng.nextFloat() * twoPi
        val radialFactor = rng.nextFloat()
        val latRand = rng.nextFloat() * 2f - 1f
        val driftRand = rng.nextFloat()
        val driftTilt = rng.nextFloat()
        val delay = rng.nextFloat() * 0.16f
        val life = 0.72f + rng.nextFloat() * 0.28f
        val phase = rng.nextFloat() * twoPi
        val cycles = 2.2f + rng.nextFloat() * 2.6f
        val sizeRand = rng.nextFloat()
        val rotDeg = rng.nextFloat() * 45f

        val localT = ((t - delay) / life).coerceIn(0f, 1f)
        if (localT <= 0f || localT >= 1f) continue

        val rise = (localT / 0.12f).coerceIn(0f, 1f)
        val fall = ((1f - localT) / 0.88f).coerceIn(0f, 1f).pow(1.25f)
        val twinkle = 0.30f + 0.70f * (0.5f + 0.5f * sin(localT * cycles * twoPi + phase))
        val alpha = (rise * fall * twinkle * fade * (0.86f + 0.06f * (intensity - 1f))).coerceIn(0f, 0.92f)
        if (alpha <= 0.02f) continue

        val anchor: Offset
        val driftDir: Offset
        val driftDist: Float
        if (isHead) {
            val baseR = (2.0f + radialFactor * 7.2f) * scalePx
            anchor = Offset(cos(baseAngle) * baseR, sin(baseAngle) * baseR)
            driftDir = Offset(cos(baseAngle), sin(baseAngle))
            driftDist = (8.5f + driftRand * 15.5f) * scalePx
        } else {
            val trailPt = if (isIon) {
                quadPoint(u, curve.ionCtrlX, curve.ionCtrlY, curve.ionEndX, curve.ionEndY)
            } else {
                quadPoint(u, curve.dustCtrlX, curve.dustCtrlY, curve.dustEndX, curve.dustEndY)
            }
            val latSpread = if (isIon) 5.5f + 9.5f * u else 9.0f + pass.dustFanWidthDp * 0.65f * u
            val latOffset = latRand * latSpread * density
            anchor = Offset(trailPt.x, trailPt.y + latOffset)
            val outSign = if (latOffset >= 0f) 1f else -1f
            val dAng = outSign * (0.55f + driftTilt * 1.45f)
            driftDir = Offset(-0.32f + 0.44f * cos(dAng), sin(dAng))
            driftDist = (6.0f + driftRand * 13.0f) * scalePx
        }

        val easeOut = 1f - (1f - localT).pow(3f)
        val pos = Offset(anchor.x + driftDir.x * driftDist * easeOut, anchor.y + driftDir.y * driftDist * easeOut)
        val tint = if (splitActive) {
            if (isHead) {
                if (i % 2 == 0) colors.ionCore else colors.dustInner
            } else if (isIon) {
                if (i % 4 == 0) colors.ionCore else colors.ionOuter
            } else {
                if (i % 3 == 0) colors.comaHalo else colors.dustInner
            }
        } else if (isHead) {
            if (i % 2 == 0) colors.comaCore else colors.comaHalo
        } else if (isIon) {
            if (i % 4 == 0) colors.ionCore else colors.comaHalo
        } else {
            paletteColors[i % paletteColors.size]
        }

        if (i % 5 == 0 || i < 4) {
            val arm = (2.5f + sizeRand * 2.3f) * (0.65f + 0.35f * twinkle) * (0.95f + 0.14f * (intensity - 1f)) * scalePx.coerceAtLeast(0.75f * density)
            drawFourPointSparkle(pos, arm, rotDeg, tint, alpha)
        } else {
            val pinR = (0.62f + sizeRand * 0.62f) * (0.72f + 0.28f * twinkle) * (0.96f + 0.12f * (intensity - 1f)) * density
            val haloR = pinR * 2.9f
            drawCircle(
                Brush.radialGradient(
                    0.00f to tint.copy(alpha = alpha * 0.56f), 0.45f to tint.copy(alpha = alpha * 0.20f),
                    1.00f to Color.Transparent, center = pos, radius = haloR,
                ),
                radius = haloR, center = pos,
            )
            drawCircle(color = Color.White.copy(alpha = alpha * 0.94f), radius = pinR, center = pos)
        }
    }
}

private fun DrawScope.drawFourPointSparkle(center: Offset, armLen: Float, rotDeg: Float, tint: Color, alpha: Float) {
    val haloR = armLen * 1.15f
    drawCircle(
        Brush.radialGradient(
            0.00f to tint.copy(alpha = alpha * 0.42f), 0.50f to tint.copy(alpha = alpha * 0.14f),
            1.00f to Color.Transparent, center = center, radius = haloR,
        ),
        radius = haloR, center = center,
    )
    val strokeW = (0.75f * density).coerceAtLeast(1.0f)
    withTransform({ translate(center.x, center.y); rotate(rotDeg, pivot = Offset.Zero) }) {
        val armColor = tint.copy(alpha = alpha * 0.85f)
        drawLine(armColor, Offset(-armLen, 0f), Offset(armLen, 0f), strokeW, StrokeCap.Round)
        drawLine(armColor, Offset(0f, -armLen), Offset(0f, armLen), strokeW, StrokeCap.Round)
    }
    drawCircle(color = Color.White.copy(alpha = alpha), radius = 0.85f * density, center = center)
}
