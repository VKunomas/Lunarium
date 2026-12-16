package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*
import kotlin.random.Random

private data class DustGrain(val azDeg: Float, val altDeg: Float, val rDp: Float, val alpha: Float, val phase: Float, val color: Color)

private val DUST_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFD4E2FF), Color(0xFFC4D8FF), Color(0xFFFFF6E4))
private val MW_CLOUD_WHITE = Color(0xFFEEF3FF)
private val MW_CLOUD_ICE = Color(0xFFD8E5FF)
private val MW_RIFT_DARK = Color(0xFF03050C)
private val MW_STAR_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFEEF3FF), Color(0xFFD4E2FF), Color(0xFFC4D8FF))

private val SKY_DUST_GRAINS: List<DustGrain> = Random(7919).let { rng ->
    List(260) { i ->
        DustGrain(rng.nextFloat() * 360f, 2f + rng.nextFloat() * 86f, 0.50f + rng.nextFloat() * 0.80f, 0.24f + rng.nextFloat() * 0.46f, rng.nextFloat() * 6.283f, DUST_TINTS[i % DUST_TINTS.size])
    }
}

@Composable
fun SkyAtlasFullScreenCanvas(
    frame: SkyAtlasFrame, lang: AppLanguage, showConstellationLines: Boolean,
    onPanZoom: (dAzDeg: Double, dAltDeg: Double, zoomFactor: Float) -> Unit, onDoubleTapReset: () -> Unit, modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val isRu = lang == AppLanguage.RU
    val textMeasurer = rememberTextMeasurer()

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns; timeSec += dt
            }
        }
    }

    val compassLayouts = remember(lang, density) {
        val st = TextStyle(color = Color(0xFFB8C0D0), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        listOf("N" to "С", "NE" to "СВ", "E" to "В", "SE" to "ЮВ", "S" to "Ю", "SW" to "ЮЗ", "W" to "З", "NW" to "СЗ")
            .associate { (en, ru) -> en to textMeasurer.measure(if (isRu) ru else en, st) }
    }
    val constellationLayouts = remember(lang, density) {
        val st = TextStyle(color = LunariumColors.AccentSilver.copy(alpha = 0.66f), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
        StarAtlasCatalog.CONSTELLATIONS.associate { c -> c.id to textMeasurer.measure(if (isRu) c.nameRu else c.nameEn, st) }
    }
    val heroStarLayouts = remember(lang, density) {
        val st = TextStyle(color = LunariumColors.Text.copy(alpha = 0.82f), fontSize = 9.5.sp, fontWeight = FontWeight.Normal)
        StarAtlasCatalog.STARS.filter { it.isHero }.associate { s -> s.id to textMeasurer.measure(if (isRu) s.nameRu else s.nameEn, st) }
    }
    val moonLabelLayout = remember(frame.moon.altDeg.roundToInt(), isRu, density) {
        val label = if (isRu) "Луна · ${frame.moon.altDeg.roundToInt()}°" else "Moon · ${frame.moon.altDeg.roundToInt()}°"
        textMeasurer.measure(label, TextStyle(color = LunariumColors.ScrubGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold))
    }

    val currentPanZoom by rememberUpdatedState(onPanZoom)
    val currentFov by rememberUpdatedState(frame.fovDeg)
    val currentAlt by rememberUpdatedState(frame.viewAltDeg)
    val currentReset by rememberUpdatedState(onDoubleTapReset)

    Canvas(
        modifier = modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { currentReset() }) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 1) {
                            val pan = event.calculatePan()
                            val zoom = if (pressed >= 2) event.calculateZoom() else 1f
                            val scaleDim = max(1f, min(size.width, size.height) * 0.5f)
                            val degPerPx = (currentFov * 0.54) / scaleDim
                            val cosAlt = cos(Math.toRadians(currentAlt)).coerceAtLeast(0.35)
                            if (abs(pan.x) > 0.2f || abs(pan.y) > 0.2f || abs(zoom - 1f) > 0.002f) {
                                currentPanZoom(-(pan.x * degPerPx) / cosAlt, pan.y * degPerPx, zoom)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawRect(Color(0xFF03050C))
        val cx = size.width * 0.5f; val cy = size.height * 0.5f
        val halfSpan = min(size.width, size.height) * 0.5f
        drawRect(Brush.radialGradient(listOf(Color(0xFF0D1B3D).copy(alpha = 0.42f), Color(0xFF060C1E).copy(alpha = 0.18f), Color.Transparent), Offset(cx, cy * 0.85f), max(size.width, size.height) * 0.85f))
        fun toPx(sx: Double, sy: Double): Offset = Offset(cx + sx.toFloat() * halfSpan, cy + sy.toFloat() * halfSpan)

        drawBackgroundDust(frame, density, timeSec, reducedMotion, cx, cy, halfSpan)
        drawMilkyWayRibbon(frame.milkyWayNodes, halfSpan, frame.fovDeg, density, ::toPx)
        drawHorizonAndGround(frame.horizonRuns, ::toPx)

        if (showConstellationLines) {
            val lineColor = LunariumColors.AccentSilver.copy(alpha = 0.18f)
            val lineW = 0.85.dp.toPx()
            for (seg in frame.segments) drawLine(lineColor, toPx(seg.sx1, seg.sy1), toPx(seg.sx2, seg.sy2), strokeWidth = lineW, cap = StrokeCap.Round)
        }

        val showHeroLabels = frame.fovDeg < 68.0
        for (star in frame.stars) {
            val pt = toPx(star.sx, star.sy)
            if (pt.x in -30f..(size.width + 30f) && pt.y in -30f..(size.height + 30f)) {
                drawCatalogStar(star, pt, density, timeSec, reducedMotion, showHeroLabels, heroStarLayouts[star.id])
            }
        }
        for (lbl in frame.constellationLabels) {
            val layout = constellationLayouts[lbl.id] ?: continue
            val pt = toPx(lbl.sx, lbl.sy)
            if (pt.x in 16f..(size.width - 16f) && pt.y in 24f..(size.height - 24f)) {
                drawText(layout, topLeft = Offset(pt.x - layout.size.width * 0.5f, pt.y - layout.size.height * 0.5f))
            }
        }
        for (cp in frame.compassPoints) {
            val layout = compassLayouts[cp.labelEn] ?: continue
            val pt = toPx(cp.sx, cp.sy)
            if (pt.x in 12f..(size.width - 12f) && pt.y in 24f..(size.height - 24f)) {
                drawText(layout, topLeft = Offset(pt.x - layout.size.width * 0.5f, pt.y + 5.dp.toPx()))
            }
        }
        drawAtlasMoon(frame.moon, moonLabelLayout, ::toPx)
    }
}

private fun DrawScope.drawBackgroundDust(
    frame: SkyAtlasFrame, density: Float, timeSec: Float, reducedMotion: Boolean, cx: Float, cy: Float, halfSpan: Float,
) {
    val fovScale = (78.0 / frame.fovDeg).toFloat()
    val radPerDeg = (PI / 180.0).toFloat()
    for (g in SKY_DUST_GRAINS) {
        val dAz = ((g.azDeg - frame.viewAzDeg.toFloat() + 540f) % 360f) - 180f
        val dAlt = g.altDeg - frame.viewAltDeg.toFloat()
        if (abs(dAz) > frame.fovDeg * 0.95 || abs(dAlt) > frame.fovDeg * 0.95) continue
        val px = cx + dAz * cos(g.altDeg * radPerDeg) * (fovScale / 38f) * halfSpan
        val py = cy - dAlt * (fovScale / 38f) * halfSpan
        if (px < -4f || px > size.width + 4f || py < -4f || py > size.height + 4f) continue
        val wave = if (reducedMotion) 1f else 0.78f + 0.22f * sin(timeSec * 0.9f + g.phase)
        drawCircle(g.color.copy(alpha = (g.alpha * wave).coerceIn(0.16f, 0.74f)), g.rDp * density, Offset(px, py))
    }
}

private fun hash01(seed: Int): Float {
    var x = seed xor (seed ushr 16)
    x *= 0x7feb352d; x = x xor (x ushr 15); x *= -0x7b965183; x = x xor (x ushr 16)
    return ((x ushr 8) and 0xFFFFFF) / 16777216f
}

private fun DrawScope.drawSoftRadial(c: Offset, r: Float, col: Color, a0: Float, aMid: Float, midStop: Float = 0.45f) {
    drawCircle(Brush.radialGradient(0f to col.copy(alpha = a0), midStop to col.copy(alpha = aMid), 1f to Color.Transparent, center = c, radius = r), r, c)
}

private fun DrawScope.drawMilkyWayRibbon(nodes: List<SkyAtlasMilkyWayNode?>, halfSpan: Float, fovDeg: Double, density: Float, toPx: (Double, Double) -> Offset) {
    val bandR = halfSpan * 0.24f * (78.0 / fovDeg).toFloat().coerceIn(0.65f, 1.85f); val cull = bandR * 1.55f
    for (pass in 0..1) for (i in 0 until nodes.size - 1) {
        val a = nodes[i] ?: continue; val b = nodes[i + 1] ?: continue
        val p1 = toPx(a.sx, a.sy); val p2 = toPx(b.sx, b.sy)
        if ((p1.x < -cull && p2.x < -cull) || (p1.x > size.width + cull && p2.x > size.width + cull)) continue
        if ((p1.y < -cull && p2.y < -cull) || (p1.y > size.height + cull && p2.y > size.height + cull)) continue
        val dx = p2.x - p1.x; val dy = p2.y - p1.y; val segLen = hypot(dx, dy); if (segLen < 1f) continue
        val tx = dx / segLen; val ty = dy / segLen; val nx = -ty; val ny = tx
        val bright = ((a.brightness + b.brightness) * 0.5f).coerceIn(0.30f, 1f)
        val seed = ((a.brightness * 10007f).toInt() * 73856093) xor ((b.brightness * 19997f).toInt() * 19349663)
        fun ptAt(t: Float, n: Float) = Offset(p1.x + tx * segLen * t + nx * n, p1.y + ty * segLen * t + ny * n)
        if (pass == 0) {
            val c0 = ptAt(0.22f + hash01(seed + 1) * 0.56f, (hash01(seed + 2) - 0.5f) * bandR * 0.55f)
            val a0 = (0.028f + hash01(seed + 4) * 0.018f) * (0.55f + 0.45f * bright)
            drawSoftRadial(c0, bandR * (0.88f + hash01(seed + 3) * 0.44f) * (0.75f + bright * 0.35f), MW_CLOUD_ICE, a0, a0 * 0.40f, 0.48f)
            for (k in 0..1) {
                val ck = ptAt(k * 0.48f + 0.12f + hash01(seed + 11 + k * 7) * 0.36f, (hash01(seed + 12 + k * 7) - 0.5f) * bandR * 0.48f)
                val ak = (0.032f + hash01(seed + 14 + k * 7) * 0.023f) * (0.50f + 0.50f * bright)
                drawSoftRadial(ck, bandR * (0.52f + hash01(seed + 13 + k * 7) * 0.42f) * (0.72f + bright * 0.38f), MW_CLOUD_WHITE, ak, ak * 0.42f)
                val cr = ptAt(k * 0.52f + 0.14f + hash01(seed + 31 + k * 5) * 0.30f, (hash01(seed + 32 + k * 5) - 0.5f) * bandR * 0.18f)
                val ar = (0.18f + hash01(seed + 34 + k * 5) * 0.10f) * (0.68f + 0.32f * bright)
                drawSoftRadial(cr, bandR * (0.24f + hash01(seed + 33 + k * 5) * 0.18f), MW_RIFT_DARK, ar, ar * 0.38f, 0.55f)
            }
        } else {
            val starCount = if (bright >= 0.76f) 5 else if (bright >= 0.54f) 4 else 2
            for (k in 0 until starCount) {
                val u1 = hash01(seed + 51 + k * 13).coerceAtLeast(0.001f); val u2 = hash01(seed + 52 + k * 13)
                val pos = ptAt(hash01(seed + 53 + k * 13), (sqrt(-2f * ln(u1)) * cos(6.283185f * u2) * bandR * 0.38f).coerceIn(-bandR * 1.15f, bandR * 1.15f))
                if (pos.x !in -4f..(size.width + 4f) || pos.y !in -4f..(size.height + 4f)) continue
                val sa = ((0.22f + hash01(seed + 55 + k * 13) * 0.46f) * (0.74f + 0.26f * bright)).coerceIn(0.22f, 0.68f)
                drawCircle(MW_STAR_TINTS[((seed + k) ushr 4) and 3].copy(alpha = sa), (0.45f + hash01(seed + 54 + k * 13) * 0.65f) * density, pos)
            }
        }
    }
}

private fun DrawScope.drawHorizonAndGround(runs: List<List<Pair<Double, Double>>>, toPx: (Double, Double) -> Offset) {
    for (run in runs) {
        if (run.size < 2) continue
        val groundPath = Path(); val linePath = Path()
        val first = toPx(run.first().first, run.first().second)
        linePath.moveTo(first.x, first.y); groundPath.moveTo(first.x, first.y)
        for (i in 1 until run.size) {
            val pt = toPx(run[i].first, run[i].second)
            linePath.lineTo(pt.x, pt.y); groundPath.lineTo(pt.x, pt.y)
        }
        val last = toPx(run.last().first, run.last().second)
        groundPath.lineTo(last.x, size.height + 40f); groundPath.lineTo(first.x, size.height + 40f); groundPath.close()
        drawPath(groundPath, Color(0x9E020308))
        drawPath(linePath, LunariumColors.AccentSilver.copy(alpha = 0.30f), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCatalogStar(
    star: SkyAtlasStar, pt: Offset, density: Float, timeSec: Float, reducedMotion: Boolean,
    showHeroLabel: Boolean, labelLayout: TextLayoutResult?,
) {
    val brightness = ((4.6f - star.mag.toFloat()) / 5.8f).coerceIn(0.20f, 1.0f)
    val phase = ((star.azDeg * 0.13) % 6.28).toFloat()
    val twinkle = if (reducedMotion) 1f else 0.88f + 0.12f * sin(timeSec * (1.2f + (star.id.hashCode() and 7) * 0.18f) + phase)
    val coreR = (1.42f + brightness * 3.10f) * density * (0.95f + 0.08f * twinkle)
    val baseColor = when (star.tint) {
        StarSpectralTint.WARM -> Color(0xFFFFF2D8); StarSpectralTint.WHITE -> Color(0xFFF7FAFF); StarSpectralTint.COOL -> Color(0xFFDFEBFF)
    }
    val haloTint = if (star.tint == StarSpectralTint.WARM) Color(0xFFFFF2D8) else Color(0xFFCEDDFF)
    drawSoftRadial(pt, coreR * 4.2f, haloTint, (0.34f + brightness * 0.30f) * twinkle, (0.11f + brightness * 0.14f) * twinkle, 0.36f)
    if (star.mag <= 2.0) {
        val arm = coreR * (3.6f + brightness * 2.0f); val strokeW = max(1.1f, (0.75f + brightness * 0.45f) * density)
        val stops = listOf(Color.Transparent, haloTint.copy(alpha = (0.64f + brightness * 0.28f) * twinkle), Color.Transparent)
        drawLine(Brush.linearGradient(stops, Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y)), Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y), strokeW, StrokeCap.Round)
        drawLine(Brush.linearGradient(stops, Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm)), Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm), strokeW, StrokeCap.Round)
    }
    drawCircle(color = baseColor.copy(alpha = (0.72f + brightness * 0.28f).coerceIn(0.72f, 1f)), radius = coreR, center = pt)
    if (star.mag <= 2.0) drawCircle(Color.White.copy(alpha = (0.78f + brightness * 0.22f).coerceAtMost(1f)), coreR * 0.48f, pt)
    if (showHeroLabel && labelLayout != null) drawText(labelLayout, topLeft = Offset(pt.x + coreR + 4.dp.toPx(), pt.y - labelLayout.size.height * 0.5f))
}

private fun DrawScope.drawAtlasMoon(moon: SkyAtlasMoon, labelLayout: TextLayoutResult, toPx: (Double, Double) -> Offset) {
    if (moon.inViewport && moon.isAboveHorizon) {
        val pos = toPx(moon.sx, moon.sy); val r = 10.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(LunariumColors.ScrubGold.copy(alpha = 0.44f), Color.Transparent), pos, r * 3.1f), r * 3.1f, pos)
        drawCircle(Color(0xFF151926), r, pos)
        if (moon.illum > 0.015) {
            val waxing = moon.phase < 0.5
            val tx = (r * abs(2f * moon.illum.toFloat() - 1f)).coerceAtLeast(0.5f)
            val litPath = Path().apply {
                arcTo(Rect(pos.x - r, pos.y - r, pos.x + r, pos.y + r), if (waxing) -90f else 90f, 180f, true)
                arcTo(Rect(pos.x - tx, pos.y - r, pos.x + tx, pos.y + r), if (waxing) 90f else -90f, if (moon.illum >= 0.5) 180f else -180f, false)
                close()
            }
            drawPath(litPath, Color(0xFFF6E7BE))
        }
        drawCircle(LunariumColors.AccentGold.copy(alpha = 0.85f), r, pos, style = Stroke(1.1.dp.toPx()))
        drawText(labelLayout, topLeft = Offset(pos.x + r + 6.dp.toPx(), pos.y - labelLayout.size.height * 0.5f))
    } else {
        val padX = 28.dp.toPx(); val padTop = 96.dp.toPx(); val padBot = 90.dp.toPx()
        val cx = size.width * 0.5f; val cy = size.height * 0.5f
        val dx = cos(moon.edgeAngleRad).toFloat(); val dy = sin(moon.edgeAngleRad).toFloat()
        val maxRx = (size.width * 0.5f - padX).coerceAtLeast(20f); val maxRy = (size.height * 0.5f - max(padTop, padBot)).coerceAtLeast(20f)
        val t = min(if (abs(dx) > 1e-3f) maxRx / abs(dx) else 1e6f, if (abs(dy) > 1e-3f) maxRy / abs(dy) else 1e6f)
        val edgePt = Offset(cx + dx * t, (cy + dy * t).coerceIn(padTop, size.height - padBot))
        val tip = Offset(edgePt.x + dx * 6.dp.toPx(), edgePt.y + dy * 6.dp.toPx())
        val perpX = -dy; val perpY = dx
        val arrow = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(edgePt.x - dx * 4.dp.toPx() + perpX * 4.5.dp.toPx(), edgePt.y - dy * 4.dp.toPx() + perpY * 4.5.dp.toPx())
            lineTo(edgePt.x - dx * 4.dp.toPx() - perpX * 4.5.dp.toPx(), edgePt.y - dy * 4.dp.toPx() - perpY * 4.5.dp.toPx())
            close()
        }
        drawPath(arrow, LunariumColors.AccentGold.copy(alpha = 0.82f))
        val lx = (edgePt.x - dx * 28.dp.toPx() - labelLayout.size.width * 0.5f).coerceIn(12f, size.width - labelLayout.size.width - 12f)
        val ly = (edgePt.y - dy * 18.dp.toPx() - labelLayout.size.height * 0.5f).coerceIn(padTop, size.height - padBot - labelLayout.size.height)
        drawText(labelLayout, topLeft = Offset(lx, ly))
    }
}
