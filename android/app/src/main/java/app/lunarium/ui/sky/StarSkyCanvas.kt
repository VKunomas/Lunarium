package app.lunarium.ui.sky

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import app.lunarium.ui.sky.StarDustField.drawDeepStarField
import kotlin.math.*
import kotlin.random.Random

private data class StarPt(val x: Float, val y: Float, val r: Float, val color: Color)
private data class StarLayer(val tileDp: Float, val parallaxDp: Float, val alpha: Float, val hero: Boolean, val pts: List<StarPt>)

private val STAR_LAYERS = listOf(
    StarLayer(400f, 48f, 0.58f, false, listOf(
        StarPt(20f, 30f, 1f, Color(0xFFFFFFFF)), StarPt(140f, 80f, 1f, Color(0xFFCFD8FF)),
        StarPt(230f, 160f, 1.5f, Color(0xFFFFFFFF)), StarPt(310f, 40f, 1f, Color(0xFFDFE6FF)),
        StarPt(90f, 220f, 1f, Color(0xFFFFFFFF)), StarPt(360f, 260f, 1.5f, Color(0xFFFFFFFF)),
        StarPt(40f, 330f, 1f, Color(0xFFCFD8FF)), StarPt(270f, 350f, 1f, Color(0xFFFFFFFF)),
    )),
    StarLayer(290f, 76f, 0.42f, false, listOf(
        StarPt(60f, 120f, 1f, Color(0xFFFFFFFF)), StarPt(180f, 260f, 1f, Color(0xFFE8ECFF)),
        StarPt(250f, 60f, 1.8f, Color(0xF0FFFFFF)), StarPt(120f, 40f, 1f, Color(0xFFFFFFFF)),
    )),
    StarLayer(340f, 112f, 0.90f, true, listOf(
        StarPt(52f, 64f, 2.2f, Color(0xFFFFFFFF)), StarPt(196f, 44f, 1.55f, Color(0xFFD8E4FF)),
        StarPt(118f, 178f, 1.80f, Color(0xFFFFF3DC)), StarPt(284f, 142f, 2.05f, Color(0xFFE6EEFF)),
        StarPt(236f, 278f, 1.65f, Color(0xFFFFFFFF)),
    )),
)

private class TwinkleSlot(var seedIdx: Int = 0, var startSec: Float = 0f, var durSec: Float = 5f)
private class MeteorItem(
    val sxFrac: Float, val syFrac: Float, val fromTop: Boolean, val dx: Float, val dy: Float,
    val crossSec: Float, val tailFrac: Float, val bright: Float, val widthDp: Float, val glow: Boolean,
    var elapsedSec: Float = 0f,
)

private class SkyEngine {
    val twinkles = Array(5) { i -> TwinkleSlot(i * 7, -i * 1.1f, 4.2f + (i % 3) * 0.8f) }
    val meteors = mutableListOf<MeteorItem>()
    var nextBurstSec = 1.8f
    val pendingBurst = mutableListOf<Pair<Float, Float>>()

    var satActive = false
    var satNextSec = 5.5f
    var satElapsed = 0f
    var satDur = 19f
    var satYFrac = 0.24f
    var satDir = 1f
    var satBendFrac = 0.07f
    var satSlope = 0.03f
    var satRollSec = 7.5f
    var satRollPhase = 0.6f

    fun step(dt: Float, nowSec: Float) {
        for (slot in twinkles) {
            if (nowSec - slot.startSec >= slot.durSec) {
                slot.seedIdx = Random.nextInt(10_000)
                slot.startSec = nowSec + Random.nextFloat() * 0.45f
                slot.durSec = 4f + Random.nextFloat() * 2f
            }
        }
        if (nowSec >= nextBurstSec) {
            val n = 3 + Random.nextInt(3)
            val bands = listOf(0.45f to 0.85f, 0.85f to 1.25f, 1.25f to 1.7f, 1.7f to 2.25f, 2.2f to 2.7f)
            var delay = 0f
            for (b in bands.shuffled().take(n)) {
                pendingBurst.add((nowSec + delay) to (b.first + Random.nextFloat() * (b.second - b.first)))
                delay += 0.08f + Random.nextFloat() * 0.22f
            }
            nextBurstSec = nowSec + 3.0f + Random.nextFloat() * 3.2f
        }
        val spIt = pendingBurst.iterator()
        while (spIt.hasNext()) {
            val item = spIt.next()
            if (nowSec >= item.first) { spIt.remove(); spawnMeteor(item.second) }
        }
        val mIt = meteors.iterator()
        while (mIt.hasNext()) {
            val m = mIt.next()
            m.elapsedSec += dt
            if (m.elapsedSec > m.crossSec * (1.15f + m.tailFrac)) mIt.remove()
        }
        if (!satActive && nowSec >= satNextSec) {
            satActive = true; satElapsed = 0f; satDur = 15f + Random.nextFloat() * 10f
            satYFrac = 0.12f + Random.nextFloat() * 0.46f
            satDir = if (Random.nextFloat() < 0.5f) 1f else -1f
            satBendFrac = (if (Random.nextFloat() < 0.5f) -1f else 1f) * (0.04f + Random.nextFloat() * 0.07f)
            satSlope = (Random.nextFloat() - 0.5f) * 0.12f
            satRollSec = 6f + Random.nextFloat() * 4f
            satRollPhase = Random.nextFloat() * (2f * PI.toFloat())
        } else if (satActive) {
            satElapsed += dt
            if (satElapsed >= satDur) { satActive = false; satNextSec = nowSec + 20f + Random.nextFloat() * 8f }
        }
    }

    private fun spawnMeteor(crossSec: Float) {
        val ang = (45f + (Random.nextFloat() * 24f - 12f)) * (PI.toFloat() / 180f)
        val rawBright = 0.08f + Random.nextFloat().pow(1.2f) * 0.92f
        val glow = rawBright > 0.85f && Random.nextFloat() < 0.7f
        meteors.add(MeteorItem(
            sxFrac = Random.nextFloat(), syFrac = Random.nextFloat() * 0.75f,
            fromTop = Random.nextFloat() < 0.5f, dx = -cos(ang), dy = sin(ang),
            crossSec = crossSec, tailFrac = (0.06f + Random.nextFloat() * 0.18f) * (if (glow) 1.25f else 1f),
            bright = if (glow) 1f else rawBright,
            widthDp = (0.7f + Random.nextFloat() * 1.9f) * (if (glow) 1.3f else 1f), glow = glow,
        ))
    }
}

fun isSystemReducedMotion(context: Context): Boolean = try {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f) == 0f
} catch (_: Throwable) { false }

@Composable
fun StarSkyCanvas(tabProgress: Float, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val engine = remember { SkyEngine() }
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns; timeSec += dt; engine.step(dt, timeSec)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawSkyBackdrop()
        drawDeepStarField(tabProgress, density, timeSec, reducedMotion)
        drawParallaxStars(tabProgress, timeSec, reducedMotion, engine)
        if (!reducedMotion) { drawMeteors(engine); drawSputnik(engine) }
    }
}

private fun DrawScope.drawSkyBackdrop() {
    drawRect(Brush.verticalGradient(0f to Color(0xFF040710), 0.5f to Color(0xFF070B18), 1f to Color(0xFF040710)))
    val r = max(size.width, size.height) * 0.65f
    val c = Offset(size.width * 0.5f, size.height * 0.5f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF1E2D5A).copy(alpha = 0.035f), Color.Transparent), c, r), r, c)
}

private fun DrawScope.drawParallaxStars(tabProgress: Float, timeSec: Float, reducedMotion: Boolean, engine: SkyEngine) {
    val margin = 24f * density
    STAR_LAYERS.forEach { layer ->
        val tilePx = layer.tileDp * density
        val cols = ceil(size.width / tilePx).toInt() + 2
        val rows = ceil(size.height / tilePx).toInt() + 1
        val shift = -tabProgress * layer.parallaxDp * density
        val wrappedShift = ((shift % tilePx) + tilePx) % tilePx - tilePx
        val total = max(1, cols * rows * layer.pts.size)
        for (ty in 0 until rows) for (tx in 0 until cols) {
            layer.pts.forEachIndexed { ptIdx, pt ->
                val x = tx * tilePx + pt.x * density + wrappedShift
                val y = ty * tilePx + pt.y * density
                if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) return@forEachIndexed
                var alpha = layer.alpha
                var rPx = pt.r * density
                if (!reducedMotion) {
                    val key = (ty * cols + tx) * layer.pts.size + ptIdx
                    for (slot in engine.twinkles) {
                        if (slot.seedIdx % total == key && timeSec >= slot.startSec) {
                            val u = ((timeSec - slot.startSec) / slot.durSec).coerceIn(0f, 1f)
                            val boost = when {
                                u < 0.3f -> u / 0.3f
                                u < 0.72f -> 1f - 1.35f * ((u - 0.3f) / 0.42f)
                                else -> -0.35f * (1f - (u - 0.72f) / 0.28f)
                            }
                            alpha = (layer.alpha + boost * 0.45f).coerceIn(0.22f, 1f)
                            rPx *= (1f + boost * 0.4f).coerceIn(0.85f, 1.45f)
                            if (boost > 0.1f) drawCircle(Color(0xFFD7E1FF).copy(alpha = 0.35f * boost), rPx * 2.5f, Offset(x, y))
                            break
                        }
                    }
                }
                val pos = Offset(x, y)
                if (layer.hero) {
                    val haloR = rPx * 3.1f
                    drawCircle(Brush.radialGradient(listOf(pt.color.copy(alpha = alpha * 0.22f), Color.Transparent), pos, haloR), haloR, pos)
                    if (pt.r >= 1.95f) drawCrossGlint(pos, pt.color, alpha * 0.72f, rPx * 4.2f, max(1f, 0.75f * density))
                }
                drawCircle(pt.color.copy(alpha = alpha), rPx, pos)
            }
        }
    }
}

private fun DrawScope.drawCrossGlint(center: Offset, color: Color, alpha: Float, armPx: Float, strokePx: Float) {
    val stops = listOf(Color.Transparent, color.copy(alpha = alpha), Color.Transparent)
    for ((dx, dy) in arrayOf(armPx to 0f, 0f to armPx)) {
        val a = Offset(center.x - dx, center.y - dy); val b = Offset(center.x + dx, center.y + dy)
        drawLine(Brush.linearGradient(stops, a, b), a, b, strokePx, StrokeCap.Round)
    }
}

private fun DrawScope.drawMeteors(engine: SkyEngine) {
    val diag = hypot(size.width, size.height)
    for (m in engine.meteors) {
        val sx = if (m.fromTop) m.sxFrac * size.width else size.width + 10f * density
        val sy = if (m.fromTop) -10f * density else m.syFrac * size.height
        val tLeft = if (m.dx < 0f) (sx + 40f * density) / -m.dx else Float.POSITIVE_INFINITY
        val dist = min(tLeft, (size.height + 40f * density - sy) / m.dy)
        val travelled = (diag / m.crossSec) * m.elapsedSec
        val tailLen = m.tailFrac * diag
        if (travelled - tailLen >= dist + 40f * density) continue
        val headD = min(travelled, dist + 30f * density)
        val tailD = max(0f, headD - tailLen)
        if (headD <= tailD + 0.5f) continue
        val hx = sx + m.dx * headD; val hy = sy + m.dy * headD
        val tx = sx + m.dx * tailD; val ty = sy + m.dy * tailD
        val fade = if (travelled > dist) max(0f, 1f - (travelled - dist) / tailLen) else 1f
        val strokePx = m.widthDp * density
        drawLine(
            brush = Brush.linearGradient(
                0f to Color(0x00C8D7FF), 0.7f to Color(0xFFD7E1FF).copy(alpha = 0.35f * m.bright * fade),
                1f to Color.White.copy(alpha = 0.95f * m.bright * fade), start = Offset(tx, ty), end = Offset(hx, hy),
            ),
            start = Offset(tx, ty), end = Offset(hx, hy), strokeWidth = strokePx, cap = StrokeCap.Round,
        )
        val headR = strokePx * if (m.glow) 5.5f else 3.2f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.88f * m.bright * fade), Color.Transparent), Offset(hx, hy), headR), headR, Offset(hx, hy))
    }
}

private fun DrawScope.drawSputnik(engine: SkyEngine) {
    if (!engine.satActive) return
    val k = (engine.satElapsed / engine.satDur).coerceIn(0f, 1f)
    fun posAt(t: Float): Offset {
        val margin = 90f * density
        val x = if (engine.satDir > 0f) -margin + t * (size.width + 2f * margin) else size.width + margin - t * (size.width + 2f * margin)
        val y = size.height * engine.satYFrac + engine.satSlope * (x - size.width * 0.5f) + size.height * engine.satBendFrac * sin(PI.toFloat() * t)
        return Offset(x, y)
    }
    val p = posAt(k); val q = posAt(min(1f, k + 0.002f))
    val angDeg = atan2(q.y - p.y, q.x - p.x) * (180f / PI.toFloat())
    val fade = min(1f, min(k / 0.05f, (1f - k) / 0.05f)) * 0.95f
    val rho = engine.satRollPhase + (2f * PI.toFloat()) * (engine.satElapsed / engine.satRollSec)
    val bodyR = 8.5f * density; val antLen = bodyR * 3.8f

    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        for (i in 0 until 4) {
            val phi = 0.785f + i * 1.571f + rho
            val yTip = sin(0.61f) * cos(phi) * antLen
            val zTip = sin(0.61f) * sin(phi)
            val depthAlpha = (0.6f + 0.35f * zTip).coerceIn(0.35f, 0.95f) * fade
            drawLine(Color(0xFFD0D8E8).copy(alpha = depthAlpha), Offset(0f, yTip * 0.14f), Offset(-cos(0.61f) * antLen, yTip), density, StrokeCap.Round)
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFF0F4FC), Color(0xFF8D97A8), Color(0xFF454D5D)), Offset(-bodyR * 0.25f, -bodyR * 0.25f), bodyR * 1.4f),
            radius = bodyR, center = Offset.Zero, alpha = fade,
        )
        val glint = max(0f, cos(rho - 0.6f)).pow(20f)
        if (glint > 0.02f) drawCircle(Color.White.copy(alpha = glint * fade), bodyR * 0.55f, Offset(-bodyR * 0.3f, -bodyR * 0.35f))
    }
}
