package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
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
const val STARTUP_SPUTNIK_MORATORIUM_SEC = 2.0f
internal const val RARE_EVENT_SLOT_SEC = 12.5f

fun canFireAmbientHaptic(
    isResumed: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    suppressAmbientHaptics: Boolean,
    isWindowFocused: Boolean = true,
): Boolean = isResumed && isWindowFocused && !reducedMotion && hapticsEnabled && !suppressAmbientHaptics

fun shouldPlaySputnikFlybyHaptics(
    activeTabIndex: Int,
    isResumed: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    hasModalOverlay: Boolean,
    isScrubbingMoon: Boolean,
    activeSputnikPassId: Int,
): Boolean = activeSputnikPassId != -1 &&
    activeTabIndex == 0 &&
    canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics = hasModalOverlay || isScrubbingMoon)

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
    private var sputnikBeepPassCount: Int = 0
    private var lastCometPassId: Int = -1

    fun resetForNewSession() {
        lastMeteorElapsedMs = null
        lastSputnikPassId = -1
        sputnikBeepPassCount = 0
        lastCometPassId = -1
    }

    fun currentSputnikIntensityScale(): Float = if (sputnikBeepPassCount <= 2) 1f else 0.60f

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
        if (prev != null && nowMs >= prev && nowMs - prev < meteorCooldownMs) return false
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
        sputnikBeepPassCount += 1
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

    fun tryTriggerCometPeakWhisper(
        cometActive: Boolean,
        progress: Float,
        passId: Int,
        isResumed: Boolean,
        reducedMotion: Boolean,
        hapticsEnabled: Boolean,
        suppressAmbientHaptics: Boolean,
        sputnikActive: Boolean = false,
        isWindowFocused: Boolean = true,
    ): Boolean {
        if (!cometActive || sputnikActive || passId == lastCometPassId) return false
        if (progress < 0.42f || progress > 0.60f) return false
        if (!canFireAmbientHaptic(isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics, isWindowFocused)) return false
        lastCometPassId = passId
        return true
    }
}

internal class MeteorItem(
    val sxFrac: Float, val syFrac: Float, val fromTop: Boolean, val dx: Float, val dy: Float,
    val crossSec: Float, val tailFrac: Float, val bright: Float, val widthDp: Float, val glow: Boolean,
    var elapsedSec: Float = 0f, var hapticChecked: Boolean = false,
    val reverseDir: Boolean = false, val foregroundOfMoon: Boolean = false,
)

internal fun DrawScope.drawMeteors(meteors: List<MeteorItem>, foregroundOnly: Boolean? = null) {
    val diag = hypot(size.width, size.height)
    for (m in meteors) {
        if (foregroundOnly == true && !m.foregroundOfMoon) continue
        if (foregroundOnly == false && m.foregroundOfMoon) continue
        val sx = if (m.fromTop) m.sxFrac * size.width else if (m.reverseDir) -10f * density else size.width + 10f * density
        val sy = if (m.fromTop) -10f * density else m.syFrac * size.height
        val tSide = when {
            m.dx < 0f -> (sx + 40f * density) / -m.dx
            m.dx > 0f -> (size.width + 40f * density - sx) / m.dx
            else -> Float.POSITIVE_INFINITY
        }
        val dist = min(tSide, (size.height + 40f * density - sy) / m.dy)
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

internal const val SPUTNIK_MIN_Y_FRAC = 0.23f
internal const val SPUTNIK_Y_SPAN_FRAC = 0.35f
internal const val SPUTNIK_MIN_BEND_FRAC = 0.03f
internal const val SPUTNIK_MAX_BEND_FRAC = 0.07f
internal const val SPUTNIK_MAX_ABS_SLOPE = 0.05f
internal const val SPUTNIK_TOP_BAR_CLEAR_FRAC = 0.145f
internal const val SPUTNIK_REPEAT_MIN_DELAY_SEC = 60f
internal const val SPUTNIK_REPEAT_MAX_DELAY_SEC = 120f
internal const val SPUTNIK_MIN_INTERVAL_SEC = 90f; internal const val SPUTNIK_MAX_INTERVAL_SEC = 150f

private fun sputnikSeed(a: Int, b: Int, c: Long): Long {
    var z = (a.toLong() * 0x9E3779B97F4A7C15UL.toLong()) xor (b.toLong() * 0xBF58476D1CE4E5B9UL.toLong()) xor c
    z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
    z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
    return z xor (z ushr 31)
}

internal fun sputnikPassStartSec(
    passIndex: Int,
    sessionSalt: Int = 0,
    firstLaunchToday: Boolean = true,
): Float {
    val safeSalt = sessionSalt and 0x7FFF_FFFF
    var t = if (firstLaunchToday) {
        STARTUP_SPUTNIK_MORATORIUM_SEC
    } else {
        val r0 = Random(sputnikSeed(0, safeSalt, 0x2545F4914F6CDD1DL))
        maxOf(SPUTNIK_REPEAT_MIN_DELAY_SEC + r0.nextFloat() * (SPUTNIK_REPEAT_MAX_DELAY_SEC - SPUTNIK_REPEAT_MIN_DELAY_SEC), SputnikCooldownStore.floorSec)
    }
    for (i in 1..passIndex) {
        val r = Random(sputnikSeed(i, safeSalt, 0x517CC1B727220A95L))
        t += SPUTNIK_MIN_INTERVAL_SEC + r.nextFloat() * (SPUTNIK_MAX_INTERVAL_SEC - SPUTNIK_MIN_INTERVAL_SEC)
    }
    return t
}

internal fun sputnikPassDurationSec(passIndex: Int, sessionSalt: Int = 0): Float {
    val rng = Random(sputnikSeed(passIndex, sessionSalt and 0x7FFF_FFFF, 0x6A09E667F3BCC909L))
    return if (passIndex == 0) 8.2f + rng.nextFloat() * 0.9f else 13.5f + rng.nextFloat() * 1.8f
}
internal fun sputnikPassAt(
    sessionSec: Float,
    sessionSalt: Int = 0,
    firstLaunchToday: Boolean = true,
): SputnikPass? {
    if (sessionSec < 0f) return null
    val safeSalt = sessionSalt and 0x7FFF_FFFF
    var startSec = sputnikPassStartSec(0, safeSalt, firstLaunchToday)
    if (sessionSec < startSec) return null
    var passIndex = 0
    while (passIndex < 200) {
        val rng = Random(sputnikSeed(passIndex, safeSalt, 0x6A09E667F3BCC909L))
        val dur = sputnikPassDurationSec(passIndex, safeSalt); rng.nextFloat()
        val inPass = sessionSec - startSec
        if (inPass < dur) {
            return SputnikPass(
                passId = passIndex + 1, elapsed = inPass, dur = dur,
                yFrac = SPUTNIK_MIN_Y_FRAC + rng.nextFloat() * SPUTNIK_Y_SPAN_FRAC, dir = 1f,
                bendFrac = (if (rng.nextFloat() < 0.5f) -1f else 1f) * (SPUTNIK_MIN_BEND_FRAC + rng.nextFloat() * (SPUTNIK_MAX_BEND_FRAC - SPUTNIK_MIN_BEND_FRAC)),
                slope = (rng.nextFloat() - 0.5f) * (2f * SPUTNIK_MAX_ABS_SLOPE), rollSec = 15f + rng.nextFloat() * 7f,
                rollPhase = rng.nextFloat() * (2f * PI.toFloat()),
            )
        }
        passIndex += 1
        val gapRng = Random(sputnikSeed(passIndex, safeSalt, 0x517CC1B727220A95L))
        startSec += SPUTNIK_MIN_INTERVAL_SEC + gapRng.nextFloat() * (SPUTNIK_MAX_INTERVAL_SEC - SPUTNIK_MIN_INTERVAL_SEC)
        if (sessionSec < startSec) return null
    }
    return null
}

internal fun sputnikPosition(pass: SputnikPass, width: Float, height: Float, density: Float): Offset {
    val k = pass.progress
    val margin = 90f * density
    val x = if (pass.dir > 0f) -margin + k * (width + 2f * margin) else width + margin - k * (width + 2f * margin)
    val y = height * pass.yFrac + pass.slope * (x - width * 0.5f) + height * pass.bendFrac * sin(PI.toFloat() * k)
    return Offset(x, y)
}

internal fun DrawScope.drawSputnikPass(
    pass: SputnikPass,
    labelLayout: TextLayoutResult,
    goldenAuraStrength: Float,
    tapPulseProgress: Float = -1f,
    ringCount: Int = 0,
    ringFade: Float = 0f,
    dischargeProgress: Float = -1f,
    tapPattern: SputnikSignalPattern = SputnikSignalPattern.RADIO_RIPPLE,
    tapPatternSeed: Int = 0,
) {
    val k = pass.progress
    val p = sputnikPosition(pass, size.width, size.height, density)
    val q = sputnikPosition(pass.copy(elapsed = min(pass.dur, pass.elapsed + 0.002f * pass.dur)), size.width, size.height, density)
    val angDeg = atan2(q.y - p.y, q.x - p.x) * (180f / PI.toFloat())
    val fade = sputnikPassFade(k)
    val rho = pass.rollPhase + (2f * PI.toFloat()) * (pass.elapsed / pass.rollSec)
    val bodyR = 12.6f * density
    val aura = goldenAuraStrength.coerceIn(0f, 1f)
    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        if (aura > 0.01f) {
            val haloR = bodyR * 2.3f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFD878).copy(alpha = 0.34f * aura * fade), Color.Transparent), Offset.Zero, haloR),
                radius = haloR, center = Offset.Zero,
            )
        }
        drawSputnikAntennas(bodyR, rho, fade, front = false, aura = aura)
        drawSputnikSphereBody(bodyR, rho, pass.elapsed, fade, aura, pass.passId + tapPatternSeed)
        drawSputnikAntennas(bodyR, rho, fade, front = true, aura = aura)
        if (aura > 0.02f) {
            val autoCycle = (pass.elapsed % 2.6f) / 2.6f
            if (autoCycle < 0.36f) {
                val pAuto = autoCycle / 0.36f
                drawCircle(Color(0xFFFFD97D).copy(alpha = 0.36f * aura * (1f - pAuto) * fade), radius = bodyR * (1.25f + 2.5f * pAuto), center = Offset.Zero, style = Stroke(1.1f * density))
            }
        }
        drawSputnikAccumulatedRings(bodyR, fade, ringCount, ringFade, pass.passId, pass.elapsed)
        drawSputnikDischargeBurst(bodyR, fade, dischargeProgress, pass.passId)
        drawSputnikTapPattern(tapPattern, bodyR, fade, tapPulseProgress, aura, tapPatternSeed)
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

private fun DrawScope.drawSputnikAntennas(bodyR: Float, rho: Float, fade: Float, front: Boolean, aura: Float = 0f) {
    val cosSweep = cos(0.61f); val sinSweep = sin(0.61f)
    val mountBase = lerp(Color(0xFF99A5BA), Color(0xFFE7C278), aura)
    for (i in 0 until 4) {
        val phi = 0.785f + i * 1.571f + rho; val zTip = sinSweep * sin(phi)
        if ((zTip >= 0f) != front) continue
        val antLen = bodyR * if (i % 2 == 0) 7.45f else 9.0f
        val dirX = -cosSweep; val dirY = sinSweep * cos(phi)
        val depthAlpha = (0.62f + 0.34f * zTip).coerceIn(0.35f, 0.96f) * fade
        val mountStart = Offset(dirX * bodyR * 0.36f, dirY * bodyR * 0.36f); val mountEnd = Offset(dirX * bodyR * 0.78f, dirY * bodyR * 0.78f)
        drawLine(mountBase.copy(alpha = (depthAlpha * (0.92f + 0.08f * aura)).coerceIn(0f, 1f)), mountStart, mountEnd, 2.5f * density, StrokeCap.Round)
        if (aura > 0.05f) drawLine(Color(0xFFFFF6DC).copy(alpha = (depthAlpha * 0.52f * aura).coerceIn(0f, 1f)), mountStart, mountEnd, 0.75f * density, StrokeCap.Round)
        val midPt = Offset(dirX * antLen * 0.52f, dirY * antLen * 0.52f); val tipPt = Offset(dirX * antLen, dirY * antLen)
        val rodColor = lerp(Color(0xFFDCE4F2), Color(0xFFFFF3D4), aura * 0.35f).copy(alpha = depthAlpha)
        drawLine(rodColor, mountEnd, midPt, 1.25f * density, StrokeCap.Round)
        drawLine(rodColor, midPt, tipPt, 0.85f * density, StrokeCap.Round)
    }
}
