package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val LUNAR_WHITE = Color(0xFFF4F6FB)
private val SILVER_COPY = LunariumColors.AccentSilver.copy(alpha = 0.76f)
private val PANEL_GLASS = Color(0xA6090E1B)
private val SCRIM_GLASS = Color(0x6603050C)

private data class MicroMeteorTrail(
    val startXFrac: Float,
    val startYFrac: Float,
    val angleDeg: Float,
    val travelDp: Float,
    val tailDp: Float,
    val delayFrac: Float,
    val isGold: Boolean,
)

private data class MicroPinGlint(
    val xFrac: Float,
    val yFrac: Float,
    val delayFrac: Float,
    val radiusDp: Float,
    val isGold: Boolean,
)

private val MICRO_METEOR_TRAILS = listOf(
    MicroMeteorTrail(0.72f, 0.22f, -26f, 34f, 26f, 0.00f, true),
    MicroMeteorTrail(0.26f, 0.34f, -152f, 30f, 24f, 0.14f, false),
    MicroMeteorTrail(0.64f, 0.76f, 24f, 36f, 28f, 0.26f, true),
)

private val MICRO_PIN_GLINTS = listOf(
    MicroPinGlint(0.18f, 0.14f, 0.08f, 2.2f, false),
    MicroPinGlint(0.84f, 0.56f, 0.22f, 2.5f, true),
)

@Composable
fun LunariumSecretsTriggerCard(
    strings: LunariumStrings,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val isRu = strings.lang == AppLanguage.RU
    val title = if (isRu) "Секреты Лунариума" else "Secrets of Lunarium"
    val subtitle = if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets"

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) {
            LunariumHaptics.tickSoftTap(view)
            onOpen()
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = LunariumColors.Muted, fontSize = 12.sp)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(start = 12.dp).size(LunariumNavTokens.CircleDiameter).clip(CircleShape)
                    .background(LunariumNavTokens.DarkCircleFill).border(1.dp, LunariumNavTokens.GoldBorder, CircleShape),
            ) {
                Canvas(Modifier.size(22.dp)) {
                    val chevron = Path().apply {
                        moveTo(size.width * 0.25f, size.height * 0.625f)
                        lineTo(size.width * 0.50f, size.height * 0.375f)
                        lineTo(size.width * 0.75f, size.height * 0.625f)
                    }
                    drawPath(
                        chevron,
                        color = LunariumNavTokens.GoldTint,
                        style = Stroke(width = size.width * (2f / 24f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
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

    BackHandler(enabled = visible) { LunariumHaptics.tickSoftTap(view); onDismiss() }

    val sparkleAnim = remember { Animatable(0f) }
    val sparkleFade by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(360, easing = FastOutSlowInEasing),
        label = "secrets_sparkle_fade",
    )
    LaunchedEffect(visible, reducedMotion) {
        if (visible && !reducedMotion) {
            sparkleAnim.snapTo(0f)
            sparkleAnim.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }

    val tips = remember(isRu) {
        if (isRu) listOf(
            "Листайте шкалу «‹ Листайте время ›» внизу главного экрана или проведите по самой Луне влево/вправо — она плавно пройдёт сквозь дни и фазы.",
            "Коснитесь пролетающей кометы — её хвост вспыхнет золотистым шлейфом и подарит небу редкое небесное сияние.",
            "Поймайте Спутник-1 прямо в полёте: лёгкое касание отзовётся его радиосигналом «бип-бип» и украсит контур золотым ободком.",
            "Яркие метеоры оставляют лёгкий тактильный отклик, а три значка обсерватории вверху открывают Звёздное небо, Телескоп кратеров и Танец Луны.",
            "Вынесите Луну на рабочий стол: удержите пустое место на экране телефона → Виджеты → Лунариум.",
        ) else listOf(
            "Drag the ‹ Glide through time › dial at the bottom of the Moon screen — or scrub across the Moon itself left or right — to glide smoothly through days and phases.",
            "Tap a passing comet as it drifts by — its tail will flare up and awaken a rare celestial glow across the sky.",
            "Catch Sputnik-1 in flight with a quick tap — it answers with its classic radio beep-beep and earns a golden rim.",
            "Bright meteors leave a gentle tactile ripple, and the 3 observatory icons at the top open the Starry Sky Dome, crater Telescope, and Moon Dance.",
            "Put the Moon on your home screen: long-press an empty spot → Widgets → Lunarium.",
        )
    }
    val riddles = remember(isRu) {
        if (isRu) listOf(
            "Загляните в Лунариум глубокой тихой ночью — небесная сцена отвечает внимательным путникам иначе.",
            "Откройте Луну своего рождения в «Моей Луне» и задержите взгляд на небе, когда над ним плывёт Спутник.",
        ) else listOf(
            "Visit Lunarium during the quiet late-night hours — the sky answers patient stargazers a little differently.",
            "Discover your birth Moon in My Moon, and keep watching the sky when Sputnik drifts overhead.",
        )
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(400, easing = FastOutSlowInEasing)),
        exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(460, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SCRIM_GLASS)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    LunariumHaptics.tickSoftTap(view)
                    onDismiss()
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                color = PANEL_GLASS,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.42f), LunariumColors.Border))),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = if (reducedMotion) EnterTransition.None else {
                            slideInVertically(tween(480, easing = FastOutSlowInEasing)) { (it * 0.55f).roundToInt() } +
                                scaleIn(tween(480, easing = FastOutSlowInEasing), initialScale = 0.94f, transformOrigin = TransformOrigin(0.5f, 0.96f))
                        },
                        exit = if (reducedMotion) ExitTransition.None else {
                            slideOutVertically(tween(460, easing = FastOutSlowInEasing)) { (it * 0.55f).roundToInt() } +
                                scaleOut(tween(460, easing = FastOutSlowInEasing), targetScale = 0.94f, transformOrigin = TransformOrigin(0.5f, 0.96f))
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isRu) "Секреты Лунариума" else "Secrets of Lunarium", color = LunariumColors.AccentGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(2.dp))
                                Text(if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets", color = LunariumColors.Muted, fontSize = 12.sp)
                            }
                            GlassCloseCircleButton(
                                onClick = onDismiss,
                                contentDescription = strings.close,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LunariumColors.Border.copy(alpha = 0.55f)))
                        Spacer(Modifier.height(12.dp))
                        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (isRu) "Знаете ли вы?" else "Did you know?", color = LunariumColors.AccentSilver.copy(alpha = 0.84f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            tips.forEach { tip ->
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text("◎", color = SILVER_COPY, fontSize = 12.sp)
                                    Text(tip, color = SILVER_COPY, fontSize = 13.5.sp, lineHeight = 19.5.sp)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(if (isRu) "Полка тайн" else "Mystery Shelf", color = LunariumColors.AccentGold, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            riddles.forEach { riddle ->
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text("✦", color = LunariumColors.AccentGold, fontSize = 12.sp)
                                    Text(riddle, color = SILVER_COPY, fontSize = 13.5.sp, lineHeight = 19.5.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    if (!reducedMotion && sparkleFade > 0.01f && sparkleAnim.value > 0f && sparkleAnim.value < 1f) {
                        StarlightRevealCanvas(progress = sparkleAnim.value, masterAlpha = sparkleFade, modifier = Modifier.matchParentSize())
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlassCloseCircleButton(
    onClick: () -> Unit,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) = LunariumGoldCloseButton(
    onClick = onClick,
    contentDescription = contentDescription ?: "",
    modifier = modifier,
)

@Composable
private fun StarlightRevealCanvas(progress: Float, masterAlpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        for (trail in MICRO_METEOR_TRAILS) {
            val u = ((progress - trail.delayFrac) / 0.68f).coerceIn(0f, 1f)
            if (u <= 0f || u >= 1f) continue
            val env = sin(u * PI.toFloat()) * masterAlpha * 0.42f
            val rad = trail.angleDeg * (PI.toFloat() / 180f)
            val dx = cos(rad); val dy = sin(rad)
            val travelPx = trail.travelDp * density * u
            val tailPx = trail.tailDp * density * (0.4f + 0.6f * sin(u * PI.toFloat()))
            val head = Offset(w * trail.startXFrac + dx * travelPx, h * trail.startYFrac + dy * travelPx)
            val tail = Offset(head.x - dx * tailPx, head.y - dy * tailPx)
            val col = if (trail.isGold) LunariumColors.AccentGold else LUNAR_WHITE
            drawLine(
                brush = Brush.linearGradient(0f to Color.Transparent, 1f to col.copy(alpha = env), start = tail, end = head),
                start = tail,
                end = head,
                strokeWidth = 1.05.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(col.copy(alpha = env * 0.85f), Color.Transparent), head, 2.2.dp.toPx()),
                radius = 2.2.dp.toPx(),
                center = head,
            )
        }
        for (glint in MICRO_PIN_GLINTS) {
            val u = ((progress - glint.delayFrac) / 0.60f).coerceIn(0f, 1f)
            if (u <= 0f || u >= 1f) continue
            val env = sin(u * PI.toFloat()) * masterAlpha * 0.38f
            val center = Offset(w * glint.xFrac, h * glint.yFrac)
            val r = glint.radiusDp * density * (0.5f + 0.5f * sin(u * PI.toFloat()))
            val col = if (glint.isGold) LunariumColors.AccentGold else LUNAR_WHITE
            drawCircle(
                brush = Brush.radialGradient(listOf(col.copy(alpha = env), Color.Transparent), center, r),
                radius = r,
                center = center,
            )
        }
    }
}