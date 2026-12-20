package app.lunarium.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.components.MoonTimeResonanceDial
import app.lunarium.ui.components.horizontalScrub
import app.lunarium.ui.haptics.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.SkyParallaxBridge
import app.lunarium.ui.sky.excludeFromSkyTaps
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

@Suppress("UNUSED_PARAMETER")
@Composable
fun MoonTodayScreen(
    strings: LunariumStrings,
    selectedCity: OfflineCity? = null,
    onOpenCityPicker: () -> Unit = {},
    onScrubActiveChange: (Boolean) -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenSkyAtlas: ((Long) -> Unit)? = null,
    onOpenTelescope: ((Long) -> Unit)? = null,
    onOpenMoonDance: ((Long) -> Unit)? = null,
    onShownMillisChange: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    birthYmd: String? = null,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    welcomeGlideFromBirthYmd: String? = null,
    welcomeGlideToken: Int = 0,
    cinematicChromeAlpha: Float = 1f,
    onCinematicChromeAlphaChange: (Float) -> Unit = {},
    onWelcomeGlideConsumed: () -> Unit = {},
    onOpenMyMoon: () -> Unit = {},
    welcomeCoversStage: Boolean = false,
    onMoonStageGeometry: (centerInRootPx: Offset, diskSizeDp: Dp) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = remember { MoonScrubHapticTracker() }
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val initialBirthOffset = remember(welcomeGlideToken, welcomeGlideFromBirthYmd, reducedMotion) {
        if (welcomeGlideToken <= 0 || welcomeGlideFromBirthYmd.isNullOrBlank() || reducedMotion) 0.0
        else PersonalResonanceMath.birthNoonMillis(welcomeGlideFromBirthYmd)?.let { noon ->
            val phase = MoonCalculator.info(noon).phase
            PersonalResonanceMath.findPeakOffsetsInRange(phase, nowMillis, -31.2, -1.5).lastOrNull() ?: -14.0
        } ?: 0.0
    }
    var appliedGlideToken by remember { mutableIntStateOf(welcomeGlideToken) }
    var offsetDays by remember { mutableDoubleStateOf(initialBirthOffset) }
    if (welcomeGlideToken != appliedGlideToken) {
        appliedGlideToken = welcomeGlideToken
        if (welcomeGlideToken > 0 && initialBirthOffset != 0.0) offsetDays = initialBirthOffset
    }
    var isDragging by remember { mutableStateOf(false) }
    var isReturning by remember { mutableStateOf(false) }
    var returnJob by remember { mutableStateOf<Job?>(null) }
    var glideJob by remember { mutableStateOf<Job?>(null) }
    var glideStage by remember { mutableStateOf(BirthGlideStage.NONE) }
    var glideHoldProgress by remember { mutableFloatStateOf(0f) }
    var glidePillVisible by remember { mutableStateOf(false) }
    var skipGlideHold by remember { mutableStateOf(false) }
    var arrivalBloom by remember { mutableFloatStateOf(0f) }
    var launchBreath by remember { mutableFloatStateOf(0f) }
    var lastSeenPulseSeq by remember { mutableIntStateOf(WelcomeHeartbeatBridge.pulseSeq.value) }
    val pulseSeq by WelcomeHeartbeatBridge.pulseSeq.collectAsState()
    var suppressAmbientPasses by remember { mutableStateOf(false) }
    var passCooldownJob by remember { mutableStateOf<Job?>(null) }
    var prevDragOffset by remember { mutableDoubleStateOf(0.0) }
    var lastResonancePeak by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    val subsolarLatDeg = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis).subsolarLatDeg }
    val resonanceSnapshot = remember(birthYmd, shownMillis) { PersonalResonanceMath.computeSnapshot(birthYmd, shownMillis) }
    val birthPhase = resonanceSnapshot?.birthPhase
    val peakOffsets = remember(birthPhase, nowMillis) {
        if (birthPhase != null) PersonalResonanceMath.findPeakOffsetsInRange(birthPhase, nowMillis, -365.0, 365.0)
        else emptyList()
    }
    val personalResonance = if (perceptionMode.showPersonalResonance) resonanceSnapshot?.resonanceStrength ?: 0f else 0f
    val auraGain = perceptionMode.resonanceAuraGain

    fun schedulePassCooldown(ms: Long = 2200L) {
        passCooldownJob?.cancel(); suppressAmbientPasses = true
        passCooldownJob = scope.launch { try { delay(ms); suppressAmbientPasses = false } finally { passCooldownJob = null } }
    }

    fun cancelReturn(startCooldownIfGliding: Boolean = true) {
        val wasGliding = glideJob != null || glideStage != BirthGlideStage.NONE
        returnJob?.cancel(); returnJob = null; glideJob?.cancel(); glideJob = null
        glideStage = BirthGlideStage.NONE; glideHoldProgress = 0f; glidePillVisible = false; skipGlideHold = false
        arrivalBloom = 0f; isReturning = false
        if (wasGliding) onCinematicChromeAlphaChange(1f)
        if (startCooldownIfGliding && wasGliding) schedulePassCooldown(2200L)
    }

    LaunchedEffect(shownMillis) { onShownMillisChange(shownMillis) }
    LaunchedEffect(offsetDays, isDragging) {
        if (!isDragging) return@LaunchedEffect
        haptics.onStep(view, offsetDays, info.phase)
        if (perceptionMode.showPersonalResonance && birthPhase != null && peakOffsets.isNotEmpty()) {
            val lo = minOf(prevDragOffset, offsetDays)
            val hi = maxOf(prevDragOffset, offsetDays)
            val hitPeak = peakOffsets.firstOrNull { peak ->
                (prevDragOffset != offsetDays && peak in lo..hi) ||
                    (abs(offsetDays - peak) <= 0.18 && abs(prevDragOffset - peak) > 0.18)
            }
            if (hitPeak != null && lastResonancePeak != hitPeak) {
                lastResonancePeak = hitPeak
                LunariumHaptics.tickResonanceDetent(view)
            } else if (lastResonancePeak != null && abs(offsetDays - lastResonancePeak!!) > 0.45) {
                lastResonancePeak = null
            }
        }
        prevDragOffset = offsetDays
    }
    LaunchedEffect(pulseSeq, reducedMotion) {
        if (pulseSeq <= lastSeenPulseSeq) return@LaunchedEffect
        lastSeenPulseSeq = pulseSeq
        if (reducedMotion || welcomeGlideToken != 0 || welcomeCoversStage) { launchBreath = 0f; return@LaunchedEffect }
        try {
            val startNanos = withFrameNanos { it }
            while (true) {
                val elapsedMs = (withFrameNanos { it } - startNanos) / 1_000_000f
                if (elapsedMs >= LunariumHeartbeatHaptics.LAUNCH_BREATH_WINDOW_MS) break
                launchBreath = LunariumHeartbeatHaptics.launchBreathIntensity(elapsedMs, reducedMotion = false)
            }
        } finally { launchBreath = 0f }
    }
    val pauseIdleForHandoff = welcomeCoversStage || glideStage == BirthGlideStage.HOLD || (welcomeGlideToken > 0 && !reducedMotion && glideStage == BirthGlideStage.NONE)
    LaunchedEffect(suppressAmbientPasses) { SkyParallaxBridge.suppressAmbientSkyPasses = suppressAmbientPasses }
    LaunchedEffect(offsetDays, pauseIdleForHandoff, glideStage) {
        if (pauseIdleForHandoff) SkyParallaxBridge.scrubShift = SkyParallaxBridge.baseShift
        else if (glideStage != BirthGlideStage.GLIDING) SkyParallaxBridge.scrubShift = SkyParallaxBridge.baseShift + (offsetDays * 0.14).toFloat().coerceIn(-6f, 6f)
    }
    LaunchedEffect(welcomeGlideToken, welcomeGlideFromBirthYmd, reducedMotion) {
        if (welcomeGlideToken <= 0) {
            onCinematicChromeAlphaChange(1f)
            return@LaunchedEffect
        }
        val startOffset = initialBirthOffset
        if (startOffset == 0.0) {
            onCinematicChromeAlphaChange(1f)
            onWelcomeGlideConsumed()
            return@LaunchedEffect
        }
        cancelReturn(startCooldownIfGliding = false); passCooldownJob?.cancel(); passCooldownJob = null
        suppressAmbientPasses = true; isReturning = true
        onCinematicChromeAlphaChange(0f)
        glideJob = scope.launch {
            var completedNaturally = false
            try {
                glideStage = BirthGlideStage.HOLD; glideHoldProgress = 0f; glidePillVisible = true; skipGlideHold = false
                arrivalBloom = 0f; offsetDays = startOffset; onCinematicChromeAlphaChange(0f)
                val preBloomMs = withFrameMillis { it }
                while (!skipGlideHold && (withFrameMillis { it } - preBloomMs) < 350L) { }
                val stillnessStartMs = withFrameMillis { it }
                while (!skipGlideHold) {
                    val elapsedStill = (withFrameMillis { it } - stillnessStartMs).coerceAtLeast(0L)
                    val u = if (elapsedStill < 550L) (elapsedStill / 550f).coerceIn(0f, 1f) else (1f - ((elapsedStill - 550L) / 1100f).coerceIn(0f, 1f))
                    arrivalBloom = u * u * (3f - 2f * u)
                    if (elapsedStill >= 1650L) break
                }
                arrivalBloom = 0f
                val holdStartMs = withFrameMillis { it }
                while (!skipGlideHold) {
                    val p = ((withFrameMillis { it } - holdStartMs).coerceAtLeast(0L).toFloat() / 2600f).coerceIn(0f, 1f)
                    glideHoldProgress = p; if (p >= 1f) break
                }
                glideStage = BirthGlideStage.GLIDING
                val glideStartBase = SkyParallaxBridge.baseShift
                SkyParallaxBridge.scrubShift = glideStartBase
                val startMs = withFrameMillis { it }
                while (true) {
                    val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                    val t = (elapsed.toDouble() / 3200.0).coerceIn(0.0, 1.0)
                    val eased = MoonLighting.cubicEaseInOut(t)
                    offsetDays = startOffset * (1.0 - eased)
                    SkyParallaxBridge.scrubShift = glideStartBase + ((offsetDays - startOffset) * 0.10).toFloat().coerceIn(-2.4f, 2.4f)
                    val chromeAlpha = if (t < 0.48) 0f else {
                        val u = ((t - 0.48) / 0.52).toFloat().coerceIn(0f, 1f)
                        u * u * (3f - 2f * u)
                    }
                    onCinematicChromeAlphaChange(chromeAlpha)
                    if (t >= 1.0) break
                }
                offsetDays = 0.0
                SkyParallaxBridge.baseShift = SkyParallaxBridge.scrubShift
                completedNaturally = true
            } finally {
                glideStage = BirthGlideStage.NONE; glideHoldProgress = 0f; glidePillVisible = false; skipGlideHold = false
                arrivalBloom = 0f; isReturning = false; glideJob = null; onCinematicChromeAlphaChange(1f)
                if (completedNaturally) schedulePassCooldown(2200L)
                onWelcomeGlideConsumed()
            }
        }
    }
    DisposableEffect(Unit) { onDispose { passCooldownJob?.cancel(); passCooldownJob = null; SkyParallaxBridge.scrubShift = SkyParallaxBridge.baseShift; SkyParallaxBridge.suppressAmbientSkyPasses = false; onScrubActiveChange(false); onCinematicChromeAlphaChange(1f) } }

    fun startReturnAnimation() {
        cancelReturn()
        if (abs(offsetDays) < 1e-4) { offsetDays = 0.0; return }
        isReturning = true
        returnJob = scope.launch {
            try {
                delay(MoonLighting.SCRUB_HOLD_MS)
                if (reducedMotion) {
                    offsetDays = 0.0
                    LunariumHaptics.tickReturn(view)
                    return@launch
                }
                val fromDays = offsetDays
                val startMs = withFrameMillis { it }
                var lastSweepTickMs = 0L
                while (true) {
                    val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                    val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                    offsetDays = fromDays * (1.0 - MoonLighting.cubicEaseInOut(t))
                    if (t in 0.06..0.92 && abs(offsetDays) > 0.15 && elapsed - lastSweepTickMs >= 135L) {
                        lastSweepTickMs = elapsed
                        LunariumHaptics.tickReturnSweep(view, t.toFloat())
                    }
                    if (t >= 1.0) break
                }
                offsetDays = 0.0
                LunariumHaptics.tickReturn(view)
            } finally {
                isReturning = false; returnJob = null
            }
        }
    }

    val onDragDelta: (Double) -> Unit = { d -> offsetDays = (offsetDays + d).coerceIn(-365.0, 365.0) }
    val onDragStart: () -> Unit = {
        cancelReturn()
        isDragging = true
        prevDragOffset = offsetDays
        lastResonancePeak = peakOffsets.firstOrNull { abs(offsetDays - it) <= 0.18 }
        haptics.reset(offsetDays, info.phase)
        LunariumHaptics.tickMoonGrab(view)
    }
    val onDragEnd: () -> Unit = {
        isDragging = false
        if (abs(offsetDays) >= 0.05) LunariumHaptics.tickScrubRelease(view)
        startReturnAnimation()
    }

    val dialModifier = Modifier.excludeFromSkyTaps("moon_dial").graphicsLayer { alpha = cinematicChromeAlpha }.blockTouchesWhen(cinematicChromeAlpha < 0.5f)
    val activeBirthYmd = welcomeGlideFromBirthYmd ?: birthYmd
    val animateMoonIdle = !reducedMotion && !pauseIdleForHandoff
    val visibleGlideStage = if (welcomeCoversStage) BirthGlideStage.NONE else glideStage
    val effectiveArrivalBloom = maxOf(arrivalBloom, launchBreath * 0.55f)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().graphicsLayer { alpha = if (welcomeCoversStage) 0f else 1f }.blockTouchesWhen(welcomeCoversStage),
    ) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val diskSize = if (isLandscape) min(226.dp, maxHeight * 0.67f).coerceAtLeast(158.dp) else minOf(maxWidth * 0.72f, maxHeight * 0.515f).coerceIn(178.dp, 282.dp)
        Box(Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CosmosStage(info, subsolarLatDeg, diskSize, personalResonance, auraGain, perceptionMode, effectiveArrivalBloom, isDragging, reducedMotion, animateMoonIdle, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, onMoonStageGeometry, Modifier.weight(1.1f).fillMaxHeight())
                    Box(Modifier.weight(0.9f).fillMaxHeight()) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            MoonTimeResonanceDial(nowMillis, shownMillis, info, offsetDays, isDragging, isReturning, strings, birthPhase, auraGain, perceptionMode, resonanceSnapshot, peakOffsets, onOpenMyMoon, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, modifier = dialModifier)
                        }
                        BirthMoonTopTitle(visibleGlideStage, activeBirthYmd, cinematicChromeAlpha, strings, Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
                        BirthMoonReturnPill(visibleGlideStage, glideHoldProgress, glidePillVisible && !welcomeCoversStage, strings.lang, { LunariumHaptics.tickSoftTap(view); skipGlideHold = true }, Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        CosmosStage(info, subsolarLatDeg, diskSize, personalResonance, auraGain, perceptionMode, effectiveArrivalBloom, isDragging, reducedMotion, animateMoonIdle, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, onMoonStageGeometry, Modifier.fillMaxSize())
                        BirthMoonTopTitle(visibleGlideStage, activeBirthYmd, cinematicChromeAlpha, strings, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
                        BirthMoonReturnPill(visibleGlideStage, glideHoldProgress, glidePillVisible && !welcomeCoversStage, strings.lang, { LunariumHaptics.tickSoftTap(view); skipGlideHold = true }, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    MoonTimeResonanceDial(nowMillis, shownMillis, info, offsetDays, isDragging, isReturning, strings, birthPhase, auraGain, perceptionMode, resonanceSnapshot, peakOffsets, onOpenMyMoon, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, modifier = dialModifier)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun CosmosStage(
    info: MoonInfo, subsolarLatDeg: Double, diskSize: Dp,
    personalResonance: Float, auraGain: Float, perceptionMode: PerceptionMode, arrivalBloom: Float,
    isDragging: Boolean, reducedMotion: Boolean, animateIdle: Boolean, strings: LunariumStrings,
    onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit,
    onScrubActiveChange: (Boolean) -> Unit, onMoonStageGeometry: (Offset, Dp) -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val moonPxPerDay = with(density) { (diskSize / 4.2f).toPx().coerceAtLeast(24f) }
    var activeDrag by remember { mutableStateOf(false) }

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        MoonDiskCanvas(
            phase = info.phase, illum = info.illum, diskSize = diskSize,
            accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
            isDragging = isDragging, interactive = false, animateIdle = animateIdle, subsolarLatDeg = subsolarLatDeg,
            personalResonance = personalResonance, auraGain = auraGain, perceptionMode = perceptionMode,
            arrivalBloom = arrivalBloom,
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    if (!coords.isAttached) return@onGloballyPositioned
                    val topLeft = coords.positionInRoot()
                    val measuredDiskDp = if (coords.size.width > 0) with(density) { coords.size.width.toDp() } else diskSize
                    onMoonStageGeometry(Offset(topLeft.x + coords.size.width * 0.5f, topLeft.y + coords.size.height * 0.5f), measuredDiskDp)
                }
                .horizontalScrub(moonPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
        )
        ForegroundMoonMeteorOverlay(reducedMotion = reducedMotion, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun ForegroundMoonMeteorOverlay(reducedMotion: Boolean, modifier: Modifier = Modifier) {
    if (reducedMotion) return
    var progress by remember { mutableFloatStateOf(-1f) }
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var firstPass = true
        while (true) {
            delay(if (firstPass) { firstPass = false; 12_000L + Random.nextLong(8_001L) } else 24_000L + Random.nextLong(16_001L))
            seed = Random.nextInt(10_000)
            val startNs = withFrameNanos { it }
            val durNs = 620_000_000L
            while (true) {
                val p = ((withFrameNanos { it } - startNs).toFloat() / durNs).coerceIn(0f, 1f)
                progress = p
                if (p >= 1f) break
            }
            progress = -1f
        }
    }
    if (progress !in 0f..1f) return
    Canvas(modifier = modifier) {
        val rng = Random(seed * 4999L + 71L)
        val fromLeft = rng.nextBoolean()
        val angRad = (28f + rng.nextFloat() * 24f) * (PI.toFloat() / 180f)
        val dx = (if (fromLeft) 1f else -1f) * cos(angRad)
        val dy = sin(angRad)
        val span = minOf(size.width, size.height) * 0.92f
        val tailLen = minOf(size.width, size.height) * 0.18f
        val cx = size.width * (0.5f + (rng.nextFloat() - 0.5f) * 0.22f)
        val cy = size.height * (0.48f + (rng.nextFloat() - 0.5f) * 0.24f)
        val headD = (progress - 0.5f) * span
        val tailD = headD - tailLen
        val hx = cx + dx * headD; val hy = cy + dy * headD
        val tx = cx + dx * tailD; val ty = cy + dy * tailD
        val drawFade = sin(PI.toFloat() * progress).coerceIn(0f, 1f) * 0.86f
        val strokePx = 1.25.dp.toPx()
        drawLine(Brush.linearGradient(0f to Color.Transparent, 0.62f to Color(0xFFDCE6FF).copy(alpha = 0.42f * drawFade), 1f to Color.White.copy(alpha = drawFade), start = Offset(tx, ty), end = Offset(hx, hy)), Offset(tx, ty), Offset(hx, hy), strokePx, StrokeCap.Round)
        val glowR = strokePx * 2.8f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * drawFade), Color.Transparent), Offset(hx, hy), glowR), glowR, Offset(hx, hy))
    }
}
