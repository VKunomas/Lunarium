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
import kotlin.random.Random

const val SPUTNIK_LABEL = "СССР"
const val METEOR_HAPTIC_COOLDOWN_MS = 10_000L
const val SPUTNIK_MID_ARC_START = 0.45f
const val SPUTNIK_MID_ARC_END = 0.62f
const val STARTUP_METEOR_MORATORIUM_SEC = 2.5f
const val STARTUP_SPUTNIK_MORATORIUM_SEC = 5.5f
internal const val RARE_EVENT_SLOT_SEC = 46f

fun canFireAmbientHaptic(
    isResumed: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    suppressAmbientHaptics: Boolean,
    isWindowFocused: Boolean = true,
): Boolean = isResumed && isWindowFocused && !reducedMotion && hapticsEnabled && !suppressAmbientHaptics

fun sputnikPassFade(progress: Float): Float =
    min(1f, min(progress / 0.05f, (1f - progress) / 0.05f)).coerceAtLeast(0f) * 0.96f

fun sputnikLabelAlpha(progress: Float): Float {
    if (progress <= 0.26f || progress >= 0.74f) return 0f
    val raw = when {
        progress < 0.38f -> (progress - 0.26f) / 0.12f
        progress <= 0.62f -> 1f
        else -> (0.74f - progress) / 0.12f
    }.coerceIn(0f, 1f)
    return raw * raw * (3f - 2f * raw)
}

class SkySessionPolicy(
    val meteorMoratoriumSec: Float = STARTUP_METEOR_MORATORIUM_SEC,
    val sputnikMoratoriumSec: Float = STARTUP_SPUTNIK_MORATORIUM_SEC,
) {
    var sessionSec: Float = 0f
        private set
    var epoch: Int = 0
        private set
    private var wasBackgrounded: Boolean = false
    private var activeForeground: Boolean = false

    val isMeteorBurstAllowed: Boolean
        get() = activeForeground && sessionSec >= meteorMoratoriumSec

    val isSputnikAllowed: Boolean
        get() = activeForeground && sessionSec >= sputnikMoratoriumSec

    fun markBackgrounded() {
        wasBackgrounded = true
        activeForeground = false
    }

    fun resetSession() {
        sessionSec = 0f
        epoch += 1
    }

    fun onLifecycleOrFocusChanged(isResumed: Boolean, isWindowFocused: Boolean): Boolean {
        val nowForeground = isResumed && isWindowFocused
        if (!isResumed) wasBackgrounded = true
        if (!nowForeground) {
            activeForeground = false
            return false
        }
        val didReset = !activeForeground && wasBackgrounded
        activeForeground = true
        if (didReset) {
            wasBackgrounded = false
            resetSession()
        }
        return didReset
    }

    fun step(dtSec: Float, isResumed: Boolean, isWindowFocused: Boolean): Float {
        onLifecycleOrFocusChanged(isResumed, isWindowFocused)
        if (!activeForeground || dtSec <= 0f) return sessionSec
        sessionSec += dtSec
        return sessionSec
    }
}

class AmbientHapticGate(
    private val meteorCooldownMs: Long = METEOR_HAPTIC_COOLDOWN_MS,
) {
    private var lastMeteorElapsedMs: Long? = null
    private var lastSputnikPassId: Int = -1

    fun resetForNewSession() {
        lastMeteorElapsedMs = null
        lastSputnikPassId = -1
    }

    fun tryTriggerBrightMeteor(
        isGlow: Boolean,
        nowMs: Long,
        isResumed: Boolean,
        reducedMotion: Boolean,
        hapticsEnabled: Boolean,
        suppressAmbientHaptics: Boolean,
        sputnikActive: Boolean = false,
        isWindowFocused: Boolean = true,
    ): Boolean {
        if (!isGlow || sputnikActive) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics, isWindowFocused)) return false
        val prev = lastMeteorElapsedMs
        if (prev != null && nowMs - prev < meteorCooldownMs) return false
        lastMeteorElapsedMs = nowMs
        return true
    }

    fun tryStartSputnikPassBeep(
        satActive: Boolean,
        fade: Float,
        passId: Int,
        isResumed: Boolean,
        reducedMotion: Boolean,
        hapticsEnabled: Boolean,
        suppressAmbientHaptics: Boolean,
        isWindowFocused: Boolean = true,
    ): Boolean {
        if (!satActive || fade < 0.55f || passId == lastSputnikPassId) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics, isWindowFocused)) return false
        lastSputnikPassId = passId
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
        isWindowFocused: Boolean = true,
    ): Boolean {
        if (!satActive || passId == lastSputnikPassId) return false
        if (progress < SPUTNIK_MID_ARC_START || progress > SPUTNIK_MID_ARC_END) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics, isWindowFocused)) return false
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
        val headR = strokePx * if (m.glow) 6.2f else 3.2f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = (if (m.glow) 0.94f else 0.88f) * m.bright * fade), Color.Transparent), Offset(hx, hy), headR), headR, Offset(hx, hy))
        if (m.glow) drawCircle(Color.White.copy(alpha = 0.96f * fade), strokePx * 1.35f, Offset(hx, hy))
    }
}

internal data class SputnikPass(
    val passId: Int, val elapsed: Float, val dur: Float, val yFrac: Float, val dir: Float,
    val bendFrac: Float, val slope: Float, val rollSec: Float, val rollPhase: Float,
) {
    val progress: Float get() = if (dur > 0f) (elapsed / dur).coerceIn(0f, 1f) else 0f
}

internal fun sputnikPassAt(sessionSec: Float): SputnikPass? {
    if (sessionSec < STARTUP_SPUTNIK_MORATORIUM_SEC) return null
    val rel = sessionSec - STARTUP_SPUTNIK_MORATORIUM_SEC
    val idx = (rel / RARE_EVENT_SLOT_SEC).toInt()
    if (idx % 2 != 0) return null
    val inSlot = rel - idx * RARE_EVENT_SLOT_SEC
    val rng = Random(idx * 7919L + 104729L)
    val dur = 15f + rng.nextFloat() * 7f
    if (inSlot >= dur) return null
    return SputnikPass(
        passId = idx + 1, elapsed = inSlot, dur = dur,
        yFrac = 0.12f + rng.nextFloat() * 0.46f, dir = 1f,
        bendFrac = (if (rng.nextFloat() < 0.5f) -1f else 1f) * (0.04f + rng.nextFloat() * 0.07f),
        slope = (rng.nextFloat() - 0.5f) * 0.12f, rollSec = 15f + rng.nextFloat() * 7f,
        rollPhase = rng.nextFloat() * (2f * PI.toFloat()),
    )
}

internal fun DrawScope.drawSputnikPass(pass: SputnikPass, labelLayout: TextLayoutResult) {
    val k = pass.progress
    fun posAt(t: Float): Offset {
        val margin = 90f * density
        val x = if (pass.dir > 0f) -margin + t * (size.width + 2f * margin) else size.width + margin - t * (size.width + 2f * margin)
        val y = size.height * pass.yFrac + pass.slope * (x - size.width * 0.5f) + size.height * pass.bendFrac * sin(PI.toFloat() * t)
        return Offset(x, y)
    }
    val p = posAt(k); val q = posAt(min(1f, k + 0.002f))
    val angDeg = atan2(q.y - p.y, q.x - p.x) * (180f / PI.toFloat())
    val fade = sputnikPassFade(k)
    val rho = pass.rollPhase + (2f * PI.toFloat()) * (pass.elapsed / pass.rollSec)
    val bodyR = 12.6f * density
    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        drawSputnikAntennas(bodyR, rho, fade, front = false)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFF6F9FF), Color(0xFFA2ACBD), Color(0xFF454D5D)), Offset(-bodyR * 0.25f, -bodyR * 0.25f), bodyR * 1.4f),
            radius = bodyR, center = Offset.Zero, alpha = fade,
        )
        val seamHalf = bodyR * 0.94f
        drawLine(Color(0xFF282F3D).copy(alpha = 0.62f * fade), Offset(-0.45f * density, -seamHalf), Offset(-0.45f * density, seamHalf), 0.95f * density, StrokeCap.Round)
        drawLine(Color(0xFFEAF0FA).copy(alpha = 0.52f * fade), Offset(0.65f * density, -seamHalf), Offset(0.65f * density, seamHalf), 0.85f * density, StrokeCap.Round)
        val glint = max(0f, cos(rho - 0.6f)).pow(20f)
        if (glint > 0.02f) drawCircle(Color.White.copy(alpha = glint * fade), bodyR * 0.55f, Offset(-bodyR * 0.3f, -bodyR * 0.35f))
        drawSputnikAntennas(bodyR, rho, fade, front = true)
    }
    val labelAlpha = (0.44f * sputnikLabelAlpha(k) * fade).coerceIn(0f, 0.44f)
    if (labelAlpha > 0.01f) {
        val labelW = labelLayout.size.width.toFloat(); val labelH = labelLayout.size.height.toFloat()
        val rawX = if (pass.dir > 0f) p.x + bodyR * 1.45f else p.x - bodyR * 1.45f - labelW
        val lx = rawX.coerceIn(8f * density, max(8f * density, size.width - labelW - 8f * density))
        val ly = (p.y - bodyR * 1.25f - labelH).coerceIn(8f * density, max(8f * density, size.height - labelH - 8f * density))
        drawText(textLayoutResult = labelLayout, topLeft = Offset(lx, ly), alpha = labelAlpha)
    }
}

private fun DrawScope.drawSputnikAntennas(bodyR: Float, rho: Float, fade: Float, front: Boolean) {
    val cosSweep = cos(0.61f); val sinSweep = sin(0.61f)
    for (i in 0 until 4) {
        val phi = 0.785f + i * 1.571f + rho; val zTip = sinSweep * sin(phi)
        if ((zTip >= 0f) != front) continue
        val antLen = bodyR * if (i % 2 == 0) 7.45f else 9.0f
        val dirX = -cosSweep; val dirY = sinSweep * cos(phi)
        val depthAlpha = (0.62f + 0.34f * zTip).coerceIn(0.35f, 0.96f) * fade
        val mountStart = Offset(dirX * bodyR * 0.36f, dirY * bodyR * 0.36f); val mountEnd = Offset(dirX * bodyR * 0.78f, dirY * bodyR * 0.78f)
        drawLine(Color(0xFF99A5BA).copy(alpha = (depthAlpha * 0.92f).coerceIn(0f, 1f)), mountStart, mountEnd, 2.5f * density, StrokeCap.Round)
        val midPt = Offset(dirX * antLen * 0.52f, dirY * antLen * 0.52f); val tipPt = Offset(dirX * antLen, dirY * antLen)
        val rodColor = Color(0xFFDCE4F2).copy(alpha = depthAlpha)
        drawLine(rodColor, mountEnd, midPt, 1.25f * density, StrokeCap.Round)
        drawLine(rodColor, midPt, tipPt, 0.85f * density, StrokeCap.Round)
    }
}
