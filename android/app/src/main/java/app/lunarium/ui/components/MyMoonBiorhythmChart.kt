package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.BiorhythmSnapshot
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonTextPalette
import kotlin.math.abs
import kotlin.math.roundToInt

private val INTELLECTUAL_BLUE = Color(0xFF8AB8FF)

private data class BioChartPlot(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val midY: Float,
)

/**
 * Double-height 15-day classic (-100%..+100%) 23/28/33-day biorhythm chart with 0% critical axis & zero-crossing dots.
 */
@Composable
fun MyMoonBiorhythmChart(
    snapshot: BiorhythmSnapshot,
    copy: MyMoonK10Copy,
    modifier: Modifier = Modifier,
    lang: AppLanguage = if (copy.physicalLabel.any { it in '\u0400'..'\u04FF' }) AppLanguage.RU else AppLanguage.EN,
) {
    val isRu = lang == AppLanguage.RU
    val textMeasurer = rememberTextMeasurer()
    val classic = remember(snapshot) { BiorhythmClassicAnalyzer.analyze(snapshot) }
    val todayLabel = MyMoonK10gCopy.biorhythmTodayLabel(lang)
    val leftTick = if (isRu) "-7д" else "-7d"
    val rightTick = if (isRu) "+7д" else "+7d"
    val palette = LocalMyMoonTextPalette.current
    val dotFillColor = palette.elevatedCardSurface.copy(alpha = 1f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            color = palette.insetSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.6.dp, palette.innerBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(232.dp).padding(horizontal = 10.dp, vertical = 10.dp)) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val plot = BioChartPlot(
                    left = 40.dp.toPx(),
                    right = size.width - 6.dp.toPx(),
                    top = 24.dp.toPx(),
                    bottom = size.height - 20.dp.toPx(),
                    midY = (24.dp.toPx() + size.height - 20.dp.toPx()) * 0.5f,
                )
                if (plot.right <= plot.left || plot.bottom <= plot.top) return@Canvas
                val midX = (plot.left + plot.right) * 0.5f

                drawChartGridAndAxes(plot, midX, todayLabel, leftTick, rightTick, textMeasurer, palette)

                val curves = listOf(
                    snapshot.intellectualCurve to INTELLECTUAL_BLUE,
                    snapshot.emotionalCurve to LunariumColors.AccentSilver,
                    snapshot.physicalCurve to LunariumColors.AccentGold,
                )
                val curvePoints = curves.map { (curve, col) -> buildCurvePoints(curve, plot) to col }

                curvePoints.forEach { (pts, col) -> drawWaveFillAndStroke(pts, plot, col) }
                curves.zip(curvePoints).forEach { (curvePair, ptsPair) ->
                    drawZeroCrossingDots(curvePair.first, ptsPair.first, plot, ptsPair.second, dotFillColor)
                }

                val placedLabels = mutableListOf<Rect>()
                val todayLayout = textMeasurer.measure(todayLabel, TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold))
                placedLabels.add(
                    Rect(
                        midX - todayLayout.size.width * 0.5f - 8.dp.toPx(), 0f,
                        midX + todayLayout.size.width * 0.5f + 8.dp.toPx(), todayLayout.size.height + 6.dp.toPx(),
                    ),
                )
                curves.zip(curvePoints).forEach { (curvePair, ptsPair) ->
                    drawPeakLowCallouts(curvePair.first, ptsPair.first, ptsPair.second, dotFillColor, plot, textMeasurer, placedLabels)
                }
                curvePoints.forEach { (pts, col) -> drawTodayGlowNode(pts, col, palette.primary) }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BiorhythmStatPill(copy.physicalLabel, (snapshot.physical * 100f).roundToInt(), classic.physical.rising, classic.physical.isCritical, LunariumColors.AccentGold, Modifier.weight(1f))
            BiorhythmStatPill(copy.emotionalLabel, (snapshot.emotional * 100f).roundToInt(), classic.emotional.rising, classic.emotional.isCritical, LunariumColors.AccentSilver, Modifier.weight(1f))
            BiorhythmStatPill(copy.intellectualLabel, (snapshot.intellectual * 100f).roundToInt(), classic.intellectual.rising, classic.intellectual.isCritical, INTELLECTUAL_BLUE, Modifier.weight(1f))
        }
    }
}

private fun DrawScope.drawChartGridAndAxes(
    plot: BioChartPlot,
    midX: Float,
    todayLabel: String,
    leftTick: String,
    rightTick: String,
    textMeasurer: TextMeasurer,
    palette: MyMoonTextPalette,
) {
    val zeroDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
    drawLine(palette.divider.copy(alpha = 0.35f), Offset(plot.left, plot.top), Offset(plot.right, plot.top), 0.6.dp.toPx())
    drawLine(palette.secondary.copy(alpha = 0.52f), Offset(plot.left, plot.midY), Offset(plot.right, plot.midY), 1.15.dp.toPx(), pathEffect = zeroDash)
    drawLine(palette.divider.copy(alpha = 0.35f), Offset(plot.left, plot.bottom), Offset(plot.right, plot.bottom), 0.6.dp.toPx())

    val glowLine = Brush.verticalGradient(listOf(Color.Transparent, LunariumColors.AccentGold.copy(alpha = 0.68f), Color.Transparent), plot.top - 4.dp.toPx(), plot.bottom + 4.dp.toPx())
    drawLine(glowLine, Offset(midX, plot.top - 4.dp.toPx()), Offset(midX, plot.bottom + 4.dp.toPx()), 2.4.dp.toPx())
    drawLine(LunariumColors.AccentGold.copy(alpha = 0.72f), Offset(midX, plot.top - 2.dp.toPx()), Offset(midX, plot.bottom + 2.dp.toPx()), 1.dp.toPx())

    val axisStyle = TextStyle(color = palette.muted.copy(alpha = 0.88f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    val zeroStyle = TextStyle(color = palette.secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    listOf("+100%" to (plot.top to axisStyle), "0%" to (plot.midY to zeroStyle), "-100%" to (plot.bottom to axisStyle)).forEach { (txt, meta) ->
        val res = textMeasurer.measure(txt, meta.second)
        val y = (meta.first - res.size.height * 0.5f).coerceIn(0f, size.height - res.size.height)
        drawText(res, topLeft = Offset((plot.left - res.size.width - 5.dp.toPx()).coerceAtLeast(0f), y))
    }

    val todayRes = textMeasurer.measure(todayLabel, TextStyle(color = LunariumColors.AccentGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold))
    val pillW = todayRes.size.width + 12.dp.toPx()
    val pillH = todayRes.size.height + 4.dp.toPx()
    val pillX = (midX - pillW * 0.5f).coerceIn(plot.left, (size.width - pillW).coerceAtLeast(plot.left))
    drawRoundRect(LunariumColors.AccentGold.copy(alpha = 0.14f), Offset(pillX, 0f), Size(pillW, pillH), CornerRadius(pillH * 0.5f, pillH * 0.5f))
    drawText(todayRes, topLeft = Offset(pillX + 6.dp.toPx(), 2.dp.toPx()))

    val tickStyle = TextStyle(color = palette.muted.copy(alpha = 0.78f), fontSize = 10.5.sp, fontFeatureSettings = "tnum")
    val leftRes = textMeasurer.measure(leftTick, tickStyle)
    val rightRes = textMeasurer.measure(rightTick, tickStyle)
    val tickY = (size.height - leftRes.size.height).coerceAtLeast(plot.bottom + 4.dp.toPx())
    drawText(leftRes, topLeft = Offset(plot.left, tickY))
    drawText(rightRes, topLeft = Offset(plot.right - rightRes.size.width, tickY))
}

private fun buildCurvePoints(curve: List<Float>, plot: BioChartPlot): List<Offset> {
    if (curve.size < 2) return emptyList()
    val amp = (plot.bottom - plot.top) * 0.5f
    val width = plot.right - plot.left
    val lastIdx = curve.lastIndex
    return List(curve.size) { i ->
        val x = plot.left + (i.toFloat() / lastIdx.toFloat()) * width
        val y = plot.midY - curve[i].coerceIn(-1f, 1f) * amp
        Offset(x, y)
    }
}

private fun DrawScope.drawWaveFillAndStroke(points: List<Offset>, plot: BioChartPlot, color: Color) {
    if (points.size < 2) return
    val strokePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.lastIndex) {
            val p0 = points[(i - 1).coerceAtLeast(0)]
            val p1 = points[i]
            val p2 = points[i + 1]
            val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
            cubicTo(p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f, p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f, p2.x, p2.y)
        }
    }
    val fillPath = Path().apply {
        addPath(strokePath)
        lineTo(points.last().x, plot.midY)
        lineTo(points.first().x, plot.midY)
        close()
    }
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.14f), color.copy(alpha = 0.02f), color.copy(alpha = 0.11f)), startY = plot.top, endY = plot.bottom),
    )
    drawPath(path = strokePath, color = color.copy(alpha = 0.92f), style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawZeroCrossingDots(curve: List<Float>, points: List<Offset>, plot: BioChartPlot, color: Color, dotFillColor: Color) {
    if (curve.size < 2 || points.size != curve.size) return
    for (i in 0 until curve.lastIndex) {
        val v0 = curve[i]
        val v1 = curve[i + 1]
        val crosses = (v0 <= 0f && v1 > 0f) || (v0 >= 0f && v1 < 0f) || abs(v0) < 0.06f
        if (!crosses) continue
        val denom = (v0 - v1)
        val frac = if (abs(v0) < 0.06f || abs(denom) < 1e-4f) 0f else (v0 / denom).coerceIn(0f, 1f)
        val zx = points[i].x + (points[i + 1].x - points[i].x) * frac
        val pt = Offset(zx, plot.midY)
        drawCircle(color = dotFillColor, radius = 3.8.dp.toPx(), center = pt)
        drawCircle(color = color, radius = 3.1.dp.toPx(), center = pt, style = Stroke(1.4.dp.toPx()))
    }
}

private fun DrawScope.drawPeakLowCallouts(
    curve: List<Float>, points: List<Offset>, color: Color, dotFillColor: Color, plot: BioChartPlot, textMeasurer: TextMeasurer, placedLabels: MutableList<Rect>,
) {
    if (curve.size < 2 || points.size != curve.size) return
    val peakIdx = curve.indices.maxByOrNull { curve[it] } ?: return
    val lowIdx = curve.indices.minByOrNull { curve[it] } ?: return
    val style = TextStyle(color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

    listOf(peakIdx to true, lowIdx to false).forEach { (idx, isPeak) ->
        val pt = points[idx]
        drawCircle(color = dotFillColor, radius = 3.2.dp.toPx(), center = pt)
        drawCircle(color = color, radius = 2.8.dp.toPx(), center = pt, style = Stroke(1.4.dp.toPx()))
        val pct = (curve[idx] * 100f).roundToInt().coerceIn(-100, 100)
        val label = "${if (isPeak) "▲" else "▼"}${MyMoonK10gCopy.formatSignedPercent(pct)}"
        val res = textMeasurer.measure(label, style)
        val w = res.size.width.toFloat(); val h = res.size.height.toFloat()
        val x = (pt.x - w * 0.5f).coerceIn(plot.left, (plot.right - w).coerceAtLeast(plot.left))
        val prefY = if (isPeak) pt.y - h - 4.dp.toPx() else pt.y + 4.dp.toPx()
        val altY = if (isPeak) pt.y + 4.dp.toPx() else pt.y - h - 4.dp.toPx()
        val candidateY = listOf(prefY, altY).map { it.coerceIn(0f, (plot.bottom - h).coerceAtLeast(0f)) }
            .firstOrNull { y -> placedLabels.none { it.overlaps(Rect(x - 2f, y - 1f, x + w + 2f, y + h + 1f)) } }
        if (candidateY != null) {
            placedLabels.add(Rect(x - 2f, candidateY - 1f, x + w + 2f, candidateY + h + 1f))
            drawText(res, topLeft = Offset(x, candidateY))
        }
    }
}

private fun DrawScope.drawTodayGlowNode(points: List<Offset>, color: Color, todayCoreColor: Color) {
    if (points.isEmpty()) return
    val centerPt = points[points.size / 2]
    val haloR = 7.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.58f), Color.Transparent), centerPt, haloR), haloR, centerPt)
    drawCircle(color = color, radius = 3.2.dp.toPx(), center = centerPt)
    drawCircle(color = todayCoreColor, radius = 1.3.dp.toPx(), center = centerPt)
}

@Composable
private fun BiorhythmStatPill(
    label: String, signedPercent: Int, rising: Boolean, isCritical: Boolean, dotColor: Color, modifier: Modifier = Modifier,
) {
    val palette = LocalMyMoonTextPalette.current
    val arrow = if (rising) "↗" else "↘"
    val borderColor = if (isCritical) LunariumColors.AccentGold.copy(alpha = 0.65f) else palette.innerBorder
    Surface(
        color = palette.insetSurface, shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.65.dp, borderColor), modifier = modifier,
    ) {
        Row(modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.size(3.dp))
            Text(label, color = palette.muted, style = TextStyle(fontSize = 10.5.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.size(3.dp))
            Text(
                text = "${MyMoonK10gCopy.formatSignedPercent(signedPercent)} $arrow",
                color = if (isCritical) LunariumColors.AccentGold else palette.primary,
                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                maxLines = 1, softWrap = false,
            )
        }
    }
}
