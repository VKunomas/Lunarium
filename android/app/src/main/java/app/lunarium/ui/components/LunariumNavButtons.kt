package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.theme.LunariumColors

object LunariumNavTokens {
    val CircleDiameter = 36.dp
    val IconSize = 18.dp
    val GoldTint = LunariumColors.AccentGold
    val GoldBorder = LunariumColors.AccentGold.copy(alpha = 0.45f)
    val GoldBorderStrong = LunariumColors.AccentGold.copy(alpha = 0.72f)
    val DarkCircleFill = Color(0x74121728)
}

@Composable
fun LunariumGoldCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = LunariumNavTokens.GoldBorder,
    fillColor: Color = LunariumNavTokens.DarkCircleFill,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .size(LunariumNavTokens.CircleDiameter)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun LunariumGoldIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = LunariumNavTokens.GoldBorder,
    fillColor: Color = LunariumNavTokens.DarkCircleFill,
    tint: Color = LunariumNavTokens.GoldTint,
) = LunariumGoldCircleButton(onClick, contentDescription, modifier, enabled, borderColor, fillColor) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) tint else tint.copy(alpha = 0.35f),
        modifier = Modifier.size(LunariumNavTokens.IconSize),
    )
}

@Composable
fun LunariumGoldTextCircleButton(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSizeSp: Float = 16f,
    borderColor: Color = LunariumNavTokens.GoldBorder,
    fillColor: Color = LunariumNavTokens.DarkCircleFill,
    tint: Color = LunariumNavTokens.GoldTint,
) = LunariumGoldCircleButton(onClick, contentDescription, modifier, enabled, borderColor, fillColor) {
    Text(
        text = label,
        color = if (enabled) tint else tint.copy(alpha = 0.35f),
        fontSize = fontSizeSp.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun LunariumGoldCloseButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    borderColor: Color = LunariumNavTokens.GoldBorder,
    fillColor: Color = LunariumNavTokens.DarkCircleFill,
) = LunariumGoldTextCircleButton(
    label = "✕",
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    fontSizeSp = 15f,
    borderColor = borderColor,
    fillColor = fillColor,
)
