package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val EngravingBgTop = Color(0xFF21150F)
private val EngravingBgMid = Color(0xFF3A271C)
private val BrightTarotGold = Color(0xFFF2D590)

/**
 * Router composable rendering gilded Major Arcana WebP artwork (0..21) with 180° turned rotation,
 * Roman numeral pill, warm espresso-brown harmony glaze, and bright gold hairline border.
 */
@Composable
fun LunarTarotArcanaArt(
    arcanaIndex: Int,
    romanNumeral: String,
    modifier: Modifier = Modifier,
    isTurned: Boolean = false,
    accentGold: Color = BrightTarotGold,
    compact: Boolean = false,
) {
    val idx = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT); val silver = LunariumColors.AccentSilver
    val art = rememberTarotArtwork(LunarTarotArtworkCache.majorAssetPath(idx), if (compact) 220 else 440)
    val gold = if (accentGold == LunariumColors.AccentGold) BrightTarotGold else accentGold
    Box(modifier = modifier.background(Brush.verticalGradient(listOf(EngravingBgTop, EngravingBgMid, EngravingBgTop)))) {
        if (art != null) {
            Image(
                bitmap = art, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = if (isTurned) 180f else 0f },
            )
            // Warm espresso glaze harmonizing artwork with My Moon leather cards.
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0x284A2D19), Color(0x165C3A20), Color(0x2E362013))),
                ),
            )
            if (isTurned) Box(modifier = Modifier.fillMaxSize().background(Color(0x302A1910)))
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = if (compact) 2.5.dp.toPx() else 4.dp.toPx()
                val corner = (if (compact) 7f else 12f).dp.toPx()
                drawRoundRect(
                    color = gold.copy(alpha = 0.82f), topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2f, size.height - pad * 2f), cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = (if (compact) 0.95f else 1.3f).dp.toPx()),
                )
                drawTarotCornerTicks(
                    inset = pad + (if (compact) 2.5f else 4f).dp.toPx(),
                    tickLen = (if (compact) 6f else 10f).dp.toPx(),
                    color = Color(0xFFFFEAB0).copy(alpha = 0.88f),
                    strokeWidth = (if (compact) 0.9f else 1.2f).dp.toPx(),
                )
            }
            Box(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (compact) 4.dp else 8.dp)
                    .clip(RoundedCornerShape(999.dp)).background(Color(0xD424160F))
                    .border(0.85.dp, gold.copy(alpha = 0.80f), RoundedCornerShape(999.dp))
                    .padding(horizontal = if (compact) 6.dp else 9.dp, vertical = if (compact) 1.5.dp else 2.5.dp),
            ) {
                Text(
                    text = romanNumeral, color = Color(0xFFFFEAB0),
                    fontSize = if (compact) 8.5.sp else 10.5.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (compact) 0.8.sp else 1.4.sp,
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val outerPad = if (compact) 3.5.dp.toPx() else 6.dp.toPx()
                val corner = (if (compact) 7f else 13f).dp.toPx()
                drawRoundRect(
                    color = gold.copy(alpha = 0.84f), topLeft = Offset(outerPad, outerPad),
                    size = Size(w - outerPad * 2f, h - outerPad * 2f), cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = (if (compact) 0.95f else 1.25f).dp.toPx()),
                )
                drawTarotCornerTicks(
                    inset = outerPad + (if (compact) 3f else 4.5f).dp.toPx(),
                    tickLen = (if (compact) 6f else 10f).dp.toPx(),
                    color = Color(0xFFFFEAB0).copy(alpha = 0.88f),
                    strokeWidth = (if (compact) 0.9f else 1.2f).dp.toPx(),
                )
            }
            Text(
                text = romanNumeral, color = Color(0xFFFFEAB0),
                fontSize = if (compact) 9.sp else 11.5.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = if (compact) 1.sp else 1.8.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (compact) 6.dp else 11.dp),
            )
            Canvas(
                modifier = Modifier.fillMaxSize().padding(
                    top = if (compact) 18.dp else 28.dp, bottom = if (compact) 10.dp else 16.dp,
                    start = if (compact) 10.dp else 16.dp, end = if (compact) 10.dp else 16.dp,
                ).graphicsLayer { rotationZ = if (isTurned) 180f else 0f },
            ) {
                if (size.minDimension <= 4f) return@Canvas
                if (idx <= 10) drawArcanaEngravingA(idx, gold, silver, compact) else drawArcanaEngravingB(idx, gold, silver, compact)
            }
        }
    }
}

internal fun DrawScope.arcanaStroke(compact: Boolean): Stroke =
    Stroke(width = (if (compact) 1.2f else 1.6f).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.thinStroke(compact: Boolean): Stroke =
    Stroke(width = (if (compact) 0.85f else 1.1f).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.drawSunRays(center: Offset, r: Float, rayLen: Float, count: Int, color: Color, stroke: Stroke) {
    drawCircle(color, r, center, style = stroke)
    for (i in 0 until count) {
        val a = (2.0 * PI * i) / count
        val rOut = if (i % 2 == 0) r + rayLen else r + rayLen * 0.58f
        drawLine(color, Offset(center.x + cos(a).toFloat() * (r + 2f), center.y + sin(a).toFloat() * (r + 2f)), Offset(center.x + cos(a).toFloat() * rOut, center.y + sin(a).toFloat() * rOut), stroke.width, StrokeCap.Round)
    }
}

internal fun DrawScope.drawLemniscate(center: Offset, rx: Float, ry: Float, color: Color, stroke: Stroke) {
    val p = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(center.x - rx * 0.55f, center.y - ry, center.x - rx, center.y - ry, center.x - rx, center.y)
        cubicTo(center.x - rx, center.y + ry, center.x - rx * 0.55f, center.y + ry, center.x, center.y)
        cubicTo(center.x + rx * 0.55f, center.y - ry, center.x + rx, center.y - ry, center.x + rx, center.y)
        cubicTo(center.x + rx, center.y + ry, center.x + rx * 0.55f, center.y + ry, center.x, center.y)
    }
    drawPath(p, color, style = stroke)
}

internal fun DrawScope.drawCrescentGlyph(center: Offset, r: Float, shiftX: Float, color: Color, stroke: Stroke) {
    val base = Path().apply { addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r)) }
    val cut = Path().apply { addOval(Rect(center.x + shiftX - r * 0.85f, center.y - r * 0.88f, center.x + shiftX + r * 0.85f, center.y + r * 0.82f)) }
    drawPath(Path.combine(PathOperation.Difference, base, cut), color, style = stroke)
}

internal fun DrawScope.drawHexagram(center: Offset, r: Float, color: Color, stroke: Stroke) {
    val up = Path(); val down = Path()
    for (i in 0..2) {
        val a1 = -PI / 2.0 + i * 2.0 * PI / 3.0
        val a2 = PI / 2.0 + i * 2.0 * PI / 3.0
        val x1 = center.x + cos(a1).toFloat() * r; val y1 = center.y + sin(a1).toFloat() * r
        val x2 = center.x + cos(a2).toFloat() * r; val y2 = center.y + sin(a2).toFloat() * r
        if (i == 0) { up.moveTo(x1, y1); down.moveTo(x2, y2) } else { up.lineTo(x1, y1); down.lineTo(x2, y2) }
    }
    up.close(); down.close()
    drawPath(up, color, style = stroke); drawPath(down, color, style = stroke)
}

private fun DrawScope.drawArcanaEngravingA(index: Int, gold: Color, silver: Color, compact: Boolean) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val u = min(size.width, size.height) * 0.42f
    val main = arcanaStroke(compact); val thin = thinStroke(compact); val soft = gold.copy(alpha = 0.80f)
    when (index) {
        0 -> { // Fool: cliff edge, rising sun, pilgrim staff & bloom
            drawSunRays(Offset(cx + u * 0.58f, cy - u * 0.58f), u * 0.16f, u * 0.14f, 10, gold, thin)
            val cliff = Path().apply { moveTo(cx - u * 0.85f, cy + u * 0.78f); lineTo(cx - u * 0.18f, cy + u * 0.28f); lineTo(cx + u * 0.15f, cy + u * 0.78f) }
            drawPath(cliff, silver.copy(alpha = 0.75f), style = main)
            drawLine(gold, Offset(cx - u * 0.48f, cy + u * 0.28f), Offset(cx + u * 0.25f, cy - u * 0.56f), main.width, StrokeCap.Round)
            drawCircle(gold, u * 0.14f, Offset(cx - u * 0.26f, cy - u * 0.18f), style = thin)
        }
        1 -> { // Magician: infinity above, altar below, 4 elemental glyphs
            drawLemniscate(Offset(cx, cy - u * 0.56f), u * 0.44f, u * 0.18f, gold, main)
            drawLine(gold, Offset(cx - u * 0.76f, cy + u * 0.24f), Offset(cx + u * 0.76f, cy + u * 0.24f), main.width)
            drawLine(soft, Offset(cx - u * 0.56f, cy + u * 0.24f), Offset(cx - u * 0.56f, cy + u * 0.72f), thin.width)
            drawLine(soft, Offset(cx + u * 0.56f, cy + u * 0.24f), Offset(cx + u * 0.56f, cy + u * 0.72f), thin.width)
            drawLine(gold, Offset(cx - u * 0.52f, cy + u * 0.12f), Offset(cx - u * 0.52f, cy - u * 0.22f), thin.width) // wand
            drawArc(silver, 0f, 180f, false, Offset(cx - u * 0.26f, cy - u * 0.14f), Size(u * 0.22f, u * 0.22f), style = thin) // cup
            drawLine(silver, Offset(cx + u * 0.18f, cy + u * 0.12f), Offset(cx + u * 0.18f, cy - u * 0.22f), thin.width) // sword
            drawCircle(gold, u * 0.11f, Offset(cx + u * 0.52f, cy - u * 0.02f), style = thin) // pentacle
        }
        2 -> { // High Priestess: twin pillars B & J, veil & crescent moon
            drawRect(soft, Offset(cx - u * 0.68f, cy - u * 0.62f), Size(u * 0.22f, u * 1.24f), style = main)
            drawRect(gold, Offset(cx + u * 0.46f, cy - u * 0.62f), Size(u * 0.22f, u * 1.24f), style = main)
            drawArc(silver.copy(alpha = 0.7f), 15f, 150f, false, Offset(cx - u * 0.44f, cy - u * 0.56f), Size(u * 0.88f, u * 0.60f), style = thin)
            drawCircle(gold, u * 0.18f, Offset(cx, cy - u * 0.48f), style = thin)
            drawCrescentGlyph(Offset(cx, cy + u * 0.46f), u * 0.26f, u * 0.14f, gold, main)
        }
        3 -> { // Empress: Venus glyph, star crown, wheat stalks
            drawCircle(gold, u * 0.28f, Offset(cx, cy - u * 0.12f), style = main)
            drawLine(gold, Offset(cx, cy + u * 0.16f), Offset(cx, cy + u * 0.62f), main.width)
            drawLine(gold, Offset(cx - u * 0.24f, cy + u * 0.40f), Offset(cx + u * 0.24f, cy + u * 0.40f), main.width)
            drawArc(soft, 200f, 140f, false, Offset(cx - u * 0.48f, cy - u * 0.72f), Size(u * 0.96f, u * 0.45f), style = thin)
            for (dx in listOf(-0.56f, 0.56f)) drawLine(silver.copy(alpha = 0.65f), Offset(cx + u * dx, cy + u * 0.68f), Offset(cx + u * dx * 0.82f, cy + u * 0.18f), thin.width)
        }
        4 -> { // Emperor: throne, ram horns, orb & scepter
            val throne = Path().apply { moveTo(cx - u * 0.58f, cy + u * 0.68f); lineTo(cx - u * 0.58f, cy - u * 0.34f); lineTo(cx + u * 0.58f, cy - u * 0.34f); lineTo(cx + u * 0.58f, cy + u * 0.68f) }
            drawPath(throne, soft, style = main)
            drawArc(gold, 140f, 220f, false, Offset(cx - u * 0.46f, cy - u * 0.72f), Size(u * 0.42f, u * 0.42f), style = main)
            drawArc(gold, 180f, 220f, false, Offset(cx + u * 0.04f, cy - u * 0.72f), Size(u * 0.42f, u * 0.42f), style = main)
            drawCircle(gold, u * 0.22f, Offset(cx, cy + u * 0.18f), style = main)
            drawLine(gold, Offset(cx, cy - u * 0.04f), Offset(cx, cy - u * 0.24f), thin.width)
        }
        5 -> { // Hierophant: triple crown & crossed keys
            for (i in 0..2) {
                val y = cy - u * (0.66f - i * 0.18f); val hw = u * (0.24f + i * 0.11f)
                drawLine(gold, Offset(cx - hw, y), Offset(cx + hw, y), main.width, StrokeCap.Round)
            }
            drawLine(gold, Offset(cx, cy - u * 0.80f), Offset(cx, cy - u * 0.22f), thin.width)
            drawLine(gold, Offset(cx - u * 0.42f, cy + u * 0.58f), Offset(cx + u * 0.42f, cy - u * 0.08f), main.width)
            drawLine(silver, Offset(cx + u * 0.42f, cy + u * 0.58f), Offset(cx - u * 0.42f, cy - u * 0.08f), main.width)
            drawCircle(gold, u * 0.13f, Offset(cx - u * 0.46f, cy + u * 0.62f), style = thin)
            drawCircle(silver, u * 0.13f, Offset(cx + u * 0.46f, cy + u * 0.62f), style = thin)
        }
        6 -> { // Lovers: radiant sun, twin stars, paired chalices
            drawSunRays(Offset(cx, cy - u * 0.50f), u * 0.22f, u * 0.16f, 12, gold, thin)
            drawCircle(silver, u * 0.18f, Offset(cx - u * 0.42f, cy + u * 0.36f), style = main)
            drawCircle(gold, u * 0.18f, Offset(cx + u * 0.42f, cy + u * 0.36f), style = main)
            drawArc(soft, 190f, 160f, false, Offset(cx - u * 0.42f, cy + u * 0.06f), Size(u * 0.84f, u * 0.36f), style = thin)
        }
        7 -> { // Chariot: starry canopy, spoked wheel, crescents
            val canopy = Path().apply { moveTo(cx - u * 0.64f, cy - u * 0.22f); lineTo(cx - u * 0.64f, cy - u * 0.66f); lineTo(cx + u * 0.64f, cy - u * 0.66f); lineTo(cx + u * 0.64f, cy - u * 0.22f) }
            drawPath(canopy, soft, style = thin)
            val wc = Offset(cx, cy + u * 0.24f); val wr = u * 0.38f
            drawCircle(gold, wr, wc, style = main)
            for (k in 0..3) { val a = k * PI / 4.0; drawLine(soft, Offset(wc.x - cos(a).toFloat() * wr, wc.y - sin(a).toFloat() * wr), Offset(wc.x + cos(a).toFloat() * wr, wc.y + sin(a).toFloat() * wr), thin.width) }
            drawCrescentGlyph(Offset(cx - u * 0.54f, cy + u * 0.52f), u * 0.15f, u * 0.08f, silver, thin)
            drawCrescentGlyph(Offset(cx + u * 0.54f, cy + u * 0.52f), u * 0.15f, -u * 0.08f, gold, thin)
        }
        8 -> { // Strength: lemniscate above, solar lion ring & clasp
            drawLemniscate(Offset(cx, cy - u * 0.56f), u * 0.42f, u * 0.16f, gold, main)
            drawSunRays(Offset(cx, cy + u * 0.20f), u * 0.32f, u * 0.16f, 12, gold, main)
            drawCircle(silver.copy(alpha = 0.7f), u * 0.16f, Offset(cx, cy + u * 0.20f), style = thin)
        }
        9 -> { // Hermit: mountain peak, staff, lantern with 6-point hexagram
            val peak = Path().apply { moveTo(cx - u * 0.82f, cy + u * 0.72f); lineTo(cx - u * 0.06f, cy - u * 0.12f); lineTo(cx + u * 0.78f, cy + u * 0.72f) }
            drawPath(peak, soft, style = main)
            drawLine(gold, Offset(cx - u * 0.44f, cy + u * 0.70f), Offset(cx - u * 0.44f, cy - u * 0.56f), main.width)
            val lc = Offset(cx + u * 0.26f, cy - u * 0.28f)
            drawRect(gold, Offset(lc.x - u * 0.22f, lc.y - u * 0.26f), Size(u * 0.44f, u * 0.52f), style = thin)
            drawHexagram(lc, u * 0.16f, gold, thin)
        }
        else -> { // 10 Wheel of Fortune: 8-spoke wheel + cardinal rim rings
            val wc = Offset(cx, cy); val wr = u * 0.62f
            drawCircle(gold, wr, wc, style = main); drawCircle(soft, wr * 0.44f, wc, style = thin)
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                drawLine(gold.copy(alpha = 0.8f), Offset(wc.x + cos(a).toFloat() * wr * 0.20f, wc.y + sin(a).toFloat() * wr * 0.20f), Offset(wc.x + cos(a).toFloat() * wr, wc.y + sin(a).toFloat() * wr), thin.width)
            }
            for (c in listOf(Offset(cx - u * 0.68f, cy - u * 0.68f), Offset(cx + u * 0.68f, cy - u * 0.68f), Offset(cx - u * 0.68f, cy + u * 0.68f), Offset(cx + u * 0.68f, cy + u * 0.68f))) {
                drawCircle(silver.copy(alpha = 0.55f), u * 0.10f, c, style = thin)
            }
        }
    }
}
