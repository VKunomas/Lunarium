package app.lunarium.ui.components

import androidx.compose.animation.core.*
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

private val DUST_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFD2E1FF), Color(0xFFBBD2FF), Color(0xFFFFECC9), Color(0xFFE6ECF8))
private val MW_CLOUD_WHITE = Color(0xFFEEF3FF)
private val MW_CLOUD_ICE = Color(0xFFBBD2FF)
private val MW_CLOUD_WARM = Color(0xFFF5E6CF)
private val MW_RIFT_DARK = Color(0xFF03050C)
private val MW_STAR_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFEEF3FF), Color(0xFFD2E1FF), Color(0xFFFFEED2))

private val SKY_DUST_GRAINS: List<DustGrain> = Random(7919).let { rng ->
    List(1760) { i ->
        val altDeg = (asin(0.005 + rng.nextDouble() * 0.995) * 180.0 / PI).toFloat()
        val bucket = i % 20
        val (rDp, alpha) = when {
            bucket < 11 -> (0.28f + rng.nextFloat() * 0.24f) to (0.14f + rng.nextFloat() * 0.18f)
            bucket < 17 -> (0.44f + rng.nextFloat() * 0.34f) to (0.26f + rng.nextFloat() * 0.26f)
            else -> (0.68f + rng.nextFloat() * 0.36f) to (0.42f + rng.nextFloat() * 0.30f)
        }
        DustGrain(rng.nextFloat() * 360f, altDeg, rDp, alpha, rng.nextFloat() * 6.283f, DUST_TINTS[i % DUST_TINTS.size])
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

    val constellationEmphasis by animateFloatAsState(
        targetValue = if (showConstellationLines) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(360, easing = FastOutSlowInEasing),
        label = "constellation_emphasis",
    )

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
        val st = TextStyle(color = Color(0xFFB8C0D0), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        SkyDomeMath.compassCardinals().associate { (en, ru, _) -> en to textMeasurer.measure(if (isRu) ru else en, st) }
    }
    val constellationLayouts = remember(lang, density) {
        val st = TextStyle(color = LunariumColors.AccentGold.copy(alpha = 0.88f), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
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
    val projectedDust = remember(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) {
        SKY_DUST_GRAINS.mapNotNull { g ->
            SkyDomeMath.projectHorizontalToAtlas(g.altDeg.toDouble(), g.azDeg.toDouble(), frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg)
                ?.let { (sx, sy) -> g to Offset(sx.toFloat(), sy.toFloat()) }
        }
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
                            val cosAlt = cos(Math.toRadians(currentAlt)).coerceAtLeast(0.62)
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
        drawRect(Brush.radialGradient(listOf(Color(0xFF0D1B3D).copy(alpha = 0.40f), Color(0xFF060C1E).copy(alpha = 0.16f), Color.Transparent), Offset(cx, cy * 0.85f), max(size.width, size.height) * 0.85f))
        fun toPx(sx: Double, sy: Double): Offset = Offset(cx + sx.toFloat() * halfSpan, cy + sy.toFloat() * halfSpan)

        drawBackgroundDust(projectedDust, density, timeSec, reducedMotion, constellationEmphasis, cx, cy, halfSpan)
        drawMilkyWayNebula(frame.milkyWayNodes, halfSpan, frame.fovDeg, density, constellationEmphasis, ::toPx)
        drawEclipticArc(frame.eclipticRuns, ::toPx)
        drawHorizonAndGround(frame.horizonRuns, ::toPx)

        if (constellationEmphasis > 0.01f) {
            val lineColor = Color(0xFFE6ECF8).copy(alpha = 0.46f * constellationEmphasis)
            val lineW = 1.15.dp.toPx()
            for (seg in frame.segments) drawLine(lineColor, toPx(seg.sx1, seg.sy1), toPx(seg.sx2, seg.sy2), strokeWidth = lineW, cap = StrokeCap.Round)
        }

        val showHeroLabels = frame.fovDeg < 62.0 || (constellationEmphasis > 0.25f && frame.fovDeg < 76.0)
        for (star in frame.stars) {
            val pt = toPx(star.sx, star.sy)
            if (pt.x in -30f..(size.width + 30f) && pt.y in -30f..(size.height + 30f)) {
                drawCatalogStar(star, pt, density, timeSec, reducedMotion, constellationEmphasis, showHeroLabels, heroStarLayouts[star.id])
            }
        }
        if (constellationEmphasis > 0.02f) {
            for (lbl in frame.constellationLabels) {
                val layout = constellationLayouts[lbl.id] ?: continue
                val pt = toPx(lbl.sx, lbl.sy)
                if (pt.x in 16f..(size.width - 16f) && pt.y in 24f..(size.height - 24f)) {
                    drawText(layout, alpha = constellationEmphasis, topLeft = Offset(pt.x - layout.size.width * 0.5f, pt.y - layout.size.height * 0.5f))
                }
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
    dust: List<Pair<DustGrain, Offset>>, density: Float, timeSec: Float, reducedMotion: Boolean,
    emphasis: Float, cx: Float, cy: Float, halfSpan: Float,
) {
    val dim = 1f - 0.22f * emphasis
    for ((g, sxy) in dust) {
        val px = cx + sxy.x * halfSpan; val py = cy + sxy.y * halfSpan
        if (px < -4f || px > size.width + 4f || py < -4f || py > size.height + 4f) continue
        val wave = if (reducedMotion) 1f else 0.80f + 0.20f * sin(timeSec * 0.85f + g.phase)
        drawCircle(g.color.copy(alpha = (g.alpha * wave * dim).coerceIn(0.10f, 0.74f)), g.rDp * density, Offset(px, py))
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

private fun DrawScope.drawMilkyWayNebula(
    nodes: List<SkyAtlasMilkyWayNode?>, halfSpan: Float, fovDeg: Double, density: Float, emphasis: Float, toPx: (Double, Double) -> Offset,
) {
    val bandR = halfSpan * 0.28f * (78.0 / fovDeg).toFloat().coerceIn(0.68f, 1.85f)
    val cull = bandR * 1.9f; val dim = 1f - 0.22f * emphasis
    for (i in 0 until nodes.size - 1) {
        val a = nodes[i] ?: continue; val b = nodes[i + 1] ?: continue
        val p1 = toPx(a.sx, a.sy); val p2 = toPx(b.sx, b.sy)
        if ((p1.x < -cull && p2.x < -cull) || (p1.x > size.width + cull && p2.x > size.width + cull)) continue
        if ((p1.y < -cull && p2.y < -cull) || (p1.y > size.height + cull && p2.y > size.height + cull)) continue
        val dx = p2.x - p1.x; val dy = p2.y - p1.y; val segLen = hypot(dx, dy); if (segLen < 1f) continue
        val tx = dx / segLen; val ty = dy / segLen; val nx = -ty; val ny = tx
        val bright = ((a.brightness + b.brightness) * 0.5f).coerceIn(0.30f, 1f)
        val seed = (a.galLonDeg * 4f).roundToInt() * 73856093
        for (p in 0..2) {
            val t = (p + 0.5f) / 3f + (hash01(seed + p * 7) - 0.5f) * 0.25f
            val lat = (hash01(seed + p * 11 + 3) - 0.5f) * bandR * 0.92f
            val pos = Offset(p1.x + dx * t + nx * lat, p1.y + dy * t + ny * lat)
            val rad = bandR * (0.78f + hash01(seed + p * 13 + 5) * 0.72f)
            val col = if (bright > 0.80f && p == 1) MW_CLOUD_WARM else if (p == 0) MW_CLOUD_ICE else MW_CLOUD_WHITE
            val peak = ((0.016f + 0.032f * bright) * dim).coerceAtMost(0.058f)
            drawSoftRadial(pos, rad, col, peak, peak * 0.42f, 0.44f)
        }
        val riftZone = if (a.galLonDeg <= 95f || a.galLonDeg >= 315f) 1f else 0.48f
        for (r in 0..1) {
            val t = 0.25f + r * 0.45f + (hash01(seed + 90 + r * 7) - 0.5f) * 0.2f
            val lat = (hash01(seed + 91 + r * 7) - 0.36f) * bandR * 0.44f
            val pos = Offset(p1.x + dx * t + nx * lat, p1.y + dy * t + ny * lat)
            val rad = bandR * (0.28f + hash01(seed + 92 + r * 7) * 0.32f)
            val darkA = (0.14f + 0.19f * riftZone * bright) * dim
            drawSoftRadial(pos, rad, MW_RIFT_DARK, darkA, darkA * 0.38f, 0.40f)
        }
        val starCount = (4 + (bright * 8f).roundToInt()).coerceIn(4, 12)
        for (k in 0 until starCount) {
            val u1 = hash01(seed + 51 + k * 13).coerceAtLeast(0.001f); val u2 = hash01(seed + 52 + k * 13)
            val lat = (sqrt(-2f * ln(u1)) * cos(6.283185f * u2) * bandR * 0.44f).coerceIn(-bandR * 1.2f, bandR * 1.2f)
            val t = hash01(seed + 53 + k * 13)
            val pos = Offset(p1.x + tx * segLen * t + nx * lat, p1.y + ty * segLen * t + ny * lat)
            if (pos.x !in -4f..(size.width + 4f) || pos.y !in -4f..(size.height + 4f)) continue
            val sa = ((0.18f + hash01(seed + 55 + k * 13) * 0.44f) * (0.72f + 0.28f * bright) * dim).coerceIn(0.14f, 0.64f)
            drawCircle(MW_STAR_TINTS[((seed + k) ushr 4) and 3].copy(alpha = sa), (0.30f + hash01(seed + 54 + k * 13) * 0.52f) * density, pos)
        }
    }
}

private fun DrawScope.drawEclipticArc(runs: List<List<Pair<Double, Double>>>, toPx: (Double, Double) -> Offset) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 7.dp.toPx()), 0f)
    for (run in runs) {
        if (run.size < 2) continue
        val path = Path().apply {
            val p0 = toPx(run[0].first, run[0].second); moveTo(p0.x, p0.y)
            for (i in 1 until run.size) { val pt = toPx(run[i].first, run[i].second); lineTo(pt.x, pt.y) }
        }
        drawPath(path, LunariumColors.AccentGold.copy(alpha = 0.20f), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash))
    }
}

private fun DrawScope.drawHorizonAndGround(runs: List<List<Pair<Double, Double>>>, toPx: (Double, Double) -> Offset) {
    for (run in runs) {
        if (run.size < 2) continue
        val groundPath = Path(); val linePath = Path(); val first = toPx(run.first().first, run.first().second)
        linePath.moveTo(first.x, first.y); groundPath.moveTo(first.x, first.y)
        for (i in 1 until run.size) { val pt = toPx(run[i].first, run[i].second); linePath.lineTo(pt.x, pt.y); groundPath.lineTo(pt.x, pt.y) }
        val last = toPx(run.last().first, run.last().second)
        groundPath.lineTo(last.x, size.height + 40f); groundPath.lineTo(first.x, size.height + 40f); groundPath.close()
        drawPath(linePath, Color(0xFF284376).copy(alpha = 0.16f), style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(groundPath, Color(0xAA020308))
        drawPath(linePath, LunariumColors.AccentSilver.copy(alpha = 0.36f), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCatalogStar(
    star: SkyAtlasStar, pt: Offset, density: Float, timeSec: Float, reducedMotion: Boolean,
    emphasis: Float, showHeroLabel: Boolean, labelLayout: TextLayoutResult?,
) {
    val brightness = ((4.8f - star.mag.toFloat()) / 6.0f).coerceIn(0.16f, 1.0f)
    val phase = ((star.azDeg * 0.13) % 6.28).toFloat()
    val twinkle = if (reducedMotion) 1f else 0.90f + 0.10f * sin(timeSec * (1.1f + (star.id.hashCode() and 7) * 0.16f) + phase)
    val coreR = ((0.72f + brightness * 1.48f) * (1f + 0.42f * emphasis)) * density * (0.96f + 0.05f * twinkle)
    val baseColor = when (star.tint) {
        StarSpectralTint.WARM -> Color(0xFFFFF2D8); StarSpectralTint.WHITE -> Color(0xFFF7FAFF); StarSpectralTint.COOL -> Color(0xFFDFEBFF)
    }
    val haloTint = if (star.tint == StarSpectralTint.WARM) Color(0xFFFFF2D8) else Color(0xFFCEDDFF)
    val haloAlpha = ((0.14f + brightness * 0.14f) + emphasis * (0.18f + brightness * 0.18f)) * twinkle
    drawSoftRadial(pt, coreR * (2.6f + 1.4f * emphasis), haloTint, haloAlpha, haloAlpha * 0.32f, 0.35f)
    val glintFactor = if (star.mag <= 0.9) max(0.24f, emphasis) else if (star.mag <= 2.1) emphasis else 0f
    if (glintFactor > 0.04f) {
        val arm = coreR * (2.5f + brightness * 1.8f); val strokeW = max(0.9f, (0.65f + brightness * 0.35f) * density)
        val stops = listOf(Color.Transparent, haloTint.copy(alpha = (0.42f + brightness * 0.34f) * glintFactor * twinkle), Color.Transparent)
        drawLine(Brush.linearGradient(stops, Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y)), Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y), strokeW, StrokeCap.Round)
        drawLine(Brush.linearGradient(stops, Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm)), Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm), strokeW, StrokeCap.Round)
    }
    drawCircle(baseColor.copy(alpha = (0.66f + brightness * 0.26f + emphasis * 0.08f).coerceIn(0.66f, 1f)), coreR, pt)
    if (star.mag <= 2.2) drawCircle(Color.White.copy(alpha = (0.72f + brightness * 0.28f).coerceAtMost(1f)), coreR * 0.45f, pt)
    if (showHeroLabel && labelLayout != null) {
        drawText(labelLayout, alpha = 0.72f + 0.28f * emphasis, topLeft = Offset(pt.x + coreR + 4.dp.toPx(), pt.y - labelLayout.size.height * 0.5f))
    }
}

private fun DrawScope.drawAtlasMoon(moon: SkyAtlasMoon, labelLayout: TextLayoutResult, toPx: (Double, Double) -> Offset) {
    if (moon.inViewport && moon.isAboveHorizon) {
        val pos = toPx(moon.sx, moon.sy); val r = 10.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(LunariumColors.ScrubGold.copy(alpha = 0.44f), Color.Transparent), pos, r * 3.1f), r * 3.1f, pos)
        drawCircle(Color(0xFF151926), r, pos)
        if (moon.illum > 0.015) {
            val waxing = moon.phase < 0.5; val tx = (r * abs(2f * moon.illum.toFloat() - 1f)).coerceAtLeast(0.5f)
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
        val padX = 28.dp.toPx(); val padTop = 96.dp.toPx(); val padBot = 112.dp.toPx()
        val cx = size.width * 0.5f; val cy = size.height * 0.5f
        val dx = cos(moon.edgeAngleRad).toFloat(); val dy = sin(moon.edgeAngleRad).toFloat()
        val maxRx = (size.width * 0.5f - padX).coerceAtLeast(20f); val maxRy = (size.height * 0.5f - max(padTop, padBot)).coerceAtLeast(20f)
        val t = min(if (abs(dx) > 1e-3f) maxRx / abs(dx) else 1e6f, if (abs(dy) > 1e-3f) maxRy / abs(dy) else 1e6f)
        val edgePt = Offset(cx + dx * t, (cy + dy * t).coerceIn(padTop, size.height - padBot))
        val tip = Offset(edgePt.x + dx * 6.dp.toPx(), edgePt.y + dy * 6.dp.toPx()); val perpX = -dy; val perpY = dx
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
