package app.lunarium.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
