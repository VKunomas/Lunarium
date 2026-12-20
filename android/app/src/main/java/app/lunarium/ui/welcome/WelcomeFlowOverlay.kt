package app.lunarium.ui.welcome

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val DEFAULT_BIRTH_YMD = "1992-06-15"

@Composable
fun WelcomeFlowOverlay(
    lang: AppLanguage,
    strings: LunariumStrings,
    initialBirthYmd: String?,
    reducedMotion: Boolean,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    tab1MoonCenterPx: Offset? = null,
    tab1MoonDiskSizeDp: Dp? = null,
    onCompleteWithBirthDate: (String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val copy = remember(lang) { welcomeAndModeCopyFor(lang) }
    var beat by remember { mutableIntStateOf(0) }
    var selectedYmd by remember {
        mutableStateOf(initialBirthYmd?.takeIf { LunarCalendarMath.parseAndValidateBirthDate(it, false) != null } ?: DEFAULT_BIRTH_YMD)
    }

    var isLaunchingCosmos by remember { mutableStateOf(false) }
    val controlsAlpha by animateFloatAsState(if (isLaunchingCosmos) 0f else 1f, tween(if (reducedMotion) 0 else 320, easing = FastOutSlowInEasing), label = "launchControlsAlpha")
    val backdropBrush = remember { Brush.verticalGradient(0.0f to Color.Transparent, 0.48f to Color.Transparent, 0.80f to Color(0x30000000), 1.0f to Color(0x5A000000)) }

    Box(modifier = modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = controlsAlpha }.background(backdropBrush))
        AnimatedContent(
            targetState = beat,
            transitionSpec = { val d = if (reducedMotion) 0 else 340; fadeIn(tween(d)) togetherWith fadeOut(tween(d)) },
            label = "welcomeBeatTransition",
        ) { currentBeat ->
            if (currentBeat == 0) {
                WelcomeBeatEssence(
                    strings, copy.welcomeTitle, copy.beat1Subtitle, copy.beat1PrimaryCta, copy.skipCta, reducedMotion, perceptionMode,
                    onPersonalize = { LunariumHaptics.tickSoftTap(view); beat = 1 },
                    onSkip = { LunariumHaptics.tickSoftTap(view); onSkip() },
                )
            } else {
                WelcomeBeatBirthMoon(
                    lang, strings, selectedYmd, reducedMotion, perceptionMode, tab1MoonCenterPx, tab1MoonDiskSizeDp,
                    isLaunchingCosmos, controlsAlpha, onStartLaunch = { isLaunchingCosmos = true },
                    onYmdChange = { selectedYmd = it }, onComplete = { onCompleteWithBirthDate(selectedYmd) },
                    onSkip = { LunariumHaptics.tickSoftTap(view); onSkip() },
                )
            }
        }
    }
}

@Composable
private fun WelcomeBeatEssence(
    strings: LunariumStrings, title: String, subtitle: String, primaryLabel: String, skipLabel: String,
    reducedMotion: Boolean, perceptionMode: PerceptionMode, onPersonalize: () -> Unit, onSkip: () -> Unit,
) {
    val view = LocalView.current; val todayMillis = remember { System.currentTimeMillis() }
    val todayInfo = remember(todayMillis) { MoonCalculator.info(todayMillis) }
    val subsolarLat = remember(todayMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(todayMillis).subsolarLatDeg }
    val initialPulseSeq = remember { WelcomeHeartbeatBridge.pulseSeq.value }
    val pulseSeq by WelcomeHeartbeatBridge.pulseSeq.collectAsState()
    val heartbeatGlow = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(view, reducedMotion) { delay(260L); LunariumHaptics.playWelcomePulse(view, reducedMotion) }
    LaunchedEffect(pulseSeq, reducedMotion) {
        if (reducedMotion || pulseSeq <= initialPulseSeq) { heartbeatGlow.floatValue = 0f; return@LaunchedEffect }
        val startNanos = withFrameNanos { it }
        while (true) {
            val elapsedMs = (withFrameNanos { it } - startNanos) / 1_000_000f
            if (elapsedMs >= LunariumHeartbeatHaptics.LAUNCH_BREATH_WINDOW_MS) { heartbeatGlow.floatValue = 0f; break }
            heartbeatGlow.floatValue = LunariumHeartbeatHaptics.launchBreathIntensity(elapsedMs, reducedMotion = false)
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(Modifier.height(12.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                WarmGoldMoonCorona(Modifier.size(240.dp).graphicsLayer {
                    val g = heartbeatGlow.floatValue; val s = 1f + 0.08f * g; scaleX = s; scaleY = s; alpha = (0.22f + 0.20f * g) / 0.42f
                }, alpha = 0.42f)
                MoonDiskCanvas(todayInfo.phase, todayInfo.illum, 186.dp, strings.moonDiskCd, interactive = false, animateIdle = !reducedMotion, subsolarLatDeg = subsolarLat, perceptionMode = perceptionMode)
            }
            Spacer(Modifier.height(26.dp))
            Text(title, color = LunariumColors.Text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(12.dp))
            Text(subtitle, color = LunariumColors.AccentSilver.copy(alpha = 0.92f), fontSize = 14.5.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            ObsidianGoldPrimaryCta(label = primaryLabel, onClick = onPersonalize)
            Spacer(Modifier.height(10.dp))
            QuietSkipButton(label = skipLabel, onClick = onSkip)
        }
    }
}

@Composable
private fun WelcomeBeatBirthMoon(
    lang: AppLanguage, strings: LunariumStrings, selectedYmd: String, reducedMotion: Boolean, perceptionMode: PerceptionMode,
    tab1MoonCenterPx: Offset?, tab1MoonDiskSizeDp: Dp?,
    isLaunchingCosmos: Boolean, controlsAlpha: Float, onStartLaunch: () -> Unit,
    onYmdChange: (String) -> Unit, onComplete: () -> Unit, onSkip: () -> Unit,
) {
    val view = LocalView.current; val focusManager = LocalFocusManager.current; val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val copy = remember(lang) { welcomeAndModeCopyFor(lang) }
    val imeBottomPx = WindowInsets.ime.getBottom(density); val isImeVisible = imeBottomPx > 0
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    var isPickerReady by remember { mutableStateOf(false) }; var isDigitInputFocused by remember { mutableStateOf(false) }
    var isDismissingIme by remember { mutableStateOf(false) }; var prevImeVisible by remember { mutableStateOf(isImeVisible) }
    var imeRespectsHeader by remember { mutableStateOf(false) }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }; var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var topSlotBottomPx by remember { mutableFloatStateOf(0f) }; var bottomPanelTopPx by remember { mutableFloatStateOf(0f) }
    var footerHeightPx by remember { mutableFloatStateOf(0f) }
    var closedPanelTopPx by remember(rootSize.height) { mutableFloatStateOf(-1f) }
    var stableImeCenterYPx by remember(rootSize.height) { mutableFloatStateOf(-1f) }
    var stableImeScale by remember(rootSize.height) { mutableFloatStateOf(0.38f) }
    var lastImePanelTopPx by remember(rootSize.height) { mutableFloatStateOf(-1f) }

    val wantImeUp = !isLaunchingCosmos && (isDigitInputFocused || (isImeVisible && !isDismissingIme))
    val todayMillis = remember { System.currentTimeMillis() }; val todayInfo = remember(todayMillis) { MoonCalculator.info(todayMillis) }
    val birthNoonMillis = remember(selectedYmd) { PersonalResonanceMath.birthNoonMillis(selectedYmd) ?: PersonalResonanceMath.birthNoonMillis(DEFAULT_BIRTH_YMD)!! }
    val birthInfo = remember(birthNoonMillis) { MoonCalculator.info(birthNoonMillis) }
    val launchAnchorMillis = remember(isLaunchingCosmos) { System.currentTimeMillis() }
    val handoffMillis = remember(selectedYmd, launchAnchorMillis, isLaunchingCosmos) {
        if (!isLaunchingCosmos) birthNoonMillis
        else launchAnchorMillis + ((PersonalResonanceMath.findPeakOffsetsInRange(birthInfo.phase, launchAnchorMillis, -31.2, -1.5).lastOrNull() ?: -14.0) * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    }
    val handoffInfo = remember(handoffMillis) { MoonCalculator.info(handoffMillis) }
    val displayedMillis = when { isLaunchingCosmos -> handoffMillis; isPickerReady -> birthNoonMillis; else -> todayMillis }
    val displayedInfo = when { isLaunchingCosmos -> handoffInfo; isPickerReady -> birthInfo; else -> todayInfo }
    val displayedSubsolarLatDeg = remember(displayedMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(displayedMillis).subsolarLatDeg }
    val phaseName = strings.phases.getOrElse(birthInfo.nameIndex) { "" }

    var continuousPhase by remember { mutableFloatStateOf(todayInfo.phase.toFloat()) }
    LaunchedEffect(displayedInfo.phase) {
        continuousPhase += ((displayedInfo.phase.toFloat() - continuousPhase.mod(1f) + 0.5f).mod(1f)) - 0.5f
    }
    LaunchedEffect(isImeVisible) {
        if (prevImeVisible && !isImeVisible) {
            isDismissingIme = false; isDigitInputFocused = false; focusManager.clearFocus()
        }
        prevImeVisible = isImeVisible
    }
    val cosmicBreath = remember { Animatable(0f) }
    LaunchedEffect(isLaunchingCosmos, reducedMotion) {
        if (!isLaunchingCosmos) { cosmicBreath.snapTo(0f); return@LaunchedEffect }
        if (!reducedMotion) {
            launch { cosmicBreath.animateTo(1f, tween(700, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f))) }
            delay(780L)
        }
        onComplete()
    }

    val hypnoticEase = remember { CubicBezierEasing(0.16f, 1f, 0.30f, 1f) }
    val liftEase = remember { CubicBezierEasing(0.18f, 1f, 0.30f, 1f) }
    val targetDiskDp = tab1MoonDiskSizeDp ?: 256.dp
    val targetDiskPx = with(density) { targetDiskDp.toPx() }
    val fallbackCenter = Offset(rootSize.width * 0.5f, rootSize.height * 0.43f)
    val targetCenterLocal = if (tab1MoonCenterPx != null && rootSize.width > 0) tab1MoonCenterPx - rootOriginInRoot else fallbackCenter

    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val closedMarginPx = with(density) { 14.dp.toPx() }
    val imeMarginPx = with(density) { 10.dp.toPx() }
    val compactPanelPx = with(density) { 234.dp.toPx() }
    if (!isImeVisible && !isDigitInputFocused && !isLaunchingCosmos && bottomPanelTopPx > 0f && closedPanelTopPx < 0f) {
        closedPanelTopPx = bottomPanelTopPx
    }
    val effectiveClosedBottomPx = (if (closedPanelTopPx > 0f) closedPanelTopPx else rootSize.height * 0.58f) - closedMarginPx
    val closedSkyTopPx = (if (isPickerReady && topSlotBottomPx > 0f) maxOf(statusBarTopPx, topSlotBottomPx) else statusBarTopPx) + closedMarginPx
    val closedDesiredScale = if (isPickerReady) 0.62f else 0.72f
    val (closedScale, closedMidYPx) = fitMoonInBand(closedSkyTopPx, effectiveClosedBottomPx, targetDiskPx, closedDesiredScale)

    if (wantImeUp && isImeVisible && !isDismissingIme && bottomPanelTopPx > 0f) {
        if (lastImePanelTopPx < 0f || bottomPanelTopPx < lastImePanelTopPx) lastImePanelTopPx = bottomPanelTopPx
    }
    val imeSkyTopPx = (if (imeRespectsHeader && topSlotBottomPx > 0f) maxOf(statusBarTopPx, topSlotBottomPx) else statusBarTopPx) + imeMarginPx
    val estImePanelTopPx = if (lastImePanelTopPx > 0f) lastImePanelTopPx else (rootSize.height - maxOf(navBottomPx, rootSize.height * 0.34f) - compactPanelPx)
    val (liveImeScale, liveImeCenterYPx) = fitMoonInBand(imeSkyTopPx, estImePanelTopPx - imeMarginPx, targetDiskPx, 0.38f)
    if (wantImeUp && !isDismissingIme && rootSize.height > 0 && (stableImeCenterYPx < 0f || liveImeCenterYPx < stableImeCenterYPx)) {
        stableImeCenterYPx = liveImeCenterYPx; stableImeScale = liveImeScale
    }
    if (!wantImeUp && !isImeVisible && !isLaunchingCosmos) {
        imeRespectsHeader = isPickerReady
    }

    val targetScale = when { isLaunchingCosmos -> 1f; wantImeUp -> stableImeScale; else -> closedScale }
    val targetCenterYPx = when { isLaunchingCosmos -> targetCenterLocal.y; wantImeUp -> if (stableImeCenterYPx > 0f) stableImeCenterYPx else liveImeCenterYPx; else -> closedMidYPx }
    val moonDurationMs = when { reducedMotion -> 0; isLaunchingCosmos -> 780; wantImeUp -> 340; else -> 820 }
    val moonSpec = tween<Float>(moonDurationMs, easing = if (wantImeUp && !isLaunchingCosmos) liftEase else hypnoticEase)
    val animatedPhase by animateFloatAsState(continuousPhase, tween(if (reducedMotion) 0 else if (isLaunchingCosmos) 520 else 760, easing = hypnoticEase), label = "birthMoonPhase")
    val animSubsolarLat by animateFloatAsState(displayedSubsolarLatDeg.toFloat(), tween(if (reducedMotion) 0 else if (isLaunchingCosmos) 520 else 760, easing = hypnoticEase), label = "birthMoonLibration")
    val launchConverge by animateFloatAsState(if (isLaunchingCosmos) 1f else 0f, tween(if (reducedMotion) 0 else 520, easing = hypnoticEase), label = "launchConverge")
    val normAnimatedPhase = animatedPhase.mod(1f).toDouble()
    val derivedIllum = ((1.0 - cos(2.0 * Math.PI * normAnimatedPhase)) * 0.5).coerceIn(0.0, 1.0)
    val settledLaunch = isLaunchingCosmos && launchConverge >= 0.999f
    val renderPhase = if (settledLaunch) handoffInfo.phase else normAnimatedPhase
    val renderIllum = if (settledLaunch) handoffInfo.illum else derivedIllum + (handoffInfo.illum - derivedIllum) * launchConverge
    val renderSubsolar = if (settledLaunch) displayedSubsolarLatDeg else animSubsolarLat.toDouble()
    val launchResonance = if (isLaunchingCosmos && perceptionMode != PerceptionMode.SCIENCE) 1f else 0f
    val coronaAlpha by animateFloatAsState(if (isLaunchingCosmos) 0f else if (isPickerReady) 0.26f else 0.18f, tween(if (reducedMotion) 0 else if (isLaunchingCosmos) 620 else 680, easing = hypnoticEase), label = "birthMoonCoronaAlpha")
    val footerAlpha by animateFloatAsState(if (!isImeVisible && !isLaunchingCosmos) 1f else 0f, tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing), label = "welcomeFooterAlpha")
    val controlsSlideDp by animateFloatAsState(if (isLaunchingCosmos) 20f else 0f, tween(if (reducedMotion) 0 else 320, easing = FastOutSlowInEasing), label = "launchControlsSlide")
    val headerAlpha by animateFloatAsState(if (isPickerReady) 1f else 0f, tween(if (reducedMotion) 0 else 420, easing = FastOutSlowInEasing), label = "beat2HeaderAlpha")

    val moonScaleAnim = remember { Animatable(0.72f) }
    val moonCenterYAnim = remember { Animatable(-1f) }
    val stage = when { isLaunchingCosmos -> 3; wantImeUp -> 2; isPickerReady -> 1; else -> 0 }
    val layoutReady = rootSize.height > 0 && bottomPanelTopPx > 0f && footerHeightPx > 0f
    LaunchedEffect(stage, reducedMotion, layoutReady) {
        if (!layoutReady) return@LaunchedEffect
        if (moonCenterYAnim.value < 0f || reducedMotion) { moonScaleAnim.snapTo(targetScale); moonCenterYAnim.snapTo(targetCenterYPx) }
        else coroutineScope { launch { moonScaleAnim.animateTo(targetScale, moonSpec) }; launch { moonCenterYAnim.animateTo(targetCenterYPx, moonSpec) } }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { if (it.isAttached) { rootOriginInRoot = it.positionInRoot(); rootSize = it.size } }) {
        Box(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 12.dp).height(60.dp)
                .onGloballyPositioned { if (it.isAttached) topSlotBottomPx = (it.positionInRoot().y - rootOriginInRoot.y) + it.size.height }
                .graphicsLayer { alpha = controlsAlpha * headerAlpha; translationY = -controlsSlideDp.dp.toPx() * 0.4f },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(copy.beat2Title, color = LunariumColors.AccentGold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
                Text(phaseName, color = LunariumColors.AccentSilver.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.Normal, maxLines = 1, textAlign = TextAlign.Center)
            }
        }

        val baseX = (targetCenterLocal.x - targetDiskPx * 0.5f).roundToInt()
        val baseY = (targetCenterLocal.y - targetDiskPx * 0.5f).roundToInt()
        val subpixelX = (targetCenterLocal.x - targetDiskPx * 0.5f) - baseX
        val subpixelY = (targetCenterLocal.y - targetDiskPx * 0.5f) - baseY
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(targetDiskDp).offset { IntOffset(baseX, baseY) }.graphicsLayer {
                val animCenterY = if (moonCenterYAnim.value < 0f) targetCenterLocal.y else moonCenterYAnim.value
                val scaledRadiusPx = targetDiskPx * moonScaleAnim.value * 0.5f
                val ceilingY = if (!isLaunchingCosmos && bottomPanelTopPx > 0f) bottomPanelTopPx - closedMarginPx - scaledRadiusPx else Float.MAX_VALUE
                val centerY = minOf(animCenterY, ceilingY)
                alpha = if (moonCenterYAnim.value < 0f) 0f else 1f
                scaleX = moonScaleAnim.value; scaleY = moonScaleAnim.value
                translationX = subpixelX; translationY = (centerY - targetCenterLocal.y) + subpixelY
            },
        ) {
            if (isLaunchingCosmos && cosmicBreath.value > 0.001f) CosmicBirthBreath(Modifier.fillMaxSize(), cosmicBreath.value)
            WarmGoldMoonCorona(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.32f; scaleY = 1.32f }, coronaAlpha)
            MoonDiskCanvas(
                renderPhase, renderIllum, targetDiskDp,
                if (isPickerReady) phaseName else strings.moonDiskCd, interactive = false,
                animateIdle = !reducedMotion && !isLaunchingCosmos, subsolarLatDeg = renderSubsolar,
                personalResonance = launchResonance, auraGain = perceptionMode.resonanceAuraGain, perceptionMode = perceptionMode,
            )
        }

        Box(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .onGloballyPositioned { if (it.isAttached) footerHeightPx = it.size.height.toFloat() }
                .navigationBarsPadding().padding(horizontal = 24.dp, vertical = 10.dp)
                .graphicsLayer { alpha = footerAlpha },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrustWhisperText(copy.trustWhisper)
                QuietSkipButton(label = copy.skipCta, enabled = !isImeVisible && !isLaunchingCosmos, onClick = { if (!isLaunchingCosmos) onSkip() })
            }
        }

        val formBottomDp = with(density) { maxOf(footerHeightPx, imeBottomPx.toFloat()).toDp() } + 12.dp
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = formBottomDp)
                .onGloballyPositioned { coords -> if (coords.isAttached) bottomPanelTopPx = coords.positionInRoot().y - rootOriginInRoot.y }
                .graphicsLayer { alpha = controlsAlpha; translationY = controlsSlideDp.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HybridBirthDatePicker(
                initialYmd = selectedYmd, lang = lang, onValidYmdChange = onYmdChange, onInputReadyChange = { isPickerReady = it },
                onInputFocusChanged = { focused ->
                    if (focused) { isDismissingIme = false; isDigitInputFocused = true }
                    else { if (isImeVisible) isDismissingIme = true; isDigitInputFocused = false }
                },
            )
            Spacer(Modifier.height(14.dp))
            ObsidianGoldPrimaryCta(copy.beat2PrimaryCta, enabled = isPickerReady) {
                if (isLaunchingCosmos) return@ObsidianGoldPrimaryCta
                focusManager.clearFocus(); keyboardController?.hide(); LunariumHaptics.tickMoonGrab(view); onStartLaunch()
            }
        }
    }
}

private fun fitMoonInBand(skyTopPx: Float, skyBottomPx: Float, diskPx: Float, desiredScale: Float): Pair<Float, Float> {
    val scale = minOf(desiredScale, ((skyBottomPx - skyTopPx).coerceAtLeast(0f) / diskPx.coerceAtLeast(1f)).coerceIn(0.26f, 1.0f))
    val r = diskPx * scale * 0.5f; val minY = skyTopPx + r; val maxY = skyBottomPx - r; val midY = (skyTopPx + skyBottomPx) * 0.5f
    return scale to if (minY <= maxY) midY.coerceIn(minY, maxY) else midY
}

@Composable
private fun CosmicBirthBreath(modifier: Modifier, progress: Float) {
    val p = progress.coerceIn(0f, 1f)
    val rise = (p / 0.28f).coerceIn(0f, 1f); val fall = ((1f - p) / 0.72f).coerceIn(0f, 1f)
    val alpha = 0.22f * (rise * rise * (3f - 2f * rise)) * (fall * fall)
    if (alpha <= 0.001f) return
    val radiusScale = 1.0f + 1.15f * p
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat() * radiusScale
        drawCircle(
            Brush.radialGradient(
                0.00f to Color(0xFFF5E6C4).copy(alpha = alpha * 0.55f),
                0.46f to Color(0xFFF5E6C4).copy(alpha = alpha),
                0.76f to Color(0xFFE8D8B8).copy(alpha = alpha * 0.42f),
                1.00f to Color.Transparent,
                center = center, radius = r,
            ),
            radius = r, center = center,
        )
    }
}

@Composable
private fun WarmGoldMoonCorona(modifier: Modifier, alpha: Float) {
    Canvas(modifier = modifier) {
        drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentGold.copy(alpha = alpha), LunariumColors.AccentGold.copy(alpha = alpha * 0.35f), Color.Transparent)))
    }
}

@Composable
private fun ObsidianGoldPrimaryCta(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        color = LunariumColors.AccentGold.copy(alpha = if (enabled) 0.16f else 0.06f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = if (enabled) 0.68f else 0.24f)),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(
            label, color = LunariumColors.AccentGold.copy(alpha = if (enabled) 1f else 0.38f),
            fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun TrustWhisperText(text: String) {
    val dotIdx = text.indexOf('·')
    val styled = remember(text) {
        buildAnnotatedString {
            if (dotIdx > 0) {
                withStyle(SpanStyle(color = LunariumColors.AccentGold.copy(alpha = 0.92f), fontWeight = FontWeight.Medium)) { append(text.substring(0, dotIdx + 1)) }
                append(text.substring(dotIdx + 1))
            } else append(text)
        }
    }
    Text(styled, color = Color(0xFFD6DCE8).copy(alpha = 0.84f), fontSize = 12.5.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
}

@Composable
private fun QuietSkipButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text = label, color = LunariumColors.Muted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp),
    )
}
