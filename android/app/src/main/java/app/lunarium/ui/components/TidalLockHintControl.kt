package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LunariumColors

@Composable
internal fun TidalLockHintControl(
    isRu: Boolean,
    active: Boolean,
    seenTidalLockHint: Boolean,
    reducedMotion: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showOnboarding = !seenTidalLockHint && !active
    val glow = rememberAmbientCuePulse(active = showOnboarding, reducedMotion = reducedMotion)
    val firstTimePrompt = if (isRu) "Почему у Луны всегда одно лицо?" else "Why does the Moon always show one face?"

    val baseFill = if (active) Color(0xF0151C30) else Color(0xE80A0F1D)
    val fillColor = lerp(baseFill, LunariumColors.AccentGold.copy(alpha = 0.24f), glow * 0.55f)
    val baseBorder = if (active) LunariumColors.AccentGold.copy(alpha = 0.90f) else LunariumColors.AccentGold.copy(alpha = 0.44f)
    val borderColor = lerp(baseBorder, Color(0xFFFFE69F), glow * 0.85f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showOnboarding) {
            AmbientCueMicroHint(
                text = firstTimePrompt,
                alpha = if (reducedMotion) 1f else 0.78f + 0.22f * glow,
                onClick = onClick,
            )
        }
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (showOnboarding) {
                AmbientGoldPulseRing(pulse = glow, targetDiameter = 48.dp)
            }
            Surface(
                color = Color.Transparent,
                shape = CircleShape,
                shadowElevation = if (active || glow > 0.1f) 10.dp else 7.dp,
                modifier = Modifier.size(48.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(fillColor)
                        .border(1.25.dp, borderColor, CircleShape)
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { this.contentDescription = contentDescription },
                ) {
                    TidalLockOrbitGlyph(active = active, glow = glow)
                }
            }
        }
    }
}

@Composable
internal fun TidalLockActiveTetherCaption(
    isRu: Boolean,
    orbitalPeriodHint: String,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = alpha.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return
    val primaryLabel = if (isRu) "Луна всегда одной стороной к Земле" else "Moon always shows one side to Earth"
    val periodPart = orbitalPeriodHint.substringAfter("·", "").trim()
    val detailLabel = if (isRu) {
        if (periodPart.isNotEmpty()) "Синхронное вращение · $periodPart" else "Синхронное вращение · 27,3 дн."
    } else {
        if (periodPart.isNotEmpty()) "Synchronous rotation · $periodPart" else "Synchronous rotation · 27.3 d"
    }
    val textShadow = Shadow(color = Color(0xEB04070F), offset = Offset.Zero, blurRadius = 8f)

    Row(
        modifier = modifier.graphicsLayer {
            this.alpha = clamped
            translationY = (1f - clamped) * 4.dp.toPx()
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(24.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            LunariumColors.AccentGold.copy(alpha = 0.85f),
                            LunariumColors.AccentSilver.copy(alpha = 0.35f),
                        ),
                    ),
                ),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = primaryLabel,
                color = LunariumColors.AccentSilver,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = textShadow),
            )
            Text(
                text = detailLabel,
                color = LunariumColors.AccentGold.copy(alpha = 0.84f),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = textShadow),
            )
        }
    }
}

@Composable
private fun TidalLockOrbitGlyph(active: Boolean, glow: Float) {
    val baseTint = if (active) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.92f)
    val tint = lerp(baseTint, Color(0xFFFFEBA8), glow * 0.72f)
    Canvas(Modifier.size(26.dp)) {
        val cx = size.width * 0.43f
        val cy = size.height * 0.52f
        val rx = size.width * 0.40f
        val ry = size.height * 0.27f
        drawOval(
            color = tint.copy(alpha = if (active) 0.68f else 0.44f + 0.24f * glow),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(1.15.dp.toPx()),
        )
        val earthC = Offset(cx - rx * 0.14f, cy)
        val moonC = Offset(cx + rx * 0.96f, cy - ry * 0.18f)
        val rayColor = if (active) LunariumColors.AccentGold else lerp(tint.copy(alpha = 0.76f), LunariumColors.AccentGold, glow)
        drawLine(rayColor, moonC, earthC, 1.25.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3.2f, 2.4f)))
        drawCircle(tint.copy(alpha = 0.90f), 2.8.dp.toPx(), earthC)
        if (active || glow > 0.08f) {
            val haloAlpha = if (active) 0.32f else 0.28f * glow
            drawCircle(LunariumColors.AccentGold.copy(alpha = haloAlpha), 4.4.dp.toPx(), moonC)
        }
        drawCircle(tint, 2.4.dp.toPx(), moonC)
        drawCircle(LunariumColors.AccentGold, 1.25.dp.toPx(), Offset(moonC.x - 1.8.dp.toPx(), moonC.y))
    }
}
