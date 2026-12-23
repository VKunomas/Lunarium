package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

private val PANEL_GLASS_TOP = Color(0x52121728)
private val PANEL_GLASS_BOTTOM = Color(0x5C121728)
private val PANEL_GLASS_BRUSH = Brush.verticalGradient(listOf(PANEL_GLASS_TOP, PANEL_GLASS_BOTTOM))
private val SCRIM_COLOR = Color(0xFF04060D)
private val SHEEN_GOLD = Color(0xFFF3DFA4)
private val TRIGGER_BORDER = Brush.horizontalGradient(
    listOf(LunariumColors.AccentGold.copy(alpha = 0.34f), LunariumColors.Border, LunariumColors.AccentGold.copy(alpha = 0.22f)),
)

/** Shared animation progress (0f = closed, 1f = open) so underlying Moon World cards fade seamlessly. */
object LunariumSecretsOverlayState {
    var progress by mutableFloatStateOf(0f)
        internal set
    var isBlocking by mutableStateOf(false)
        internal set
}

@Composable
fun LunariumSecretsTriggerCard(
    strings: LunariumStrings,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isRu = strings.lang == AppLanguage.RU
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val title = if (isRu) "Секреты Лунариума" else "Secrets of Lunarium"
    val subtitle = if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets"

    val sheenProgress = remember { Animatable(-1f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            sheenProgress.snapTo(-1f)
            return@LaunchedEffect
        }
        delay(2200L)
        while (true) {
            sheenProgress.snapTo(-0.35f)
            sheenProgress.animateTo(1.35f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
            sheenProgress.snapTo(-1f)
            delay(6900L)
        }
    }

    val sparkleAlpha = if (reducedMotion) {
        0.58f
    } else {
        val transition = rememberInfiniteTransition(label = "secrets_sparkle")
        val alpha by transition.animateFloat(
            initialValue = 0.36f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "secrets_sparkle_alpha",
        )
        alpha
    }

    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = cardShape,
        border = BorderStroke(1.dp, TRIGGER_BORDER),
        modifier = modifier.fillMaxWidth().clip(cardShape).clickable(role = Role.Button) {
            LunariumHaptics.tickSoftTap(view)
            onOpen()
        },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!reducedMotion && sheenProgress.value in -0.34f..1.34f) {
                Canvas(modifier = Modifier.matchParentSize()) { drawDiagonalGoldenSheen(sheenProgress.value) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        FourPointGoldSparkle(alpha = sparkleAlpha, modifier = Modifier.size(11.dp))
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = LunariumColors.Muted, fontSize = 12.sp)
                }
                LunariumExpandCircleButton(
                    contentDescription = title,
                    onClick = { LunariumHaptics.tickSoftTap(view); onOpen() },
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

internal fun DrawScope.drawDiagonalGoldenSheen(progress: Float, peakAlpha: Float = 0.14f) {
    val bandWidth = size.width * 0.28f
    val centerX = size.width * progress
    val slant = size.height * 0.45f
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.5f to SHEEN_GOLD.copy(alpha = peakAlpha),
            1f to Color.Transparent,
            start = Offset(centerX - bandWidth * 0.5f, 0f),
            end = Offset(centerX + bandWidth * 0.5f + slant, size.height),
        ),
    )
}

@Composable
private fun FourPointGoldSparkle(alpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val arm = minOf(size.width, size.height) * 0.48f
        val waist = arm * 0.24f
        val path = Path().apply {
            moveTo(cx, cy - arm); lineTo(cx + waist, cy - waist)
            lineTo(cx + arm, cy); lineTo(cx + waist, cy + waist)
            lineTo(cx, cy + arm); lineTo(cx - waist, cy + waist)
            lineTo(cx - arm, cy); lineTo(cx - waist, cy - waist); close()
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(SHEEN_GOLD.copy(alpha = alpha * 0.36f), Color.Transparent), Offset(cx, cy), arm * 1.45f),
            radius = arm * 1.45f,
            center = Offset(cx, cy),
        )
        drawPath(path, color = SHEEN_GOLD.copy(alpha = alpha))
    }
}

@Composable
fun LunariumSecretsUpwardOverlay(
    visible: Boolean,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isRu = strings.lang == AppLanguage.RU
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val discoveryState = remember(context, visible) {
        if (visible) loadSecretsDiscoveryState(context) else SecretsDiscoveryState()
    }

    val bgSync = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible, reducedMotion) {
        if (visible) {
            LunariumSecretsOverlayState.isBlocking = true
            bgSync.animateTo(1f, modalEnterTween(reducedMotion)) {
                LunariumSecretsOverlayState.progress = value
            }
            LunariumSecretsOverlayState.progress = 1f
        } else {
            if (bgSync.value > 0f || LunariumSecretsOverlayState.progress > 0f) {
                bgSync.animateTo(0f, modalExitTween(reducedMotion)) {
                    LunariumSecretsOverlayState.progress = value
                }
            }
            LunariumSecretsOverlayState.progress = 0f
            LunariumSecretsOverlayState.isBlocking = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            LunariumSecretsOverlayState.progress = 0f
            LunariumSecretsOverlayState.isBlocking = false
        }
    }

    BackHandler(enabled = visible) { LunariumHaptics.tickSoftTap(view); onDismiss() }

    LunariumModalCollapseHost(
        visible = visible,
        modifier = modifier,
        scrimColor = SCRIM_COLOR,
        scrimAlpha = 0f,
        contentAlignment = Alignment.BottomCenter,
        reducedMotion = reducedMotion,
        showLuminousSilhouette = true,
        onBackdropClick = { LunariumHaptics.tickSoftTap(view); onDismiss() },
        backdropContent = {
            SecretsSkyRevealFx(visible = visible, reducedMotion = reducedMotion, modifier = Modifier.matchParentSize())
        },
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.42f), LunariumColors.Border))),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(PANEL_GLASS_BRUSH)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isRu) "Секреты Лунариума" else "Secrets of Lunarium", color = LunariumColors.AccentGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets", color = LunariumColors.Muted, fontSize = 12.sp)
                    }
                    LunariumModalActionPair(topic = ModalHelpTopic.SECRETS_PANEL, lang = strings.lang, onClose = onDismiss, modifier = Modifier.padding(start = 12.dp))
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LunariumColors.Border))
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    LunariumSecretsInnerContent(
                        isRu = isRu,
                        reducedMotion = reducedMotion,
                        visible = visible,
                        discoveryState = discoveryState,
                    )
                }
            }
        }
    }
}
