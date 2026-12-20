package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.LunariumHeartbeatHaptics
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.absoluteValue

private const val JUMP_Z_CROSSOVER = 0.35f
private const val JUMP_SOURCE_FADE_START = 0.12f
private const val JUMP_SOURCE_FADE_END = 0.84f
private const val JUMP_TARGET_FADE_START = 0.06f
private const val JUMP_TARGET_FADE_END = 0.78f
private val JumpSpatialEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

fun computeJumpDurationMs(distance: Int): Int = when {
    distance >= 3 -> 680
    distance == 2 -> 600
    distance == 1 -> 520
    else -> 0
}

fun computeJumpSourceScale(progress: Float): Float =
    1f - 0.08f * progress.coerceIn(0f, 1f)

fun computeJumpTargetScale(progress: Float): Float =
    0.94f + 0.06f * progress.coerceIn(0f, 1f)

fun computeJumpDriftFraction(scale: Float): Float =
    (1f - scale).coerceAtLeast(0f) * 0.45f

private fun smoothstep01(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

/** Receding source alpha for cross-depth tab jumps (smooth Hermite fade across 0.12f..0.84f). */
fun computeJumpSourceAlpha(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val t = (p - JUMP_SOURCE_FADE_START) / (JUMP_SOURCE_FADE_END - JUMP_SOURCE_FADE_START)
    return (1f - smoothstep01(t)).coerceIn(0f, 1f)
}

/** Entering target alpha blooming smoothly across 0.06f..0.78f so old and new overlap with zero gap. */
fun computeJumpTargetAlpha(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val t = (p - JUMP_TARGET_FADE_START) / (JUMP_TARGET_FADE_END - JUMP_TARGET_FADE_START)
    return smoothstep01(t).coerceIn(0f, 1f)
}

/** Scheduled tactile detent offsets (ms) inside the unified spatial jump window. */
fun computeJumpHapticDelaysMs(distance: Int): List<Long> = when {
    distance >= 3 -> listOf(0L, 195L, 410L)
    distance == 2 -> listOf(0L, 250L)
    distance == 1 -> listOf(0L)
    else -> emptyList()
}

@Stable
class TabJumpController(
    private val pagerState: PagerState,
    private val reducedMotion: Boolean,
) {
    private val starProgressAnim = Animatable(pagerState.currentPage.toFloat())
    private val jumpProgressAnim = Animatable(0f)
    private val transitionMutex = MutatorMutex()
    private var jumpToken = 0L
    private var suppressedJumpArrivalPage = -1

    var isJumping by mutableStateOf(false)
        private set
    var jumpSourcePage by mutableIntStateOf(pagerState.currentPage)
        private set
    var jumpTargetPage by mutableIntStateOf(pagerState.currentPage)
        private set
    var jumpDirection by mutableFloatStateOf(1f)
        private set

    val jumpProgress: Float
        get() = jumpProgressAnim.value

    val isTargetInFront: Boolean by derivedStateOf {
        jumpProgressAnim.value >= JUMP_Z_CROSSOVER
    }

    val smoothStarTabProgress: Float
        get() = if (isJumping) {
            starProgressAnim.value
        } else {
            pagerState.currentPage + pagerState.currentPageOffsetFraction
        }

    fun consumeJumpArrivalSuppression(page: Int): Boolean {
        val match = suppressedJumpArrivalPage == page
        suppressedJumpArrivalPage = -1
        return match
    }

    fun snapToPageSync(target: Int) {
        val clamped = target.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
        jumpToken++
        suppressedJumpArrivalPage = -1
        isJumping = false
        jumpSourcePage = clamped
        jumpTargetPage = clamped
        jumpDirection = 1f
        pagerState.requestScrollToPage(clamped)
    }

    suspend fun navigateTo(
        target: Int,
        animate: Boolean = true,
        playHaptic: Boolean = false,
        onJumpHapticStep: ((stepIndex: Int, totalSteps: Int) -> Unit)? = null,
    ) {
        val clamped = target.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
        if (isJumping && clamped == jumpTargetPage) return
        val myToken = ++jumpToken
        try {
            transitionMutex.mutate {
                val current = pagerState.currentPage
                if (!animate || reducedMotion) {
                    suppressedJumpArrivalPage = -1
                    isJumping = false
                    jumpProgressAnim.snapTo(0f)
                    starProgressAnim.snapTo(clamped.toFloat())
                    pagerState.scrollToPage(clamped)
                    return@mutate
                }
                val distance = abs(clamped - current)
                if (distance == 0) {
                    suppressedJumpArrivalPage = -1
                    isJumping = false
                    jumpProgressAnim.snapTo(0f)
                    starProgressAnim.snapTo(clamped.toFloat())
                    if (pagerState.currentPageOffsetFraction != 0f) {
                        pagerState.animateScrollToPage(
                            clamped,
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 240f),
                        )
                    }
                    return@mutate
                }

                val startStarProgress = if (isJumping) {
                    starProgressAnim.value
                } else {
                    current + pagerState.currentPageOffsetFraction
                }
                suppressedJumpArrivalPage = clamped
                jumpSourcePage = current
                jumpTargetPage = clamped
                jumpDirection = if (clamped > current) 1f else -1f
                jumpProgressAnim.snapTo(0f)
                starProgressAnim.snapTo(startStarProgress)
                isJumping = true
                pagerState.scrollToPage(clamped)

                val durationMs = computeJumpDurationMs(distance)
                val spec = tween<Float>(durationMillis = durationMs, easing = JumpSpatialEasing)
                coroutineScope {
                    launch { jumpProgressAnim.animateTo(1f, spec) }
                    launch { starProgressAnim.animateTo(clamped.toFloat(), spec) }
                    if (playHaptic && onJumpHapticStep != null) {
                        val delays = computeJumpHapticDelaysMs(distance)
                        if (delays.isNotEmpty()) {
                            launch {
                                var elapsed = 0L
                                delays.forEachIndexed { idx, targetMs ->
                                    val waitMs = (targetMs - elapsed).coerceAtLeast(0L)
                                    if (waitMs > 0L) delay(waitMs)
                                    elapsed = targetMs
                                    onJumpHapticStep(idx, delays.size)
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                if (jumpToken == myToken) {
                    isJumping = false
                    jumpProgressAnim.snapTo(0f)
                }
            }
        }
    }
}

/**
 * Applies overlapping cross-depth spatial transforms for multi-tab jumps and smooth 3D parallax
 * for adjacent swipes without leaving an empty cosmos gap.
 */
fun Modifier.lunariumTabPageTransform(
    page: Int,
    pagerState: PagerState,
    tabTransition: TabJumpController,
    pageSpacingPx: Float,
    reducedMotion: Boolean,
): Modifier {
    val pageZIndex = if (tabTransition.isJumping && !reducedMotion) {
        val targetFront = tabTransition.isTargetInFront
        when (page) {
            tabTransition.jumpSourcePage -> if (targetFront) 0f else 1f
            tabTransition.jumpTargetPage -> if (targetFront) 1f else 0f
            else -> -1f
        }
    } else {
        0f
    }
    return this
        .zIndex(pageZIndex)
        .graphicsLayer {
            clip = false
            if (reducedMotion) return@graphicsLayer
            val pageStepPx = size.width + pageSpacingPx
            val liveOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
            if (tabTransition.isJumping) {
                val p = tabTransition.jumpProgress.coerceIn(0f, 1f)
                val dir = tabTransition.jumpDirection
                when (page) {
                    tabTransition.jumpSourcePage -> {
                        val s = computeJumpSourceScale(p)
                        scaleX = s
                        scaleY = s
                        alpha = computeJumpSourceAlpha(p)
                        translationX = -liveOffset * pageStepPx - dir * computeJumpDriftFraction(s) * size.width
                    }
                    tabTransition.jumpTargetPage -> {
                        val s = computeJumpTargetScale(p)
                        scaleX = s
                        scaleY = s
                        alpha = computeJumpTargetAlpha(p)
                        translationX = -liveOffset * pageStepPx + dir * computeJumpDriftFraction(s) * size.width
                    }
                    else -> {
                        alpha = 0f
                    }
                }
            } else {
                val rawOffset = -liveOffset
                val pageOffset = rawOffset.absoluteValue.coerceIn(0f, 1f)
                alpha = (1f - 0.68f * pageOffset).coerceIn(0f, 1f)
                val s = 1f - 0.085f * pageOffset
                scaleX = s
                scaleY = s
                cameraDistance = 16f * density
                rotationY = (-rawOffset * 6.5f).coerceIn(-8f, 8f)
                translationX = rawOffset * size.width * 0.10f
            }
        }
}

@Composable
fun rememberTabTransitionState(
    pagerState: PagerState,
    reducedMotion: Boolean,
): TabJumpController = remember(pagerState, reducedMotion) {
    TabJumpController(pagerState = pagerState, reducedMotion = reducedMotion)
}

suspend fun triggerWelcomeDoubleHaptic(
    haptics: HapticFeedback,
    enabled: Boolean,
) {
    if (!enabled || !LunariumHaptics.enabled || !LunariumHaptics.isSystemHapticEnabled()) return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    delay(LunariumHeartbeatHaptics.INTER_BEAT_GAP_MS.toLong())
    if (!LunariumHaptics.enabled || !LunariumHaptics.isSystemHapticEnabled()) return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
}
