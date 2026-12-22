package app.lunarium.ui.sky

import android.content.Context
import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import app.lunarium.ui.haptics.LunariumHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

internal const val SPUTNIK_AURA_BLOOM_SEC = 0.28f
internal const val SPUTNIK_AURA_HOLD_END_SEC = 1.00f
internal const val SPUTNIK_AURA_FADE_END_SEC = 3.40f
internal const val COMET_SPARK_DURATION_SEC = 0.85f
internal const val COMET_FLARE_DURATION_SEC = 0.60f
internal const val COMET_COLOR_EASE_IN_SEC = 0.10f

internal data class CometWarmupSpec(val stage: Int, val holdSec: Float, val fadeSec: Float, val totalSec: Float, val sparkIntensity: Float)

internal fun cometWarmupSpecForStage(stage: Int): CometWarmupSpec = when {
    stage <= 1 -> CometWarmupSpec(stage = 1, holdSec = 0.45f, fadeSec = 1.15f, totalSec = 1.60f, sparkIntensity = 1.00f)
    stage == 2 -> CometWarmupSpec(stage = 2, holdSec = 0.60f, fadeSec = 1.90f, totalSec = 2.50f, sparkIntensity = 1.25f)
    else -> CometWarmupSpec(stage = 3, holdSec = 0.80f, fadeSec = 2.80f, totalSec = 3.60f, sparkIntensity = 1.50f)
}

internal fun advanceCometWarmupStage(currentActiveStage: Int): Int = when {
    currentActiveStage <= 0 -> 1
    currentActiveStage == 1 -> 2
    else -> 3
}

internal fun computeCometColorBlend(
    nowSec: Float,
    stageStartSec: Float,
    stage: Int,
    currentPassId: Int,
    activePassId: Int,
): Float {
    if (activePassId != currentPassId || stage <= 0 || stageStartSec < 0f || nowSec < stageStartSec) return 0f
    val spec = cometWarmupSpecForStage(stage)
    val dt = nowSec - stageStartSec
    return when {
        dt < COMET_COLOR_EASE_IN_SEC -> {
            val u = (dt / COMET_COLOR_EASE_IN_SEC).coerceIn(0f, 1f)
            u * u * (3f - 2f * u)
        }
        dt <= spec.holdSec -> 1f
        dt < spec.totalSec -> {
            val inv = (1f - (dt - spec.holdSec) / spec.fadeSec).coerceIn(0f, 1f)
            inv * inv * (3f - 2f * inv)
        }
        else -> 0f
    }
}

internal fun effectiveCometWarmupStage(
    nowSec: Float, stageStartSec: Float, stage: Int, currentPassId: Int, activePassId: Int,
): Int = if (activePassId == currentPassId && stage > 0 && stageStartSec >= 0f && nowSec >= stageStartSec &&
    nowSec - stageStartSec < cometWarmupSpecForStage(stage).totalSec
) stage.coerceIn(1, 3) else 0

internal object SkySessionClock {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_SPUTNIK_LAST_DAY = "sputnik_last_launch_day"
    var sessionSalt by mutableIntStateOf(Random.nextInt(1, 10_000)); var cometResumeEpoch by mutableIntStateOf(0)
    var isFirstLaunchToday by mutableStateOf(true); var sessionFirstLaunchToday by mutableStateOf(true); var premiereWaveFiredForEpoch by mutableIntStateOf(-1)
    private var dailyLaunchInitialized = false
    private var auroraLockKey: Long = Long.MIN_VALUE; private var auroraLockValue: Boolean = false
    var sessionSec by mutableFloatStateOf(0f); var frameTimeSec by mutableFloatStateOf(0f)
    var sputnikTapTimeSec by mutableFloatStateOf(-100f); var sputnikTapPassId by mutableIntStateOf(-1)
    var sputnikGoldenTapTimeSec by mutableFloatStateOf(-100f); var sputnikGoldenPassId by mutableIntStateOf(-1)
    var activeMoonPhase by mutableDoubleStateOf(0.0); var activeForegroundMeteors: List<MeteorItem> = emptyList()

    fun ensureDailyLaunchState(context: Context) {
        if (dailyLaunchInitialized) return
        val cal = java.util.Calendar.getInstance()
        val today = String.format(java.util.Locale.US, "%04d-%02d-%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isFirstLaunchToday = prefs.getString(KEY_SPUTNIK_LAST_DAY, null) != today
        sessionFirstLaunchToday = isFirstLaunchToday
        prefs.edit().putString(KEY_SPUTNIK_LAST_DAY, today).apply(); dailyLaunchInitialized = true
    }
    fun forceFirstLaunchPremiere() { isFirstLaunchToday = true; sessionFirstLaunchToday = true; dailyLaunchInitialized = true; premiereWaveFiredForEpoch = -1 }
    fun consumeFirstLaunchPremiere() { isFirstLaunchToday = false }

    fun unlockedAuroraForPass(passId: Int, currentUnlocked: Boolean): Boolean {
        val key = (cometResumeEpoch.toLong() shl 32) or (passId.toLong() and 0xFFFF_FFFFL)
        if (auroraLockKey != key) { auroraLockKey = key; auroraLockValue = currentUnlocked }
        return auroraLockValue
    }

    fun advanceCometSession() {
        cometResumeEpoch += 1; auroraLockKey = Long.MIN_VALUE; sessionFirstLaunchToday = isFirstLaunchToday
        val next = (sessionSalt + 1) and 0x7FFF_FFFF; sessionSalt = if (next == 0) 1 else next
    }

    fun resetPassInteractions() {
        sputnikTapTimeSec = -100f; sputnikTapPassId = -1; sputnikGoldenTapTimeSec = -100f; sputnikGoldenPassId = -1
    }
}

internal object SkyRewards {
    private const val PREFS = "lunarium_prefs"
    private const val KEY_SPUTNIK = "reward_sputnik_catches"
    private const val KEY_COMET = "reward_comet_catches"
    var sputnikCatches by mutableIntStateOf(0); var cometCatches by mutableIntStateOf(0)
    private var loaded = false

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

internal object SkyCometTapState {
    var flareStartSec by mutableFloatStateOf(-100f); var flarePassId by mutableIntStateOf(-1)
    var palettePassId by mutableIntStateOf(-1); var tapPaletteIdx by mutableIntStateOf(0)
    var sparkStartSec by mutableFloatStateOf(-100f); var sparkPassId by mutableIntStateOf(-1)
    var sparkSeed by mutableIntStateOf(0)
    var warmupStage by mutableIntStateOf(0); var warmupStartSec by mutableFloatStateOf(-100f)

    fun reset() {
        flareStartSec = -100f; flarePassId = -1; palettePassId = -1; tapPaletteIdx = 0
        sparkStartSec = -100f; sparkPassId = -1; sparkSeed = 0
        warmupStage = 0; warmupStartSec = -100f
    }

    fun flareBoostFor(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float =
        computeCometFlareBoost(nowSec, flareStartSec, passId, flarePassId)

    fun colorBlendFor(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float =
        computeCometColorBlend(nowSec, warmupStartSec, warmupStage, passId, palettePassId)

    fun paletteFor(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): CometPalette? =
        if (effectiveCometWarmupStage(nowSec, warmupStartSec, warmupStage, passId, palettePassId) > 0) TAP_SHIFT_PALETTES[tapPaletteIdx] else null

    fun sparkIntensityFor(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float {
        val stage = effectiveCometWarmupStage(nowSec, warmupStartSec, warmupStage, passId, palettePassId)
        return if (stage > 0) cometWarmupSpecForStage(stage).sparkIntensity else 1f
    }

    fun sparkProgressFor(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float =
        computeCometSparkProgress(nowSec, sparkStartSec, passId, sparkPassId)

    fun sparkSeedFor(passId: Int): Int = if (passId == sparkPassId) sparkSeed else 0

    fun triggerCometTap(context: Context, view: View, scope: CoroutineScope, comet: CometPass) {
        val nowSec = SkySessionClock.frameTimeSec
        val currentStage = effectiveCometWarmupStage(nowSec, warmupStartSec, warmupStage, comet.passId, palettePassId)
        val nextStage = advanceCometWarmupStage(currentStage)
        warmupStage = nextStage; warmupStartSec = nowSec
        flareStartSec = nowSec; flarePassId = comet.passId
        tapPaletteIdx = nextCometTapPaletteIndex(comet.passId, palettePassId, tapPaletteIdx, comet.palette)
        palettePassId = comet.passId; sparkStartSec = nowSec; sparkPassId = comet.passId; sparkSeed += 1
        SkyRewards.recordCatch(context, isSputnik = false)
        LunariumHaptics.tickSoftTap(view)
        if (nextStage == 3) {
            scope.launch { delay(90L); LunariumHaptics.tickSoftTap(view) }
        }
    }
}

internal fun computeSputnikGoldenAuraStrength(
    nowSec: Float, tapTimeSec: Float, currentPassId: Int, tappedPassId: Int,
): Float {
    if (tappedPassId != currentPassId || tapTimeSec < 0f || nowSec < tapTimeSec) return 0f
    val dt = nowSec - tapTimeSec
    return when {
        dt < SPUTNIK_AURA_BLOOM_SEC -> {
            val u = (dt / SPUTNIK_AURA_BLOOM_SEC).coerceIn(0f, 1f)
            u * u * (3f - 2f * u)
        }
        dt <= SPUTNIK_AURA_HOLD_END_SEC -> 1f
        dt < SPUTNIK_AURA_FADE_END_SEC -> {
            val u = (1f - (dt - SPUTNIK_AURA_HOLD_END_SEC) / (SPUTNIK_AURA_FADE_END_SEC - SPUTNIK_AURA_HOLD_END_SEC)).coerceIn(0f, 1f)
            u * u * (3f - 2f * u)
        }
        else -> 0f
    }
}

internal fun nextCometTapPaletteIndex(
    passId: Int, activePalettePassId: Int, currentIdx: Int, basePalette: CometPalette,
): Int {
    val count = TAP_SHIFT_PALETTES.size
    val candidate = if (activePalettePassId == passId) {
        ((currentIdx + 1) % count + count) % count
    } else {
        val baseIdx = TAP_SHIFT_PALETTES.indexOf(basePalette)
        if (baseIdx >= 0) (baseIdx + 1) % count else 0
    }
    return if (TAP_SHIFT_PALETTES[candidate] == basePalette) (candidate + 1) % count else candidate
}

internal fun computeCometSparkProgress(
    nowSec: Float, sparkStartSec: Float, currentPassId: Int, sparkPassId: Int,
): Float {
    if (currentPassId != sparkPassId || sparkStartSec < 0f || nowSec < sparkStartSec) return -1f
    val p = (nowSec - sparkStartSec) / COMET_SPARK_DURATION_SEC
    return if (p in 0f..1f) p else -1f
}

internal fun computeCometFlareBoost(
    nowSec: Float, flareStartSec: Float, currentPassId: Int, flarePassId: Int,
): Float {
    if (currentPassId != flarePassId || flareStartSec < 0f || nowSec < flareStartSec) return 0f
    return (1f - (nowSec - flareStartSec) / COMET_FLARE_DURATION_SEC).coerceIn(0f, 1f)
}

internal fun currentSputnikPulse(passId: Int): Float = if (passId == SkySessionClock.sputnikTapPassId) {
    ((SkySessionClock.frameTimeSec - SkySessionClock.sputnikTapTimeSec) / SPUTNIK_TAP_PATTERN_DURATION_SEC).takeIf { it in 0f..1f } ?: -1f
} else -1f

internal fun currentSputnikGoldenAura(passId: Int): Float = computeSputnikGoldenAuraStrength(
    SkySessionClock.frameTimeSec, SkySessionClock.sputnikGoldenTapTimeSec, passId, SkySessionClock.sputnikGoldenPassId,
)

internal fun isSputnikTapHit(
    tapX: Float, tapY: Float, pass: SputnikPass, width: Float, height: Float, density: Float,
    hitRadiusPx: Float = 52f * density,
): Boolean {
    val p = sputnikPosition(pass, width, height, density)
    return hypot(tapX - p.x, tapY - p.y) <= hitRadiusPx
}

internal const val SPUTNIK_TAP_BEACON_DURATION_MS = 1850L

internal fun sputnikTapBeaconDurationMs(playFullFlybyBeep: Boolean): Long =
    if (playFullFlybyBeep) SPUTNIK_TAP_BEACON_DURATION_MS else 0L

internal fun shouldInterceptSputnikEdgeTap(
    x: Float, y: Float, sputnikX: Float, sputnikY: Float, hitRadiusPx: Float,
    cardRects: Collection<SkyExclusionRect>, edgeForgivenessPx: Float,
): Boolean = !isPointBlockedByCards(x, y, cardRects, edgeForgivenessPx) &&
    hypot(x - sputnikX, y - sputnikY) <= hitRadiusPx

internal fun shouldTriggerSputnikBehindCardTap(
    activeTabIndex: Int,
    anyConsumed: Boolean,
    endConsumed: Boolean,
    withinHitRadius: Boolean,
): Boolean = activeTabIndex > 0 && !anyConsumed && !endConsumed && withinHitRadius

internal fun triggerSputnikCatch(
    context: Context, view: View, scope: CoroutineScope, passId: Int, playFullFlybyBeep: Boolean = true,
) {
    val nowSec = SkySessionClock.frameTimeSec
    SkySessionClock.sputnikTapTimeSec = nowSec; SkySessionClock.sputnikTapPassId = passId
    SkySessionClock.sputnikGoldenTapTimeSec = nowSec; SkySessionClock.sputnikGoldenPassId = passId
    SkySputnikEffectState.recordTap(passId, nowSec)
    SkyRewards.recordCatch(context, isSputnik = true)
    val beaconMs = sputnikTapBeaconDurationMs(playFullFlybyBeep)
    if (beaconMs > 0L) {
        val tappedAtMs = SystemClock.elapsedRealtime()
        scope.launch {
            LunariumHaptics.playSputnikBeep(view) {
                SystemClock.elapsedRealtime() - tappedAtMs < beaconMs &&
                currentSessionSputnik()?.passId == passId
            }
        }
    }
}

internal fun currentSessionSputnik(sessionSec: Float = SkySessionClock.sessionSec): SputnikPass? =
    sputnikPassAt(sessionSec, SkySessionClock.sessionSalt, SkySessionClock.sessionFirstLaunchToday)

internal fun currentSessionComet(
    sessionSec: Float = SkySessionClock.sessionSec,
    moonPhase: Double = SkySessionClock.activeMoonPhase,
): CometPass? {
    if (currentSessionSputnik(sessionSec) != null) return null
    val probe = cometPassAt(sessionSec, false, SkySessionClock.sessionSalt, moonPhase, SkySessionClock.sessionFirstLaunchToday) ?: return null
    return if (SkySessionClock.unlockedAuroraForPass(probe.passId, SkyRewards.cometCatches >= 1)) {
        cometPassAt(sessionSec, true, SkySessionClock.sessionSalt, moonPhase, SkySessionClock.sessionFirstLaunchToday)
    } else probe
}

@Composable
internal fun Modifier.skyCometTapPass(enabled: Boolean, activeTabIndex: Int = -1): Modifier {
    if (!enabled) return this
    val context = LocalContext.current; val view = LocalView.current; val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val currentTab by rememberUpdatedState(activeTabIndex)
    return pointerInput(enabled, density) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downPos = down.position; val downTime = down.uptimeMillis
            val w = size.width.toFloat(); val h = size.height.toFloat()
            val tabRects = if (currentTab >= 0) SkyGapExclusionRegistry.rectsForTab(currentTab) else emptyList()
            val edgePx = SKY_CARD_EDGE_FORGIVENESS_DP * density
            val hitPx = 52f * density
            val downSputnik = if (!SkyParallaxBridge.passesSuppressed && currentTab != 0) currentSessionSputnik() else null
            val candidateEdgeCatch = downSputnik != null && run {
                val p = sputnikPosition(downSputnik, w, h, density)
                shouldInterceptSputnikEdgeTap(downPos.x, downPos.y, p.x, p.y, hitPx, tabRects, edgePx)
            }
            var maxDrift = 0f; var anyConsumed = down.isConsumed; var up: PointerInputChange? = null
            if (candidateEdgeCatch) {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    maxDrift = max(maxDrift, (change.position - downPos).getDistance())
                    if (!change.pressed) { up = change; break }
                }
                val end = up ?: return@awaitEachGesture
                if (maxDrift <= 24f * density && (end.uptimeMillis - downTime) <= 450L && !SkyParallaxBridge.passesSuppressed) {
                    val live = currentSessionSputnik()
                    if (live != null) {
                        val p = sputnikPosition(live, w, h, density)
                        if (shouldInterceptSputnikEdgeTap(end.position.x, end.position.y, p.x, p.y, hitPx, tabRects, edgePx)) {
                            end.consume()
                            triggerSputnikCatch(context, view, scope, live.passId, playFullFlybyBeep = true)
                            return@awaitEachGesture
                        }
                    }
                }
                return@awaitEachGesture
            }
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                maxDrift = max(maxDrift, (change.position - downPos).getDistance())
                anyConsumed = anyConsumed || change.isConsumed
                if (!change.pressed) { up = change; break }
            }
            val end = up ?: return@awaitEachGesture
            if (end.isConsumed || anyConsumed || maxDrift > 24f * density ||
                (end.uptimeMillis - downTime) > 450L || SkyParallaxBridge.passesSuppressed
            ) return@awaitEachGesture
            val blockedByCards = isPointBlockedByCards(end.position.x, end.position.y, tabRects, edgePx)
            val liveSputnik = currentSessionSputnik()
            if (liveSputnik != null) {
                val hitSputnik = isSputnikTapHit(end.position.x, end.position.y, liveSputnik, w, h, density, hitPx)
                val allowBehindCard = shouldTriggerSputnikBehindCardTap(currentTab, anyConsumed, end.isConsumed, hitSputnik)
                if (allowBehindCard || (!blockedByCards && hitSputnik)) {
                    triggerSputnikCatch(context, view, scope, liveSputnik.passId, playFullFlybyBeep = true)
                    return@awaitEachGesture
                }
            }
            if (blockedByCards) return@awaitEachGesture
            val liveComet = currentSessionComet() ?: return@awaitEachGesture
            if (cometTapHitDistance(end.position, liveComet, w, h, density) <= 60f * density) {
                SkyCometTapState.triggerCometTap(context, view, scope, liveComet)
            }
        }
    }
}

@Composable
fun SputnikPassOverlay(modifier: Modifier = Modifier, suppressPasses: Boolean = false) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    if (reducedMotion) return
    val sputnikLabelLayout = rememberSputnikLabelLayout()
    LaunchedEffect(context) { SkyRewards.ensureLoaded(context); SkySessionClock.ensureDailyLaunchState(context) }
    val suppressed = suppressPasses || SkyParallaxBridge.passesSuppressed

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f || suppressed) return@Canvas
        val sessionSec = SkySessionClock.sessionSec
        if (SkySessionClock.activeForegroundMeteors.isNotEmpty()) {
            drawMeteors(SkySessionClock.activeForegroundMeteors, foregroundOnly = true)
        }
        currentSessionSputnik(sessionSec)?.let { pass ->
            val nowSec = SkySessionClock.frameTimeSec
            drawSputnikPass(
                pass = pass,
                labelLayout = sputnikLabelLayout,
                goldenAuraStrength = currentSputnikGoldenAura(pass.passId),
                tapPulseProgress = currentSputnikPulse(pass.passId),
                ringCount = SkySputnikEffectState.effectiveRingCount(pass.passId, nowSec),
                ringFade = SkySputnikEffectState.effectiveRingFade(pass.passId, nowSec),
                dischargeProgress = SkySputnikEffectState.dischargeProgress(pass.passId, nowSec),
                tapPattern = SkySputnikEffectState.activePattern ?: SputnikSignalPattern.RADIO_RIPPLE,
                tapPatternSeed = SkySputnikEffectState.patternSeed,
            )
        }
    }
}
