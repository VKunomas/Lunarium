package app.lunarium.ui.discovery

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.components.LunariumGoldCloseButton
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val ENTER_MS = 800
internal const val CALM_PAUSE_MS = 500L
internal const val RIM_FLASH_MS = 360L
internal const val DISSOLVE_EXIT_MS = 950
internal const val MELT_TICK_MS = 16L
internal const val SWIPE_DISMISS_DP = 56f
internal const val POPUP_ENTER_DRIFT_DP = 14f
internal const val POPUP_EXIT_RECEDE_DP = 8f
internal const val POPUP_SOFT_SCALE = 0.985f
internal val POPUP_ENTER_EASING = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

@Composable
internal fun DiscoveryCardOverlay(
    tip: DiscoveryTip,
    lang: AppLanguage,
    reducedMotion: Boolean,
    accessibilityActive: Boolean,
    onTryIt: () -> Unit,
    onDismiss: () -> Unit,
    onAutoDismiss: () -> Unit,
) {
    val bodyText = remember(tip, lang) { tip.body(lang) }
    val totalReadMs = remember(bodyText) { readingTimeMs(bodyText) }
    val noAutoDismiss = reducedMotion || accessibilityActive
    val dismissThresholdPx = with(LocalDensity.current) { SWIPE_DISMISS_DP.dp.toPx() }
    val visibility = remember(tip.id) { Animatable(0f) }
    val dragOffsetY = remember(tip.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isHolding by remember(tip.id) { mutableStateOf(false) }
    var rimRemaining by remember(tip.id) { mutableFloatStateOf(if (noAutoDismiss) 1f else 0f) }
    var rimAlpha by remember(tip.id) { mutableFloatStateOf(if (noAutoDismiss) 0.72f else 0f) }
    var closing by remember(tip.id) { mutableStateOf(false) }
    val latestHolding by rememberUpdatedState(isHolding)
    val latestClosing by rememberUpdatedState(closing)
    val latestOnAutoDismiss by rememberUpdatedState(onAutoDismiss)

    LaunchedEffect(tip.id, noAutoDismiss, totalReadMs) {
        if (reducedMotion) visibility.snapTo(1f) else visibility.animateTo(1f, tween(ENTER_MS, easing = POPUP_ENTER_EASING))
        runMeltingRimCountdown(
            totalReadMs = totalReadMs,
            reducedMotion = reducedMotion,
            noAutoDismiss = noAutoDismiss,
            waitEnterDelay = false,
            isHolding = { latestHolding },
            isClosing = { latestClosing },
            onRimUpdate = { rem, alpha -> rimRemaining = rem; rimAlpha = alpha },
            onFinished = {
                closing = true
                visibility.animateTo(0f, tween(DISSOLVE_EXIT_MS, easing = FastOutSlowInEasing))
                latestOnAutoDismiss()
            },
        )
    }

    val v = visibility.value.coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape(22.dp)
    val glassBrush = Brush.verticalGradient(listOf(Color(0xB4111520), Color(0xD2090B12)))
    val cardRimBrush = Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.44f), Color(0x28D4DAE6)))
    val veilBrush = Brush.verticalGradient(0f to Color.Transparent, 0.52f to Color(0x1E05070D), 1f to Color(0x5205070D))
    val dragState = rememberDraggableState { delta ->
        if (!closing) scope.launch { dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f)) }
    }
    val dismissNow = { if (!closing) { closing = true; onDismiss() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = v }
            .background(veilBrush)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = dismissNow),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                .graphicsLayer {
                    val scale = if (reducedMotion) 1f else POPUP_SOFT_SCALE + (1f - POPUP_SOFT_SCALE) * v
                    val driftDp = if (closing) POPUP_EXIT_RECEDE_DP else POPUP_ENTER_DRIFT_DP
                    translationY = if (reducedMotion) 0f else (1f - v) * driftDp.dp.toPx()
                    scaleX = scale; scaleY = scale
                }
                .pointerInput(tip.id) {
                    awaitPointerEventScope {
                        while (true) { isHolding = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed } }
                    }
                }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (dragOffsetY.value >= dismissThresholdPx || velocity > 900f) dismissNow()
                        else dragOffsetY.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
                    },
                )
                .clip(cardShape)
                .background(glassBrush)
                .border(0.9.dp, cardRimBrush, cardShape)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Box(Modifier.fillMaxWidth().height(20.dp).background(Brush.verticalGradient(listOf(Color(0x1CF0DCAA), Color.Transparent))))
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(LunariumColors.AccentGold.copy(alpha = 0.82f)))
                        Text(DiscoveryCardStrings.title(lang), color = LunariumColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    DiscoveryCloseButton(DiscoveryCardStrings.closeContentDescription(lang), onClick = dismissNow)
                }
                Text(bodyText, color = LunariumColors.AccentSilver, fontSize = 13.5.sp, lineHeight = 19.5.sp, modifier = Modifier.padding(end = 4.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                    MeltingRimCtaButton(
                        label = DiscoveryCardStrings.cta(lang),
                        rimRemaining = rimRemaining,
                        rimAlpha = rimAlpha,
                        onClick = { if (!closing) { closing = true; onTryIt() } },
                    )
                }
            }
        }
    }
}

internal suspend fun runMeltingRimCountdown(
    totalReadMs: Long,
    reducedMotion: Boolean,
    noAutoDismiss: Boolean,
    waitEnterDelay: Boolean,
    isHolding: () -> Boolean,
    isClosing: () -> Boolean,
    onRimUpdate: (remaining: Float, alpha: Float) -> Unit,
    onFinished: suspend () -> Unit,
) {
    if (waitEnterDelay && !reducedMotion) delay(ENTER_MS.toLong())
    if (noAutoDismiss) { onRimUpdate(1f, 0.72f); return }
    delay(CALM_PAUSE_MS)
    if (isClosing()) return
    var rem = 1f
    val flashSteps = (RIM_FLASH_MS / MELT_TICK_MS).toInt().coerceAtLeast(1)
    for (i in 1..flashSteps) {
        if (isClosing()) return
        val p = i.toFloat() / flashSteps
        val a = if (p < 0.45f) 0.35f + (p / 0.45f) * 0.65f else 1f - ((p - 0.45f) / 0.55f) * 0.16f
        onRimUpdate(rem, a)
        delay(MELT_TICK_MS)
    }
    var elapsed = 0L
    var lastNanos = System.nanoTime()
    while (elapsed < totalReadMs && !isClosing()) {
        delay(MELT_TICK_MS)
        val now = System.nanoTime()
        val dt = ((now - lastNanos) / 1_000_000L).coerceIn(0L, 64L)
        lastNanos = now
        if (!isHolding()) {
            elapsed = (elapsed + dt).coerceAtMost(totalReadMs)
            rem = 1f - elapsed.toFloat() / totalReadMs
            onRimUpdate(rem, 0.84f * rem.coerceIn(0f, 1f).let { if (it < 0.18f) it / 0.18f else 1f })
        }
    }
    if (isClosing()) return
    onRimUpdate(0f, 0f)
    onFinished()
}

@Composable
internal fun DiscoveryCloseButton(contentDescription: String, onClick: () -> Unit) {
    LunariumGoldCloseButton(onClick = onClick, contentDescription = contentDescription)
}

@Composable
internal fun MeltingRimCtaButton(label: String, rimRemaining: Float, rimAlpha: Float, onClick: () -> Unit) {
    val gold = LunariumColors.AccentGold
    val scrubGold = LunariumColors.ScrubGold
    val fullPath = remember { Path() }
    val segmentPath = remember { Path() }
    val measure = remember { PathMeasure() }

    Box(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(gold.copy(alpha = 0.14f)).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 1.dp.toPx()
            val radius = 11.dp.toPx()
            drawRoundRect(
                color = gold.copy(alpha = 0.22f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            val frac = rimRemaining.coerceIn(0f, 1f)
            val alpha = rimAlpha.coerceIn(0f, 1f)
            if (frac > 0.005f && alpha > 0.01f) {
                fullPath.reset()
                fullPath.addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(radius, radius)))
                measure.setPath(fullPath, forceClosed = true)
                val len = measure.length
                val startOffset = len * 0.125f
                val segEnd = startOffset + len * frac
                segmentPath.reset()
                if (segEnd <= len) {
                    measure.getSegment(startOffset, segEnd, segmentPath, startWithMoveTo = true)
                } else {
                    measure.getSegment(startOffset, len, segmentPath, startWithMoveTo = true)
                    measure.getSegment(0f, segEnd - len, segmentPath, startWithMoveTo = true)
                }
                drawPath(
                    path = segmentPath,
                    color = lerp(gold, scrubGold, (alpha * 0.7f).coerceIn(0f, 1f)).copy(alpha = alpha),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Text(label, color = gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
    }
}
