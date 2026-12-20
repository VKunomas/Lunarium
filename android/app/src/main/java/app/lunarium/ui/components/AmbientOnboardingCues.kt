package app.lunarium.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos

const val CALM_CUE_CYCLE_MS = 7_200f
const val CALM_REDUCED_MOTION_GLOW = 0.40f
private const val INHALE_END_MS = 1_200f
private const val EXHALE_END_MS = 2_800f

/**
 * True while the unvisited Top Bar Planetarium capsule cue is active.
 * In-page ambient cues yield to keep strictly one ambient cue active per screen.
 */
val LocalTopObservatoryCueActive = staticCompositionLocalOf { false }

/**
 * Identifiers for first-time-only ambient self-onboarding cues stored in `lunarium_prefs`.
 */
enum class AmbientCueId(val prefKey: String) {
    TIDAL_LOCK("seen_tidal_lock_hint"),
    TAROT_SANCTUARY("seen_tarot_sanctuary_cue"),
    MOON_WORLD_QUIZ_FLIP("seen_world_quiz_flip_cue"),
}

/**
 * Persistence helper for one-time ambient self-onboarding cues.
 */
object AmbientCuePrefs {
    const val PREFS_NAME = "lunarium_prefs"

    fun open(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSeen(prefs: SharedPreferences, id: AmbientCueId): Boolean =
        prefs.getBoolean(id.prefKey, false)

    fun markSeen(prefs: SharedPreferences, id: AmbientCueId) {
        prefs.edit().putBoolean(id.prefKey, true).apply()
    }
}

/**
 * Single-cue-per-screen priority policy: suppresses in-page cues while the Top Bar
 * Planetarium capsule cue is active. `TIDAL_LOCK` lives inside the full-screen
 * `MoonDanceDialog` modal where the top bar is covered, so it is never suppressed.
 */
internal fun shouldSuppressAmbientCue(
    cueId: AmbientCueId,
    topObservatoryCueActive: Boolean,
): Boolean = topObservatoryCueActive && cueId != AmbientCueId.TIDAL_LOCK

/**
 * Computes the calm, museum-grade single-breath glow factor in `[0f, 1f]` over a `7_200ms` cycle:
 * gentle raised-cosine inhale `0..1_200ms` (`0 -> 1f`), velvety exhale `1_200..2_800ms` (`1f -> 0f`),
 * and `4_400ms` of quiet nocturnal rest. Steady `0.40f` under `reducedMotion`.
 */
fun calmCueGlowFactor(cycleMs: Float, reducedMotion: Boolean): Float {
    if (reducedMotion) return CALM_REDUCED_MOTION_GLOW
    if (!cycleMs.isFinite()) return 0f
    val t = ((cycleMs % CALM_CUE_CYCLE_MS) + CALM_CUE_CYCLE_MS) % CALM_CUE_CYCLE_MS
    val wave = when {
        t in 0f..INHALE_END_MS ->
            0.5f * (1f - cos(PI.toFloat() * t / INHALE_END_MS))
        t > INHALE_END_MS && t <= EXHALE_END_MS ->
            0.5f * (1f + cos(PI.toFloat() * (t - INHALE_END_MS) / (EXHALE_END_MS - INHALE_END_MS)))
        else -> 0f
    }
    return wave.coerceIn(0f, 1f)
}

/**
 * Computes the normalized golden shimmer factor in `[0f, 1f]` for an ambient onboarding cue.
 * Shares the unified `7_200ms` single-breath curve; steady `0.40f` under `reducedMotion`.
 */
fun ambientCueGlowFactor(cycleMs: Float, reducedMotion: Boolean): Float =
    calmCueGlowFactor(cycleMs, reducedMotion)

/**
 * Returns an animated golden breath (`0f..1f`) while `active` is true and not yielded to the
 * Top Bar Planetarium cue, a steady `0.40f` glow under `reducedMotion`, or `0f` when suppressed/seen.
 */
@Composable
fun rememberAmbientCuePulse(
    active: Boolean,
    reducedMotion: Boolean,
    cueId: AmbientCueId? = null,
): Float {
    val suppressed = shouldSuppressAmbientCue(
        cueId = cueId ?: AmbientCueId.MOON_WORLD_QUIZ_FLIP,
        topObservatoryCueActive = LocalTopObservatoryCueActive.current,
    )
    val effectiveActive = active && !suppressed
    if (!effectiveActive) return 0f
    if (reducedMotion) return ambientCueGlowFactor(0f, reducedMotion = true)
    val transition = rememberInfiniteTransition(label = "ambientCuePulse")
    val clockMs by transition.animateFloat(
        initialValue = 0f,
        targetValue = CALM_CUE_CYCLE_MS,
        animationSpec = infiniteRepeatable(
            animation = tween(CALM_CUE_CYCLE_MS.toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientCueClockMs",
    )
    return ambientCueGlowFactor(clockMs, reducedMotion = false)
}

/**
 * Refined obsidian-glass 1-line micro-hint pill used for non-intrusive first-time onboarding.
 */
@Composable
fun AmbientCueMicroHint(
    text: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    onClick: (() -> Unit)? = null,
    cueId: AmbientCueId? = null,
) {
    if (shouldSuppressAmbientCue(cueId ?: AmbientCueId.MOON_WORLD_QUIZ_FLIP, LocalTopObservatoryCueActive.current)) {
        return
    }
    val clamped = alpha.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return
    val shape = RoundedCornerShape(999.dp)
    val clickMod = if (onClick != null) {
        Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        color = Color(0xE00A0F1D),
        shape = shape,
        border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.56f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .graphicsLayer { this.alpha = clamped }
            .then(clickMod),
    ) {
        Text(
            text = text,
            color = Color(0xFFFFEAB5),
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Subtle golden pulse ring drawn around circular action targets during first-time discovery.
 */
@Composable
fun AmbientGoldPulseRing(
    pulse: Float,
    targetDiameter: Dp,
    modifier: Modifier = Modifier,
) {
    val p = pulse.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(targetDiameter)) {
        if (p <= 0.01f) return@Canvas
        val baseR = size.minDimension * 0.5f
        val ringR = baseR + (1.4f + 3.0f * p).dp.toPx()
        drawCircle(
            color = Color(0xFFFFE49C).copy(alpha = 0.52f * p),
            radius = ringR,
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawCircle(
            color = LunariumColors.AccentGold.copy(alpha = 0.20f * p),
            radius = baseR + 1.2.dp.toPx(),
            style = Stroke(width = 2.6.dp.toPx()),
        )
    }
}
