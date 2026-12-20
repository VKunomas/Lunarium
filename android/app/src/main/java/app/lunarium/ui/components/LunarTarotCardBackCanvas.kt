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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal const val TAROT_CARD_BACK_GOLD_HEX: Long = 0xFFF9DD96L
internal const val TAROT_CARD_BACK_OUTER_BORDER_BASE_ALPHA: Float = 0.84f
private val CardBackTopBg = Color(0xFF21150F)
private val CardBackMidBg = Color(0xFF3A271C)
private val CardBackGold = Color(TAROT_CARD_BACK_GOLD_HEX)

// Lift fine antique-gold filigree brilliance (~8% purer gold) while anchoring dark navy to rich espresso.
private val CardBackGoldColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            1.30f, 0f, 0f, 0f, 12f,
            0f, 1.24f, 0f, 0f, 2f,
            0f, 0f, 0.94f, 0f, -9f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/**
 * Lunar Tarot card back displaying the gilded `tarot/card_back.webp` artwork enhanced with
 * a warm-gold ColorMatrix, crisp gold filigree frame/ticks, and golden hold-charge glow.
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
                colorFilter = CardBackGoldColorFilter,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val minDim = min(w, h)
                val glowAlpha = (0.10f + breathAlpha * 0.16f + p * 0.42f).coerceIn(0f, 0.78f)
                val glowR = minDim * (0.54f + p * 0.32f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFEAB0).copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = glowR,
                    ),
                    radius = glowR,
                    center = Offset(w * 0.5f, h * 0.5f),
                )
                val inset = if (compact) 3.dp.toPx() else 5.dp.toPx()
                val radius = (if (compact) 8f else 14f).dp.toPx()
                val borderAlpha = (TAROT_CARD_BACK_OUTER_BORDER_BASE_ALPHA + p * 0.16f).coerceIn(0f, 1f)
                drawRoundRect(
                    color = CardBackGold.copy(alpha = borderAlpha),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = (if (compact) 1.0f else 1.35f).dp.toPx()),
                )
                val innerInset = inset + (if (compact) 3.5f else 6f).dp.toPx()
                val innerRadius = (radius - (if (compact) 3f else 5f).dp.toPx()).coerceAtLeast(2f)
                drawRoundRect(
                    color = CardBackGold.copy(alpha = (0.54f + p * 0.30f).coerceIn(0f, 0.90f)),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(w - innerInset * 2f, h - innerInset * 2f),
                    cornerRadius = CornerRadius(innerRadius, innerRadius),
                    style = Stroke(width = (if (compact) 0.65f else 0.85f).dp.toPx()),
                )
                drawTarotCornerTicks(
                    inset = innerInset,
                    tickLen = (if (compact) 7f else 13f).dp.toPx(),
                    color = Color(0xFFFFEEBA).copy(alpha = (0.88f + p * 0.12f).coerceIn(0f, 1f)),
                    strokeWidth = (if (compact) 1.0f else 1.3f).dp.toPx(),
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawProceduralCardBack(p, breathAlpha, compact)
            }
        }
    }
}

internal fun DrawScope.drawTarotCornerTicks(inset: Float, tickLen: Float, color: Color, strokeWidth: Float) {
    val r = size.width - inset
    val b = size.height - inset
    drawLine(color, Offset(inset, inset + tickLen), Offset(inset, inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(inset, inset), Offset(inset + tickLen, inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(r - tickLen, inset), Offset(r, inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(r, inset), Offset(r, inset + tickLen), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(inset, b - tickLen), Offset(inset, b), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(inset, b), Offset(inset + tickLen, b), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(r - tickLen, b), Offset(r, b), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(r, b - tickLen), Offset(r, b), strokeWidth, StrokeCap.Round)
}

private fun DrawScope.drawProceduralCardBack(p: Float, breathAlpha: Float, compact: Boolean) {
    val w = size.width; val h = size.height
    if (w <= 2f || h <= 2f) return
    val cx = w * 0.5f; val cy = h * 0.5f; val minDim = min(w, h)
    val gold = CardBackGold
    drawRect(Brush.verticalGradient(listOf(CardBackTopBg, CardBackMidBg, CardBackTopBg)))

    val lineAlpha = (0.76f + breathAlpha * 0.22f + p * 0.22f).coerceIn(0f, 1f)
    val outerColor = gold.copy(alpha = lineAlpha)
    val innerColor = gold.copy(alpha = (lineAlpha * 0.84f).coerceIn(0f, 0.95f))
    val insetOuter = if (compact) 4.dp.toPx() else 7.dp.toPx()
    val outerR = (if (compact) 8f else 14f).dp.toPx()
    drawRoundRect(
        color = outerColor,
        topLeft = Offset(insetOuter, insetOuter),
        size = Size(w - insetOuter * 2f, h - insetOuter * 2f),
        cornerRadius = CornerRadius(outerR, outerR),
        style = Stroke(width = (if (compact) 1.0f else 1.3f).dp.toPx()),
    )
    drawTarotCornerTicks(
        inset = insetOuter + (if (compact) 3.5f else 5.5f).dp.toPx(),
        tickLen = (if (compact) 7f else 12f).dp.toPx(),
        color = Color(0xFFFFF0C2).copy(alpha = lineAlpha),
        strokeWidth = (if (compact) 0.95f else 1.25f).dp.toPx(),
    )

    val ringR = minDim * (if (compact) 0.29f else 0.26f)
    drawCircle(innerColor, ringR, Offset(cx, cy), style = Stroke(1.05.dp.toPx()))
    val sq = ringR * 0.82f
    val octStroke = Stroke((if (compact) 0.95f else 1.2f).dp.toPx(), join = StrokeJoin.Miter)
    drawRect(outerColor, Offset(cx - sq, cy - sq), Size(sq * 2f, sq * 2f), style = octStroke)
    rotate(45f, Offset(cx, cy)) {
        drawRect(outerColor, Offset(cx - sq, cy - sq), Size(sq * 2f, sq * 2f), style = octStroke)
    }

    val rayCount = if (compact) 12 else 16
    for (i in 0 until rayCount) {
        val a = (2.0 * PI * i) / rayCount
        val rEnd = if (i % 2 == 0) ringR * 0.70f else ringR * 0.57f
        drawLine(
            innerColor.copy(alpha = (lineAlpha * 0.88f).coerceIn(0f, 0.96f)),
            Offset(cx + cos(a).toFloat() * ringR * 0.44f, cy + sin(a).toFloat() * ringR * 0.44f),
            Offset(cx + cos(a).toFloat() * rEnd, cy + sin(a).toFloat() * rEnd),
            0.9.dp.toPx(),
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
    drawPath(lunarPath, Color(0xFFFFF2C8).copy(alpha = lineAlpha), style = Stroke(1.25.dp.toPx()))
}
