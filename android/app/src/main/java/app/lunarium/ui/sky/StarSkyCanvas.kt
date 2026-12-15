package app.lunarium.ui.sky

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.sky.StarDustField.drawDeepStarField
import kotlinx.coroutines.launch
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

private class SkyEngine {
    val twinkles = Array(5) { i -> TwinkleSlot(i * 7, -i * 1.1f, 4.2f + (i % 3) * 0.8f) }
    val meteors = mutableListOf<MeteorItem>()
    var nextBurstSec = 1.8f
    val pendingBurst = mutableListOf<Pair<Float, Float>>()

    var satActive = false
    var satPassId = 0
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
            satActive = true; satPassId++; satElapsed = 0f; satDur = 15f + Random.nextFloat() * 10f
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
fun StarSkyCanvas(tabProgress: Float, suppressAmbientHaptics: Boolean = false, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val engine = remember { SkyEngine() }
    val hapticGate = remember { AmbientHapticGate() }
    val textMeasurer = rememberTextMeasurer()
    val sputnikLabelLayout = remember(textMeasurer, density) {
        textMeasurer.measure(
            text = SPUTNIK_LABEL,
            style = TextStyle(color = Color(0xFFB8C4DC), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.4.sp),
        )
    }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val currentResumed by rememberUpdatedState(isResumed)
    val currentSuppress by rememberUpdatedState(suppressAmbientHaptics)

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns; timeSec += dt; engine.step(dt, timeSec)
                for (m in engine.meteors) {
                    if (!m.hapticChecked) {
                        m.hapticChecked = true
                        if (hapticGate.tryTriggerBrightMeteor(m.glow, SystemClock.elapsedRealtime(), currentResumed, reducedMotion, LunariumHaptics.enabled, currentSuppress)) {
                            launch { LunariumHaptics.playBrightMeteorPulse(view) { currentResumed && !currentSuppress && !reducedMotion } }
                        }
                    }
                }
                val satProg = if (engine.satDur > 0f) (engine.satElapsed / engine.satDur).coerceIn(0f, 1f) else 0f
                if (hapticGate.tryTriggerSputnikBeep(engine.satActive, satProg, engine.satPassId, currentResumed, reducedMotion, LunariumHaptics.enabled, currentSuppress)) {
                    launch { LunariumHaptics.playSputnikBeep(view) { currentResumed && !currentSuppress && !reducedMotion } }
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawSkyBackdrop()
        drawDeepStarField(tabProgress, density, timeSec, reducedMotion)
        drawParallaxStars(tabProgress, timeSec, reducedMotion, engine)
        if (!reducedMotion) {
            drawMeteors(engine.meteors)
            drawSputnikPass(
                engine.satActive, engine.satElapsed, engine.satDur, engine.satYFrac, engine.satDir,
                engine.satBendFrac, engine.satSlope, engine.satRollSec, engine.satRollPhase, sputnikLabelLayout,
            )
        }
    }
}

private fun DrawScope.drawSkyBackdrop() {
    drawRect(Color(0xFF03050C))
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
