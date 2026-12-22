package app.lunarium.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.PerceptionMode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object LunariumColors {
    val Bg = Color(0xFF070A14)
    val BgMid = Color(0xFF0A0E1C)
    val SurfaceGlass = Color(0x6B121728)
    val SurfaceElevated = Color(0xEB0C1020)
    val Border = Color(0x28D4DAE6)
    val Text = Color(0xFFE6E9F2)
    val Muted = Color(0xFFA0A7B4)
    val AccentSilver = Color(0xFFD2D8E4)
    val AccentGold = Color(0xFFD9C89A)
    val AccentBlue = Color(0xFFC8D0DC)
    val ScrubGold = Color(0xFFF0D78C)
    val CountdownBg = Color(0x52121728)
    val CountdownBorder = Color(0x26D4DAE6)
    val CountdownText = Color(0xFFC2C8D4)
}

@Immutable
data class MyMoonTextPalette(
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val outerHeroBorder: Color,
    val outerCardBorder: Color,
    val innerBorder: Color,
    val divider: Color,
    val cardSurface: Color,
    val elevatedCardSurface: Color,
    val insetSurface: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val topRimGlow: Color,
    val sectionHeaderGold: Color,
)

val ScienceMyMoonPalette = MyMoonTextPalette(
    primary = Color(0xFFE6EBF3),
    secondary = Color(0xFFC5CDDA),
    muted = Color(0xFF8E98AA),
    outerHeroBorder = Color(0x38CFD8E8),
    outerCardBorder = Color(0x26C8D2E2),
    innerBorder = Color(0x2AC8D2E2),
    divider = Color(0x22C8D2E2),
    cardSurface = Color(0x66101728),
    elevatedCardSurface = Color(0xE80C101C),
    insetSurface = Color(0x40161E30),
    badgeBg = Color(0x20C8D4EA),
    badgeText = Color(0xFFE3CA8E),
    topRimGlow = Color(0x26D0DCF0),
    sectionHeaderGold = Color(0xFFDDC286),
)

val RhythmMyMoonPalette = MyMoonTextPalette(
    primary = Color(0xFFE8E6E1),
    secondary = Color(0xFFD0CCC4),
    muted = Color(0xFF9C978C),
    outerHeroBorder = Color(0x44D6B896),
    outerCardBorder = Color(0x2ECBA988),
    innerBorder = Color(0x2CCBA988),
    divider = Color(0x24C8A88A),
    cardSurface = Color(0x68141620),
    elevatedCardSurface = Color(0xEA10121C),
    insetSurface = Color(0x441B1E2B),
    badgeBg = Color(0x22D6B896),
    badgeText = Color(0xFFEAD4A4),
    topRimGlow = Color(0x24DCC2A6),
    sectionHeaderGold = Color(0xFFE2C694),
)

val MysticMyMoonPalette = MyMoonTextPalette(
    primary = Color(0xFFEAE6DF),
    secondary = Color(0xFFD6D1CA),
    muted = Color(0xFFA59E92),
    outerHeroBorder = Color(0x50D4B284),
    outerCardBorder = Color(0x36C8A57A),
    innerBorder = Color(0x32C8A57A),
    divider = Color(0x28C4A076),
    cardSurface = Color(0x6E181326),
    elevatedCardSurface = Color(0xEE140F20),
    insetSurface = Color(0x4A221B32),
    badgeBg = Color(0x28D4B284),
    badgeText = Color(0xFFF0D8A6),
    topRimGlow = Color(0x28DAB88C),
    sectionHeaderGold = Color(0xFFE8CA92),
)

fun myMoonPaletteFor(mode: PerceptionMode): MyMoonTextPalette = when (mode) {
    PerceptionMode.SCIENCE -> ScienceMyMoonPalette
    PerceptionMode.RHYTHM -> RhythmMyMoonPalette
    PerceptionMode.MYSTIC -> MysticMyMoonPalette
}

val LocalMyMoonTextPalette = staticCompositionLocalOf { RhythmMyMoonPalette }

/** Procedural surface texture family for unified My Moon cards. */
enum class MyMoonCardTexture { NONE, LEATHER }

/**
 * High-contrast warm cream & antique gold typography for the unified Dark Embossed Leather
 * card surface (WCAG AAA >= 7:1 on primary, secondary, muted, gold header, and badge text).
 */
val DarkLeatherTextPalette = MyMoonTextPalette(
    primary = Color(0xFFEDE6D8),
    secondary = Color(0xFFD6CCBA),
    muted = Color(0xFFBEB09C),
    outerHeroBorder = Color(0x7CEAC88A),
    outerCardBorder = Color(0x8CE6C282),
    innerBorder = Color(0x4ADAB676),
    divider = Color(0x36D4B278),
    cardSurface = Color(0xBA3B2C22),
    elevatedCardSurface = Color(0xDE382920),
    insetSurface = Color(0x7831241B),
    badgeBg = Color(0x26D9B272),
    badgeText = Color(0xFFF0D7A0),
    topRimGlow = Color(0x72F0D498),
    sectionHeaderGold = Color(0xFFE6C88C),
)

/** Warm luminous top radial glow and champagne-gold rim highlight for smoky-bronze modals. */
fun Modifier.myMoonBronzeModalGlow(): Modifier = drawBehind {
    if (size.width <= 2f || size.height <= 2f) return@drawBehind
    val glow = Brush.radialGradient(
        0f to Color(0x3CECC988), 0.44f to Color(0x18D09A5E), 1f to Color.Transparent,
        center = Offset(size.width * 0.5f, 0f), radius = size.width * 0.92f,
    )
    drawRect(brush = glow)
    val rim = Brush.horizontalGradient(listOf(Color.Transparent, Color(0x72F0D498), Color.Transparent))
    drawLine(brush = rim, start = Offset(0f, 0.5.dp.toPx()), end = Offset(size.width, 0.5.dp.toPx()), strokeWidth = 1.dp.toPx())
}

/** Unified Dark Embossed Leather material specification calibrated for both OLED and IPS displays. */
@Immutable
data class MyMoonLeatherStyle(
    val surface: Color,
    val surfaceEnd: Color,
    val border: Color,
    val borderWidth: Dp,
    val topRimGlow: Color,
    val topBevelSheen: Color,
    val texture: MyMoonCardTexture,
    val textPalette: MyMoonTextPalette,
)

/** Canonical My Moon card style: warm espresso embossed leather (R > G > B) with crisp gold rim. */
val MyMoonDarkLeather = MyMoonLeatherStyle(
    surface = Color(0xDF33241B),
    surfaceEnd = Color(0xD6221712),
    border = Color(0x8CE6C282),
    borderWidth = 1.dp,
    topRimGlow = Color(0x5CEAD096),
    topBevelSheen = Color(0x1AEAD096),
    texture = MyMoonCardTexture.LEATHER,
    textPalette = DarkLeatherTextPalette,
)

/** Deterministic procedural Canvas embossed-leather grain, unified diagonal warm-left-to-dark-right gradient, and soft vignette. */
fun DrawScope.drawMyMoonLeatherTexture(style: MyMoonLeatherStyle = MyMoonDarkLeather) {
    if (style.texture == MyMoonCardTexture.NONE || size.width <= 2f || size.height <= 2f) return
    val w = size.width
    val h = size.height
    val diag = hypot(w, h)
    val midWarm = lerp(style.surface, style.surfaceEnd, 0.34f)
    val lowWarm = lerp(style.surface, style.surfaceEnd, 0.72f)
    drawRect(
        Brush.linearGradient(
            0.0f to style.surface,
            0.38f to midWarm,
            0.76f to lowWarm,
            1.0f to style.surfaceEnd,
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
    )
    drawRect(
        Brush.radialGradient(
            0.0f to Color(0x38C89258),
            0.48f to Color(0x1ABA854F),
            1.0f to Color.Transparent,
            center = Offset(w * 0.16f, h * 0.18f),
            radius = maxOf(diag * 0.72f, 120f),
        ),
    )
    drawRect(
        Brush.radialGradient(
            0.0f to Color.Transparent,
            0.58f to Color.Transparent,
            1.0f to Color(0xFF090503).copy(alpha = 0.28f),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(diag * 0.68f, 120f),
        ),
    )
    val cols = 24
    val rows = (13f * (h / (w * 0.54f)).coerceIn(1f, 2.0f)).toInt().coerceIn(13, 26)
    val cw = w / cols
    val ch = h / rows
    val highlightShift = 0.45.dp.toPx()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val h1 = sin(r * 19.3f + c * 47.7f)
            val h2 = cos(r * 31.1f + c * 13.9f)
            val x = (c + 0.5f + h1 * 0.34f) * cw
            val y = (r + 0.5f + h2 * 0.34f) * ch
            val rad = (0.65f + (h1 * 0.5f + 0.5f) * 0.70f).dp.toPx()
            drawCircle(Color(0x14080402), rad, Offset(x, y))
            drawCircle(Color(0x11D6A874), rad * 0.50f, Offset(x - highlightShift, y - highlightShift))
        }
    }
    drawRect(
        Brush.verticalGradient(listOf(style.topBevelSheen, Color.Transparent), endY = minOf(h, 24.dp.toPx())),
        size = Size(w, minOf(h, 24.dp.toPx())),
    )
    val shadowH = 1.dp.toPx()
    drawRect(Color(0x28000000), topLeft = Offset(0f, h - shadowH), size = Size(w, shadowH))
}

/** Shared Dark Embossed Leather container providing unified texture, crisp gold rim, and high-contrast typography. */
@Composable
fun MyMoonLeatherCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderColor: Color = MyMoonDarkLeather.border,
    style: MyMoonLeatherStyle = MyMoonDarkLeather,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(style.borderWidth, borderColor),
        modifier = modifier,
    ) {
        CompositionLocalProvider(LocalMyMoonTextPalette provides style.textPalette) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.matchParentSize()) { drawMyMoonLeatherTexture(style) }
                content()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, style.topRimGlow, Color.Transparent))),
                )
            }
        }
    }
}

private val LunariumColorScheme = darkColorScheme(
    primary = LunariumColors.AccentGold,
    onPrimary = LunariumColors.Bg,
    secondary = LunariumColors.AccentGold,
    onSecondary = LunariumColors.Bg,
    background = LunariumColors.Bg,
    onBackground = LunariumColors.Text,
    surface = LunariumColors.SurfaceElevated,
    onSurface = LunariumColors.Text,
    surfaceVariant = LunariumColors.SurfaceGlass,
    onSurfaceVariant = LunariumColors.Muted,
    outline = LunariumColors.Border,
)

@Composable
fun LunariumTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LunariumColorScheme,
        content = content,
    )
}
