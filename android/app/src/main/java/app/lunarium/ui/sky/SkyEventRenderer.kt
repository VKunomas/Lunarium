package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

const val SPUTNIK_LABEL = "СССР"
const val METEOR_HAPTIC_COOLDOWN_MS = 2500L
const val SPUTNIK_MID_ARC_START = 0.45f
const val SPUTNIK_MID_ARC_END = 0.62f

fun canFireAmbientHaptic(
    isResumed: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    suppressAmbientHaptics: Boolean,
): Boolean = isResumed && !reducedMotion && hapticsEnabled && !suppressAmbientHaptics

fun sputnikLabelAlpha(progress: Float): Float {
    if (progress <= 0.26f || progress >= 0.74f) return 0f
    val raw = when {
        progress < 0.38f -> (progress - 0.26f) / 0.12f
        progress <= 0.62f -> 1f
        else -> (0.74f - progress) / 0.12f
    }.coerceIn(0f, 1f)
    return raw * raw * (3f - 2f * raw)
}

class AmbientHapticGate(
    private val meteorCooldownMs: Long = METEOR_HAPTIC_COOLDOWN_MS,
) {
    private var lastMeteorElapsedMs: Long? = null
    private var lastSputnikPassId: Int = -1

    fun tryTriggerBrightMeteor(
        isGlow: Boolean,
        nowMs: Long,
        isResumed: Boolean,
        reducedMotion: Boolean,
        hapticsEnabled: Boolean,
        suppressAmbientHaptics: Boolean,
    ): Boolean {
        if (!isGlow) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics)) return false
        val prev = lastMeteorElapsedMs
        if (prev != null && nowMs - prev < meteorCooldownMs) return false
        lastMeteorElapsedMs = nowMs
        return true
    }

    fun tryTriggerSputnikBeep(
        satActive: Boolean,
        progress: Float,
        passId: Int,
        isResumed: Boolean,
        reducedMotion: Boolean,
        hapticsEnabled: Boolean,
        suppressAmbientHaptics: Boolean,
    ): Boolean {
        if (!satActive || passId == lastSputnikPassId) return false
        if (progress < SPUTNIK_MID_ARC_START || progress > SPUTNIK_MID_ARC_END) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics)) return false
        lastSputnikPassId = passId
        return true
    }
}

internal class MeteorItem(
    val sxFrac: Float, val syFrac: Float, val fromTop: Boolean, val dx: Float, val dy: Float,
    val crossSec: Float, val tailFrac: Float, val bright: Float, val widthDp: Float, val glow: Boolean,
    var elapsedSec: Float = 0f, var hapticChecked: Boolean = false,
)

internal fun DrawScope.drawMeteors(meteors: List<MeteorItem>) {
    val diag = hypot(size.width, size.height)
    for (m in meteors) {
        val sx = if (m.fromTop) m.sxFrac * size.width else size.width + 10f * density
        val sy = if (m.fromTop) -10f * density else m.syFrac * size.height
        val tLeft = if (m.dx < 0f) (sx + 40f * density) / -m.dx else Float.POSITIVE_INFINITY
        val dist = min(tLeft, (size.height + 40f * density - sy) / m.dy)
        val travelled = (diag / m.crossSec) * m.elapsedSec
        val tailLen = m.tailFrac * diag
        if (travelled - tailLen >= dist + 40f * density) continue
        val headD = min(travelled, dist + 30f * density)
        val tailD = max(0f, headD - tailLen)
        if (headD <= tailD + 0.5f) continue
        val hx = sx + m.dx * headD; val hy = sy + m.dy * headD
        val tx = sx + m.dx * tailD; val ty = sy + m.dy * tailD
        val fade = if (travelled > dist) max(0f, 1f - (travelled - dist) / tailLen) else 1f
        val strokePx = m.widthDp * density
        drawLine(
            brush = Brush.linearGradient(
                0f to Color(0x00C8D7FF), 0.7f to Color(0xFFD7E1FF).copy(alpha = 0.35f * m.bright * fade),
                1f to Color.White.copy(alpha = 0.95f * m.bright * fade), start = Offset(tx, ty), end = Offset(hx, hy),
            ),
            start = Offset(tx, ty), end = Offset(hx, hy), strokeWidth = strokePx, cap = StrokeCap.Round,
        )
        val headR = strokePx * if (m.glow) 5.5f else 3.2f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.88f * m.bright * fade), Color.Transparent), Offset(hx, hy), headR), headR, Offset(hx, hy))
    }
}

internal fun DrawScope.drawSputnikPass(
    satActive: Boolean,
    satElapsed: Float,
    satDur: Float,
    satYFrac: Float,
    satDir: Float,
    satBendFrac: Float,
    satSlope: Float,
    satRollSec: Float,
    satRollPhase: Float,
    labelLayout: TextLayoutResult,
) {
    if (!satActive || satDur <= 0f) return
    val k = (satElapsed / satDur).coerceIn(0f, 1f)
    fun posAt(t: Float): Offset {
        val margin = 90f * density
        val x = if (satDir > 0f) -margin + t * (size.width + 2f * margin) else size.width + margin - t * (size.width + 2f * margin)
        val y = size.height * satYFrac + satSlope * (x - size.width * 0.5f) + size.height * satBendFrac * sin(PI.toFloat() * t)
        return Offset(x, y)
    }
    val p = posAt(k)
    val q = posAt(min(1f, k + 0.002f))
    val angDeg = atan2(q.y - p.y, q.x - p.x) * (180f / PI.toFloat())
    val fade = min(1f, min(k / 0.05f, (1f - k) / 0.05f)) * 0.96f
    val rho = satRollPhase + (2f * PI.toFloat()) * (satElapsed / satRollSec)
    val bodyR = 10.5f * density
    val antLen = bodyR * 3.9f

    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        for (i in 0 until 4) {
            val phi = 0.785f + i * 1.571f + rho
            val yTip = sin(0.61f) * cos(phi) * antLen
            val zTip = sin(0.61f) * sin(phi)
            val depthAlpha = (0.62f + 0.34f * zTip).coerceIn(0.35f, 0.96f) * fade
            drawLine(
                color = Color(0xFFD4DCEB).copy(alpha = depthAlpha),
                start = Offset(0f, yTip * 0.14f),
                end = Offset(-cos(0.61f) * antLen, yTip),
                strokeWidth = 0.9f * density,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF6F9FF), Color(0xFFA2ACBD), Color(0xFF454D5D)),
                Offset(-bodyR * 0.25f, -bodyR * 0.25f),
                bodyR * 1.4f,
            ),
            radius = bodyR,
            center = Offset.Zero,
            alpha = fade,
        )
        val glint = max(0f, cos(rho - 0.6f)).pow(20f)
        if (glint > 0.02f) {
            drawCircle(Color.White.copy(alpha = glint * fade), bodyR * 0.55f, Offset(-bodyR * 0.3f, -bodyR * 0.35f))
        }
    }

    val labelAlpha = (0.44f * sputnikLabelAlpha(k) * fade).coerceIn(0f, 0.44f)
    if (labelAlpha > 0.01f) {
        val labelW = labelLayout.size.width.toFloat()
        val labelH = labelLayout.size.height.toFloat()
        val rawX = if (satDir > 0f) p.x + bodyR * 1.45f else p.x - bodyR * 1.45f - labelW
        val lx = rawX.coerceIn(8f * density, max(8f * density, size.width - labelW - 8f * density))
        val ly = (p.y - bodyR * 1.25f - labelH).coerceIn(8f * density, max(8f * density, size.height - labelH - 8f * density))
        drawText(textLayoutResult = labelLayout, topLeft = Offset(lx, ly), alpha = labelAlpha)
    }
}
