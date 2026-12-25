package app.lunarium.ui.companion

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.MyMoonDarkLeather
import app.lunarium.ui.theme.drawMyMoonLeatherTexture

/**
 * Canonical warm cognac-espresso leather surface & typography tokens for Companion Room UI.
 * Aligned 1-to-1 with «Моя Луна» ([MyMoonDarkLeather] / [DarkLeatherTextPalette]).
 */
internal object CompanionSurfaceTokens {
    val SheetFill = MyMoonDarkLeather.surface
    val SheetFillEnd = MyMoonDarkLeather.surfaceEnd
    val SheetFillElevated = DarkLeatherTextPalette.elevatedCardSurface
    val CardFill = DarkLeatherTextPalette.cardSurface
    val InsetFill = DarkLeatherTextPalette.insetSurface
    val ControlFill = Color(0x1AE8C98A)
    val PillFill = ControlFill
    val ChipFill = ControlFill

    val SheetBorder = MyMoonDarkLeather.border
    val CardBorder = DarkLeatherTextPalette.innerBorder
    val ControlBorder = Color(0x5AE6C282)
    val GoldBorder = CardBorder
    val StarlightBorder = ControlBorder
    val ActiveGoldFill = Color(0x30E8C98A)
    val ActiveGoldBorder = DarkLeatherTextPalette.outerHeroBorder

    val TextPrimary = DarkLeatherTextPalette.primary
    val TextSecondary = DarkLeatherTextPalette.secondary
    val TextMuted = DarkLeatherTextPalette.muted
    val SoftGoldAccent = DarkLeatherTextPalette.sectionHeaderGold
    val GoldText = SoftGoldAccent
    val BadgeText = DarkLeatherTextPalette.badgeText

    val ControlBorderWidth = 0.9.dp
    val CardBorderWidth = 0.85.dp
    val SheetBorderWidth = MyMoonDarkLeather.borderWidth
}

private val BreathableRoomLeather = MyMoonDarkLeather.copy(
    surface = MyMoonDarkLeather.surface.copy(alpha = 0.94f),
    surfaceEnd = MyMoonDarkLeather.surfaceEnd.copy(alpha = 0.91f),
)

/**
 * Exact «Моя Луна» embossed warm cognac-espresso leather texture with gently hushed
 * center-behind-hero veil, copper glow, and champagne-gold top rim highlight.
 */
internal fun Modifier.companionLeatherModalGlow(): Modifier = drawBehind {
    if (size.width <= 2f || size.height <= 2f) return@drawBehind
    drawMyMoonLeatherTexture(BreathableRoomLeather)
    val heroVeil = Brush.radialGradient(
        0f to Color(0xB8241913),
        0.54f to Color(0x66241913),
        1f to Color.Transparent,
        center = Offset(size.width * 0.5f, size.height * 0.28f),
        radius = size.width * 0.62f,
    )
    drawRect(brush = heroVeil)
    val copperGlow = Brush.radialGradient(
        0f to Color(0x34ECC988),
        0.48f to Color(0x16C89258),
        1f to Color.Transparent,
        center = Offset(size.width * 0.5f, 0f),
        radius = size.width * 0.92f,
    )
    drawRect(brush = copperGlow)
    val rim = Brush.horizontalGradient(
        listOf(Color.Transparent, MyMoonDarkLeather.topRimGlow, Color.Transparent),
    )
    drawLine(
        brush = rim,
        start = Offset(0f, 0.5.dp.toPx()),
        end = Offset(size.width, 0.5.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
}
