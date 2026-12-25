package app.lunarium.ui.companion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionTopicKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CompanionAuraMood { CALM, UPLIFTED, TIRED, TENSE }

private val AuraChampagne = Color(0xFFE6C88C)
private val AuraAmber = Color(0xFFF2CF88)
private val AuraBronze = Color(0xFFD4A478)
private val AuraTenseBase = Color(0xFFC9A682)
private val AuraParchment = Color(0xFFEDE6D8)

private val TenseTopics = setOf(
    CompanionTopicKind.HEAVY_TALK, CompanionTopicKind.RACING_MIND,
    CompanionTopicKind.HARD_CHOICE, CompanionTopicKind.MIXED_WAVES,
)
private val TiredTopics = setOf(CompanionTopicKind.LOW_ENERGY, CompanionTopicKind.NEED_SILENCE)
private val UpliftedTopics = setOf(CompanionTopicKind.UNEXPECTED_LIFT, CompanionTopicKind.SOCIAL_WARMTH)

internal fun resolveCompanionAuraMood(
    selectedMood: CompanionMoodChip?,
    activeTopic: CompanionTopicKind?,
    forecastTense: Boolean,
    isFullMoon: Boolean,
    isPeakWindow: Boolean,
    window: CompanionDayWindow,
    isSleeping: Boolean,
): CompanionAuraMood = when {
    isSleeping -> CompanionAuraMood.TIRED
    activeTopic in TenseTopics || selectedMood == CompanionMoodChip.BUSY_MIND -> CompanionAuraMood.TENSE
    activeTopic in TiredTopics || selectedMood == CompanionMoodChip.LOW_ENERGY ||
        selectedMood == CompanionMoodChip.NEED_QUIET -> CompanionAuraMood.TIRED
    forecastTense -> CompanionAuraMood.TENSE
    activeTopic in UpliftedTopics || isFullMoon || isPeakWindow -> CompanionAuraMood.UPLIFTED
    window == CompanionDayWindow.MIDNIGHT -> CompanionAuraMood.TIRED
    else -> CompanionAuraMood.CALM
}

/**
 * Stage-evolving (1–7) hairline filigree aura orbiting the Flower or Crystal.
 * Graceful stage 1–2 whisper lotus / twin crossed orbits scale smoothly into
 * rich sacred lotus / celestial astrolabe filigree at stages 6–7.
 */
@Suppress("LongParameterList")
internal fun DrawScope.drawCompanionAuraOrnament(
    cx: Float, cy: Float, u: Float, isFlower: Boolean, stage: Int,
    mood: CompanionAuraMood, holdProgress: Float, gratefulPulse: Float,
    phase: Float, reducedMotion: Boolean, surgeOffset: Float = 0f,
) {
    val s = stage.coerceIn(1, 7)
    val hold = holdProgress.coerceIn(0f, 1f); val grat = gratefulPulse.coerceIn(0f, 1f)
    val warmLift = (hold * 0.85f + grat * 0.45f).coerceIn(0f, 1f)
    val osc = if (reducedMotion) 0f else phase * 2f * PI.toFloat()
    val breathFreq = if (mood == CompanionAuraMood.TIRED) 0.5f else 1f
    val breath = if (reducedMotion) 0.5f else sin(osc * breathFreq) * 0.5f + 0.5f
    val moodScale = when (mood) {
        CompanionAuraMood.CALM -> 1.00f; CompanionAuraMood.UPLIFTED -> 1.10f
        CompanionAuraMood.TIRED -> 0.89f; CompanionAuraMood.TENSE -> lerpFloat(0.91f, 1.07f, hold)
    }
    val rBase = u * moodScale * (0.98f + 0.03f * breath + 0.07f * hold + 0.025f * grat + surgeOffset * 0.62f)
    val strokeW = (if (s <= 2) 0.8.dp else 0.88.dp).toPx()
    val idleAlpha = when (s) { 1 -> 0.16f; 2 -> 0.20f; 3 -> 0.22f; 4 -> 0.24f; 5 -> 0.26f; 6 -> 0.285f; else -> 0.31f }
    val holdPeak = when (s) { 1 -> 0.36f; 2 -> 0.42f; 3 -> 0.44f; 4 -> 0.47f; 5 -> 0.50f; 6 -> 0.53f; else -> 0.56f }
    val baseAlpha = (lerpFloat(idleAlpha, holdPeak, warmLift) * if (mood == CompanionAuraMood.TIRED) 0.90f else 1f)
        .coerceIn(0.10f, 0.58f)
    val primary = when (mood) {
        CompanionAuraMood.CALM -> lerp(AuraChampagne, AuraAmber, hold * 0.55f)
        CompanionAuraMood.UPLIFTED -> AuraAmber
        CompanionAuraMood.TIRED -> lerp(AuraBronze, AuraChampagne, hold * 0.45f)
        CompanionAuraMood.TENSE -> lerp(AuraTenseBase, AuraAmber, hold * 0.85f)
    }
    val secondary = lerp(AuraParchment, primary, 0.34f + 0.36f * hold)
    val driftDeg = if (reducedMotion) 0f else sin(osc) * (if (mood == CompanionAuraMood.TENSE) 5f * (1f - hold) + 9f * hold else 10f)
    val center = Offset(cx, cy)

    drawCircle(primary.copy(alpha = baseAlpha * 0.72f), rBase * 0.62f, center, style = Stroke(0.75.dp.toPx()))
    if (isFlower) drawFlowerFiligree(center, rBase, s, mood, primary, secondary, baseAlpha, strokeW, hold, osc, driftDeg, reducedMotion)
    else drawCrystalAstrolabe(center, rBase, s, mood, primary, secondary, baseAlpha, strokeW, hold, osc, driftDeg, reducedMotion)
    if (mood == CompanionAuraMood.UPLIFTED && s >= 3) {
        drawRadialHairlineRays(center, if (s >= 6) 24 else 12, rBase * 0.94f, rBase * (1.04f + 0.04f * hold), driftDeg * 0.5f, primary.copy(alpha = baseAlpha * 0.68f), 0.7.dp.toPx())
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawFlowerFiligree(
    center: Offset, rBase: Float, stage: Int, mood: CompanionAuraMood, primary: Color, secondary: Color,
    alpha: Float, strokeW: Float, hold: Float, osc: Float, driftDeg: Float, reducedMotion: Boolean,
) {
    val tensionGather = if (mood == CompanionAuraMood.TENSE) 1f - hold * 0.85f else 0f
    if (stage <= 2) {
        // Graceful 6-petal whisper lotus arcs with fine tip star-dots.
        val outerR = rBase * lerpFloat(0.86f, 0.78f, tensionGather)
        val innerR = rBase * 0.34f
        val petalW = rBase * 0.24f
        val starR = 1.55.dp.toPx()
        for (i in 0 until 6) {
            val deg = driftDeg + i * 60f
            val tone = if (i % 2 == 0) primary else secondary
            rotate(deg, center) {
                val arcPath = Path().apply {
                    moveTo(center.x, center.y - innerR)
                    cubicTo(center.x - petalW, center.y - innerR - (outerR - innerR) * 0.36f, center.x - petalW * 0.72f, center.y - outerR * 0.86f, center.x, center.y - outerR)
                    cubicTo(center.x + petalW * 0.72f, center.y - outerR * 0.86f, center.x + petalW, center.y - innerR - (outerR - innerR) * 0.36f, center.x, center.y - innerR)
                    close()
                }
                drawPath(arcPath, Brush.verticalGradient(listOf(tone.copy(alpha = 0.045f + 0.025f * hold), Color.Transparent), center.y - outerR, center.y - innerR))
                drawPath(arcPath, tone.copy(alpha = alpha), style = Stroke(strokeW, cap = StrokeCap.Round))
                val tip = Offset(center.x, center.y - outerR - 4.dp.toPx())
                drawCircle(tone.copy(alpha = (alpha * 0.70f).coerceAtMost(0.45f)), starR * 2.2f, tip)
                drawCircle(Color(0xFFFFF4DC).copy(alpha = (alpha * 1.65f).coerceAtMost(0.90f)), starR, tip)
            }
        }
        if (stage == 2) {
            drawCircle(primary.copy(alpha = alpha * 0.44f), rBase * 0.91f, center, style = Stroke(0.65.dp.toPx()))
        }
        return
    }
    val washAlpha = 0.032f + 0.018f * hold
    val outerCount = if (stage == 3) 6 else 8
    val orbitFrac = lerpFloat(0.41f, 0.36f, tensionGather)
    val orbitR = rBase * orbitFrac
    val petalR = rBase * 0.46f
    for (i in 0 until outerCount) {
        val a = (driftDeg + i * (360f / outerCount) - 90f) * (PI / 180.0)
        val pc = Offset(center.x + orbitR * cos(a).toFloat(), center.y + orbitR * sin(a).toFloat())
        val tone = if (i % 2 == 0) primary else secondary
        drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = washAlpha), Color.Transparent), pc, petalR), petalR, pc)
        drawCircle(tone.copy(alpha = alpha), petalR, pc, style = Stroke(strokeW))
        if (stage >= 4) {
            val tip = Offset(center.x + (orbitR + petalR + 3.dp.toPx()) * cos(a).toFloat(), center.y + (orbitR + petalR + 3.dp.toPx()) * sin(a).toFloat())
            drawCircle(Color(0xFFFFF4DC).copy(alpha = (alpha * 1.25f).coerceAtMost(0.76f)), 1.3.dp.toPx(), tip)
        }
    }
    drawCircle(primary.copy(alpha = alpha * 0.56f), rBase * 0.90f, center, style = Stroke(0.75.dp.toPx()))
    if (stage >= 6) {
        val innerDrift = if (reducedMotion) 0f else -driftDeg * 1.15f
        val innerOrbitR = rBase * 0.28f; val innerPetalR = rBase * 0.34f
        for (i in 0 until 8) {
            val a = (innerDrift + 22.5f + i * 45f - 90f) * (PI / 180.0)
            val pc = Offset(center.x + innerOrbitR * cos(a).toFloat(), center.y + innerOrbitR * sin(a).toFloat())
            val tone = if (i % 2 == 1) primary else secondary
            drawCircle(tone.copy(alpha = alpha * 0.72f), innerPetalR, pc, style = Stroke(0.75.dp.toPx()))
        }
        drawRadialHairlineRays(center, if (stage >= 7) 24 else 16, rBase * 0.90f, rBase * 1.01f, driftDeg * 0.4f, primary.copy(alpha = alpha * 0.52f), 0.65.dp.toPx())
        drawFiligreeMotes(center, rBase * 0.96f, if (stage >= 7) 8 else 6, osc, driftDeg, primary, secondary, alpha, reducedMotion)
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawCrystalAstrolabe(
    center: Offset, rBase: Float, stage: Int, mood: CompanionAuraMood, primary: Color, secondary: Color,
    alpha: Float, strokeW: Float, hold: Float, osc: Float, driftDeg: Float, reducedMotion: Boolean,
) {
    val tensionPinch = if (mood == CompanionAuraMood.TENSE) lerpFloat(0.46f, 0.60f, hold) else if (mood == CompanionAuraMood.TIRED) 0.66f else 0.54f
    val rx1 = rBase * 0.92f; val ry1 = rx1 * tensionPinch
    val rx2 = rBase * 0.86f; val ry2 = rx2 * (tensionPinch + 0.04f)
    // Stage 1–2: twin delicate crossed hairline orbits (+26° / -28°) with 2 crisp diamond nodes.
    drawOrbitWithNodes(center, rx1, ry1, 26f + driftDeg * 0.75f, primary, alpha, strokeW, 2, osc, 0.35f, reducedMotion, withWash = stage >= 3)
    drawOrbitWithNodes(center, rx2, ry2, -28f - driftDeg * 0.65f, secondary, alpha * if (stage <= 2) 0.78f else 0.90f, strokeW * 0.95f, if (stage <= 2) 0 else 2, -osc, 1.9f, reducedMotion, withWash = stage >= 3)
    if (stage >= 3) {
        drawCircle(primary.copy(alpha = alpha * 0.50f), rBase * 0.92f, center, style = Stroke(0.75.dp.toPx()))
    }
    if (stage >= 6) {
        drawOrbitWithNodes(center, rBase * 0.97f, rBase * 0.97f * 0.40f, 82f + driftDeg * 0.5f, primary, alpha * 0.78f, 0.75.dp.toPx(), 2, osc * 0.9f, 1.2f, reducedMotion, false)
        drawRadialHairlineRays(center, if (stage >= 7) 16 else 12, rBase * 0.92f, rBase * 1.02f, -driftDeg * 0.3f, primary.copy(alpha = alpha * 0.50f), 0.65.dp.toPx())
        drawFiligreeMotes(center, rBase * 0.96f, if (stage >= 7) 6 else 4, osc, -driftDeg, primary, secondary, alpha, reducedMotion)
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawOrbitWithNodes(
    center: Offset, rx: Float, ry: Float, tiltDeg: Float, tint: Color, alpha: Float,
    strokeW: Float, nodeCount: Int, osc: Float, seedOffset: Float, reducedMotion: Boolean, withWash: Boolean,
) {
    rotate(tiltDeg, center) {
        if (withWash) drawOval(tint.copy(alpha = 0.028f), Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f))
        drawOval(tint.copy(alpha = alpha), Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(strokeW))
        val dR = 2.9.dp.toPx()
        for (i in 0 until nodeCount) {
            val angle = seedOffset + i * (2f * PI.toFloat() / nodeCount) + if (reducedMotion) 0f else sin(osc) * 0.42f
            val pos = Offset(center.x + rx * cos(angle), center.y + ry * sin(angle))
            drawCircle(tint.copy(alpha = (alpha * 0.56f).coerceAtMost(0.44f)), dR * 2.0f, pos)
            val diamond = Path().apply {
                moveTo(pos.x, pos.y - dR); lineTo(pos.x + dR * 0.78f, pos.y)
                lineTo(pos.x, pos.y + dR); lineTo(pos.x - dR * 0.78f, pos.y); close()
            }
            drawPath(diamond, Color(0xFFFFF4DC).copy(alpha = (alpha * 1.65f).coerceAtMost(0.92f)))
        }
    }
}

private fun DrawScope.drawRadialHairlineRays(
    center: Offset, count: Int, innerR: Float, outerR: Float, rotDeg: Float, tint: Color, strokeW: Float,
) {
    for (i in 0 until count) {
        val len = if (i % 2 == 0) outerR else lerpFloat(innerR, outerR, 0.58f)
        val a = (rotDeg + i * (360f / count)) * (PI / 180.0)
        val c = cos(a).toFloat(); val s = sin(a).toFloat()
        drawLine(tint, Offset(center.x + innerR * c, center.y + innerR * s), Offset(center.x + len * c, center.y + len * s), strokeW, StrokeCap.Round)
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawFiligreeMotes(
    center: Offset, r: Float, count: Int, osc: Float, driftDeg: Float,
    primary: Color, secondary: Color, alpha: Float, reducedMotion: Boolean,
) {
    val rad = 1.6.dp.toPx()
    for (i in 0 until count) {
        val ang = (driftDeg * 1.2f + i * (360f / count)) * (PI / 180.0)
        val twinkle = if (reducedMotion) 0.78f else 0.55f + 0.45f * sin(osc + i * 1.3f)
        val dist = r * (0.94f + 0.06f * (i % 2))
        val pos = Offset(center.x + dist * cos(ang).toFloat(), center.y + dist * sin(ang).toFloat())
        val tone = if (i % 2 == 0) primary else secondary
        drawCircle(tone.copy(alpha = (alpha * 1.15f * twinkle).coerceAtMost(0.76f)), rad, pos)
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
