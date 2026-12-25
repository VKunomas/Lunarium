package app.lunarium.ui.companion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lunarium.ui.components.LunariumNavTokens
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Compact header glyph for the Lunar Companion.
 * Renders unmistakable 21 dp gold emblems inside a 42 dp touch target:
 * thin crescent + spark (unawakened), 5-petal moon blossom (Flower), or diamond prism (Crystal),
 * with an optional subtle golden shimmer halo (never red badges).
 */
@Composable
fun CompanionHeaderButton(
    isAwakened: Boolean,
    isFlower: Boolean,
    showGoldenHalo: Boolean,
    reducedMotion: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val pulse: Float = if (showGoldenHalo && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "companionGlyphHalo")
        val rad by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
            label = "companionGlyphRad",
        )
        sin(rad) * 0.5f + 0.5f
    } else if (showGoldenHalo) {
        0.55f
    } else {
        0f
    }

    val haloTint = LunariumColors.ScrubGold
    val borderColor = if (showGoldenHalo) {
        LunariumColors.AccentGold.copy(alpha = 0.52f + 0.34f * pulse)
    } else {
        LunariumNavTokens.GoldBorder
    }
    val glyphColor = if (showGoldenHalo) {
        LunariumColors.ScrubGold
    } else {
        LunariumNavTokens.GoldTint
    }

    Box(
        modifier = modifier
            .size(42.dp)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (showGoldenHalo) {
            Canvas(modifier = Modifier.size(42.dp)) {
                val r = size.minDimension * 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            haloTint.copy(alpha = 0.26f + 0.20f * pulse),
                            LunariumColors.AccentGold.copy(alpha = 0.08f + 0.08f * pulse),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(LunariumNavTokens.CircleDiameter)
                .clip(CircleShape)
                .background(LunariumNavTokens.DarkCircleFill)
                .border(if (showGoldenHalo) 1.2.dp else 1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(21.dp)) {
                when {
                    !isAwakened -> drawSeedGlyph(glyphColor)
                    isFlower -> drawFlowerGlyph(glyphColor)
                    else -> drawCrystalGlyph(glyphColor)
                }
            }
        }
    }
}

private fun DrawScope.drawSeedGlyph(tint: Color) {
    val w = size.width; val h = size.height
    val crescent = Path().apply {
        moveTo(w * 0.56f, h * 0.14f)
        cubicTo(w * 0.18f, h * 0.16f, w * 0.10f, h * 0.72f, w * 0.52f, h * 0.86f)
        cubicTo(w * 0.34f, h * 0.70f, w * 0.34f, h * 0.30f, w * 0.56f, h * 0.14f); close()
    }
    drawPath(crescent, tint.copy(alpha = 0.16f))
    drawPath(crescent, tint, style = Stroke(1.45.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    val sx = w * 0.70f; val sy = h * 0.34f; val sr = w * 0.16f
    val spark = Path().apply {
        moveTo(sx, sy - sr); quadraticTo(sx, sy, sx + sr, sy); quadraticTo(sx, sy, sx, sy + sr)
        quadraticTo(sx, sy, sx - sr, sy); quadraticTo(sx, sy, sx, sy - sr); close()
    }
    drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.34f), sr * 1.1f, Offset(sx, sy))
    drawPath(spark, LunariumColors.ScrubGold)
}

private fun DrawScope.drawFlowerGlyph(tint: Color) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val r = size.minDimension * 0.5f * 0.80f
    val stroke = Stroke((size.minDimension * 0.060f).coerceAtLeast(1.0.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val petal = Path().apply {
        moveTo(cx, cy - r * 0.21f)
        cubicTo(cx - r * 0.18f, cy - r * 0.44f, cx - r * 0.28f, cy - r * 0.74f, cx, cy - r * 0.88f)
        cubicTo(cx + r * 0.28f, cy - r * 0.74f, cx + r * 0.18f, cy - r * 0.44f, cx, cy - r * 0.21f)
        close()
    }
    val pivot = Offset(cx, cy)
    for (i in 0 until 5) {
        rotate(degrees = i * 72f, pivot = pivot) {
            drawPath(petal, tint.copy(alpha = 0.20f))
            drawPath(petal, tint.copy(alpha = 0.95f), style = stroke)
        }
    }
    drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.28f), r * 0.20f, pivot)
    drawCircle(LunariumColors.ScrubGold, r * 0.105f, pivot)
}

private fun DrawScope.drawCrystalGlyph(tint: Color) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val w = size.width * 0.31f; val h = size.height * 0.42f
    val top = Offset(cx, cy - h); val right = Offset(cx + w, cy); val bottom = Offset(cx, cy + h); val left = Offset(cx - w, cy)
    val diamond = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close() }
    val upperLeft = Path().apply { moveTo(top.x, top.y); lineTo(left.x, left.y); lineTo(cx, cy); close() }
    drawPath(diamond, tint.copy(alpha = 0.16f)); drawPath(upperLeft, tint.copy(alpha = 0.22f))
    drawPath(diamond, tint, style = Stroke(1.55.dp.toPx(), join = StrokeJoin.Miter))
    drawLine(tint.copy(alpha = 0.95f), top, bottom, strokeWidth = 1.15.dp.toPx())
    drawLine(tint.copy(alpha = 0.85f), left, right, strokeWidth = 1.15.dp.toPx())
}
