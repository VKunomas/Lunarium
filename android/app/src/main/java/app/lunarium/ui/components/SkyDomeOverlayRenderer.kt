package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

internal data class EclipticLabelSpot(val sx: Double, val sy: Double, val tsx1: Double, val tsy1: Double, val tsx2: Double, val tsy2: Double)

private data class PlanetVisual(val coreColor: Color, val haloColor: Color, val radiusDp: Float, val glare: Float, val hasRing: Boolean = false)

private fun visualForPlanet(planet: SkyPlanet): PlanetVisual = when (planet) {
    SkyPlanet.MERCURY -> PlanetVisual(Color(0xFFE0D6C8), Color(0xFFD8CCB8), 2.3f, 0.25f)
    SkyPlanet.VENUS -> PlanetVisual(Color(0xFFFFFAEB), Color(0xFFFFECC2), 3.6f, 0.92f)
    SkyPlanet.MARS -> PlanetVisual(Color(0xFFE99268), Color(0xFFD87246), 2.85f, 0.45f)
    SkyPlanet.JUPITER -> PlanetVisual(Color(0xFFF7E8C9), Color(0xFFEAD3A4), 3.3f, 0.78f)
    SkyPlanet.SATURN -> PlanetVisual(Color(0xFFEDD9A4), Color(0xFFD8C084), 2.7f, 0.38f, hasRing = true)
}

internal fun skyOverlayHash01(seed: Int): Float {
    var x = seed xor (seed ushr 16)
    x *= 0x7feb352d; x = x xor (x ushr 15); x *= -0x7b965183; x = x xor (x ushr 16)
    return ((x ushr 8) and 0xFFFFFF) / 16777216f
}

internal const val ATLAS_MOON_REF_FOV_DEG = 78.0
internal const val ATLAS_MOON_BASE_RADIUS_DP = 15.5f

internal fun atlasMoonZoomScale(fovDeg: Double): Float {
    if (!fovDeg.isFinite()) return 1f
    val safeFov = fovDeg.coerceIn(SkyDomeMath.COMPASS_MIN_FOV_DEG, SkyDomeMath.MAX_ATLAS_FOV_DEG)
    return (ATLAS_MOON_REF_FOV_DEG / safeFov).toFloat()
}

internal fun DrawScope.atlasMoonRadiusPx(fovDeg: Double): Float =
    ATLAS_MOON_BASE_RADIUS_DP.dp.toPx() * atlasMoonZoomScale(fovDeg)

internal fun DrawScope.atlasPlanetClearancePx(planet: SkyPlanet, density: Float): Float {
    val vis = visualForPlanet(planet)
    return vis.radiusDp * density * (if (vis.hasRing) 2.2f else 1.35f) + 6.dp.toPx()
}

internal fun DrawScope.drawSoftSkyRadial(c: Offset, r: Float, col: Color, a0: Float, midScale: Float = 0.38f) {
    if (r <= 0.5f || a0 <= 0.001f) return
    drawCircle(
        Brush.radialGradient(
            0f to col.copy(alpha = a0),
            0.25f to col.copy(alpha = a0 * 0.72f),
            0.52f to col.copy(alpha = a0 * midScale),
            0.78f to col.copy(alpha = a0 * 0.10f),
            1f to Color.Transparent,
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )
}

internal fun DrawScope.drawEclipticArc(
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
            val t1 = toPx(labelSpot.tsx1, labelSpot.tsy1); val t2 = toPx(labelSpot.tsx2, labelSpot.tsy2)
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

internal fun DrawScope.drawBodyTrajectories(
    frame: SkyAtlasFrame,
    moonTrajectory: BodyTrajectory,
    planetTrajectories: List<Pair<SkyPlanet, BodyTrajectory>>,
    density: Float,
    toPx: (Double, Double) -> Offset,
) {
    val planetLookup = frame.planets.associateBy { it.planet }
    val planetDotR = 0.65.dp.toPx(); val planetStepPx = 8.8.dp.toPx()
    for ((planet, traj) in planetTrajectories) {
        val bodyCenter = planetLookup[planet]?.let { toPx(it.sx, it.sy) }
        drawTrajectoryDots(traj.runs, Color.White, 0.24f, planetDotR, planetStepPx, bodyCenter, atlasPlanetClearancePx(planet, density), toPx)
    }
    val moonCenter = if (frame.moon.inViewport && frame.moon.isAboveHorizon) toPx(frame.moon.sx, frame.moon.sy) else null
    drawTrajectoryDots(moonTrajectory.runs, Color.White, 0.40f, 0.85.dp.toPx(), 8.0.dp.toPx(), moonCenter, atlasMoonRadiusPx(frame.fovDeg) + 11.dp.toPx(), toPx)
}

private fun DrawScope.drawTrajectoryDots(
    runs: List<List<TrajectoryPoint>>, baseColor: Color, maxAlpha: Float,
    dotRadiusPx: Float, spacingPx: Float, bodyCenterPx: Offset?, clearancePx: Float,
    toPx: (Double, Double) -> Offset,
) {
    val outerFadePx = clearancePx + 14.dp.toPx()
    for (run in runs) {
        if (run.size < 2) continue
        var distAccum = 0f; var p0 = toPx(run[0].sx, run[0].sy); var alt0 = run[0].altDeg
        for (i in 1 until run.size) {
            val p1 = toPx(run[i].sx, run[i].sy); val alt1 = run[i].altDeg
            val segLen = hypot(p1.x - p0.x, p1.y - p0.y)
            if (segLen > 0.5f) {
                var posAlong = if (distAccum == 0f) 0f else spacingPx - distAccum
                while (posAlong <= segLen) {
                    val t = (posAlong / segLen).coerceIn(0f, 1f)
                    val px = p0.x + (p1.x - p0.x) * t; val py = p0.y + (p1.y - p0.y) * t
                    if (px in -8f..(size.width + 8f) && py in -8f..(size.height + 8f)) {
                        val alt = alt0 + (alt1 - alt0) * t
                        val horFade = ((alt / 10.0).coerceIn(0.0, 1.0)).toFloat().let { it * it * (3f - 2f * it) }
                        val bodyFade = if (bodyCenterPx == null) 1f else {
                            val d = hypot(px - bodyCenterPx.x, py - bodyCenterPx.y)
                            if (d < clearancePx) 0f else ((d - clearancePx) / (outerFadePx - clearancePx)).coerceIn(0f, 1f)
                        }
                        val a = maxAlpha * horFade * bodyFade
                        if (a > 0.015f) drawCircle(baseColor.copy(alpha = a), dotRadiusPx, Offset(px, py))
                    }
                    posAlong += spacingPx
                }
                distAccum = (segLen - (posAlong - spacingPx)).coerceIn(0f, spacingPx)
            }
            p0 = p1; alt0 = alt1
        }
    }
}

internal fun DrawScope.drawAtlasMoon(
    moon: SkyAtlasMoon, moonBitmap: ImageBitmap?, fovDeg: Double, labelLayout: TextLayoutResult, toPx: (Double, Double) -> Offset,
) {
    if (!moon.inViewport || !moon.isAboveHorizon) return
    val pos = toPx(moon.sx, moon.sy)
    val r = atlasMoonRadiusPx(fovDeg)
    val marginX = max(r * 3.2f, labelLayout.size.width * 0.5f) + 12.dp.toPx()
    val marginY = r * 3.2f + labelLayout.size.height + 16.dp.toPx()
    if (pos.x !in -marginX..(size.width + marginX) || pos.y !in -marginY..(size.height + marginY)) return

    drawCircle(
        Brush.radialGradient(
            listOf(LunariumColors.ScrubGold.copy(alpha = 0.28f), Color(0xFFA7BFE8).copy(alpha = 0.10f), Color.Transparent),
            pos, r * 3.1f,
        ),
        r * 3.1f, pos,
    )
    if (moonBitmap != null) {
        val fullSide = (r * 2f / MoonLighting.DISK_RADIUS_RATIO.toFloat()).roundToInt().coerceAtLeast(1)
        drawImage(
            image = moonBitmap,
            dstOffset = IntOffset((pos.x - fullSide * 0.5f).roundToInt(), (pos.y - fullSide * 0.5f).roundToInt()),
            dstSize = IntSize(fullSide, fullSide),
            filterQuality = FilterQuality.High,
        )
    } else {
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
    }
    // Anchor strictly to the Moon disk so label glides and exits smoothly without edge-clamping or flipping
    val lx = pos.x - labelLayout.size.width * 0.5f
    val ly = pos.y + r + 7.dp.toPx()
    drawText(labelLayout, topLeft = Offset(lx, ly))
}

internal fun DrawScope.drawAtlasPlanets(
    planets: List<SkyAtlasPlanet>, planetLayouts: Map<SkyPlanet, TextLayoutResult>,
    density: Float, timeSec: Float, reducedMotion: Boolean, toPx: (Double, Double) -> Offset,
) {
    for (p in planets) {
        val pt = toPx(p.sx, p.sy)
        if (pt.x !in -24f..(size.width + 24f) || pt.y !in -24f..(size.height + 24f)) continue
        val vis = visualForPlanet(p.planet)
        val pulse = if (reducedMotion) 1f else 0.94f + 0.06f * sin(timeSec * 0.9f + p.planet.ordinal * 1.4f)
        val r = vis.radiusDp * density * pulse
        drawSoftSkyRadial(pt, r * 3.8f, vis.haloColor, (0.28f + vis.glare * 0.16f) * pulse, 0.34f)
        if (vis.glare >= 0.65f) {
            val arm = r * (2.6f + vis.glare * 1.4f); val strokeW = max(1f, 0.9f * density)
            val stops = listOf(Color.Transparent, vis.coreColor.copy(alpha = 0.56f * vis.glare), Color.Transparent)
            drawLine(Brush.linearGradient(stops, Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y)), Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y), strokeW, StrokeCap.Round)
            drawLine(Brush.linearGradient(stops, Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm)), Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm), strokeW, StrokeCap.Round)
        }
        if (vis.hasRing) {
            withTransform({ rotate(-22f, pt) }) {
                drawOval(
                    color = vis.coreColor.copy(alpha = 0.72f),
                    topLeft = Offset(pt.x - r * 2.15f, pt.y - r * 0.62f),
                    size = Size(r * 4.3f, r * 1.24f),
                    style = Stroke(width = 1.05f * density),
                )
            }
        }
        drawCircle(vis.coreColor, r, pt)
        drawCircle(Color.White.copy(alpha = 0.88f), r * 0.44f, pt)

        val layout = planetLayouts[p.planet] ?: continue
        val pad = 5.5f * density + if (vis.hasRing) r * 1.1f else 0f
        val lx = if (pt.x + r + pad + layout.size.width <= size.width - 10f * density) pt.x + r + pad
        else (pt.x - r - pad - layout.size.width).coerceAtLeast(10f * density)
        val ly = (pt.y - layout.size.height * 0.5f).coerceIn(72f * density, (size.height - 96f * density - layout.size.height).coerceAtLeast(72f * density))
        drawText(layout, topLeft = Offset(lx, ly))
    }
}

internal fun DrawScope.drawAtlasSkyGuests(
    frame: SkyAtlasFrame, anchorAzDeg: Double, timeSec: Float, reducedMotion: Boolean, density: Float, toPx: (Double, Double) -> Offset,
) {
    if (reducedMotion) return
    val shiftedSat = timeSec - 3.2f
    if (shiftedSat >= 0f) {
        val cycle = 24f; val pass = 10.5f; val idx = (shiftedSat / cycle).toInt(); val inCycle = shiftedSat - idx * cycle
        if (inCycle <= pass) {
            val seed = idx * 9187 + 401; val p = (inCycle / pass).coerceIn(0f, 1f)
            val baseAz = if (idx == 0) anchorAzDeg else anchorAzDeg + (skyOverlayHash01(seed) - 0.5) * 140.0
            val spanAz = if (idx % 2 == 0) 58.0 else -58.0
            val alt0 = 36.0 + skyOverlayHash01(seed + 1) * 24.0; val alt1 = 38.0 + skyOverlayHash01(seed + 2) * 26.0
            SkyDomeMath.projectHorizontalToAtlas(alt0 + (alt1 - alt0) * p, baseAz + spanAz * (p - 0.5), frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg)?.let { proj ->
                val pt = toPx(proj.first, proj.second)
                if (pt.x in 0f..size.width && pt.y in 0f..size.height) {
                    val alpha = (0.88f * sin(PI.toFloat() * p).coerceIn(0f, 1f).pow(0.55f) * (0.84f + 0.16f * sin(p * 15f))).coerceIn(0f, 1f)
                    drawSoftSkyRadial(pt, 4.4f * density, Color(0xFFD6E4FF), 0.34f * alpha, 0.35f)
                    drawCircle(Color(0xFFF6F9FF).copy(alpha = alpha), 1.45f * density, pt)
                }
            }
        }
    }
    val shiftedMet = timeSec - 7.5f
    if (shiftedMet >= 0f) {
        val cycle = 18.5f; val dur = 0.78f; val idx = (shiftedMet / cycle).toInt(); val inCycle = shiftedMet - idx * cycle
        if (inCycle <= dur) {
            val seed = idx * 12997 + 77; val p = (inCycle / dur).coerceIn(0f, 1f)
            val az0 = anchorAzDeg + (skyOverlayHash01(seed) - 0.5) * 95.0
            val dAz = (if (skyOverlayHash01(seed + 1) < 0.5f) 1.0 else -1.0) * (14.0 + skyOverlayHash01(seed + 2) * 12.0)
            val alt0 = 46.0 + skyOverlayHash01(seed + 3) * 24.0
            val alt1 = (alt0 - 16.0 - skyOverlayHash01(seed + 4) * 10.0).coerceAtLeast(18.0)
            val tailP = (p - 0.26f).coerceAtLeast(0f)
            val hs = SkyDomeMath.projectHorizontalToAtlas(alt0 + (alt1 - alt0) * p, az0 + dAz * p, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) ?: return
            val ts = SkyDomeMath.projectHorizontalToAtlas(alt0 + (alt1 - alt0) * tailP, az0 + dAz * tailP, frame.viewAzDeg, frame.viewAltDeg, frame.fovDeg) ?: return
            val head = toPx(hs.first, hs.second); val tail = toPx(ts.first, ts.second)
            if (head.x in -40f..(size.width + 40f) && head.y in -40f..(size.height + 40f)) {
                val env = sin(PI.toFloat() * p).coerceIn(0f, 1f)
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFEAF2FF).copy(alpha = 0.62f * env)), tail, head), tail, head, 1.25f * density, StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = 0.85f * env), 1.3f * density, head)
            }
        }
    }
}
