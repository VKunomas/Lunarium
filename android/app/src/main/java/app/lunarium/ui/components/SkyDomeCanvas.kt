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
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

const val COMPASS_PAN_DISENGAGE_DP = 34f
const val COMPASS_PINCH_GRACE_MS = 80L

internal fun shouldDisengageCompassOnPan(
    compassActive: Boolean,
    pressedCount: Int,
    hadMultiTouch: Boolean,
    accumPanPx: Float,
    density: Float,
    elapsedSinceDownMs: Long,
    panDeltaX: Float,
): Boolean {
    if (pressedCount != 1 || hadMultiTouch || abs(panDeltaX) <= 0.05f) return false
    if (!compassActive) return accumPanPx > 0.2f
    return elapsedSinceDownMs >= COMPASS_PINCH_GRACE_MS &&
        accumPanPx >= COMPASS_PAN_DISENGAGE_DP * density
}

@Composable
fun SkyAtlasFullScreenCanvas(
    frame: SkyAtlasFrame,
    lang: AppLanguage,
    showConstellationLines: Boolean,
    blueSpaceBackdrop: Boolean = false,
    compassActive: Boolean = false,
    onPanZoom: (dAzDeg: Double, dAltDeg: Double, zoomFactor: Float) -> Unit,
    onDoubleTapReset: () -> Unit,
    modifier: Modifier = Modifier,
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
            MoonTextureCache.renderMoonImageBitmap(context, 384, frame.moon.phase, frame.moon.illum, subsolarLatDeg)
        }
    }
    val milkyWayTexture by produceState<MilkyWayTexture?>(
        initialValue = SkyMilkyWayTextureCache.peekCached(),
    ) {
        value = withContext(Dispatchers.IO) {
            SkyMilkyWayTextureCache.load(context)
        }
    }
    val guestAnchorAz = remember { frame.viewAzDeg }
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
    val currentCompassActive by rememberUpdatedState(compassActive)

    Canvas(
        modifier = modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { currentReset() }) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val firstDownUptime = firstDown.uptimeMillis
                    var hadMultiTouch = false
                    var accumPanPx = 0f
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            hadMultiTouch = true; accumPanPx = 0f
                            val zoom = event.calculateZoom()
                            if (abs(zoom - 1f) > 0.002f) {
                                currentPanZoom(0.0, 0.0, zoom)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (pressed == 1 && !hadMultiTouch) {
                            val pan = event.calculatePan()
                            accumPanPx += abs(pan.x)
                            val nowUptime = event.changes.firstOrNull { it.pressed }?.uptimeMillis ?: firstDownUptime
                            val elapsedMs = (nowUptime - firstDownUptime).coerceAtLeast(0L)
                            if (shouldDisengageCompassOnPan(currentCompassActive, pressed, hadMultiTouch, accumPanPx, density, elapsedMs, pan.x)) {
                                val scaleDim = max(1f, min(size.width, size.height) * 0.5f)
                                val degPerPx = (currentFov * 0.54) / scaleDim
                                val cosAlt = cos(Math.toRadians(currentAlt)).coerceAtLeast(0.28)
                                currentPanZoom(-(pan.x * degPerPx) / cosAlt, 0.0, 1f)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val cx = size.width * 0.5f; val cy = size.height * 0.5f
        val halfSpan = min(size.width, size.height) * 0.5f
        if (blueSpaceBackdrop) {
            drawRect(Color(0xFF030612))
            drawRect(Brush.radialGradient(listOf(Color(0xFF0D1B3D).copy(alpha = 0.40f), Color(0xFF060C1E).copy(alpha = 0.16f), Color.Transparent), Offset(cx, cy * 0.85f), max(size.width, size.height) * 0.85f))
        } else {
            drawRect(Color(0xFF000000))
            drawRect(Brush.verticalGradient(0.0f to Color.Transparent, 0.76f to Color.Transparent, 1.0f to Color(0xFF070709).copy(alpha = 0.52f)))
        }
        fun toPx(sx: Double, sy: Double): Offset = Offset(cx + sx.toFloat() * halfSpan, cy + sy.toFloat() * halfSpan)

        drawStarryMilkyWay(
            milkyWayTexture = milkyWayTexture,
            epochMillis = frame.epochMillis,
            latDeg = frame.latDeg,
            lonDeg = frame.lonDeg,
            viewAzDeg = frame.viewAzDeg,
            viewAltDeg = frame.viewAltDeg,
            fovDeg = frame.fovDeg,
            emphasis = constellationEmphasis,
            blueSpaceBackdrop = blueSpaceBackdrop,
        )
        drawBackgroundDust(frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg, density, timeSec, reducedMotion, constellationEmphasis)
        drawEclipticArc(frame.eclipticRuns, eclipticLabelLayout, eclipticLabelSpot, ::toPx)
        drawBodyTrajectories(frame, moonTrajectory, planetTrajectories, density, ::toPx)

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
