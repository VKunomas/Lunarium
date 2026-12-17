package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun DrawScope.drawArcanaEngravingB(index: Int, gold: Color, silver: Color, compact: Boolean) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val u = min(size.width, size.height) * 0.42f
    val main = arcanaStroke(compact); val thin = thinStroke(compact); val soft = gold.copy(alpha = 0.62f)
    when (index) {
        11 -> { // Justice: upright sword + balanced scales
            drawLine(gold, Offset(cx, cy - u * 0.78f), Offset(cx, cy + u * 0.72f), main.width, StrokeCap.Round)
            drawLine(gold, Offset(cx - u * 0.24f, cy + u * 0.36f), Offset(cx + u * 0.24f, cy + u * 0.36f), main.width, StrokeCap.Round)
            drawLine(silver, Offset(cx - u * 0.62f, cy - u * 0.28f), Offset(cx + u * 0.62f, cy - u * 0.28f), thin.width)
            drawScalePan(Offset(cx - u * 0.54f, cy - u * 0.28f), u * 0.22f, u * 0.36f, gold, thin)
            drawScalePan(Offset(cx + u * 0.54f, cy - u * 0.28f), u * 0.22f, u * 0.36f, gold, thin)
        }
        12 -> { // Hanged Man: Tau cross & inverted radiating halo
            drawLine(gold, Offset(cx - u * 0.66f, cy - u * 0.62f), Offset(cx + u * 0.66f, cy - u * 0.62f), main.width, StrokeCap.Round)
            drawLine(gold, Offset(cx, cy - u * 0.62f), Offset(cx, cy + u * 0.16f), main.width)
            val tri = Path().apply { moveTo(cx - u * 0.30f, cy - u * 0.14f); lineTo(cx + u * 0.30f, cy - u * 0.14f); lineTo(cx, cy + u * 0.34f); close() }
            drawPath(tri, soft, style = thin)
            drawSunRays(Offset(cx, cy + u * 0.46f), u * 0.16f, u * 0.15f, 10, LunariumColors.ScrubGold, thin)
        }
        13 -> { // Death: eclipsed dark moon over dawn horizon + mystic rose
            drawLine(soft, Offset(cx - u * 0.80f, cy + u * 0.36f), Offset(cx + u * 0.80f, cy + u * 0.36f), thin.width)
            drawSunRays(Offset(cx, cy + u * 0.36f), u * 0.22f, u * 0.24f, 9, gold, thin)
            drawCircle(Color(0xFF070912), u * 0.30f, Offset(cx, cy - u * 0.28f))
            drawCircle(silver, u * 0.30f, Offset(cx, cy - u * 0.28f), style = main)
            for (k in 0 until 5) {
                val a = -PI / 2.0 + k * 2.0 * PI / 5.0
                drawCircle(gold.copy(alpha = 0.72f), u * 0.08f, Offset(cx + cos(a).toFloat() * u * 0.14f, cy - u * 0.28f + sin(a).toFloat() * u * 0.14f), style = thin)
            }
        }
        14 -> { // Temperance: two chalices + flowing wave between them
            drawArc(gold, 0f, 180f, false, Offset(cx - u * 0.68f, cy - u * 0.56f), Size(u * 0.40f, u * 0.34f), style = main)
            drawLine(soft, Offset(cx - u * 0.48f, cy - u * 0.22f), Offset(cx - u * 0.48f, cy - u * 0.04f), thin.width)
            drawArc(gold, 0f, 180f, false, Offset(cx + u * 0.28f, cy + u * 0.26f), Size(u * 0.40f, u * 0.34f), style = main)
            drawLine(soft, Offset(cx + u * 0.48f, cy + u * 0.60f), Offset(cx + u * 0.48f, cy + u * 0.76f), thin.width)
            val stream = Path().apply {
                moveTo(cx - u * 0.32f, cy - u * 0.32f)
                cubicTo(cx + u * 0.18f, cy - u * 0.22f, cx - u * 0.18f, cy + u * 0.22f, cx + u * 0.34f, cy + u * 0.36f)
            }
            drawPath(stream, silver, style = main)
            drawRect(soft, Offset(cx - u * 0.16f, cy - u * 0.10f), Size(u * 0.32f, u * 0.32f), style = thin)
        }
        15 -> { // Devil: inverted pentagram, torch flame & loose open chains
            val pr = u * 0.42f; val pc = Offset(cx, cy - u * 0.14f)
            val pent = Path()
            for (k in 0..4) {
                val a = PI / 2.0 + ((k * 2) % 5) * 2.0 * PI / 5.0
                val px = pc.x + cos(a).toFloat() * pr; val py = pc.y + sin(a).toFloat() * pr
                if (k == 0) pent.moveTo(px, py) else pent.lineTo(px, py)
            }
            pent.close(); drawPath(pent, gold, style = main)
            drawCircle(soft, pr, pc, style = thin)
            drawArc(silver, 180f, 180f, false, Offset(cx - u * 0.56f, cy + u * 0.46f), Size(u * 0.34f, u * 0.24f), style = thin)
            drawArc(silver, 180f, 180f, false, Offset(cx + u * 0.22f, cy + u * 0.46f), Size(u * 0.34f, u * 0.24f), style = thin)
        }
        16 -> { // Tower: crenellated spire, lightning bolt, falling crown
            val spire = Path().apply {
                moveTo(cx - u * 0.28f, cy + u * 0.72f); lineTo(cx - u * 0.22f, cy - u * 0.32f)
                lineTo(cx + u * 0.22f, cy - u * 0.32f); lineTo(cx + u * 0.28f, cy + u * 0.72f)
            }
            drawPath(spire, soft, style = main)
            val bolt = Path().apply {
                moveTo(cx + u * 0.72f, cy - u * 0.74f); lineTo(cx + u * 0.08f, cy - u * 0.36f)
                lineTo(cx + u * 0.30f, cy - u * 0.22f); lineTo(cx - u * 0.24f, cy + u * 0.08f)
            }
            drawPath(bolt, LunariumColors.ScrubGold, style = main)
            drawArc(gold, 200f, 140f, false, Offset(cx - u * 0.52f, cy - u * 0.68f), Size(u * 0.34f, u * 0.22f), style = thin)
        }
        17 -> { // Star: 8-point octagram star, 7 satellite stars & waves
            val sc = Offset(cx, cy - u * 0.28f); val sr = u * 0.26f
            drawRect(gold, Offset(sc.x - sr, sc.y - sr), Size(sr * 2f, sr * 2f), style = thin)
            val rot = Path().apply {
                val d = sr * 1.38f
                moveTo(sc.x, sc.y - d); lineTo(sc.x + d, sc.y); lineTo(sc.x, sc.y + d); lineTo(sc.x - d, sc.y); close()
            }
            drawPath(rot, gold, style = thin)
            val sats = listOf(-0.62f to -0.58f, 0.62f to -0.58f, -0.70f to -0.14f, 0.70f to -0.14f, -0.42f to 0.14f, 0.42f to 0.14f, 0f to -0.72f)
            sats.forEach { (sx, sy) -> drawCircle(silver, u * 0.045f, Offset(cx + u * sx, cy + u * sy)) }
            for (row in 0..1) {
                val wy = cy + u * (0.48f + row * 0.18f)
                val wave = Path().apply {
                    moveTo(cx - u * 0.72f, wy); quadraticTo(cx - u * 0.36f, wy - u * 0.09f, cx, wy); quadraticTo(cx + u * 0.36f, wy + u * 0.09f, cx + u * 0.72f, wy)
                }
                drawPath(wave, silver.copy(alpha = 0.75f), style = thin)
            }
        }
        18 -> { // Moon: crescent moon, twin towers, winding path & pool
            drawCrescentGlyph(Offset(cx, cy - u * 0.46f), u * 0.26f, u * 0.13f, gold, main)
            drawRect(soft, Offset(cx - u * 0.72f, cy - u * 0.06f), Size(u * 0.24f, u * 0.54f), style = thin)
            drawRect(soft, Offset(cx + u * 0.48f, cy - u * 0.06f), Size(u * 0.24f, u * 0.54f), style = thin)
            val path = Path().apply {
                moveTo(cx, cy + u * 0.02f); cubicTo(cx - u * 0.22f, cy + u * 0.24f, cx + u * 0.22f, cy + u * 0.42f, cx, cy + u * 0.66f)
            }
            drawPath(path, gold, style = main)
            drawOval(silver.copy(alpha = 0.7f), Offset(cx - u * 0.44f, cy + u * 0.58f), Size(u * 0.88f, u * 0.20f), style = thin)
        }
        19 -> { // Sun: 16-ray solar disk & garden wall horizon
            drawSunRays(Offset(cx, cy - u * 0.18f), u * 0.30f, u * 0.28f, 16, gold, main)
            drawCircle(soft, u * 0.16f, Offset(cx, cy - u * 0.18f), style = thin)
            drawLine(soft, Offset(cx - u * 0.76f, cy + u * 0.50f), Offset(cx + u * 0.76f, cy + u * 0.50f), main.width)
            for (dx in listOf(-0.44f, 0f, 0.44f)) {
                drawCircle(gold.copy(alpha = 0.8f), u * 0.09f, Offset(cx + u * dx, cy + u * 0.64f), style = thin)
            }
        }
        20 -> { // Judgement: celestial trumpet, twin wing arcs & rising rays
            val horn = Path().apply {
                moveTo(cx, cy - u * 0.74f); lineTo(cx - u * 0.24f, cy - u * 0.10f); lineTo(cx + u * 0.24f, cy - u * 0.10f); close()
            }
            drawPath(horn, gold, style = main)
            drawArc(silver, 180f, 120f, false, Offset(cx - u * 0.74f, cy - u * 0.52f), Size(u * 0.56f, u * 0.44f), style = thin)
            drawArc(silver, 240f, 120f, false, Offset(cx + u * 0.18f, cy - u * 0.52f), Size(u * 0.56f, u * 0.44f), style = thin)
            for (dx in listOf(-0.36f, 0f, 0.36f)) {
                drawLine(soft, Offset(cx + u * dx * 0.4f, cy - u * 0.02f), Offset(cx + u * dx, cy + u * 0.58f), thin.width)
            }
            drawLine(gold, Offset(cx - u * 0.66f, cy + u * 0.68f), Offset(cx + u * 0.66f, cy + u * 0.68f), thin.width)
        }
        else -> { // 21 World: oval laurel wreath + 4 corner elemental glyphs
            drawOval(gold, Offset(cx - u * 0.42f, cy - u * 0.60f), Size(u * 0.84f, u * 1.20f), style = main)
            drawOval(soft, Offset(cx - u * 0.32f, cy - u * 0.48f), Size(u * 0.64f, u * 0.96f), style = thin)
            drawLine(silver, Offset(cx - u * 0.12f, cy + u * 0.28f), Offset(cx + u * 0.14f, cy - u * 0.26f), main.width, StrokeCap.Round)
            for (c in listOf(Offset(cx - u * 0.64f, cy - u * 0.58f), Offset(cx + u * 0.64f, cy - u * 0.58f), Offset(cx - u * 0.64f, cy + u * 0.58f), Offset(cx + u * 0.64f, cy + u * 0.58f))) {
                drawCircle(gold.copy(alpha = 0.78f), u * 0.09f, c, style = thin)
            }
        }
    }
}

private fun DrawScope.drawScalePan(pivot: Offset, panW: Float, drop: Float, color: Color, stroke: Stroke) {
    drawLine(color, pivot, Offset(pivot.x - panW * 0.6f, pivot.y + drop), stroke.width)
    drawLine(color, pivot, Offset(pivot.x + panW * 0.6f, pivot.y + drop), stroke.width)
    drawArc(color, 0f, 180f, false, Offset(pivot.x - panW * 0.65f, pivot.y + drop - panW * 0.25f), Size(panW * 1.3f, panW * 0.5f), style = stroke)
}
