package app.lunarium.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.widget.WidgetMoonRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val PANEL_GLASS_TOP = Color(0xD20B1222)
private val PANEL_GLASS_BOTTOM = Color(0xD6070C18)
private val PANEL_GLASS_BRUSH = Brush.verticalGradient(listOf(PANEL_GLASS_TOP, PANEL_GLASS_BOTTOM))
private val SCRIM_COLOR = Color(0xFF04060D)
private val WARM_MUTED = Color(0xFFCBBFA9).copy(alpha = 0.78f)
private val SHEEN_GOLD = Color(0xFFF3DFA4)
private val MOON_HALO_WARM = Color(0x36F0DEC0)
private val MOON_HALO_MID = Color(0x14DFC8A0)
private val TRIGGER_BORDER = Brush.horizontalGradient(
    listOf(LunariumColors.AccentGold.copy(alpha = 0.34f), LunariumColors.Border, LunariumColors.AccentGold.copy(alpha = 0.22f)),
)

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

    BackHandler(enabled = visible) { LunariumHaptics.tickSoftTap(view); onDismiss() }

    LunariumModalCollapseHost(
        visible = visible,
        modifier = modifier,
        scrimColor = SCRIM_COLOR,
        scrimAlpha = 0.28f,
        contentAlignment = Alignment.BottomCenter,
        reducedMotion = reducedMotion,
        showLuminousSilhouette = true,
        onBackdropClick = { LunariumHaptics.tickSoftTap(view); onDismiss() },
        backdropContent = {
            SecretsSkyRevealFx(visible = visible, reducedMotion = reducedMotion, modifier = Modifier.matchParentSize())
            SecretsUpperMoonOrb(
                visible = visible,
                reducedMotion = reducedMotion,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 42.dp),
            )
        },
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.44f), Color(0x2EE6CFA0)))),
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
                        Text(if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets", color = WARM_MUTED, fontSize = 12.sp)
                    }
                    LunariumModalActionPair(topic = ModalHelpTopic.SECRETS_PANEL, lang = strings.lang, onClose = onDismiss, modifier = Modifier.padding(start = 12.dp))
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x2EE6CFA0)))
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

@Composable
private fun SecretsUpperMoonOrb(visible: Boolean, reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val moonInfo = remember(visible) { MoonCalculator.info(System.currentTimeMillis()) }
    val moonBitmap by produceState<Bitmap?>(initialValue = null, visible, moonInfo.phase, moonInfo.illum) {
        if (visible) {
            value = withContext(Dispatchers.Default) {
                WidgetMoonRenderer.renderHeroBitmap(context, moonInfo.phase, moonInfo.illum)
            }
        }
    }
    val orbAlpha by animateFloatAsState(
        targetValue = if (visible && moonBitmap != null) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(520, easing = FastOutSlowInEasing),
        label = "secrets_moon_alpha",
    )
    val floatOffsetDp = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "secrets_moon_float")
        val y by transition.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(tween(4800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "secrets_moon_y",
        )
        y
    }
    val bmp = moonBitmap ?: return
    if (orbAlpha <= 0.01f) return
    Box(
        modifier = modifier.size(132.dp).graphicsLayer {
            alpha = orbAlpha
            translationY = floatOffsetDp * density
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to MOON_HALO_WARM,
                    0.46f to MOON_HALO_MID,
                    1f to Color.Transparent,
                ),
            )
        }
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(CircleShape),
        )
    }
}
