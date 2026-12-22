package app.lunarium.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import app.lunarium.domain.astronomy.PerceptionMode

/** Duration of the Settings mode-tint cross-fade (ms). */
internal const val SETTINGS_THEME_TWEEN_MS = 380

/**
 * Mode-responsive Calm Luxury tint for the Settings dialog: outer glass, top atmospheric glow,
 * nested cards, segmented track, preview strips, borders, accent, and switch track.
 * Text colors are deliberately NOT part of the tint so contrast stays crisp.
 */
@Immutable
internal data class SettingsTheme(
    val glass: Color,
    val glow: Color,
    val cardGlass: Color,
    val trackBg: Color,
    val previewTop: Color,
    val previewBottom: Color,
    val border: Color,
    val accent: Color,
    val uncheckedTrack: Color,
)

private val ScienceTheme = SettingsTheme(
    glass = Color(0xEB0B1222),
    glow = Color(0xFF9CBCE8).copy(alpha = 0.14f),
    cardGlass = Color(0x7A111C33),
    trackBg = Color(0x9E081020),
    previewTop = Color(0xD9101A30),
    previewBottom = Color(0xEC080E1B),
    border = Color(0x38B6CBE8),
    accent = Color(0xFFAECBF2),
    uncheckedTrack = Color(0x2E1C2D4D),
)

private val RhythmTheme = SettingsTheme(
    glass = Color(0xEB101724),
    glow = Color(0xFFE8D1A0).copy(alpha = 0.19f),
    cardGlass = Color(0x82172132),
    trackBg = Color(0xA60B111C),
    previewTop = Color(0xE0182438),
    previewBottom = Color(0xEE141926),
    border = Color(0x46E2C996),
    accent = Color(0xFFEAD4A2),
    uncheckedTrack = Color(0x36283548),
)

private val MysticTheme = SettingsTheme(
    glass = Color(0xEE1D1410),
    glow = Color(0xFFECB564).copy(alpha = 0.21f),
    cardGlass = Color(0x852B1D16),
    trackBg = Color(0xA6150E0B),
    previewTop = Color(0xE02D1E16),
    previewBottom = Color(0xEE160F0B),
    border = Color(0x4CE4BE7E),
    accent = Color(0xFFF0C982),
    uncheckedTrack = Color(0x383E2B20),
)

internal val LocalSettingsTheme = compositionLocalOf { RhythmTheme }

internal fun settingsThemeFor(mode: PerceptionMode): SettingsTheme = when (mode) {
    PerceptionMode.SCIENCE -> ScienceTheme
    PerceptionMode.RHYTHM -> RhythmTheme
    PerceptionMode.MYSTIC -> MysticTheme
}

/** Animated (380ms, instant under reduced motion) theme that smoothly follows [perceptionMode]. */
@Composable
internal fun rememberAnimatedSettingsTheme(perceptionMode: PerceptionMode, reducedMotion: Boolean): SettingsTheme {
    val target = settingsThemeFor(perceptionMode)
    val spec = tween<Color>(durationMillis = if (reducedMotion) 0 else SETTINGS_THEME_TWEEN_MS, easing = FastOutSlowInEasing)
    return SettingsTheme(
        glass = animateColorAsState(target.glass, spec, label = "settingsGlass").value,
        glow = animateColorAsState(target.glow, spec, label = "settingsGlow").value,
        cardGlass = animateColorAsState(target.cardGlass, spec, label = "settingsCardGlass").value,
        trackBg = animateColorAsState(target.trackBg, spec, label = "settingsTrackBg").value,
        previewTop = animateColorAsState(target.previewTop, spec, label = "settingsPreviewTop").value,
        previewBottom = animateColorAsState(target.previewBottom, spec, label = "settingsPreviewBottom").value,
        border = animateColorAsState(target.border, spec, label = "settingsBorder").value,
        accent = animateColorAsState(target.accent, spec, label = "settingsAccent").value,
        uncheckedTrack = animateColorAsState(target.uncheckedTrack, spec, label = "settingsUncheckedTrack").value,
    )
}

/** Soft radial atmospheric halo anchored at the top-center of the dialog surface. */
internal fun Modifier.settingsTopGlow(glow: Color): Modifier = drawBehind {
    val radius = size.width * 0.95f
    drawRect(
        Brush.radialGradient(
            colors = listOf(glow, glow.copy(alpha = glow.alpha * 0.35f), Color.Transparent),
            center = Offset(size.width * 0.5f, 0f),
            radius = radius,
        ),
    )
}
