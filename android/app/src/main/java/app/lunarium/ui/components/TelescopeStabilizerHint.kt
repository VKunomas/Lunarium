package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

internal const val TELESCOPE_BUTTON_COMET_LAP_MS = 1650L
internal const val TELESCOPE_BUTTON_COMET_LAPS = 3
internal const val TELESCOPE_PILL_COMET_LAP_MS = 2600L
internal const val TELESCOPE_PILL_COMET_LAPS = 1
internal const val TELESCOPE_PILL_COMET_PHASE_OFFSET = 0.5f
internal const val TELESCOPE_BUTTON_HANDOFF_DELAY_MS = TELESCOPE_PILL_COMET_LAP_MS / 2L
internal const val TELESCOPE_STABILIZER_ZOOM_LEAD_DELAY_MS = 1000L
internal const val TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS = 6500L
internal const val TELESCOPE_STABILIZER_QUIET_GLOW_MS = 5200L
internal const val TELESCOPE_DEEP_ZOOM_TRIGGER = 2.0f
internal const val TELESCOPE_DEEP_ZOOM_REARM = 1.6f
internal const val TELESCOPE_STABILIZER_IDLE_HINT_DELAY_MS = 3000L
private const val COMET_SEGMENTS = 16
private const val COMET_TAIL_FRACTION = 0.28f
internal val HINT_PILL_LIGHT_HAIRLINE = TELESCOPE_HAIRLINE_BORDER

enum class OnboardingAccentMode { NONE, FULL_HINT, QUIET_GLOW_ONLY }

internal data class TelescopeCometRimTarget(val onHintPill: Boolean, val onButton: Boolean)

internal data class ClosingContourSpan(
    val startFraction: Float,
    val endFraction: Float,
    val glowAlpha: Float,
)

private fun smoothstep01(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Variant-1 closing contour: 0..0.60 draw, 0.60..0.72 closed hold, 0.72..1.00 tail unwind. */
internal fun computeClosingContourSpan(cycleProgress: Float): ClosingContourSpan {
    val p = if (cycleProgress.isFinite()) cycleProgress.coerceIn(0f, 1f) else 0f
    return when {
        p <= 0f -> ClosingContourSpan(0f, 0f, 0f)
        p >= 1f -> ClosingContourSpan(1f, 1f, 0f)
        p < 0.60f -> ClosingContourSpan(0f, smoothstep01(p / 0.60f), 0.85f * smoothstep01(p / 0.14f))
        p <= 0.72f -> {
            val peak = sin(((p - 0.60f) / 0.12f) * PI).toFloat().coerceIn(0f, 1f)
            ClosingContourSpan(0f, 1f, 0.85f + 0.10f * peak)
        }
        else -> ClosingContourSpan(smoothstep01((p - 0.72f) / 0.28f), 1f, 0.85f * (1f - smoothstep01((p - 0.76f) / 0.24f)))
    }
}

/** Observatory capsule onboarding cadence (preserved for LunariumApp). */
internal fun evaluateOnboardingAccent(entryCount: Int, hasTapped: Boolean): OnboardingAccentMode = when {
    entryCount <= 0 -> OnboardingAccentMode.NONE
    !hasTapped -> if (entryCount in 1..3 || entryCount % 3 == 0) OnboardingAccentMode.FULL_HINT else OnboardingAccentMode.NONE
    entryCount % 20 == 0 -> OnboardingAccentMode.QUIET_GLOW_ONLY
    else -> OnboardingAccentMode.NONE
}

/**
 * Telescope stabilizer cadence triggered strictly at deep zoom (> 2.0x) — Variant 1:
 * - Untapped: FULL_HINT on deep zooms 1, 2, 3, then every 3rd (6, 9, 12, ...).
 * - Tapped: never FULL_HINT text again; QUIET_GLOW_ONLY rim on button every 3rd deep zoom (3, 6, 9, ...).
 */
internal fun evaluateTelescopeStabilizerAccent(deepZoomCount: Int, hasTapped: Boolean): OnboardingAccentMode = when {
    deepZoomCount <= 0 -> OnboardingAccentMode.NONE
    !hasTapped -> if (deepZoomCount in 1..3 || (deepZoomCount > 3 && (deepZoomCount - 3) % 3 == 0)) OnboardingAccentMode.FULL_HINT else OnboardingAccentMode.NONE
    deepZoomCount % 3 == 0 -> OnboardingAccentMode.QUIET_GLOW_ONLY
    else -> OnboardingAccentMode.NONE
}

/** Hysteresis crossing detector: returns (triggered, nextArmed). */
internal fun evaluateDeepZoomCrossing(zoom: Float, armed: Boolean): Pair<Boolean, Boolean> {
    val safeZoom = if (zoom.isFinite()) zoom else 1f
    return when {
        armed && safeZoom > TELESCOPE_DEEP_ZOOM_TRIGGER -> true to false
        !armed && safeZoom < TELESCOPE_DEEP_ZOOM_REARM -> false to true
        else -> false to armed
    }
}

/** Comet rim routing: button runs 3 laps in both modes; FULL_HINT adds a 1-lap pill rim. */
internal fun resolveTelescopeCometRimTarget(
    mode: OnboardingAccentMode,
    toastVisible: Boolean,
): TelescopeCometRimTarget = when {
    toastVisible -> TelescopeCometRimTarget(onHintPill = false, onButton = false)
    mode == OnboardingAccentMode.FULL_HINT -> TelescopeCometRimTarget(onHintPill = true, onButton = true)
    mode == OnboardingAccentMode.QUIET_GLOW_ONLY -> TelescopeCometRimTarget(onHintPill = false, onButton = true)
    else -> TelescopeCometRimTarget(onHintPill = false, onButton = false)
}

internal fun telescopeStabilizerHintText(lang: AppLanguage): String =
    when (lang) {
        AppLanguage.RU -> "Живая атмосфера · нажмите для стабилизации"
        AppLanguage.EN -> "Live Atmosphere · tap to stabilize"
    }

internal fun shouldShowTelescopeStabilizerHint(
    hintAlreadySeen: Boolean,
    atmosphereStabilized: Boolean,
    reducedMotion: Boolean,
): Boolean = !hintAlreadySeen && !atmosphereStabilized && !reducedMotion

internal fun shouldTriggerIdleStabilizerHint(
    zoom: Float,
    atmosphereStabilized: Boolean,
    reducedMotion: Boolean,
    currentMode: OnboardingAccentMode,
    shownInCurrentDeepZoom: Boolean,
): Boolean = zoom.isFinite() &&
    zoom > TELESCOPE_DEEP_ZOOM_TRIGGER &&
    !atmosphereStabilized &&
    !reducedMotion &&
    currentMode == OnboardingAccentMode.NONE &&
    !shownInCurrentDeepZoom

@Composable
internal fun TelescopeStabilizerHintPill(
    visible: Boolean,
    showCometRim: Boolean,
    reducedMotion: Boolean,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(300)),
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(TELESCOPE_GLASS_BG)
                    .border(TELESCOPE_CONTROL_BORDER_WIDTH, HINT_PILL_LIGHT_HAIRLINE, CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(LunariumColors.AccentGold.copy(alpha = 0.85f)))
                Text(
                    text = telescopeStabilizerHintText(lang),
                    color = TELESCOPE_SILVER_TEXT,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both,
                        ),
                    ),
                )
            }
            GoldenCometRimOverlay(
                active = showCometRim,
                reducedMotion = reducedMotion,
                repeat = false,
                modifier = Modifier.matchParentSize(),
                lapMs = TELESCOPE_PILL_COMET_LAP_MS,
                laps = TELESCOPE_PILL_COMET_LAPS,
                phaseOffset = TELESCOPE_PILL_COMET_PHASE_OFFSET,
            )
        }
    }
}

@Composable
internal fun TelescopeStabilizerButtonWithRim(
    stabilized: Boolean,
    lang: AppLanguage,
    showCometRim: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    repeatComet: Boolean = false,
    lapMs: Long = TELESCOPE_BUTTON_COMET_LAP_MS,
    laps: Int = TELESCOPE_BUTTON_COMET_LAPS,
    phaseOffset: Float = 0f,
    startDelayMs: Long = 0L,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        TelescopeStabilizerButton(stabilized = stabilized, lang = lang, onClick = onClick)
        GoldenCometRimOverlay(
            active = showCometRim,
            reducedMotion = reducedMotion,
            repeat = repeatComet,
            modifier = Modifier.matchParentSize(),
            lapMs = lapMs,
            laps = laps,
            phaseOffset = phaseOffset,
            startDelayMs = startDelayMs,
            closingContour = true,
        )
    }
}

@Composable
private fun GoldenCometRimOverlay(
    active: Boolean,
    reducedMotion: Boolean,
    repeat: Boolean,
    modifier: Modifier = Modifier,
    lapMs: Long = TELESCOPE_BUTTON_COMET_LAP_MS,
    laps: Int = TELESCOPE_BUTTON_COMET_LAPS,
    phaseOffset: Float = 0f,
    startDelayMs: Long = 0L,
    closingContour: Boolean = false,
) {
    if (!active) return
    val rimPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    if (reducedMotion) {
        Canvas(modifier = modifier) {
            if (buildRimPath(rimPath)) drawPath(rimPath, LunariumColors.AccentGold.copy(alpha = 0.68f), style = Stroke(width = 1.25.dp.toPx()))
        }
        return
    }

    val safeLapMs = lapMs.coerceAtLeast(300L).toInt()
    val rawProgress: Float = if (repeat) {
        val transition = rememberInfiniteTransition(label = "telescopeCometRim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(safeLapMs, easing = LinearEasing), RepeatMode.Restart),
            label = "telescopeCometProgress",
        )
        p
    } else {
        val safeDelayMs = startDelayMs.coerceAtLeast(0L)
        val p = remember(safeLapMs, laps, safeDelayMs) { Animatable(0f) }
        LaunchedEffect(safeLapMs, laps, safeDelayMs) {
            if (safeDelayMs > 0L) delay(safeDelayMs)
            repeat(laps.coerceAtLeast(1)) { p.snapTo(0f); p.animateTo(1f, tween(safeLapMs, easing = LinearEasing)) }
        }
        p.value
    }

    if (closingContour) {
        val span = computeClosingContourSpan(rawProgress)
        if (span.glowAlpha <= 0.01f) return
        Canvas(modifier = modifier) { drawClosingContourRim(rimPath, segmentPath, pathMeasure, span) }
        return
    }

    val lapProgress = ((rawProgress + phaseOffset) % 1f + 1f) % 1f
    val envProgress = if (repeat) lapProgress else rawProgress
    val smoothProgress = if (repeat) smoothstep01(lapProgress) else ((smoothstep01(rawProgress) + phaseOffset) % 1f + 1f) % 1f
    val sweepAlpha = 0.78f * (envProgress / 0.14f).coerceIn(0f, 1f) * ((1f - envProgress) / 0.22f).coerceIn(0f, 1f)
    if (sweepAlpha <= 0.01f) return
    Canvas(modifier = modifier) { drawGoldenCometRim(rimPath, segmentPath, pathMeasure, smoothProgress, sweepAlpha) }
}

private fun DrawScope.buildRimPath(rimPath: Path): Boolean {
    val inset = 0.5.dp.toPx()
    if (size.width <= inset * 2f || size.height <= inset * 2f) return false
    val r = (size.height * 0.5f - inset).coerceAtLeast(0f)
    rimPath.reset()
    rimPath.addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r, r)), Path.Direction.Clockwise)
    return true
}

private fun DrawScope.drawRimTipGlow(pathMeasure: PathMeasure, dist: Float, strokePx: Float, alpha: Float, glowScale: Float, coreScale: Float) {
    val pos = pathMeasure.getPosition(dist)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE59E).copy(alpha = alpha * 0.54f), Color.Transparent), pos, strokePx * glowScale), strokePx * glowScale, pos)
    drawCircle(Color(0xFFFFF8DF).copy(alpha = alpha), strokePx * coreScale, pos)
}

private fun DrawScope.drawGoldenCometRim(rimPath: Path, segmentPath: Path, pathMeasure: PathMeasure, progress: Float, alpha: Float) {
    val strokePx = 1.65.dp.toPx()
    if (!buildRimPath(rimPath)) return
    pathMeasure.setPath(rimPath, forceClosed = true)
    val totalLen = pathMeasure.length
    if (totalLen <= 0f) return
    val headDist = (progress.coerceIn(0f, 1f) * totalLen).coerceIn(0f, totalLen)
    val tailLen = totalLen * COMET_TAIL_FRACTION
    val drawSeg: (Float, Float, Color, Float) -> Unit = { s, e, col, w ->
        segmentPath.reset()
        if (pathMeasure.getSegment(s.coerceIn(0f, totalLen), e.coerceIn(0f, totalLen), segmentPath, true)) {
            drawPath(segmentPath, col, style = Stroke(width = w, cap = StrokeCap.Round))
        }
    }
    for (i in 0 until COMET_SEGMENTS) {
        val d0 = headDist - tailLen * (1f - i / COMET_SEGMENTS.toFloat())
        val d1 = headDist - tailLen * (1f - (i + 1) / COMET_SEGMENTS.toFloat())
        val frac = (i + 0.5f) / COMET_SEGMENTS.toFloat()
        val segCol = lerp(LunariumColors.AccentGold, Color(0xFFFFF0BD), frac).copy(alpha = alpha * frac * frac * 0.94f)
        val segW = strokePx * (0.40f + 0.72f * frac)
        when {
            d1 <= 0f -> drawSeg(totalLen + d0, totalLen + d1, segCol, segW)
            d0 < 0f -> { drawSeg(totalLen + d0, totalLen, segCol, segW); drawSeg(0f, d1, segCol, segW) }
            else -> drawSeg(d0, d1, segCol, segW)
        }
    }
    drawRimTipGlow(pathMeasure, headDist, strokePx, alpha, glowScale = 3.0f, coreScale = 1.05f)
}

private fun DrawScope.drawClosingContourRim(rimPath: Path, segmentPath: Path, pathMeasure: PathMeasure, span: ClosingContourSpan) {
    val strokePx = 1.6.dp.toPx()
    if (!buildRimPath(rimPath)) return
    pathMeasure.setPath(rimPath, forceClosed = true)
    val totalLen = pathMeasure.length
    if (totalLen <= 0f) return
    if (span.startFraction <= 0.001f && span.endFraction >= 0.999f) {
        val boost = ((span.glowAlpha - 0.85f) / 0.10f).coerceIn(0f, 1f)
        drawPath(rimPath, LunariumColors.AccentGold.copy(alpha = span.glowAlpha * 0.28f), style = Stroke(width = strokePx * 2.5f))
        drawPath(rimPath, lerp(LunariumColors.AccentGold, Color(0xFFFFF0BD), boost * 0.55f).copy(alpha = span.glowAlpha * 0.95f), style = Stroke(width = strokePx * 1.12f))
        return
    }
    val startDist = (span.startFraction.coerceIn(0f, 1f) * totalLen).coerceIn(0f, totalLen)
    val endDist = (span.endFraction.coerceIn(0f, 1f) * totalLen).coerceIn(startDist, totalLen)
    if (endDist <= startDist + 0.5f) return
    segmentPath.reset()
    if (pathMeasure.getSegment(startDist, endDist, segmentPath, true)) {
        drawPath(segmentPath, LunariumColors.AccentGold.copy(alpha = span.glowAlpha * 0.26f), style = Stroke(width = strokePx * 2.35f, cap = StrokeCap.Round))
        drawPath(segmentPath, lerp(LunariumColors.AccentGold, Color(0xFFFFF0BD), 0.35f).copy(alpha = span.glowAlpha * 0.94f), style = Stroke(width = strokePx, cap = StrokeCap.Round))
    }
    if (span.endFraction < 0.999f) drawRimTipGlow(pathMeasure, endDist, strokePx, span.glowAlpha, glowScale = 2.8f, coreScale = 0.95f)
}
