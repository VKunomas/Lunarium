package app.lunarium.ui.sky

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.sky.StarDustField.drawDeepStarField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

private const val VAULT_ECLIPTIC_Y_RATIO = 0.24f

internal fun computeCalmTwinkleBreath(u: Float): Float {
    if (u <= 0f || u >= 1f) return 0f
    val s = sin(PI.toFloat() * u)
    return s * s
}

internal const val SPARSE_TWINKLE_SLOT_COUNT = 2
internal const val SPARSE_TWINKLE_MIN_DUR_SEC = 1.6f; internal const val SPARSE_TWINKLE_MAX_DUR_SEC = 2.6f
internal const val SPARSE_TWINKLE_MIN_COOLDOWN_SEC = 3.5f; internal const val SPARSE_TWINKLE_MAX_COOLDOWN_SEC = 7.5f
internal data class SparseTwinkleSample(val alphaLift: Float, val radiusMul: Float, val haloMul: Float)

internal fun computeSparseTwinkleSample(u: Float, elapsedSec: Float, seedIdx: Int, strength: Float = 1f): SparseTwinkleSample {
    val env = computeCalmTwinkleBreath(u)
    if (env <= 0f) return SparseTwinkleSample(0f, 1f, 1f)
    val i = seedIdx and 0x7FFF
    val freqA = 1.8f + (i % 5) * 0.14f; val freqB = 2.2f + ((i * 3) % 4) * 0.13f; val phase = (i % 17) * 0.37f
    val shimmer = 0.62f * sin(elapsedSec * freqA * (2f * PI.toFloat()) + phase) + 0.38f * cos(elapsedSec * freqB * (2f * PI.toFloat()) + phase * 1.37f)
    val glint = env * (0.58f + 0.42f * shimmer).coerceIn(0.18f, 1f)
    val amp = strength.coerceIn(0f, 1f)
    val scaleLift = glint * (0.18f + 0.10f * amp)
    return SparseTwinkleSample(glint * (0.25f + 0.13f * amp), 1f + scaleLift, 1f + scaleLift)
}

private class TwinkleSlot(var key: Int = -1, var seedIdx: Int = 0, var startSec: Float = 0f, var durSec: Float = 2f, var amp: Float = 0.5f, var pick: Boolean = true)

internal const val METEOR_REVERSE_PROBABILITY = 0.18f
internal const val METEOR_PAIR_PROBABILITY = 0.12f
internal const val METEOR_FOREGROUND_MOON_PROBABILITY = 0.12f
internal const val METEOR_PAIR_MIN_DELAY_SEC = 0.30f
internal const val METEOR_PAIR_MAX_DELAY_SEC = 0.85f

internal data class PendingMeteorSpawn(val spawnAtSec: Float, val crossSec: Float, val preferredReverse: Boolean? = null, val baseAngleDeg: Float? = null, val brightCap: Float? = null)

internal fun buildMeteorBurstSpawns(nowSec: Float, rng: Random = Random.Default): List<PendingMeteorSpawn> {
    val n = 1 + if (rng.nextFloat() < 0.30f) 1 else 0
    val bands = listOf(0.45f to 0.85f, 0.85f to 1.25f, 1.25f to 1.7f, 1.7f to 2.25f, 2.2f to 2.7f)
    val spawns = mutableListOf<PendingMeteorSpawn>()
    var delay = 0f
    for (b in bands.shuffled(rng).take(n)) {
        val crossSec = b.first + rng.nextFloat() * (b.second - b.first)
        val spawnAt = nowSec + delay
        val isReverse = rng.nextFloat() < METEOR_REVERSE_PROBABILITY
        val primaryAngle = 45f + (rng.nextFloat() * 28f - 14f)
        spawns.add(PendingMeteorSpawn(spawnAt, crossSec, preferredReverse = isReverse, baseAngleDeg = primaryAngle))
        if (rng.nextFloat() < METEOR_PAIR_PROBABILITY) {
            val pairDelay = METEOR_PAIR_MIN_DELAY_SEC + rng.nextFloat() * (METEOR_PAIR_MAX_DELAY_SEC - METEOR_PAIR_MIN_DELAY_SEC)
            val angleOffset = (if (rng.nextBoolean()) 1f else -1f) * (4f + rng.nextFloat() * 6f)
            val pairCross = (crossSec * (0.85f + rng.nextFloat() * 0.40f)).coerceIn(0.45f, 2.95f)
            val pairBrightCap = 0.52f + rng.nextFloat() * 0.30f
            spawns.add(PendingMeteorSpawn(spawnAt + pairDelay, pairCross, isReverse, (primaryAngle + angleOffset).coerceIn(24f, 66f), pairBrightCap))
        }
        delay += 0.08f + rng.nextFloat() * 0.22f
    }
    return spawns
}

internal fun createMeteorItem(
    crossSec: Float,
    rng: Random = Random.Default,
    preferredReverse: Boolean? = null,
    baseAngleDeg: Float? = null,
    brightCap: Float? = null,
): MeteorItem {
    val reverseDir = preferredReverse ?: (rng.nextFloat() < METEOR_REVERSE_PROBABILITY)
    val deg = (baseAngleDeg ?: (45f + (rng.nextFloat() * 28f - 14f))).coerceIn(24f, 66f)
    val ang = deg * (PI.toFloat() / 180f)
    val dx = if (reverseDir) cos(ang) else -cos(ang)
    val dy = sin(ang)
    val rawBright = (0.16f + rng.nextFloat().pow(1.05f) * 0.84f).let { if (brightCap != null) min(it, brightCap) else it }
    val glow = brightCap == null && rawBright > 0.83f
    val foregroundOfMoon = !glow && rng.nextFloat() < METEOR_FOREGROUND_MOON_PROBABILITY
    val fromTop = rng.nextFloat() < 0.5f
    val sxFrac = if (foregroundOfMoon) {
        if (reverseDir) 0.05f + rng.nextFloat() * 0.70f else 0.25f + rng.nextFloat() * 0.70f
    } else rng.nextFloat()
    val syFrac = if (foregroundOfMoon) 0.08f + rng.nextFloat() * 0.40f else rng.nextFloat() * 0.75f
    val tailFrac = if (foregroundOfMoon) 0.06f + rng.nextFloat() * 0.08f
        else (0.10f + rng.nextFloat() * 0.22f) * (if (glow) 1.38f else 1f)
    val bright = when {
        foregroundOfMoon -> 0.18f + rng.nextFloat() * 0.26f
        glow -> 1f
        else -> rawBright
    }
    val widthDp = when {
        foregroundOfMoon -> 0.55f + rng.nextFloat() * 0.50f
        glow -> 2.4f + rng.nextFloat() * 1.6f
        else -> 1.05f + rng.nextFloat() * 1.75f
    }
    return MeteorItem(
        sxFrac = sxFrac, syFrac = syFrac, fromTop = fromTop, dx = dx, dy = dy, crossSec = crossSec,
        tailFrac = tailFrac, bright = bright, widthDp = widthDp, glow = glow,
        reverseDir = reverseDir, foregroundOfMoon = foregroundOfMoon,
    )
}

private class SkyEngine {
    val twinkles = Array(SPARSE_TWINKLE_SLOT_COUNT) { i -> TwinkleSlot(seedIdx = i * 97 + 13, startSec = 1.4f + i * 4.2f, durSec = 2.0f + i * 0.3f, amp = 0.45f + i * 0.40f) }
    val visStars = ArrayList<Int>(32)
    val meteors = mutableListOf<MeteorItem>()
    var nextBurstSec = STARTUP_METEOR_MORATORIUM_SEC
    val pendingBurst = mutableListOf<PendingMeteorSpawn>()

    fun resetMoratorium(nowSec: Float) {
        pendingBurst.clear(); for (m in meteors) m.hapticChecked = true; nextBurstSec = nowSec + STARTUP_METEOR_MORATORIUM_SEC
    }

    fun step(dt: Float, nowSec: Float, sessionSec: Float) {
        for (slot in twinkles) if (slot.pick && nowSec >= slot.startSec && visStars.isNotEmpty()) {
            val taken = twinkles.firstOrNull { it !== slot && !it.pick }?.key
            val cand = visStars[Random.nextInt(visStars.size)]
            slot.key = if (cand == taken && visStars.size > 1) visStars[(visStars.indexOf(cand) + 1) % visStars.size] else cand
            slot.startSec = nowSec; slot.pick = false
        } else if (!slot.pick && nowSec - slot.startSec >= slot.durSec) {
            slot.key = -1; slot.pick = true; slot.seedIdx = Random.nextInt(10_000); slot.amp = Random.nextFloat()
            slot.durSec = SPARSE_TWINKLE_MIN_DUR_SEC + Random.nextFloat() * (SPARSE_TWINKLE_MAX_DUR_SEC - SPARSE_TWINKLE_MIN_DUR_SEC)
            slot.startSec = nowSec + SPARSE_TWINKLE_MIN_COOLDOWN_SEC + Random.nextFloat() * (SPARSE_TWINKLE_MAX_COOLDOWN_SEC - SPARSE_TWINKLE_MIN_COOLDOWN_SEC)
        }
        if (sessionSec >= STARTUP_METEOR_MORATORIUM_SEC && nowSec >= nextBurstSec) {
            pendingBurst.addAll(buildMeteorBurstSpawns(nowSec, Random.Default))
            nextBurstSec = nowSec + 3.2f + Random.nextFloat() * 3.3f
        }
        val spIt = pendingBurst.iterator()
        while (spIt.hasNext()) {
            val item = spIt.next()
            if (nowSec >= item.spawnAtSec) {
                spIt.remove()
                meteors.add(createMeteorItem(item.crossSec, Random.Default, item.preferredReverse, item.baseAngleDeg, item.brightCap))
            }
        }
        val mIt = meteors.iterator()
        while (mIt.hasNext()) { val m = mIt.next(); m.elapsedSec += dt; if (m.elapsedSec > m.crossSec * (1.15f + m.tailFrac)) mIt.remove() }
    }
}

internal object SkyParallaxBridge {
    var baseShift by mutableFloatStateOf(0f)
    var scrubShift by mutableFloatStateOf(0f)
    var suppressAmbientSkyPasses by mutableStateOf(false); var suppressForWelcome by mutableStateOf(false)
    var postGlideLanding by mutableStateOf(false) // one-shot: natural birth-glide landing only
    val passesSuppressed: Boolean get() = suppressAmbientSkyPasses || suppressForWelcome
}

fun isSystemReducedMotion(context: Context): Boolean = try {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f) == 0f
} catch (_: Throwable) { false }

@Composable
internal fun rememberSputnikLabelLayout(): TextLayoutResult {
    val density = LocalDensity.current.density; val textMeasurer = rememberTextMeasurer()
    return remember(textMeasurer, density) {
        textMeasurer.measure(SPUTNIK_LABEL, TextStyle(color = Color(0xFFB8C4DC), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.4.sp))
    }
}

@Composable
fun StarSkyCanvas(
    tabProgress: Float,
    suppressAmbientHaptics: Boolean = false,
    drawSputnik: Boolean = true,
    sputnikFlybyHapticsAllowed: Boolean = false,
    blueSpaceBackdrop: Boolean = false,
    skyZoom: Float = 1f,
    moonPhase: Double? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current; val view = LocalView.current; val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val tilt = rememberSkyGyroTilt(reducedMotion)
    val engine = remember { SkyEngine() }; val hapticGate = remember { AmbientHapticGate() }
    val sessionPolicy = remember { SkySessionPolicy() }; val sputnikLabelLayout = rememberSputnikLabelLayout()
    var timeSec by remember { mutableFloatStateOf(0f) }
    var fallbackMoonPhase by remember { mutableDoubleStateOf(MoonCalculator.info(System.currentTimeMillis()).phase) }
    val effectiveMoonPhase = moonPhase ?: fallbackMoonPhase
    val currentMoonPhase by rememberUpdatedState(effectiveMoonPhase)
    var isResumed by remember(lifecycleOwner) { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var syncedPolicyEpoch by remember { mutableIntStateOf(sessionPolicy.epoch) }
    var passesSuppressedState by remember { mutableStateOf(SkyParallaxBridge.passesSuppressed) }
    var activeSputnikPassId by remember { mutableIntStateOf(-1) }
    val hapticsEnabled by LunariumHaptics.enabledState

    LaunchedEffect(Unit) { SkySessionClock.sessionSec = 0f; SkyRewards.ensureLoaded(context); SkySessionClock.ensureDailyLaunchState(context); SputnikCooldownStore.arm(context); while (true) { fallbackMoonPhase = MoonCalculator.info(System.currentTimeMillis()).phase; delay(30_000L) } }
    SideEffect { SkySessionClock.activeMoonPhase = effectiveMoonPhase }
    DisposableEffect(Unit) { onDispose { SkySessionClock.activeForegroundMeteors = emptyList() } }

    DisposableEffect(lifecycleOwner) {
        isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> { LunariumHaptics.cancelActive(context); isResumed = false; sessionPolicy.markBackgrounded() }
                Lifecycle.Event.ON_DESTROY -> { isResumed = false; sessionPolicy.markBackgrounded() }
                else -> isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { isResumed = false; LunariumHaptics.cancelActive(context); lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(isResumed) {
        if (isResumed) fallbackMoonPhase = MoonCalculator.info(System.currentTimeMillis()).phase
        sessionPolicy.onLifecycleOrFocusChanged(isResumed, isWindowFocused = view.hasWindowFocus())
        if (sessionPolicy.epoch != syncedPolicyEpoch) {
            syncedPolicyEpoch = sessionPolicy.epoch; activeSputnikPassId = -1; SkySessionClock.advanceCometSession()
            SkySessionClock.sessionSec = 0f; SkySessionClock.resetPassInteractions(); SkyCometTapState.reset(); SkySputnikEffectState.reset()
            engine.resetMoratorium(timeSec); hapticGate.resetForNewSession(); SputnikCooldownStore.arm(context)
        }
    }

    val currentResumed by rememberUpdatedState(isResumed); val currentSuppress by rememberUpdatedState(suppressAmbientHaptics); val currentFlybyAllowed by rememberUpdatedState(sputnikFlybyHapticsAllowed)
    val flybyActive = !passesSuppressedState && shouldPlaySputnikFlybyHaptics(
        if (sputnikFlybyHapticsAllowed) 0 else 1, isResumed, reducedMotion, hapticsEnabled, suppressAmbientHaptics, false, activeSputnikPassId,
    )
    LaunchedEffect(activeSputnikPassId, flybyActive, passesSuppressedState, hapticsEnabled) {
        val passId = activeSputnikPassId
        if (passId == -1 || !flybyActive) return@LaunchedEffect
        var pass = currentSessionSputnik()
        while (pass != null && pass.passId == passId && (sputnikPassFade(pass.progress) < 0.55f || !view.hasWindowFocus())) {
            delay(40L)
            if (!currentFlybyAllowed || !currentResumed || currentSuppress || SkyParallaxBridge.passesSuppressed || !LunariumHaptics.enabled) return@LaunchedEffect
            pass = currentSessionSputnik()
        }
        if (pass == null || pass.passId != passId) return@LaunchedEffect
        if (!hapticGate.tryStartSputnikPassBeep(
                satActive = true, fade = sputnikPassFade(pass.progress), passId = passId,
                isResumed = currentResumed, reducedMotion = reducedMotion,
                hapticsEnabled = LunariumHaptics.enabled, suppressAmbientHaptics = currentSuppress,
                isWindowFocused = view.hasWindowFocus(),
            )
        ) return@LaunchedEffect
        try {
            LunariumHaptics.playSputnikBeep(view = view, intensityScale = hapticGate.currentSputnikIntensityScale()) {
                currentFlybyAllowed &&
                    canFireAmbientHaptic(currentResumed, reducedMotion, LunariumHaptics.enabled, currentSuppress, view.hasWindowFocus()) &&
                    !SkyParallaxBridge.passesSuppressed &&
                    currentSessionSputnik()?.passId == passId
            }
        } catch (ce: CancellationException) {
            LunariumHaptics.cancelActive(view.context)
            throw ce
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L; var passClockOffsetSec = 0f; var wasWelcomeSuppressed = false
        val canPulse = { currentResumed && view.hasWindowFocus() && !currentSuppress && !reducedMotion }
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns; timeSec += dt; SkySessionClock.frameTimeSec = timeSec
                val windowFocused = view.hasWindowFocus()
                val activeSec = sessionPolicy.step(dt, currentResumed, isWindowFocused = windowFocused)
                if (sessionPolicy.epoch != syncedPolicyEpoch) {
                    syncedPolicyEpoch = sessionPolicy.epoch; passClockOffsetSec = 0f; activeSputnikPassId = -1; SkySessionClock.advanceCometSession()
                    SkySessionClock.resetPassInteractions(); SkyCometTapState.reset(); SkySputnikEffectState.reset()
                    engine.resetMoratorium(timeSec); hapticGate.resetForNewSession(); SputnikCooldownStore.arm(context)
                }
                val passSuppressed = SkyParallaxBridge.passesSuppressed; val welcomeSuppressed = SkyParallaxBridge.suppressForWelcome
                if (passSuppressed != passesSuppressedState) passesSuppressedState = passSuppressed
                if (welcomeSuppressed) wasWelcomeSuppressed = true else if (wasWelcomeSuppressed) { wasWelcomeSuppressed = false; passClockOffsetSec = activeSec; SkySessionClock.advanceCometSession(); hapticGate.resetForNewSession() }
                if (!passSuppressed && SkyParallaxBridge.postGlideLanding) { SkyParallaxBridge.postGlideLanding = false; passClockOffsetSec = computePostGlidePassClockOffsetSec(activeSec) }
                val passSec = if (passSuppressed) 0f else (activeSec - passClockOffsetSec).coerceAtLeast(0f)
                SkySessionClock.sessionSec = passSec; engine.step(dt, timeSec, activeSec)
                SkySessionClock.activeForegroundMeteors = if (!passSuppressed) engine.meteors.filter { it.foregroundOfMoon } else emptyList()
                val pass = if (passSuppressed) null else currentSessionSputnik(passSec)
                if (!passSuppressed && pass != null && pass.passId == 1) {
                    if (pass.progress >= 0.34f && SkySessionClock.premiereWaveFiredForEpoch != SkySessionClock.cometResumeEpoch) {
                        SkySessionClock.premiereWaveFiredForEpoch = SkySessionClock.cometResumeEpoch
                        if (SkySessionClock.sputnikTapPassId != 1) { SkySputnikEffectState.ringPassId = 1; SkySputnikEffectState.ringCount = 1; SkySputnikEffectState.lastRingTapSec = timeSec; SkySputnikEffectState.activePattern = SputnikSignalPattern.TWIN_LOBES; SkySputnikEffectState.patternSeed += 1; SkySessionClock.sputnikGoldenTapTimeSec = timeSec; SkySessionClock.sputnikGoldenPassId = 1; if (currentFlybyAllowed && LunariumHaptics.enabled && windowFocused && !currentSuppress) LunariumHaptics.tickSoftTap(view) }
                    }; if (pass.progress >= 0.08f && SkySessionClock.isFirstLaunchToday) SkySessionClock.consumeFirstLaunchPremiere()
                }
                val satProg = pass?.progress ?: 0f; val satFade = if (pass != null) sputnikPassFade(satProg) else 0f
                val sputnikVisible = pass != null && satFade > 0.15f
                val nextPassId = pass?.takeIf { sputnikVisible }?.passId ?: -1
                if (nextPassId != activeSputnikPassId) { activeSputnikPassId = nextPassId; if (nextPassId != -1) SputnikCooldownStore.markPass(context) }
                val ambientMuted = currentSuppress
                for (m in engine.meteors) if (!m.hapticChecked && m.elapsedSec >= m.crossSec * 0.24f) {
                    m.hapticChecked = true
                    if (hapticGate.tryTriggerBrightMeteor(m.glow, SystemClock.elapsedRealtime(), currentResumed, reducedMotion, LunariumHaptics.enabled, ambientMuted, sputnikVisible, windowFocused)) {
                        launch { LunariumHaptics.playBrightMeteorPulse(view) { canPulse() && activeSputnikPassId == -1 } }
                    }
                }
                val comet = if (passSuppressed) null else currentSessionComet(passSec, currentMoonPhase)
                if (comet != null && hapticGate.tryTriggerCometPeakWhisper(true, comet.progress, comet.passId, currentResumed, reducedMotion, LunariumHaptics.enabled, ambientMuted, sputnikVisible, windowFocused)) {
                    launch { LunariumHaptics.playBrightMeteorPulse(view) { canPulse() && activeSputnikPassId == -1 } }
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val scrub = SkyParallaxBridge.scrubShift
        val backdropScrub = (6.5 * tanh(scrub.toDouble() / 6.5)).toFloat()
        val zoom = skyZoom.coerceIn(1f, 1.25f)
        scale(scaleX = zoom, scaleY = zoom, pivot = center) {
            drawExpressiveSkyBackdrop(tabProgress + backdropScrub * 1.45f, tilt, timeSec, reducedMotion, blueSpaceBackdrop)
            drawDeepStarField(tabProgress + backdropScrub * 1.55f, density, timeSec, reducedMotion)
            drawParallaxStars(tabProgress, scrub, tilt, timeSec, reducedMotion, engine)
            if (!reducedMotion) {
                drawMeteors(engine.meteors, foregroundOnly = if (!drawSputnik) false else null)
                if (!SkyParallaxBridge.passesSuppressed) {
                    val sputnikPass = if (drawSputnik) currentSessionSputnik() else null; if (sputnikPass == null && currentSessionSputnik() == null) currentSessionComet(SkySessionClock.sessionSec, effectiveMoonPhase)?.let { comet ->
                        drawCometPass(
                            comet, SkyCometTapState.flareBoostFor(comet.passId, timeSec), SkyCometTapState.paletteFor(comet.passId, timeSec),
                            SkyCometTapState.sparkProgressFor(comet.passId, timeSec), SkyCometTapState.sparkSeedFor(comet.passId),
                            SkyCometTapState.colorBlendFor(comet.passId, timeSec), SkyCometTapState.sparkIntensityFor(comet.passId, timeSec), SkySessionClock.sessionSalt,
                        )
                    }
                    sputnikPass?.let {
                        drawSputnikPass(
                            it, sputnikLabelLayout, currentSputnikGoldenAura(it.passId), currentSputnikPulse(it.passId),
                            SkySputnikEffectState.effectiveRingCount(it.passId, timeSec), SkySputnikEffectState.effectiveRingFade(it.passId, timeSec),
                            SkySputnikEffectState.dischargeProgress(it.passId, timeSec),
                            SkySputnikEffectState.activePattern ?: SputnikSignalPattern.RADIO_RIPPLE, SkySputnikEffectState.patternSeed,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawParallaxStars(tabProgress: Float, scrubShift: Float, tilt: SkyTiltOffset, timeSec: Float, reducedMotion: Boolean, engine: SkyEngine) {
    val margin = 24f * density; val dayKey = currentStarfieldDayKey(); engine.visStars.clear()
    STAR_LAYERS.forEachIndexed { idx, layer ->
        val layerParallax = tabProgress + scrubShift * (1.50f + idx * 0.10f)
        val tilePx = layer.tileDp * density; val cols = ceil(size.width / tilePx).toInt() + 2; val rows = ceil(size.height / tilePx).toInt() + 2
        val tiltScale = layer.parallaxDp / 42f
        val dayX = dailyStarfieldShiftOffset(7919, idx, dayKey, layer.tileDp)
        val dayY = dailyStarfieldShiftOffset(9041, idx, dayKey, layer.tileDp)
        val shiftX = -layerParallax * layer.parallaxDp * density + (tilt.x * 12f * tiltScale + dayX) * density
        val shiftY = -layerParallax * layer.parallaxDp * VAULT_ECLIPTIC_Y_RATIO * density + (tilt.y * 9f * tiltScale + dayY) * density
        val wrappedX = ((shiftX % tilePx) + tilePx) % tilePx - tilePx; val wrappedY = ((shiftY % tilePx) + tilePx) % tilePx - tilePx
        for (ty in 0 until rows) for (tx in 0 until cols) DailyHeroStarfield.pointsFor(idx, dayKey).forEachIndexed { ptIdx, pt ->
            val x = tx * tilePx + pt.x * density + wrappedX; val y = ty * tilePx + pt.y * density + wrappedY
            if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) return@forEachIndexed
            var alpha = if (!reducedMotion) (layer.alpha * (0.90f + 0.10f * sin(timeSec * 0.34f + ptIdx * 1.37f))).coerceIn(0.18f, 1f) else layer.alpha
            var rPx = pt.r * density; var haloGlow = 1f
            if (!reducedMotion) {
                val key = (idx shl 20) or ((ty * cols + tx) * layer.pts.size + ptIdx)
                if ((layer.hero || pt.r >= 1.5f) && x in margin..(size.width - margin) && y in margin..(size.height - margin)) engine.visStars.add(key)
                for (slot in engine.twinkles) if (!slot.pick && slot.key == key && timeSec >= slot.startSec) {
                    val elapsed = timeSec - slot.startSec
                    val tw = computeSparseTwinkleSample((elapsed / slot.durSec).coerceIn(0f, 1f), elapsed, slot.seedIdx, slot.amp)
                    alpha = (alpha + tw.alphaLift).coerceIn(0.18f, 1f); rPx *= tw.radiusMul; haloGlow = tw.haloMul; break
                }
            }
            val pos = Offset(x, y)
            if (layer.hero || haloGlow > 1.001f) {
                val haloR = rPx * 3.1f
                val haloAlpha = (alpha * if (layer.hero) 0.22f * (1f + (haloGlow - 1f) * 2.1f) else 0.34f * (haloGlow - 1f) / 0.28f).coerceAtMost(0.55f)
                drawCircle(Brush.radialGradient(listOf(pt.color.copy(alpha = haloAlpha), Color.Transparent), pos, haloR), haloR, pos)
                if (layer.hero && pt.r >= 1.45f) drawCrossGlint(pos, pt.color, (alpha * (0.58f + (haloGlow - 1f) * 0.9f)).coerceAtMost(0.95f), rPx * 2.8f, max(1f, 0.68f * density))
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
