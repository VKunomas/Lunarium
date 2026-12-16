package app.lunarium.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.components.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.MoonScrubHapticTracker
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.*
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = remember { MoonScrubHapticTracker() }
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var offsetDays by remember { mutableDoubleStateOf(0.0) }
    var isDragging by remember { mutableStateOf(false) }
    var isReturning by remember { mutableStateOf(false) }
    var earthIdleSec by remember { mutableFloatStateOf(0f) }
    var returnJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = ns
                earthIdleSec += dt
            }
        }
    }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    val subsolarLatDeg = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis).subsolarLatDeg }
    LaunchedEffect(offsetDays, isDragging) { if (isDragging) haptics.onStep(view, offsetDays, info.phase) }
    LaunchedEffect(offsetDays) { SkyParallaxBridge.scrubShift = (offsetDays * 0.06).toFloat().coerceIn(-3f, 3f) }
    DisposableEffect(Unit) { onDispose { SkyParallaxBridge.scrubShift = 0f; onScrubActiveChange(false) } }

    fun cancelReturn() { returnJob?.cancel(); returnJob = null; isReturning = false }

    fun startReturnAnimation() {
        cancelReturn()
        if (abs(offsetDays) < 1e-4) { offsetDays = 0.0; return }
        isReturning = true
        returnJob = scope.launch {
            try {
                delay(MoonLighting.SCRUB_HOLD_MS)
                if (reducedMotion) { offsetDays = 0.0; return@launch }
                val fromDays = offsetDays; val startMs = withFrameMillis { it }
                while (true) {
                    val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                    val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                    offsetDays = fromDays * (1.0 - MoonLighting.cubicEaseInOut(t))
                    if (t >= 1.0) break
                }
                offsetDays = 0.0; LunariumHaptics.tickReturn(view)
            } finally {
                isReturning = false; returnJob = null
            }
        }
    }

    val onDragDelta: (Double) -> Unit = { d -> offsetDays = (offsetDays + d).coerceIn(-365.0, 365.0) }
    val onDragStart: () -> Unit = { cancelReturn(); isDragging = true; haptics.reset(offsetDays, info.phase); LunariumHaptics.tickMoonGrab(view) }
    val onDragEnd: () -> Unit = { isDragging = false; startReturnAnimation() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val diskSize = if (isLandscape) min(192.dp, maxHeight * 0.58f).coerceAtLeast(136.dp) else minOf(maxWidth * 0.62f, maxHeight * 0.44f).coerceIn(156.dp, 240.dp)
        Box(Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CosmosStage(info, subsolarLatDeg, diskSize, offsetDays, earthIdleSec, isDragging, isReturning, shownMillis, true, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1.1f).fillMaxHeight())
                    Column(Modifier.weight(0.9f).fillMaxHeight(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        TimeScrubDial(offsetDays, isDragging, isReturning, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                        Spacer(Modifier.height(14.dp))
                        ObservatoryBadgeRow(strings.lang, shownMillis, onOpenSkyAtlas, onOpenTelescope, onOpenMoonDance)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CosmosStage(info, subsolarLatDeg, diskSize, offsetDays, earthIdleSec, isDragging, isReturning, shownMillis, false, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    TimeScrubDial(offsetDays, isDragging, isReturning, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                    Spacer(Modifier.height(10.dp))
                    ObservatoryBadgeRow(strings.lang, shownMillis, onOpenSkyAtlas, onOpenTelescope, onOpenMoonDance)
                }
            }
            SputnikPassOverlay(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CosmosStage(
    info: MoonInfo, subsolarLatDeg: Double, diskSize: Dp, offsetDays: Double, earthIdleSec: Float,
    isDragging: Boolean, isReturning: Boolean, shownMillis: Long, isLandscape: Boolean, strings: LunariumStrings,
    onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit,
    onScrubActiveChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val moonPxPerDay = with(density) { (diskSize / 4.2f).toPx().coerceAtLeast(24f) }
    var activeDrag by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val pose = computeEarthOrbitPose(offsetDays, info.phase, earthIdleSec)
        val moonTxDp = (-offsetDays * 4.0).coerceIn(-16.0, 16.0).dp
        val earthOx = maxWidth * pose.offsetXFrac
        val earthOy = maxHeight * pose.offsetYFrac
        val earthBaseDp = if (isLandscape) 62.dp else 76.dp

        NasaEarthOrb(
            moonPhase = info.phase, spinLonDeg = pose.spinLonDeg, orbSize = earthBaseDp * pose.scale,
            modifier = Modifier.zIndex(-1f).offset(x = earthOx, y = earthOy),
        )
        MoonDiskCanvas(
            phase = info.phase, illum = info.illum, diskSize = diskSize,
            accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
            isDragging = isDragging, interactive = false, subsolarLatDeg = subsolarLatDeg,
            modifier = Modifier.zIndex(0f).offset(x = moonTxDp)
                .horizontalScrub(moonPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
        )
        AnimatedVisibility(
            visible = isDragging || isReturning,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(340)),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).zIndex(2f),
        ) {
            Surface(color = Color(0x440A0E1C), shape = RoundedCornerShape(16.dp), border = BorderStroke(0.75.dp, LunariumColors.Border)) {
                Text(
                    text = "${formatNaturalEyebrowDate(shownMillis, strings.lang)} · ${strings.phases[info.nameIndex]}",
                    color = LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun TimeScrubDial(
    offsetDays: Double, isDragging: Boolean, isReturning: Boolean, strings: LunariumStrings,
    onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit,
) {
    var dialWidthPx by remember { mutableFloatStateOf(0f) }
    var activeDrag by remember { mutableStateOf(false) }
    val hintAlpha by animateFloatAsState(if (isDragging || abs(offsetDays) > 0.05) 0f else 0.56f, tween(220), label = "dialHint")
    val hintText = if (strings.lang == AppLanguage.RU) "‹ Листайте время ›" else "‹ Glide through time ›"
    val shape = RoundedCornerShape(20.dp)

    val dialPxPerDay = (dialWidthPx / 3.5f).coerceAtLeast(48f)

    Box(
        modifier = Modifier.fillMaxWidth(0.84f).height(40.dp).clip(shape).background(Color(0x18FFFFFF))
            .border(0.8.dp, LunariumColors.Border, shape)
            .onSizeChanged { dialWidthPx = it.width.toFloat() }
            .horizontalScrub(dialPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val dayPx = (size.width / 3.5f).coerceAtLeast(20f)
            val subStepPx = dayPx * 0.25f
            val center = size.width * 0.5f
            val shiftPx = (-offsetDays * dayPx).toFloat()
            val pad = 10.dp.toPx(); val fadeW = 24.dp.toPx()
            val minIdx = floor((pad - center - shiftPx) / subStepPx).toInt()
            val maxIdx = floor((size.width - pad - center - shiftPx) / subStepPx).toInt() + 1
            for (i in minIdx..maxIdx) {
                val x = center + shiftPx + i * subStepPx
                if (x < pad || x > size.width - pad) continue
                val edgeFade = ((x - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - x) / fadeW).coerceIn(0f, 1f)
                val isDay = i % 4 == 0
                val h = if (isDay) 10.dp.toPx() else 5.dp.toPx()
                val a = (if (isDay) 0.34f else 0.16f) * edgeFade
                drawLine(LunariumColors.AccentSilver.copy(alpha = a), Offset(x, size.height - h), Offset(x, size.height - 2.dp.toPx()), 1.dp.toPx(), StrokeCap.Round)
            }
            val goldA = if (isDragging || isReturning) 0.94f else 0.72f
            drawLine(LunariumColors.ScrubGold.copy(alpha = goldA), Offset(center, size.height - 16.dp.toPx()), Offset(center, size.height - 2.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round)
        }
        Text(hintText, color = LunariumColors.AccentSilver.copy(alpha = hintAlpha), fontSize = 11.5.sp, maxLines = 1)
    }
}

@Composable
private fun ObservatoryBadgeRow(
    lang: AppLanguage, shownMillis: Long,
    onOpenSkyAtlas: ((Long) -> Unit)?, onOpenTelescope: ((Long) -> Unit)?, onOpenMoonDance: ((Long) -> Unit)?,
) {
    val isRu = lang == AppLanguage.RU
    Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        ObservatoryBadge(if (isRu) "Звёздное небо" else "Starry sky", { onOpenSkyAtlas?.invoke(shownMillis) }) { c -> BigDipperIcon(c, Modifier.size(18.dp)) }
        ObservatoryBadge(if (isRu) "Телескоп" else "Telescope", { onOpenTelescope?.invoke(shownMillis) }) { c -> TelescopeIcon(c, Modifier.size(18.dp)) }
        ObservatoryBadge(if (isRu) "Танец Луны" else "Moon Dance", { onOpenMoonDance?.invoke(shownMillis) }) { c -> MoonDanceOrbitalIcon(c, Modifier.size(18.dp)) }
    }
}

@Composable
private fun ObservatoryBadge(cd: String, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val view = LocalView.current
    Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0x16FFFFFF)).border(0.8.dp, LunariumColors.Border, CircleShape)
            .semantics { contentDescription = cd }.clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onClick() },
        contentAlignment = Alignment.Center,
    ) { icon(LunariumColors.Text.copy(alpha = 0.86f)) }
}

private fun Modifier.horizontalScrub(
    pxPerDay: Float,
    isActive: () -> Boolean,
    setActive: (Boolean) -> Unit,
    onScrubActiveChange: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDragDeltaDays: (Double) -> Unit,
    onDragEnd: () -> Unit,
): Modifier = pointerInput(pxPerDay) {
    detectHorizontalDragGestures(
        onDragStart = { setActive(true); onScrubActiveChange(true); onDragStart() },
        onDragEnd = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onDragCancel = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onHorizontalDrag = { change, dragAmount -> change.consume(); onDragDeltaDays(MoonLighting.dragDeltaToDays(dragAmount, pxPerDay)) },
    )
}
