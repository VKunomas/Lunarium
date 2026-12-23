package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.launch

/**
 * Dialog wrapper providing unified center-out bloom enter (420ms) and top-left radial collapse
 * exit (580ms) with zero stock OS dim snap.
 */
@Composable
fun LunariumDimmerDialog(
    onDismiss: () -> Unit,
    usePlatformDefaultWidth: Boolean = false,
    decorFitsSystemWindows: Boolean = false,
    scrimAlpha: Float = 0.80f,
    dismissViaSwipe: Boolean = false,
    content: @Composable (requestDismiss: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val hostNavBottomPx = WindowInsets.navigationBars.getBottom(density)
    val hostImeBottomPx = WindowInsets.ime.getBottom(density)
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()
    val enterProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(reducedMotion) { enterProgress.animateTo(1f, modalEnterTween(reducedMotion)) }

    val triggerDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                exitProgress.animateTo(1f, modalExitTween(reducedMotion, MODAL_EXIT_MS))
                currentOnDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = triggerDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = usePlatformDefaultWidth, decorFitsSystemWindows = decorFitsSystemWindows),
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let {
                it.setDimAmount(0f); it.setWindowAnimations(0)
                @Suppress("DEPRECATION")
                it.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(it, decorFitsSystemWindows)
                if (!usePlatformDefaultWidth) {
                    it.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                }
            }
        }
        val dialogNavBottomPx = WindowInsets.navigationBars.getBottom(density)
        val dialogImeBottomPx = WindowInsets.ime.getBottom(density)
        val missingNavPx = (hostNavBottomPx - dialogNavBottomPx).coerceAtLeast(0)
        val missingImePx = (hostImeBottomPx - dialogImeBottomPx).coerceAtLeast(0)
        val missingBottomDp = if (decorFitsSystemWindows) 0.dp else with(density) { maxOf(missingNavPx, missingImePx).toDp() }
        val p = exitProgress.value
        val enter = computeModalEnterMetrics(enterProgress.value, reducedMotion)
        val exit = computeModalCollapseMetrics(p, reducedMotion, dismissViaSwipe)
        val radialExit = p > 0f && !reducedMotion && !dismissViaSwipe
        val scrimFactor = if (p > 0f) (if (radialExit) enter.scrimAlphaFactor else enter.scrimAlphaFactor * (1f - p)) else enter.scrimAlphaFactor
        Box(
            modifier = Modifier
                .fillMaxSize()
                .lunariumTopLeftCollapseMask(p, statusBarTopPx, reducedMotion, dismissViaSwipe, OBSERVATORY_DARK_VEIL, showLuminousSilhouette = true),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OBSERVATORY_DARK_VEIL.copy(alpha = (scrimAlpha * scrimFactor).coerceIn(0f, 1f)))
                    .clickable(remember { MutableInteractionSource() }, null, onClick = triggerDismiss),
            )
            Box(
                modifier = Modifier
                    .padding(bottom = missingBottomDp)
                    .graphicsLayer {
                        if (p > 0f) {
                            alpha = (enter.alpha * exit.contentAlpha).coerceIn(0f, 1f)
                            scaleX = exit.scale; scaleY = exit.scale
                            transformOrigin = if (dismissViaSwipe || reducedMotion) TransformOrigin.Center else MODAL_COLLAPSE_ORIGIN
                            translationX = exit.translationXDp.dp.toPx(); translationY = exit.translationYDp.dp.toPx()
                        } else {
                            alpha = enter.alpha
                            scaleX = enter.scale; scaleY = enter.scale
                            transformOrigin = TransformOrigin.Center
                        }
                    }
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {}),
                contentAlignment = Alignment.Center,
            ) {
                content(triggerDismiss)
            }
        }
    }
}

/**
 * Overlay host retaining the last non-null [targetState] through unified bloom enter and
 * top-left radial collapse exit animations.
 */
@Composable
fun <T> LunariumDimmerOverlay(
    targetState: T?,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.80f,
    content: @Composable (T) -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    var retainedState by remember { mutableStateOf(targetState) }
    if (targetState != null) retainedState = targetState
    val activeState = retainedState ?: return

    LunariumModalCollapseHost(
        visible = targetState != null,
        modifier = modifier,
        scrimColor = OBSERVATORY_DARK_VEIL,
        scrimAlpha = scrimAlpha,
        contentAlignment = Alignment.TopStart,
        reducedMotion = reducedMotion,
        showLuminousSilhouette = true,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content(activeState)
        }
    }
}

@Composable
fun LunariumModalActionPair(
    topic: ModalHelpTopic,
    lang: AppLanguage,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onHelpClick: (() -> Unit)? = null,
    circleFillColor: Color = LunariumNavTokens.DarkCircleFill,
    circleBorderColor: Color = LunariumNavTokens.GoldBorder,
) {
    var showHelp by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LunariumGoldTextCircleButton(
            label = "?",
            contentDescription = LunariumModalHelpCopy.helpContentDescription(lang),
            onClick = {
                if (onHelpClick != null) onHelpClick() else showHelp = true
            },
            fontSizeSp = 15f,
            borderColor = circleBorderColor,
            fillColor = circleFillColor,
        )
        LunariumGoldCloseButton(
            onClick = onClose,
            contentDescription = LunariumModalHelpCopy.closeContentDescription(lang),
            borderColor = circleBorderColor,
            fillColor = circleFillColor,
        )
    }

    if (showHelp && onHelpClick == null) {
        LunariumModalHelpDialog(
            spec = LunariumModalHelpCopy.spec(topic, lang),
            onDismiss = { showHelp = false },
            closeContentDescription = LunariumModalHelpCopy.closeContentDescription(lang),
            topic = topic,
        )
    }
}

@Composable
fun LunariumModalHelpDialog(
    spec: ModalHelpSpec,
    onDismiss: () -> Unit,
    closeContentDescription: String? = null,
    topic: ModalHelpTopic? = null,
) {
    val view = LocalView.current
    val isRu = spec.okLabel.any { it in '\u0400'..'\u04FF' }
    val resolvedCloseCd = closeContentDescription ?: if (isRu) "Закрыть" else "Close"

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.68f) { requestDismiss ->
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.36f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .systemBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = spec.title,
                        color = LunariumColors.AccentGold,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                    LunariumGoldCloseButton(
                        onClick = requestDismiss,
                        contentDescription = resolvedCloseCd,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = spec.body,
                    color = LunariumColors.Text.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                if (topic == ModalHelpTopic.TELESCOPE) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, LunariumColors.Border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelescopeStabilizerIcon(stabilized = false)
                        Text(
                            text = LunariumModalHelpCopy.telescopeStabilizerCaption(isRu),
                            color = LunariumColors.AccentSilver,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        color = LunariumColors.AccentGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) {
                                LunariumHaptics.tickSoftTap(view)
                                requestDismiss()
                            },
                    ) {
                        Text(
                            text = spec.okLabel,
                            color = LunariumColors.AccentGold,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
