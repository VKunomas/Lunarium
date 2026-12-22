package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.lunarium.domain.astronomy.BreathFrame
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class BreathingSkyStar(
    val xFrac: Float, val yFrac: Float, val radiusDp: Float, val alpha: Float,
    val phase: Float, val speed: Float, val tint: Color, val hasHalo: Boolean,
)

private val BREATHING_STAR_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFD8E6FF), Color(0xFFBBD0FA), Color(0xFFFFF0D4))

internal val BREATHING_SKY_STARS: List<BreathingSkyStar> = Random(9107).let { rng ->
    List(58) { i ->
        val tier = when { i % 7 == 0 -> 2; i % 3 == 0 -> 1; else -> 0 }
        BreathingSkyStar(
            xFrac = rng.nextFloat(), yFrac = rng.nextFloat(),
            radiusDp = when (tier) { 2 -> 1.30f + rng.nextFloat() * 0.55f; 1 -> 0.85f + rng.nextFloat() * 0.40f; else -> 0.45f + rng.nextFloat() * 0.42f },
            alpha = when (tier) { 2 -> 0.58f + rng.nextFloat() * 0.34f; 1 -> 0.36f + rng.nextFloat() * 0.30f; else -> 0.18f + rng.nextFloat() * 0.24f },
            phase = rng.nextFloat() * 6.283f, speed = 0.65f + rng.nextFloat() * 1.15f,
            tint = BREATHING_STAR_TINTS[i % BREATHING_STAR_TINTS.size], hasHalo = tier == 2,
        )
    }
}

internal fun DrawScope.drawBreathingNightSky(
    center: Offset, minDim: Float, ultraDim: Boolean, stars: List<BreathingSkyStar>,
    frame: BreathFrame, level: Float, isRunning: Boolean, reducedMotion: Boolean,
) {
    if (ultraDim) {
        drawRect(Color(0xFF000000))
    } else {
        drawRect(Brush.radialGradient(listOf(Color(0xFF120F18), Color(0xFF08070E), Color(0xFF030306)), center, minDim * 0.98f))
        val mistA = Offset(size.width * 0.28f, size.height * 0.24f)
        val mistB = Offset(size.width * 0.74f, size.height * 0.76f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8C6F3E).copy(alpha = 0.10f), Color.Transparent), mistA, minDim * 0.55f), minDim * 0.55f, mistA)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFC4A46A).copy(alpha = 0.07f), Color.Transparent), mistB, minDim * 0.48f), minDim * 0.48f, mistB)
    }
    val twinkleClock = if (!reducedMotion && isRunning) frame.cycleIndex * 6.283f + frame.segmentFraction * 3.1416f else 0f
    val skyExpand = if (reducedMotion) 1f else 1f + level * 0.016f
    val dimMul = if (ultraDim) 0.34f else 0.90f
    for (s in stars) {
        val twinkle = if (reducedMotion || !isRunning) 1f else 0.70f + 0.30f * sin(twinkleClock * s.speed + s.phase)
        val alpha = (s.alpha * twinkle * dimMul).coerceIn(0.04f, 0.92f)
        val pos = center + (Offset(size.width * s.xFrac, size.height * s.yFrac) - center) * skyExpand
        val r = s.radiusDp.dp.toPx()
        if (s.hasHalo && !ultraDim) drawCircle(s.tint.copy(alpha = alpha * 0.22f), r * 2.9f, pos)
        drawCircle(s.tint.copy(alpha = alpha), r, pos)
    }
}

internal fun DrawScope.drawLiveLunarCore(
    center: Offset, coreR: Float, level: Float, ultraDim: Boolean,
    moonBitmap: ImageBitmap?, moonPhase: Double, moonIllum: Double,
) {
    val coreRim = if (ultraDim) Color(0xFF9C8964) else Color(0xFFFFF3D4)
    val corona = if (ultraDim) Color(0xFF5D5340) else Color(0xFFDFC88E)
    drawCircle(
        Brush.radialGradient(
            listOf(corona.copy(alpha = (if (ultraDim) 0.08f else 0.18f) + level * 0.12f), Color(0xFF8C6F3E).copy(alpha = if (ultraDim) 0.03f else 0.10f), Color.Transparent),
            center, coreR * 1.48f,
        ),
        coreR * 1.48f, center,
    )
    val diskPath = Path().apply { addOval(Rect(center.x - coreR, center.y - coreR, center.x + coreR, center.y + coreR)) }
    clipPath(diskPath) {
        if (moonBitmap != null) {
            val side = ((coreR * 2f) / MoonLighting.DISK_RADIUS_RATIO.toFloat()).roundToInt().coerceAtLeast(1)
            val topLeft = IntOffset((center.x - side * 0.5f).roundToInt(), (center.y - side * 0.5f).roundToInt())
            drawImage(moonBitmap, dstOffset = topLeft, dstSize = IntSize(side, side), alpha = if (ultraDim) 0.52f else 0.86f)
        } else {
            drawCircle(Color(0xFF141B30), coreR, center)
            val litOffset = if (moonPhase <= 0.5) coreR * (1f - moonIllum.toFloat()) else -coreR * (1f - moonIllum.toFloat())
            drawCircle(Brush.radialGradient(listOf(Color(0xFFDDE5F8).copy(alpha = 0.65f * moonIllum.toFloat()), Color.Transparent), center + Offset(litOffset, 0f), coreR * 1.15f), coreR, center)
        }
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF060509).copy(alpha = if (ultraDim) 0.72f else 0.52f), Color(0xFF0A0810).copy(alpha = if (ultraDim) 0.52f else 0.30f), Color(0xFF100C14).copy(alpha = if (ultraDim) 0.36f else 0.12f)),
                center, coreR,
            ),
            coreR, center,
        )
    }
    drawCircle(coreRim.copy(alpha = (if (ultraDim) 0.16f else 0.34f) + level * 0.22f), coreR, center, style = Stroke(width = 1.05.dp.toPx()))
}

internal fun DrawScope.drawLunarLotusTheme(
    center: Offset, orbitR: Float, petalR: Float, outerExtent: Float,
    level: Float, ultraDim: Boolean, reducedMotion: Boolean,
) {
    val gold = if (ultraDim) Color(0xFF8C7954) else LunariumColors.AccentGold
    val indigo = if (ultraDim) Color(0xFF3A3548) else Color(0xFF7A6A8C)
    val auraR = outerExtent * (1.35f + level * 0.22f)
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = (if (ultraDim) 0.08f else 0.16f) + level * 0.10f), indigo.copy(alpha = if (ultraDim) 0.04f else 0.11f), Color.Transparent), center, auraR), auraR, center)
    drawCircle(lerpColor(indigo, gold, level).copy(alpha = if (ultraDim) 0.09f else 0.16f + level * 0.08f), outerExtent * 1.04f, center, style = Stroke(width = 0.9.dp.toPx()))

    val rotationDeg = if (reducedMotion) 0f else 38f * level
    val restIndigo = if (ultraDim) Color(0xFF26304B) else Color(0xFF425694)
    val restSilver = if (ultraDim) Color(0xFF3A445E) else Color(0xFF6B7EB8)
    val bloomMoon = if (ultraDim) Color(0xFF5B6378) else Color(0xFFDDE8FF)
    val bloomGold = if (ultraDim) Color(0xFF7D6E4F) else Color(0xFFF3D58E)
    val fillAlpha = if (ultraDim) lerp(0.15f, 0.22f, level) else lerp(0.24f, 0.34f, level)
    val rimAlpha = if (ultraDim) lerp(0.12f, 0.20f, level) else lerp(0.22f, 0.44f, level)

    for (i in 0 until 8) {
        val rad = (rotationDeg + i * 45f - 90f) * (PI / 180.0)
        val petalCenter = Offset(center.x + orbitR * cos(rad).toFloat(), center.y + orbitR * sin(rad).toFloat())
        val isGoldLayer = i % 2 == 1
        val coreTone = lerpColor(if (isGoldLayer) restIndigo else restSilver, if (isGoldLayer) bloomGold else bloomMoon, level)
        val edgeTone = lerpColor(restIndigo, if (isGoldLayer) bloomMoon else bloomGold, level * 0.85f)
        drawCircle(Brush.radialGradient(listOf(coreTone.copy(alpha = fillAlpha * 1.15f), edgeTone.copy(alpha = fillAlpha * 0.72f), edgeTone.copy(alpha = fillAlpha * 0.22f)), petalCenter, petalR), petalR, petalCenter)
        drawCircle(coreTone.copy(alpha = rimAlpha), petalR, petalCenter, style = Stroke(width = 0.9.dp.toPx()))
    }
}

internal fun DrawScope.drawStarPollenTheme(
    center: Offset, coreR: Float, outerExtent: Float, level: Float,
    ultraDim: Boolean, reducedMotion: Boolean, frame: BreathFrame, isRunning: Boolean,
) {
    val gold = if (ultraDim) Color(0xFF8C7954) else LunariumColors.AccentGold
    val pearl = if (ultraDim) Color(0xFF6B7387) else Color(0xFFEAF0FF)
    val indigo = if (ultraDim) Color(0xFF2D3856) else Color(0xFF6580C7)
    val auraR = outerExtent * (1.28f + level * 0.18f)
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = if (ultraDim) 0.08f else 0.15f + level * 0.10f), indigo.copy(alpha = if (ultraDim) 0.03f else 0.08f), Color.Transparent), center, auraR), auraR, center)

    val rotDeg = if (reducedMotion) 0f else 22f * level
    val phaseClock = if (!reducedMotion && isRunning) frame.cycleIndex * 6.283f + frame.segmentFraction * 3.14f else 0f
    val minR = coreR * 1.12f
    val maxR = outerExtent * (0.94f + level * 0.14f)
    for (p in 0 until 8) {
        val baseAngle = (rotDeg + p * 45f - 90f) * (PI / 180.0)
        for (d in 0 until 8) {
            val frac = d / 7f
            val r = lerp(minR, maxR, frac)
            val spreadRad = 0.28f * sin(frac * PI).toFloat() * (0.55f + 0.45f * level)
            val shimmer = if (reducedMotion || !isRunning) 1f else 0.72f + 0.28f * sin(phaseClock + p * 0.7f + d * 0.55f)
            val dotAlpha = ((if (ultraDim) 0.28f else 0.72f) * (0.45f + 0.55f * level) * shimmer * (1f - 0.25f * frac)).coerceIn(0.06f, 0.90f)
            val dotR = lerp(1.3f, 2.7f, sin(frac * PI).toFloat() * (0.4f + 0.6f * level)).dp.toPx()
            val dotColor = lerpColor(indigo, if ((p + d) % 2 == 0) gold else pearl, 0.35f + 0.65f * level)
            for (side in -1..1 step 2) {
                val a = baseAngle + side * spreadRad
                val pos = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                if (!ultraDim && d in 2..5) drawCircle(dotColor.copy(alpha = dotAlpha * 0.22f), dotR * 2.3f, pos)
                drawCircle(dotColor.copy(alpha = dotAlpha), dotR, pos)
            }
        }
    }
    for (k in 0 until 24) {
        val a = (k * 137.5f + rotDeg * 1.4f) * (PI / 180.0)
        val r = outerExtent * (0.84f + 0.26f * ((k % 4) / 3f)) * (0.90f + 0.14f * level)
        val pos = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
        val aVal = (if (ultraDim) 0.20f else 0.56f) * (0.4f + 0.6f * level)
        drawCircle((if (k % 2 == 0) gold else pearl).copy(alpha = aVal), (1.0f + (k % 3) * 0.45f).dp.toPx(), pos)
    }
}

internal fun DrawScope.drawTidalOrbitsTheme(
    center: Offset, coreR: Float, outerExtent: Float, level: Float,
    ultraDim: Boolean, reducedMotion: Boolean, frame: BreathFrame, isRunning: Boolean,
) {
    val gold = if (ultraDim) Color(0xFF8C7954) else LunariumColors.AccentGold
    val silver = if (ultraDim) Color(0xFF566078) else Color(0xFFC5D6F8)
    val drift = if (reducedMotion || !isRunning) 0f else frame.cycleIndex * 36f + frame.segmentFraction * 18f
    for (i in 0 until 4) {
        val frac = (i + 1f) / 4f
        val ringR = lerp(coreR * 1.24f, outerExtent * 1.12f, frac * (0.72f + 0.28f * level))
        val ringColor = lerpColor(silver, gold, if (i % 2 == 0) 0.7f else 0.25f)
        val alpha = ((if (ultraDim) 0.18f else 0.42f) * (0.55f + 0.45f * level) * (1.1f - 0.35f * frac)).coerceIn(0.06f, 0.72f)
        drawCircle(ringColor.copy(alpha = alpha), ringR, center, style = Stroke(width = (1.25f - 0.15f * i).dp.toPx()))
        val nodes = 2 + (i % 2)
        for (n in 0 until nodes) {
            val angle = (i * 58f + n * (360f / nodes) + drift * (if (i % 2 == 0) 1f else -0.7f) + level * 42f) * (PI / 180.0)
            val nodePos = Offset(center.x + ringR * cos(angle).toFloat(), center.y + ringR * sin(angle).toFloat())
            val nodeR = (2.1f + (i % 2) * 0.8f).dp.toPx()
            if (!ultraDim) drawCircle(gold.copy(alpha = alpha * 0.45f), nodeR * 2.5f, nodePos)
            drawCircle(Color(0xFFFFF4D6).copy(alpha = (alpha * 1.6f).coerceAtMost(0.95f)), nodeR, nodePos)
        }
    }
    for (e in 0..1) {
        val rx = outerExtent * (0.95f + 0.16f * level + e * 0.14f)
        val ry = rx * (0.58f + 0.12f * level)
        val tilt = (if (e == 0) 28f else -34f) + level * (if (e == 0) 14f else -14f)
        rotate(degrees = tilt, pivot = center) {
            drawOval(
                color = (if (e == 0) gold else silver).copy(alpha = if (ultraDim) 0.14f else 0.28f + level * 0.16f),
                topLeft = Offset(center.x - rx, center.y - ry), size = Size(rx * 2f, ry * 2f), style = Stroke(width = 0.95.dp.toPx()),
            )
        }
    }
}
