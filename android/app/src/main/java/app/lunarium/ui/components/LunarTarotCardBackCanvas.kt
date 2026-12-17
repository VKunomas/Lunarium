package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val CardBackTopBg = Color(0xFF070912)
private val CardBackMidBg = Color(0xFF0E1324)

/**
 * Lunar Tarot card back displaying the gilded `tarot/card_back.webp` artwork with golden hold-charge
 * glow and hairline frame, falling back to procedural line engraving while decoding.
 */
@Composable
fun LunarTarotCardBackCanvas(
    modifier: Modifier = Modifier,
    chargeProgress: Float = 0f,
    breathAlpha: Float = 0.36f,
    compact: Boolean = false,
) {
    val p = chargeProgress.coerceIn(0f, 1f)
    val art = rememberTarotArtwork(
        assetPath = LunarTarotArtworkCache.CARD_BACK_ASSET_PATH,
        targetWidthPx = if (compact) 220 else 440,
    )
    Box(modifier = modifier.fillMaxSize()) {
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val minDim = min(w, h)
                val glowAlpha = (0.04f + breathAlpha * 0.12f + p * 0.42f).coerceIn(0f, 0.72f)
                val glowR = minDim * (0.48f + p * 0.30f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE59E).copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = glowR,
                    ),
                    radius = glowR,
                    center = Offset(w * 0.5f, h * 0.5f),
                )
                val inset = if (compact) 3.dp.toPx() else 5.dp.toPx()
                val radius = (if (compact) 8f else 14f).dp.toPx()
                drawRoundRect(
                    color = LunariumColors.AccentGold.copy(alpha = (0.44f + p * 0.48f).coerceIn(0f, 0.96f)),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = (if (compact) 0.85f else 1.2f).dp.toPx()),
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawProceduralCardBack(p, breathAlpha, compact)
            }
        }
    }
}

private fun DrawScope.drawProceduralCardBack(p: Float, breathAlpha: Float, compact: Boolean) {
    val w = size.width; val h = size.height
    if (w <= 2f || h <= 2f) return
    val cx = w * 0.5f; val cy = h * 0.5f; val minDim = min(w, h)
    val gold = LunariumColors.AccentGold
    drawRect(Brush.verticalGradient(listOf(CardBackTopBg, CardBackMidBg, CardBackTopBg)))

    val lineAlpha = (0.42f + breathAlpha * 0.22f + p * 0.42f).coerceIn(0f, 0.96f)
    val outerColor = gold.copy(alpha = lineAlpha)
    val innerColor = gold.copy(alpha = lineAlpha * 0.68f)
    val insetOuter = if (compact) 4.dp.toPx() else 7.dp.toPx()
    val outerR = (if (compact) 8f else 14f).dp.toPx()
    drawRoundRect(
        color = outerColor,
        topLeft = Offset(insetOuter, insetOuter),
        size = Size(w - insetOuter * 2f, h - insetOuter * 2f),
        cornerRadius = CornerRadius(outerR, outerR),
        style = Stroke(width = (if (compact) 0.8f else 1.05f).dp.toPx()),
    )

    val ringR = minDim * (if (compact) 0.29f else 0.26f)
    drawCircle(innerColor, ringR, Offset(cx, cy), style = Stroke(0.9.dp.toPx()))
    val sq = ringR * 0.82f
    val octStroke = Stroke((if (compact) 0.75f else 1.0f).dp.toPx(), join = StrokeJoin.Miter)
    drawRect(outerColor, Offset(cx - sq, cy - sq), Size(sq * 2f, sq * 2f), style = octStroke)
    rotate(45f, Offset(cx, cy)) {
        drawRect(outerColor, Offset(cx - sq, cy - sq), Size(sq * 2f, sq * 2f), style = octStroke)
    }

    val rayCount = if (compact) 12 else 16
    for (i in 0 until rayCount) {
        val a = (2.0 * PI * i) / rayCount
        val rEnd = if (i % 2 == 0) ringR * 0.70f else ringR * 0.57f
        drawLine(
            innerColor.copy(alpha = lineAlpha * 0.7f),
            Offset(cx + cos(a).toFloat() * ringR * 0.44f, cy + sin(a).toFloat() * ringR * 0.44f),
            Offset(cx + cos(a).toFloat() * rEnd, cy + sin(a).toFloat() * rEnd),
            0.7.dp.toPx(),
            StrokeCap.Round,
        )
    }

    val moonR = ringR * 0.34f
    val crescent = Path().apply { addOval(Rect(cx - moonR, cy - moonR, cx + moonR, cy + moonR)) }
    val cutout = Path().apply {
        val cr = moonR * 0.84f
        addOval(Rect(cx + moonR * 0.44f - cr, cy - moonR * 0.14f - cr, cx + moonR * 0.44f + cr, cy - moonR * 0.14f + cr))
    }
    val lunarPath = Path.combine(PathOperation.Difference, crescent, cutout)
    drawPath(lunarPath, Color(0xFFFFEAB0).copy(alpha = lineAlpha), style = Stroke(1.0.dp.toPx()))
}
