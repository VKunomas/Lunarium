package app.lunarium.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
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
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*
import kotlin.random.Random

private data class DustGrain(val azDeg: Float, val altDeg: Float, val rDp: Float, val alpha: Float, val phase: Float, val color: Color)

private data class EclipticLabelSpot(val sx: Double, val sy: Double, val tsx1: Double, val tsy1: Double, val tsx2: Double, val tsy2: Double)

private val DUST_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFD2E1FF), Color(0xFFBBD2FF), Color(0xFFFFECC9), Color(0xFFE6ECF8))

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
        val label = SkyDomeMath.formatMoonAltitudeLabel(frame.moon.altDeg, isRu)
        textMeasurer.measure(label, TextStyle(color = LunariumColors.ScrubGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold))
    }
    val eclipticLabelLayout = remember(isRu, density) {
        val st = TextStyle(color = LunariumColors.AccentGold.copy(alpha = 0.65f), fontSize = 9.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.7.sp)
        textMeasurer.measure(if (isRu) "Эклиптика" else "Ecliptic", st)
    }
    val planetLayouts = remember(lang, density) {
        val copy = astroCopyFor(lang)
        val st = TextStyle(color = LunariumColors.Text.copy(alpha = 0.92f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
        SkyPlanet.entries.associateWith { p -> textMeasurer.measure(copy.planetName(p), st) }
    }
    val subsolarLatDeg = remember(frame.epochMillis / 3_600_000L) {
        LunarLibrationAndBinocularsMath.computeLibration(frame.epochMillis).subsolarLatDeg
    }
    val moonBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = MoonLighting.quantizePhaseKey(frame.moon.phase, frame.moon.illum),
        key2 = (subsolarLatDeg * 10.0).roundToInt(),
    ) {
        value = withContext(Dispatchers.Default) {
            MoonTextureCache.renderMoonImageBitmap(context, 160, frame.moon.phase, frame.moon.illum, subsolarLatDeg)
        }
    }
    val milkyWayTex by produceState<Pair<Bitmap, BitmapShader>?>(initialValue = null) {
        value = withContext(Dispatchers.Default) { MilkyWayTextureCache.getBitmapAndShader() }
    }
    val guestAnchorAz = remember { frame.viewAzDeg }
    val projectedDust = remember(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) {
        SKY_DUST_GRAINS.mapNotNull { g ->
            SkyDomeMath.projectHorizontalToAtlas(g.altDeg.toDouble(), g.azDeg.toDouble(), frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg)
                ?.let { (sx, sy) -> g to Offset(sx.toFloat(), sy.toFloat()) }
        }
    }
    val moonTrajectory = remember(frame.epochMillis, frame.latDeg, frame.lonDeg, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) {
        SkyDomeTrajectoryMath.moonTrajectory(frame.epochMillis, frame.latDeg, frame.lonDeg, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg)
    }
    val planetTrajectories = remember(frame.epochMillis, frame.latDeg, frame.lonDeg, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, frame.planets) {
        SkyDomeTrajectoryMath.visiblePlanetTrajectories(frame.epochMillis, frame.latDeg, frame.lonDeg, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, frame.planets)
    }
    val eclipticAnchorLambda = remember(frame.epochMillis, frame.latDeg, frame.lonDeg) {
        val jde = MoonCalculator.epochMillisToJde(frame.epochMillis)
        val lst = SkyDomeMath.localSiderealDeg(frame.epochMillis, frame.lonDeg)
        var peakLam = 0.0
        var peakAlt = Double.NEGATIVE_INFINITY
        for (step in 0 until 60) {
            val lam = step * 6.0
            val alt = SkyDomeMath.eclipticToHorizontal(lam, 0.0, jde, frame.latDeg, lst).altDeg
            if (alt > peakAlt) { peakAlt = alt; peakLam = lam }
        }
        val moonLam = LunarDistanceAndEvents.eclipticPositionJde(jde).lambdaDeg
        val dLam = abs(((peakLam - moonLam + 540.0) % 360.0) - 180.0)
        if (dLam < 16.0) {
            val plusLam = LunarDistanceAndEvents.normalizeDeg(peakLam + 22.0)
            val minusLam = LunarDistanceAndEvents.normalizeDeg(peakLam - 22.0)
            val altPlus = SkyDomeMath.eclipticToHorizontal(plusLam, 0.0, jde, frame.latDeg, lst).altDeg
            val altMinus = SkyDomeMath.eclipticToHorizontal(minusLam, 0.0, jde, frame.latDeg, lst).altDeg
            if (altPlus >= altMinus) plusLam else minusLam
        } else {
            peakLam
        }
    }
    val eclipticLabelSpot = remember(frame.epochMillis, frame.latDeg, frame.lonDeg, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, eclipticAnchorLambda) {
        val jde = MoonCalculator.epochMillisToJde(frame.epochMillis)
        val lst = SkyDomeMath.localSiderealDeg(frame.epochMillis, frame.lonDeg)
        val center = SkyDomeMath.eclipticToHorizontal(eclipticAnchorLambda, 0.0, jde, frame.latDeg, lst)
        if (center.altDeg < 2.0) return@remember null
        val anchorProj = SkyDomeMath.atlasProjector(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, maxAbsSx = 1.95, maxAbsSy = 2.95, minForwardDot = 0.04)
        val p0 = anchorProj(center.altDeg, center.azDeg) ?: return@remember null
        val tanProj = SkyDomeMath.atlasProjector(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, maxAbsSx = 2.5, maxAbsSy = 3.5, minForwardDot = 0.02)
        val h1 = SkyDomeMath.eclipticToHorizontal(eclipticAnchorLambda - 3.0, 0.0, jde, frame.latDeg, lst)
        val h2 = SkyDomeMath.eclipticToHorizontal(eclipticAnchorLambda + 3.0, 0.0, jde, frame.latDeg, lst)
        val p1 = tanProj(h1.altDeg, h1.azDeg) ?: p0
        val p2 = tanProj(h2.altDeg, h2.azDeg) ?: p0
        EclipticLabelSpot(p0.first, p0.second, p1.first, p1.second, p2.first, p2.second)
    }
    val horizonSilhouette = remember(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) {
        projectHorizonSilhouette(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, HorizonTheme.HILLS_AND_PINES)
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
                                val mostlyHoriz = abs(pan.x) >= abs(pan.y) * 0.85f
                                val effPanY = if (mostlyHoriz) 0f else pan.y * 0.32f
                                currentPanZoom(-(pan.x * degPerPx) / cosAlt, effPanY * degPerPx, zoom)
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
        drawAtlasMilkyWay(frame.milkyWayNodes, milkyWayTex, halfSpan, frame.fovDeg, constellationEmphasis, ::toPx)
        drawEclipticArc(frame.eclipticRuns, eclipticLabelLayout, eclipticLabelSpot, ::toPx)
        drawBodyTrajectories(moonTrajectory, planetTrajectories, ::toPx)

        if (constellationEmphasis > 0.01f) {
            val lineColor = Color(0xFFE6ECF8).copy(alpha = 0.46f * constellationEmphasis)
            val lineW = 1.15.dp.toPx()
            for (seg in frame.segments) drawLine(lineColor, toPx(seg.sx1, seg.sy1), toPx(seg.sx2, seg.sy2), strokeWidth = lineW, cap = StrokeCap.Round)
        }

        val showHeroLabels = frame.fovDeg < 62.0 || (constellationEmphasis > 0.25f && frame.fovDeg < 76.0)
        for (star in frame.stars) {
            val pt = toPx(star.sx, star.sy)
            if (pt.x in -30f..(size.width + 30f) && pt.y in -30f..(size.height + 30f)) {
                drawCatalogStar(star, pt, density, timeSec, reducedMotion, constellationEmphasis, showHeroLabel = false, labelLayout = null)
            }
        }
        drawHorizonSilhouette(horizonSilhouette, ::toPx)
        drawAtlasSkyGuests(frame, guestAnchorAz, timeSec, reducedMotion, density, ::toPx)
        if (showHeroLabels) {
            for (star in frame.stars) {
                if (star.altDeg < 1.8) continue
                val layout = heroStarLayouts[star.id] ?: continue
                val pt = toPx(star.sx, star.sy)
                if (pt.x in -30f..(size.width + 30f) && pt.y in -30f..(size.height + 30f)) {
                    val brightness = ((4.8f - star.mag.toFloat()) / 6.0f).coerceIn(0.16f, 1.0f)
                    val coreR = ((0.72f + brightness * 1.48f) * (1f + 0.42f * constellationEmphasis)) * density
                    drawText(layout, alpha = 0.72f + 0.28f * constellationEmphasis, topLeft = Offset(pt.x + coreR + 4.dp.toPx(), pt.y - layout.size.height * 0.5f))
                }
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
        drawAtlasPlanets(frame.planets, planetLayouts, density, timeSec, reducedMotion, ::toPx)
        drawAtlasMoon(frame.moon, moonBitmap, frame.fovDeg, moonLabelLayout, ::toPx)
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

private fun DrawScope.drawEclipticArc(
    runs: List<List<Pair<Double, Double>>>,
    labelLayout: TextLayoutResult,
    labelSpot: EclipticLabelSpot?,
    toPx: (Double, Double) -> Offset,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(0.5.dp.toPx(), 8.dp.toPx()), 0f)
    for (run in runs) {
        if (run.size < 2) continue
        val path = Path().apply {
            val p0 = toPx(run[0].first, run[0].second); moveTo(p0.x, p0.y)
            for (i in 1 until run.size) { val pt = toPx(run[i].first, run[i].second); lineTo(pt.x, pt.y) }
        }
        drawPath(path, LunariumColors.AccentGold.copy(alpha = 0.28f), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash))
    }
    if (labelSpot != null) {
        val pt = toPx(labelSpot.sx, labelSpot.sy)
        val marginX = labelLayout.size.width * 0.5f + 12.dp.toPx()
        if (pt.x in marginX..(size.width - marginX) && pt.y in 68.dp.toPx()..(size.height - 56.dp.toPx())) {
            val t1 = toPx(labelSpot.tsx1, labelSpot.tsy1)
            val t2 = toPx(labelSpot.tsx2, labelSpot.tsy2)
            val dx = t2.x - t1.x; val dy = t2.y - t1.y
            var ang = if (hypot(dx, dy) > 0.5f) (atan2(dy, dx) * 180.0 / PI).toFloat() else 0f
            if (ang > 90f) ang -= 180f else if (ang <= -90f) ang += 180f
            val rad = ang * PI.toFloat() / 180f
            val pivot = Offset(pt.x + sin(rad) * 9.dp.toPx(), pt.y - cos(rad) * 9.dp.toPx())
            withTransform({ rotate(ang, pivot) }) {
                drawText(labelLayout, topLeft = Offset(pivot.x - labelLayout.size.width * 0.5f, pivot.y - labelLayout.size.height * 0.5f))
            }
        }
    }
}

private fun DrawScope.drawBodyTrajectories(
    moonTrajectory: BodyTrajectory,
    planetTrajectories: List<Pair<SkyPlanet, BodyTrajectory>>,
    toPx: (Double, Double) -> Offset,
) {
    val planetDash = PathEffect.dashPathEffect(floatArrayOf(0.4.dp.toPx(), 8.5.dp.toPx()), 0f)
    val planetStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, pathEffect = planetDash)
    val planetColor = Color.White.copy(alpha = 0.24f)
    for ((_, traj) in planetTrajectories) {
        drawTrajectoryRuns(traj.runs, planetColor, planetStroke, toPx)
    }

    val moonDash = PathEffect.dashPathEffect(floatArrayOf(0.5.dp.toPx(), 7.5.dp.toPx()), 0f)
    val moonStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = moonDash)
    drawTrajectoryRuns(moonTrajectory.runs, Color.White.copy(alpha = 0.38f), moonStroke, toPx)
}

private fun DrawScope.drawTrajectoryRuns(
    runs: List<List<TrajectoryPoint>>,
    color: Color,
    stroke: Stroke,
    toPx: (Double, Double) -> Offset,
) {
    for (run in runs) {
        if (run.size < 2) continue
        val path = Path().apply {
            val p0 = toPx(run[0].sx, run[0].sy); moveTo(p0.x, p0.y)
            for (i in 1 until run.size) { val pt = toPx(run[i].sx, run[i].sy); lineTo(pt.x, pt.y) }
        }
        drawPath(path, color, style = stroke)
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
    drawSoftSkyRadial(pt, coreR * (2.6f + 1.4f * emphasis), haloTint, haloAlpha, 0.32f)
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
