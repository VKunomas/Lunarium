package app.lunarium.ui.sky

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.sky.StarDustField.drawDeepStarField
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

private data class StarPt(val x: Float, val y: Float, val r: Float, val color: Color)
private data class StarLayer(val tileDp: Float, val parallaxDp: Float, val alpha: Float, val hero: Boolean, val pts: List<StarPt>)

private const val VAULT_ECLIPTIC_Y_RATIO = 0.24f

private val STAR_LAYERS = listOf(
    StarLayer(400f, 42f, 0.58f, false, listOf(StarPt(20f, 30f, 1f, Color.White), StarPt(140f, 80f, 1f, Color(0xFFCFD8FF)), StarPt(230f, 160f, 1.5f, Color.White), StarPt(310f, 40f, 1f, Color(0xFFDFE6FF)), StarPt(90f, 220f, 1f, Color.White), StarPt(360f, 260f, 1.5f, Color.White), StarPt(40f, 330f, 1f, Color(0xFFCFD8FF)), StarPt(270f, 350f, 1f, Color.White))),
    StarLayer(290f, 62f, 0.44f, false, listOf(StarPt(60f, 120f, 1f, Color.White), StarPt(180f, 260f, 1f, Color(0xFFE8ECFF)), StarPt(250f, 60f, 1.8f, Color(0xF0FFFFFF)), StarPt(120f, 40f, 1f, Color.White))),
    StarLayer(340f, 86f, 0.72f, true, listOf(StarPt(52f, 64f, 1.6f, Color.White), StarPt(196f, 44f, 1.2f, Color(0xFFD8E4FF)), StarPt(118f, 178f, 1.38f, Color(0xFFFFF3DC)), StarPt(284f, 142f, 1.52f, Color(0xFFE6EEFF)), StarPt(236f, 278f, 1.28f, Color.White))),
)

private class TwinkleSlot(var seedIdx: Int = 0, var startSec: Float = 0f, var durSec: Float = 5f)

private class SkyEngine {
    val twinkles = Array(5) { i -> TwinkleSlot(i * 7, -i * 1.1f, 4.2f + (i % 3) * 0.8f) }
    val meteors = mutableListOf<MeteorItem>()
    var nextBurstSec = STARTUP_METEOR_MORATORIUM_SEC
    val pendingBurst = mutableListOf<Pair<Float, Float>>()

    fun resetMoratorium(nowSec: Float) {
        pendingBurst.clear(); for (m in meteors) m.hapticChecked = true; nextBurstSec = nowSec + STARTUP_METEOR_MORATORIUM_SEC
    }

    fun step(dt: Float, nowSec: Float, sessionSec: Float) {
        for (slot in twinkles) if (nowSec - slot.startSec >= slot.durSec) {
            slot.seedIdx = Random.nextInt(10_000); slot.startSec = nowSec + Random.nextFloat() * 0.45f; slot.durSec = 4f + Random.nextFloat() * 2f
        }
        if (sessionSec >= STARTUP_METEOR_MORATORIUM_SEC && nowSec >= nextBurstSec) {
            val n = 3 + Random.nextInt(3)
            val bands = listOf(0.45f to 0.85f, 0.85f to 1.25f, 1.25f to 1.7f, 1.7f to 2.25f, 2.2f to 2.7f)
            var delay = 0f
            for (b in bands.shuffled().take(n)) { pendingBurst.add((nowSec + delay) to (b.first + Random.nextFloat() * (b.second - b.first))); delay += 0.08f + Random.nextFloat() * 0.22f }
            nextBurstSec = nowSec + 3.0f + Random.nextFloat() * 3.2f
        }
        val spIt = pendingBurst.iterator()
        while (spIt.hasNext()) { val item = spIt.next(); if (nowSec >= item.first) { spIt.remove(); spawnMeteor(item.second) } }
        val mIt = meteors.iterator()
        while (mIt.hasNext()) { val m = mIt.next(); m.elapsedSec += dt; if (m.elapsedSec > m.crossSec * (1.15f + m.tailFrac)) mIt.remove() }
    }

    private fun spawnMeteor(crossSec: Float) {
        val ang = (45f + (Random.nextFloat() * 24f - 12f)) * (PI.toFloat() / 180f)
        val rawBright = 0.08f + Random.nextFloat().pow(1.2f) * 0.92f
        val glow = rawBright > 0.91f && Random.nextFloat() < 0.45f
        meteors.add(MeteorItem(
            Random.nextFloat(), Random.nextFloat() * 0.75f, Random.nextFloat() < 0.5f, -cos(ang), sin(ang), crossSec,
            (0.06f + Random.nextFloat() * 0.18f) * (if (glow) 1.25f else 1f), if (glow) 1f else rawBright,
            (0.7f + Random.nextFloat() * 1.9f) * (if (glow) 1.55f else 1f), glow,
        ))
    }
}

internal object SkySessionClock {
    var sessionSec by mutableFloatStateOf(0f); var frameTimeSec by mutableFloatStateOf(0f)
    var sputnikTapTimeSec by mutableFloatStateOf(-10f); var sputnikTapPassId by mutableIntStateOf(-1)
}
internal object SkyParallaxBridge { var scrubShift by mutableFloatStateOf(0f) }

internal object SkyRewards {
    private const val PREFS = "lunarium_prefs"; private const val KEY_SPUTNIK = "reward_sputnik_catches"; private const val KEY_COMET = "reward_comet_catches"
    var sputnikCatches by mutableIntStateOf(0); var cometCatches by mutableIntStateOf(0); private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sputnikCatches = p.getInt(KEY_SPUTNIK, 0); cometCatches = p.getInt(KEY_COMET, 0); loaded = true
    }

    fun recordCatch(context: Context, isSputnik: Boolean) {
        ensureLoaded(context)
        if (isSputnik) sputnikCatches += 1 else cometCatches += 1
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(if (isSputnik) KEY_SPUTNIK else KEY_COMET, if (isSputnik) sputnikCatches else cometCatches).apply()
    }
}

private fun currentSputnikPulse(passId: Int): Float = if (passId == SkySessionClock.sputnikTapPassId) {
    ((SkySessionClock.frameTimeSec - SkySessionClock.sputnikTapTimeSec) / 0.90f).takeIf { it in 0f..1f } ?: -1f
} else -1f

private fun triggerSputnikCatch(context: Context, view: View, scope: CoroutineScope, passId: Int) {
    SkySessionClock.sputnikTapTimeSec = SkySessionClock.frameTimeSec; SkySessionClock.sputnikTapPassId = passId
    SkyRewards.recordCatch(context, isSputnik = true)
    val tappedAtMs = SystemClock.elapsedRealtime()
    scope.launch {
        LunariumHaptics.playSputnikBeep(view) {
            SystemClock.elapsedRealtime() - tappedAtMs < 1500L && sputnikPassAt(SkySessionClock.sessionSec)?.passId == passId
        }
    }
}

fun isSystemReducedMotion(context: Context): Boolean = try {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f) == 0f
} catch (_: Throwable) { false }

@Composable
private fun rememberSputnikLabelLayout(): TextLayoutResult {
    val density = LocalDensity.current.density
    val textMeasurer = rememberTextMeasurer()
    return remember(textMeasurer, density) {
        textMeasurer.measure(SPUTNIK_LABEL, TextStyle(color = Color(0xFFB8C4DC), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.4.sp))
    }
}

@Composable
fun StarSkyCanvas(
    tabProgress: Float,
    suppressAmbientHaptics: Boolean = false,
    drawSputnik: Boolean = true,
    blueSpaceBackdrop: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val tilt = rememberSkyGyroTilt(reducedMotion)
    val engine = remember { SkyEngine() }
    val hapticGate = remember { AmbientHapticGate() }
    val sessionPolicy = remember { SkySessionPolicy() }
    val sputnikLabelLayout = rememberSputnikLabelLayout()
    val scope = rememberCoroutineScope()
    var timeSec by remember { mutableFloatStateOf(0f) }
    var cometFlareStartSec by remember { mutableFloatStateOf(-10f) }
    var cometFlarePassId by remember { mutableIntStateOf(-1) }
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var syncedPolicyEpoch by remember { mutableIntStateOf(sessionPolicy.epoch) }

    LaunchedEffect(Unit) { SkySessionClock.sessionSec = 0f; SkyRewards.ensureLoaded(context) }

    DisposableEffect(lifecycleOwner) {
        isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    LunariumHaptics.cancelActive(context)
                    isResumed = false; sessionPolicy.markBackgrounded()
                }
                Lifecycle.Event.ON_DESTROY -> { isResumed = false; sessionPolicy.markBackgrounded() }
                else -> isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { isResumed = false; LunariumHaptics.cancelActive(context); lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(isResumed) {
        sessionPolicy.onLifecycleOrFocusChanged(isResumed, isWindowFocused = true)
        if (sessionPolicy.epoch != syncedPolicyEpoch) {
            syncedPolicyEpoch = sessionPolicy.epoch
            SkySessionClock.sessionSec = 0f; engine.resetMoratorium(timeSec); hapticGate.resetForNewSession()
        }
    }

    val currentResumed by rememberUpdatedState(isResumed)
    val currentSuppress by rememberUpdatedState(suppressAmbientHaptics)

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L; var activeSputnikPassId = -1
        val canPulse = { currentResumed && !currentSuppress && !reducedMotion }
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns; timeSec += dt; SkySessionClock.frameTimeSec = timeSec
                val activeSec = sessionPolicy.step(dt, currentResumed, isWindowFocused = true)
                if (sessionPolicy.epoch != syncedPolicyEpoch) {
                    syncedPolicyEpoch = sessionPolicy.epoch
                    engine.resetMoratorium(timeSec); hapticGate.resetForNewSession()
                }
                SkySessionClock.sessionSec = activeSec; engine.step(dt, timeSec, activeSec)
                val pass = sputnikPassAt(activeSec); val satProg = pass?.progress ?: 0f
                val satFade = if (pass != null) sputnikPassFade(satProg) else 0f
                val sputnikVisible = pass != null && satFade > 0.15f
                activeSputnikPassId = pass?.takeIf { sputnikVisible }?.passId ?: -1
                val ambientMuted = currentSuppress
                for (m in engine.meteors) if (!m.hapticChecked && m.elapsedSec >= m.crossSec * 0.24f) {
                    m.hapticChecked = true
                    if (hapticGate.tryTriggerBrightMeteor(m.glow, SystemClock.elapsedRealtime(), currentResumed, reducedMotion, LunariumHaptics.enabled, ambientMuted, sputnikVisible)) {
                        launch { LunariumHaptics.playBrightMeteorPulse(view) { canPulse() && activeSputnikPassId == -1 } }
                    }
                }
                if (pass != null && satProg >= 0.14f && hapticGate.tryStartSputnikPassBeep(true, satFade, pass.passId, currentResumed, reducedMotion, LunariumHaptics.enabled, ambientMuted)) {
                    val passId = pass.passId
                    val intensityScale = hapticGate.currentSputnikIntensityScale()
                    launch { LunariumHaptics.playSputnikBeep(view, intensityScale = intensityScale) { canPulse() && activeSputnikPassId == passId } }
                }
                val comet = cometPassAt(activeSec, unlockedAurora = SkyRewards.cometCatches >= 1)
                if (comet != null && hapticGate.tryTriggerCometPeakWhisper(true, comet.progress, comet.passId, currentResumed, reducedMotion, LunariumHaptics.enabled, ambientMuted, sputnikVisible)) {
                    launch { LunariumHaptics.playBrightMeteorPulse(view) { canPulse() && activeSputnikPassId == -1 } }
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(reducedMotion, density, drawSputnik) {
                if (reducedMotion) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    val sputnik = if (drawSputnik) sputnikPassAt(SkySessionClock.sessionSec) else null
                    if (sputnik != null && (down.position - sputnikPosition(sputnik, w, h, density)).getDistance() <= 48f * density) {
                        val up = waitForUpOrCancellation()
                        val live = sputnikPassAt(SkySessionClock.sessionSec)
                        if (up != null && live != null && (up.position - sputnikPosition(live, w, h, density)).getDistance() <= 48f * density) {
                            up.consume(); triggerSputnikCatch(context, view, scope, live.passId)
                        }
                        return@awaitEachGesture
                    }
                    val comet = cometPassAt(SkySessionClock.sessionSec, SkyRewards.cometCatches >= 1) ?: return@awaitEachGesture
                    val head = cometHeadPosition(comet, w, h, density)
                    if ((down.position - head).getDistance() > 44f * density) return@awaitEachGesture
                    val up = waitForUpOrCancellation()
                    if (up != null && (up.position - head).getDistance() <= 52f * density) {
                        up.consume(); cometFlareStartSec = timeSec; cometFlarePassId = comet.passId
                        SkyRewards.recordCatch(context, isSputnik = false); LunariumHaptics.tickSoftTap(view)
                    }
                }
            },
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val effectiveParallax = tabProgress + SkyParallaxBridge.scrubShift
        drawExpressiveSkyBackdrop(effectiveParallax, tilt, timeSec, reducedMotion, blueSpaceBackdrop)
        drawDeepStarField(effectiveParallax, density, timeSec, reducedMotion)
        drawParallaxStars(effectiveParallax, tilt, timeSec, reducedMotion, engine)
        if (!reducedMotion) {
            drawMeteors(engine.meteors)
            cometPassAt(SkySessionClock.sessionSec, SkyRewards.cometCatches >= 1)?.let { comet ->
                val flare = if (comet.passId == cometFlarePassId) (1f - (timeSec - cometFlareStartSec) / 0.65f).coerceIn(0f, 1f) else 0f
                drawCometPass(comet, flare)
            }
            if (drawSputnik) sputnikPassAt(SkySessionClock.sessionSec)?.let {
                drawSputnikPass(it, sputnikLabelLayout, SkyRewards.sputnikCatches, currentSputnikPulse(it.passId))
            }
        }
    }
}

@Composable
fun SputnikPassOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    if (reducedMotion) return
    val scope = rememberCoroutineScope()
    val sputnikLabelLayout = rememberSputnikLabelLayout()
    LaunchedEffect(context) { SkyRewards.ensureLoaded(context) }
    val sputnikActive by remember { derivedStateOf { sputnikPassAt(SkySessionClock.sessionSec) != null } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat(); val maxH = constraints.maxHeight.toFloat()
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            sputnikPassAt(SkySessionClock.sessionSec)?.let {
                drawSputnikPass(it, sputnikLabelLayout, SkyRewards.sputnikCatches, currentSputnikPulse(it.passId))
            }
        }
        if (sputnikActive) {
            val hitPx = (96f * density).roundToInt()
            Box(
                modifier = Modifier
                    .offset {
                        val pass = sputnikPassAt(SkySessionClock.sessionSec) ?: return@offset IntOffset(-10_000, -10_000)
                        val pos = sputnikPosition(pass, maxW, maxH, density)
                        IntOffset((pos.x - hitPx / 2f).roundToInt(), (pos.y - hitPx / 2f).roundToInt())
                    }
                    .size(96.dp)
                    .pointerInput(density) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val c = Offset(size.width / 2f, size.height / 2f)
                            if ((down.position - c).getDistance() > 48f * density) return@awaitEachGesture
                            val up = waitForUpOrCancellation()
                            val pass = sputnikPassAt(SkySessionClock.sessionSec) ?: return@awaitEachGesture
                            if (up != null && (up.position - c).getDistance() <= 48f * density) {
                                up.consume(); triggerSputnikCatch(context, view, scope, pass.passId)
                            }
                        }
                    },
            )
        }
    }
}

private fun DrawScope.drawParallaxStars(tabProgress: Float, tilt: SkyTiltOffset, timeSec: Float, reducedMotion: Boolean, engine: SkyEngine) {
    val margin = 24f * density
    STAR_LAYERS.forEach { layer ->
        val tilePx = layer.tileDp * density; val cols = ceil(size.width / tilePx).toInt() + 2; val rows = ceil(size.height / tilePx).toInt() + 2
        val tiltScale = layer.parallaxDp / 42f
        val shiftX = -tabProgress * layer.parallaxDp * density + tilt.x * 12f * tiltScale * density
        val shiftY = -tabProgress * layer.parallaxDp * VAULT_ECLIPTIC_Y_RATIO * density + tilt.y * 9f * tiltScale * density
        val wrappedX = ((shiftX % tilePx) + tilePx) % tilePx - tilePx; val wrappedY = ((shiftY % tilePx) + tilePx) % tilePx - tilePx
        val total = max(1, cols * rows * layer.pts.size)
        for (ty in 0 until rows) for (tx in 0 until cols) layer.pts.forEachIndexed { ptIdx, pt ->
            val x = tx * tilePx + pt.x * density + wrappedX; val y = ty * tilePx + pt.y * density + wrappedY
            if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) return@forEachIndexed
            var alpha = if (!reducedMotion) (layer.alpha * (0.91f + 0.09f * sin(timeSec * 0.55f + ptIdx * 1.37f))).coerceIn(0.18f, 1f) else layer.alpha
            var rPx = pt.r * density
            if (!reducedMotion) {
                val key = (ty * cols + tx) * layer.pts.size + ptIdx
                for (slot in engine.twinkles) if (slot.seedIdx % total == key && timeSec >= slot.startSec) {
                    val u = ((timeSec - slot.startSec) / slot.durSec).coerceIn(0f, 1f)
                    val boost = when { u < 0.3f -> u / 0.3f; u < 0.72f -> 1f - 1.35f * ((u - 0.3f) / 0.42f); else -> -0.35f * (1f - (u - 0.72f) / 0.28f) }
                    alpha = (layer.alpha + boost * 0.45f).coerceIn(0.22f, 1f); rPx *= (1f + boost * 0.4f).coerceIn(0.85f, 1.45f)
                    if (boost > 0.1f) drawCircle(Color(0xFFD7E1FF).copy(alpha = 0.35f * boost), rPx * 2.5f, Offset(x, y))
                    break
                }
            }
            val pos = Offset(x, y)
            if (layer.hero) {
                val haloR = rPx * 3.1f
                drawCircle(Brush.radialGradient(listOf(pt.color.copy(alpha = alpha * 0.22f), Color.Transparent), pos, haloR), haloR, pos)
                if (pt.r >= 1.45f) drawCrossGlint(pos, pt.color, alpha * 0.58f, rPx * 2.8f, max(1f, 0.68f * density))
            }
            drawCircle(pt.color.copy(alpha = alpha), rPx, pos)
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
