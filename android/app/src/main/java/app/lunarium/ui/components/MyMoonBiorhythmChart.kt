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

internal val INTELLECTUAL_BLUE = Color(0xFF8AB8FF)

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
    val textMeasurer = rememberTextMeasurer()
    val classic = remember(snapshot) { BiorhythmClassicAnalyzer.analyze(snapshot) }
    val todayLabel = MyMoonK10gCopy.biorhythmTodayLabel(lang)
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
                    top = 12.dp.toPx(),
                    bottom = size.height - 24.dp.toPx(),
                    midY = (12.dp.toPx() + size.height - 24.dp.toPx()) * 0.5f,
                )
                if (plot.right <= plot.left || plot.bottom <= plot.top) return@Canvas
                val midX = (plot.left + plot.right) * 0.5f

                drawChartGridAndAxes(plot, midX, todayLabel, textMeasurer, palette)

                val curves = listOf(
                    snapshot.intellectualCurve to INTELLECTUAL_BLUE,
                    snapshot.emotionalCurve to LunariumColors.AccentSilver,
                    snapshot.physicalCurve to LunariumColors.AccentGold,
                )
                val curvePoints = curves.map { (curve, col) -> buildCurvePoints(curve, plot) to col }

                curvePoints.forEach { (pts, col) -> drawWaveFillAndStroke(pts, plot, col) }
                curves.zip(curvePoints).forEach { (curvePair, ptsPair) ->
                    drawZeroCrossingDots(curvePair.first, ptsPair.first, plot, ptsPair.second, dotFillColor)
                    drawPeakLowCallouts(curvePair.first, ptsPair.first, ptsPair.second, dotFillColor)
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
    textMeasurer: TextMeasurer,
    palette: MyMoonTextPalette,
) {
    val zeroDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
    drawLine(palette.divider.copy(alpha = 0.35f), Offset(plot.left, plot.top), Offset(plot.right, plot.top), 0.6.dp.toPx())
    drawLine(palette.secondary.copy(alpha = 0.52f), Offset(plot.left, plot.midY), Offset(plot.right, plot.midY), 1.15.dp.toPx(), pathEffect = zeroDash)
    drawLine(palette.divider.copy(alpha = 0.42f), Offset(plot.left, plot.bottom), Offset(plot.right, plot.bottom), 0.7.dp.toPx())

    val plotW = plot.right - plot.left
    val anchorDays = setOf(-7, -4, 0, 4, 7)
    for (d in -7..7) {
        val x = plot.left + ((d + 7) / 14f) * plotW
        val isToday = d == 0
        val isAnchor = d in anchorDays
        val midStrokeW = when {
            isToday -> 1.5.dp.toPx()
            isAnchor -> 1.4.dp.toPx()
            else -> 1.1.dp.toPx()
        }
        val halfH = when {
            isToday -> 6.dp.toPx()
            isAnchor -> 5.5.dp.toPx()
            else -> 3.5.dp.toPx()
        }
        val tickColor = when {
            isToday -> LunariumColors.AccentGold.copy(alpha = 0.95f)
            isAnchor -> palette.secondary.copy(alpha = 0.85f)
            else -> palette.secondary.copy(alpha = 0.60f)
        }
        drawLine(tickColor, Offset(x, plot.midY - halfH), Offset(x, plot.midY + halfH), midStrokeW)

        val xStrokeW = when {
            isToday -> 1.6.dp.toPx()
            isAnchor -> 1.5.dp.toPx()
            else -> 1.2.dp.toPx()
        }
        val xTickH = when {
            isToday -> 8.5.dp.toPx()
            isAnchor -> 8.dp.toPx()
            else -> 5.5.dp.toPx()
        }
        val xTickColor = when {
            isToday -> LunariumColors.AccentGold.copy(alpha = 0.95f)
            isAnchor -> palette.secondary.copy(alpha = 0.90f)
            else -> palette.secondary.copy(alpha = 0.68f)
        }
        drawLine(xTickColor, Offset(x, plot.bottom - xTickH), Offset(x, plot.bottom), xStrokeW)

        val topStrokeW = when {
            isToday -> 1.4.dp.toPx()
            isAnchor -> 1.25.dp.toPx()
            else -> 1.dp.toPx()
        }
        val topTickH = when {
            isToday -> 6.5.dp.toPx()
            isAnchor -> 6.dp.toPx()
            else -> 4.dp.toPx()
        }
        val topTickColor = when {
            isToday -> LunariumColors.AccentGold.copy(alpha = 0.85f)
            isAnchor -> palette.secondary.copy(alpha = 0.74f)
            else -> palette.secondary.copy(alpha = 0.50f)
        }
        drawLine(topTickColor, Offset(x, plot.top), Offset(x, plot.top + topTickH), topStrokeW)
    }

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

    val tickStyle = TextStyle(color = palette.muted.copy(alpha = 0.82f), fontSize = 10.sp, fontFeatureSettings = "tnum")
    val todayStyle = TextStyle(color = LunariumColors.AccentGold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    listOf(-7, -4, 0, 4, 7).forEach { d ->
        val x = plot.left + ((d + 7) / 14f) * plotW
        val label = when { d == 0 -> todayLabel; d > 0 -> "+$d"; else -> "$d" }
        val res = textMeasurer.measure(label, if (d == 0) todayStyle else tickStyle)
        val y = (size.height - res.size.height - 1.dp.toPx()).coerceAtLeast(plot.bottom + 5.dp.toPx())
        if (d == 0) {
            val pillW = res.size.width + 10.dp.toPx(); val pillH = res.size.height + 3.dp.toPx()
            val pillX = (x - pillW * 0.5f).coerceIn(plot.left, (plot.right - pillW).coerceAtLeast(plot.left))
            drawRoundRect(LunariumColors.AccentGold.copy(alpha = 0.14f), Offset(pillX, y - 1.5.dp.toPx()), Size(pillW, pillH), CornerRadius(pillH * 0.5f, pillH * 0.5f))
            drawText(res, topLeft = Offset(pillX + 5.dp.toPx(), y))
        } else {
            val tx = when (d) {
                -7 -> plot.left
                7 -> (plot.right - res.size.width).coerceAtLeast(plot.left)
                else -> (x - res.size.width * 0.5f).coerceIn(plot.left, (plot.right - res.size.width).coerceAtLeast(plot.left))
            }
            drawText(res, topLeft = Offset(tx, y))
        }
    }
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
    for (i in curve.indices) {
        val prev = curve.getOrNull(i - 1)
        val cur = curve[i]
        val next = curve.getOrNull(i + 1)
        if (!BiorhythmClassicAnalyzer.isCriticalPoint(prev, cur, next)) continue
        val pt = when {
            next != null && cur * next < 0f && abs(cur - next) > 1e-4f -> {
                val frac = (cur / (cur - next)).coerceIn(0f, 1f)
                Offset(points[i].x + (points[i + 1].x - points[i].x) * frac, plot.midY)
            }
            prev != null && prev * cur < 0f && abs(prev - cur) > 1e-4f -> {
                val frac = (prev / (prev - cur)).coerceIn(0f, 1f)
                Offset(points[i - 1].x + (points[i].x - points[i - 1].x) * frac, plot.midY)
            }
            else -> Offset(points[i].x, plot.midY)
        }
        drawCircle(color = dotFillColor, radius = 3.8.dp.toPx(), center = pt)
        drawCircle(color = color, radius = 3.1.dp.toPx(), center = pt, style = Stroke(1.4.dp.toPx()))
    }
}

private fun DrawScope.drawPeakLowCallouts(
    curve: List<Float>, points: List<Offset>, color: Color, dotFillColor: Color,
) {
    if (curve.size < 2 || points.size != curve.size) return
    val peakIdx = curve.indices.maxByOrNull { curve[it] } ?: return
    val lowIdx = curve.indices.minByOrNull { curve[it] } ?: return
    val haloR = 6.dp.toPx()
    listOf(peakIdx, lowIdx).distinct().forEach { idx ->
        val pt = points[idx]
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.34f), Color.Transparent), pt, haloR), haloR, pt)
        drawCircle(color = dotFillColor, radius = 3.2.dp.toPx(), center = pt)
        drawCircle(color = color, radius = 2.8.dp.toPx(), center = pt, style = Stroke(1.4.dp.toPx()))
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
    val arrowDir = if (rising) LunariumArrowDirection.UpRight else LunariumArrowDirection.DownRight
    val valueColor = if (isCritical) LunariumColors.AccentGold else palette.primary
    val arrowColor = if (isCritical) LunariumColors.AccentGold else dotColor
    val borderColor = if (isCritical) LunariumColors.AccentGold.copy(alpha = 0.65f) else palette.innerBorder
    Surface(
        color = palette.insetSurface, shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.65.dp, borderColor), modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                Text(label, color = palette.secondary, style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium), maxLines = 1, softWrap = false)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = MyMoonK10gCopy.formatSignedPercent(signedPercent),
                    color = valueColor,
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                    maxLines = 1, softWrap = false,
                )
                LunariumVectorArrow(direction = arrowDir, color = arrowColor, sizeDp = 11.dp, strokeWidthDp = 1.5.dp)
            }
        }
    }
}
