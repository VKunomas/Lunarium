package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Stable
class TabJumpController(
    private val pagerState: PagerState,
    private val reducedMotion: Boolean,
) {
    private val starProgressAnim = Animatable(pagerState.currentPage.toFloat())
    private val transitionMutex = MutatorMutex()
    private var isJumping by mutableStateOf(false)
    private var jumpSourcePage by mutableIntStateOf(pagerState.currentPage)
    private var jumpTargetPage by mutableIntStateOf(pagerState.currentPage)

    val jumpFadeAlpha: Float = 1f
    val jumpScale: Float = 1f

    val smoothStarTabProgress: Float
        get() = if (isJumping) {
            starProgressAnim.value
        } else {
            pagerState.currentPage + pagerState.currentPageOffsetFraction
        }

    fun intermediatePageAlphaFactor(page: Int): Float {
        if (!isJumping) return 1f
        val lo = minOf(jumpSourcePage, jumpTargetPage)
        val hi = maxOf(jumpSourcePage, jumpTargetPage)
        return if (hi - lo >= 2 && page in (lo + 1) until hi) 0.55f else 1f
    }

    fun snapToPageSync(target: Int) {
        val clamped = target.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
        isJumping = false
        jumpSourcePage = clamped
        jumpTargetPage = clamped
        pagerState.requestScrollToPage(clamped)
    }

    suspend fun navigateTo(target: Int, animate: Boolean = true) {
        val clamped = target.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
        transitionMutex.mutate {
            val current = pagerState.currentPage
            if (!animate || reducedMotion) {
                isJumping = false
                pagerState.scrollToPage(clamped)
                return@mutate
            }
            val distance = abs(clamped - current)
            if (distance == 0) {
                if (pagerState.currentPageOffsetFraction != 0f) {
                    pagerState.animateScrollToPage(
                        clamped,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 240f),
                    )
                }
                return@mutate
            }
            if (distance == 1) {
                pagerState.animateScrollToPage(
                    clamped,
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 240f),
                )
                return@mutate
            }

            val durationMs = if (distance >= 3) 380 else 320
            try {
                jumpSourcePage = current
                jumpTargetPage = clamped
                starProgressAnim.snapTo(current + pagerState.currentPageOffsetFraction)
                isJumping = true
                coroutineScope {
                    val starJob = launch {
                        starProgressAnim.animateTo(
                            targetValue = clamped.toFloat(),
                            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                        )
                    }
                    pagerState.animateScrollToPage(
                        clamped,
                        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    )
                    starJob.join()
                }
            } finally {
                withContext(NonCancellable) {
                    isJumping = false
                }
            }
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
    if (!enabled) return
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    delay(75L)
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
}
