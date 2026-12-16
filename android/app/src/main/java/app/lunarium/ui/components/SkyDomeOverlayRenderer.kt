package app.lunarium.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint as NativePaint
import android.graphics.Shader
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
import kotlin.random.Random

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

internal object MilkyWayTextureCache {
    private const val W = 512
    private const val H = 128

    @Volatile
    private var cached: Bitmap? = null
    @Volatile
    private var cachedShader: BitmapShader? = null

    fun getBitmapAndShader(): Pair<Bitmap, BitmapShader> {
        val existingB = cached; val existingS = cachedShader
        if (existingB != null && existingS != null) return existingB to existingS
        synchronized(this) {
            val b2 = cached; val s2 = cachedShader
            if (b2 != null && s2 != null) return b2 to s2
            val bmp = buildPhotographicBand()
            val shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP)
            cached = bmp; cachedShader = shader
            return bmp to shader
        }
    }

    private fun periodicNoise(u: Float, yScaled: Float, periodX: Int, seedOffset: Int): Float {
        val x = u * periodX
        val xi = floor(x).toInt(); val yi = floor(yScaled).toInt()
        val fx = x - xi; val fy = yScaled - yi
        val sx = fx * fx * (3f - 2f * fx); val sy = fy * fy * (3f - 2f * fy)
        val x0 = ((xi % periodX) + periodX) % periodX; val x1 = (x0 + 1) % periodX
        val n00 = skyOverlayHash01(x0 * 73856093 xor yi * 19349663 xor seedOffset)
        val n10 = skyOverlayHash01(x1 * 73856093 xor yi * 19349663 xor seedOffset)
        val n01 = skyOverlayHash01(x0 * 73856093 xor (yi + 1) * 19349663 xor seedOffset)
        val n11 = skyOverlayHash01(x1 * 73856093 xor (yi + 1) * 19349663 xor seedOffset)
        return (n00 + (n10 - n00) * sx) + ((n01 + (n11 - n01) * sx) - (n00 + (n10 - n00) * sx)) * sy
    }

    private fun fbm(u: Float, yBase: Float, basePeriodX: Int, seedOffset: Int): Float {
        var sum = 0f; var amp = 0.50f; var p = basePeriodX; var y = yBase
        for (oct in 0..4) {
            sum += periodicNoise(u, y, p, seedOffset + oct * 1013) * amp
            p *= 2; y *= 2f; amp *= 0.5f
        }
        return sum
    }

    private fun buildPhotographicBand(): Bitmap {
        val pixels = IntArray(W * H)
        val dustMask = FloatArray(W * H)
        for (py in 0 until H) {
            val d = (py.toFloat() / (H - 1) - 0.5f) * 2f
            val edgeFade = (1f - d * d).coerceAtLeast(0f).pow(1.45f)
            val row = py * W
            for (px in 0 until W) {
                val u = px.toFloat() / W
                val lonRad = u * 2.0 * PI
                val coreBoost = (0.5 + 0.5 * cos(lonRad)).toFloat().pow(1.85f)
                val armWave = (0.5 + 0.5 * cos((lonRad - 1.22) * 2.0)).toFloat()
                val lonBright = (0.34f + 0.52f * coreBoost + 0.16f * armWave).coerceIn(0.30f, 1f)

                val warpU = u + 0.045f * (fbm(u, d * 2.6f + 1.3f, 8, 503) - 0.5f)
                val warpD = d + 0.28f * (fbm(u, d * 3.2f + 4.7f, 12, 709) - 0.5f)

                // Galactic Bulge swells wider around the core
                val bulgeSwell = 1f + 0.36f * coreBoost
                val wVar = (0.82f + 0.34f * fbm(warpU, 1.7f, 6, 311)) * bulgeSwell
                val latEnv = exp(-d * d * (3.8f / (wVar * wVar))) * edgeFade

                // Jagged, branching dark interstellar dust filaments (Great Rift)
                val riftMain = abs(warpD - 0.05f * sin(u * 4f * PI.toFloat() + 0.6f))
                val riftBranch = abs(warpD + 0.18f - 0.34f * fbm(warpU, d * 2.4f + 9.2f, 16, 1301))
                val riftZone = 0.44f + 0.56f * (0.5 + 0.5 * cos(lonRad - 0.42)).toFloat()
                val ridgeNoise = fbm(warpU, (warpD + 2f) * 4.4f, 16, 1777)
                val fineDust = fbm(warpU, (warpD + 5f) * 7.8f, 32, 2411)
                val mainCut = exp(-riftMain * riftMain * 34f) * (0.38f + 0.72f * ridgeNoise)
                val branchCut = exp(-riftBranch * riftBranch * 58f) * (0.35f + 0.65f * fineDust)
                val marbleCut = ((fineDust - 0.54f) * 2.2f).coerceIn(0f, 1f) * exp(-d * d * 4.5f)
                val transmission = (1f - riftZone * (0.62f * mainCut + 0.44f * branchCut + 0.28f * marbleCut)).coerceIn(0.12f, 1f)

                // Irregular mottled star-cloud knots + rosy-peach H-II nebula wisps
                val cloud = fbm(warpU, (warpD + 3f) * 3.4f, 12, 419)
                val wisps = fbm(warpU, (warpD + 7f) * 7.0f, 24, 823)
                val knots = (0.45f + 0.78f * cloud + 0.36f * wisps).pow(1.22f).coerceIn(0f, 1.35f)
                val h2Mask = ((fbm(warpU, (warpD + 11f) * 9.5f, 32, 3109) - 0.67f) * 4.8f).coerceIn(0f, 1f) * latEnv * lonBright * transmission

                val density = (latEnv * lonBright * knots * transmission).coerceIn(0f, 1f)
                dustMask[row + px] = latEnv * lonBright * transmission

                val bulgeWarm = (coreBoost * exp(-d * d * 2.6f)).coerceIn(0f, 1f)
                val wingW = (abs(d) * 1.15f).coerceIn(0f, 1f)
                val r = (232f + 14f * bulgeWarm + 12f * h2Mask - 28f * wingW).roundToInt().coerceIn(0, 255)
                val g = (236f + 6f * bulgeWarm - 2f * h2Mask - 24f * wingW).roundToInt().coerceIn(0, 255)
                val b = (244f - 12f * bulgeWarm - 6f * h2Mask - 14f * wingW).roundToInt().coerceIn(0, 255)
                val a = (density * 106f).roundToInt().coerceIn(0, 126)
                pixels[row + px] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val rng = Random(9011)
        for (i in 0 until 2600) {
            val px = rng.nextInt(W); val py = rng.nextInt(H)
            val mask = dustMask[py * W + px]
            if (rng.nextFloat() > mask * 1.25f) continue
            val sa = ((0.20f + rng.nextFloat() * 0.60f) * mask.coerceIn(0.18f, 1f) * 215f).roundToInt().coerceIn(18, 190)
            val tint = i % 5
            val sr = if (tint == 4) 252 else if (tint == 2) 248 else 236
            val sg = if (tint == 4) 246 else if (tint == 2) 250 else 242
            val sb = if (tint == 4) 236 else 255
            val idx = py * W + px
            val dst = pixels[idx]
            if (sa > ((dst ushr 24) and 0xFF)) pixels[idx] = (sa shl 24) or (sr shl 16) or (sg shl 8) or sb
        }
        return Bitmap.createBitmap(pixels, W, H, Bitmap.Config.ARGB_8888)
    }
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

internal fun DrawScope.drawAtlasMilkyWay(
    nodes: List<SkyAtlasMilkyWayNode?>, mwTex: Pair<Bitmap, BitmapShader>?, halfSpan: Float, fovDeg: Double, emphasis: Float, toPx: (Double, Double) -> Offset,
) {
    val (bmp, shader) = mwTex ?: return
    val halfW = halfSpan * 0.56f * (78.0 / fovDeg).toFloat().coerceIn(0.68f, 1.85f)
    val dim = 1f - 0.24f * emphasis
    val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG or NativePaint.FILTER_BITMAP_FLAG).apply {
        this.shader = shader
        this.alpha = (232f * dim).roundToInt().coerceIn(0, 255)
    }
    val bmpW = bmp.width.toFloat(); val bmpH = bmp.height.toFloat()

    var i = 0
    while (i < nodes.size) {
        if (nodes[i] == null) { i++; continue }
        val runStart = i
        while (i < nodes.size && nodes[i] != null) i++
        val count = i - runStart
        if (count < 2) continue

        val verts = FloatArray(count * 4)
        val texs = FloatArray(count * 4)
        var unwrappedLon = nodes[runStart]!!.galLonDeg
        var prevPx = toPx(nodes[runStart]!!.sx, nodes[runStart]!!.sy)
        for (k in 0 until count) {
            val node = nodes[runStart + k]!!
            if (k > 0) {
                var dLon = node.galLonDeg - nodes[runStart + k - 1]!!.galLonDeg
                if (dLon < -180f) dLon += 360f else if (dLon > 180f) dLon -= 360f
                unwrappedLon += dLon
            }
            val pt = if (k == 0) prevPx else toPx(node.sx, node.sy)
            val nextPt = if (k + 1 < count) toPx(nodes[runStart + k + 1]!!.sx, nodes[runStart + k + 1]!!.sy) else pt
            val dx = nextPt.x - prevPx.x; val dy = nextPt.y - prevPx.y
            val len = hypot(dx, dy).coerceAtLeast(1e-3f)
            val nx = -dy / len; val ny = dx / len
            val w = halfW * (0.94f + 0.16f * node.brightness)
            val vi = k * 4
            verts[vi] = pt.x + nx * w; verts[vi + 1] = pt.y + ny * w
            verts[vi + 2] = pt.x - nx * w; verts[vi + 3] = pt.y - ny * w
            val uPx = (unwrappedLon / 360f) * bmpW
            texs[vi] = uPx; texs[vi + 1] = 0f
            texs[vi + 2] = uPx; texs[vi + 3] = bmpH
            prevPx = pt
        }
        drawContext.canvas.nativeCanvas.drawVertices(
            NativeCanvas.VertexMode.TRIANGLE_STRIP,
            verts.size, verts, 0, texs, 0, null, 0, null, 0, 0, paint,
        )
    }
}

internal fun DrawScope.drawAtlasMoon(
    moon: SkyAtlasMoon, moonBitmap: ImageBitmap?, fovDeg: Double, labelLayout: TextLayoutResult, toPx: (Double, Double) -> Offset,
) {
    val padX = 24.dp.toPx(); val padTop = 84.dp.toPx(); val padBot = 104.dp.toPx()
    val pos = toPx(moon.sx, moon.sy)
    val onScreen = moon.inViewport && moon.isAboveHorizon &&
        pos.x in padX..(size.width - padX) && pos.y in padTop..(size.height - padBot)
    if (onScreen) {
        val r = 15.5.dp.toPx() * (78.0 / fovDeg).toFloat().coerceIn(0.88f, 1.32f)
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
        val rightSpace = size.width - (pos.x + r + 8.dp.toPx())
        val lx = if (rightSpace >= labelLayout.size.width + 10.dp.toPx()) pos.x + r + 7.dp.toPx()
        else (pos.x - r - 7.dp.toPx() - labelLayout.size.width).coerceAtLeast(10.dp.toPx())
        val ly = (pos.y - labelLayout.size.height * 0.5f).coerceIn(padTop, size.height - padBot - labelLayout.size.height)
        drawText(labelLayout, topLeft = Offset(lx, ly))
    } else {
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
        drawPath(arrow, LunariumColors.AccentGold.copy(alpha = 0.85f))
        val lx = (edgePt.x - dx * 28.dp.toPx() - labelLayout.size.width * 0.5f).coerceIn(12f, size.width - labelLayout.size.width - 12f)
        val ly = (edgePt.y - dy * 18.dp.toPx() - labelLayout.size.height * 0.5f).coerceIn(padTop, size.height - padBot - labelLayout.size.height)
        drawText(labelLayout, topLeft = Offset(lx, ly))
    }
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
