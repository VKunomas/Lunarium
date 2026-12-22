package app.lunarium.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Single source of truth for the Calendar lunar-resonance scale (hero bar on top + per-day bars in the grid). */
private val RESONANCE_STOPS_MYSTIC = listOf(Color(0xFFC88B38), Color(0xFFE7C678), Color(0xFFF7E4AE))
private val RESONANCE_STOPS_CALM = listOf(Color(0xFFB98A3E), Color(0xFFDFC178), Color(0xFFF4E2B0))
private val RESONANCE_DIM = Color(0xFF8A7048)
private val RESONANCE_GLOW = Color(0xFFF2CF70)

/** Calm starlight / ice-blue used for meteor showers so they never compete with the golden resonance scale. */
internal val CalendarMeteorLabelColor = Color(0xFFB8D4F8).copy(alpha = 0.92f)
internal val CalendarMeteorCellTint = Color(0x289AC0F5)

/** Opaque gradient stops; [intensity] 1f is the full hero-bar palette, lower values dim it toward muted gold. */
fun calendarResonanceStops(isMystic: Boolean, intensity: Float = 1f): List<Color> {
    val base = if (isMystic) RESONANCE_STOPS_MYSTIC else RESONANCE_STOPS_CALM
    if (intensity >= 1f) return base
    val mix = 0.45f + 0.55f * intensity.coerceIn(0f, 1f)
    return base.map { lerp(RESONANCE_DIM, it, mix) }
}

fun calendarResonanceGlow(isMystic: Boolean): Color = RESONANCE_GLOW.copy(alpha = if (isMystic) 0.24f else 0.17f)

/** Draws the shared resonance bar: soft glow, intensity-scaled gradient, and a bright peak tip. */
internal fun DrawScope.drawCalendarResonanceBar(
    left: Float, top: Float, width: Float, height: Float,
    isMystic: Boolean, intensity: Float = 1f, compact: Boolean = false,
) {
    val s = if (compact) 0.6f else 1f
    val glowPad = (if (isMystic) 1.5.dp else 1.2.dp).toPx() * s
    val glowH = height + glowPad * 2f
    drawRoundRect(calendarResonanceGlow(isMystic), Offset(left - glowPad * 0.4f, top - glowPad), Size(width + glowPad * 0.8f, glowH), CornerRadius(glowH * 0.5f))
    val stops = calendarResonanceStops(isMystic, intensity)
    drawRoundRect(
        Brush.horizontalGradient(0f to stops[0], 0.56f to stops[1], 1f to stops[2], startX = left, endX = left + width),
        Offset(left, top), Size(width, height), CornerRadius(height * 0.5f),
    )
    val capR = height * 0.5f
    val tip = Offset(left + (width - capR).coerceAtLeast(0f), top + capR)
    val haloR = (if (isMystic) 5.0.dp else 4.5.dp).toPx() * s
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFFFFF7D8).copy(alpha = if (isMystic) 0.72f else 0.62f),
            0.45f to Color(0xFFFFE496).copy(alpha = if (isMystic) 0.28f else 0.22f),
            1f to Color.Transparent, center = tip, radius = haloR,
        ),
        haloR, tip,
    )
    drawCircle(Color(0xFFFFF7DF), 2.0.dp.toPx() * s, tip)
}
