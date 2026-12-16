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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val LUNAR_WHITE = Color(0xFFF4F6FB)
private val SILVER_COPY = Color(0xFFD2D8E4)
private val PANEL_GLASS = Color(0xF0080C18)

private data class StarlightGlint(
    val xFrac: Float,
    val yFrac: Float,
    val delayFrac: Float,
    val maxRadiusDp: Float,
    val driftYDp: Float,
    val isGold: Boolean,
)

private val STARLIGHT_GLINTS: List<StarlightGlint> = listOf(
    StarlightGlint(0.08f, 0.05f, 0.00f, 9.5f, 10f, false),
    StarlightGlint(0.24f, 0.08f, 0.06f, 7.5f, 12f, true),
    StarlightGlint(0.52f, 0.04f, 0.10f, 8.5f, 11f, true),
    StarlightGlint(0.84f, 0.07f, 0.14f, 9.0f, 13f, false),
    StarlightGlint(0.14f, 0.19f, 0.18f, 7.0f, 14f, true),
    StarlightGlint(0.41f, 0.16f, 0.21f, 6.5f, 11f, false),
    StarlightGlint(0.71f, 0.21f, 0.24f, 8.5f, 15f, true),
    StarlightGlint(0.92f, 0.17f, 0.27f, 6.8f, 12f, false),
    StarlightGlint(0.07f, 0.36f, 0.30f, 8.0f, 14f, false),
    StarlightGlint(0.32f, 0.33f, 0.33f, 9.5f, 16f, true),
    StarlightGlint(0.61f, 0.38f, 0.36f, 7.2f, 13f, false),
    StarlightGlint(0.87f, 0.34f, 0.39f, 8.2f, 15f, true),
    StarlightGlint(0.19f, 0.51f, 0.41f, 7.5f, 14f, true),
    StarlightGlint(0.48f, 0.49f, 0.43f, 9.8f, 17f, false),
    StarlightGlint(0.76f, 0.54f, 0.45f, 7.4f, 13f, true),
    StarlightGlint(0.93f, 0.58f, 0.47f, 6.8f, 12f, false),
    StarlightGlint(0.10f, 0.69f, 0.49f, 8.8f, 16f, false),
    StarlightGlint(0.36f, 0.67f, 0.51f, 7.0f, 14f, true),
    StarlightGlint(0.64f, 0.72f, 0.53f, 9.2f, 16f, false),
    StarlightGlint(0.86f, 0.74f, 0.55f, 7.6f, 15f, true),
    StarlightGlint(0.16f, 0.87f, 0.57f, 8.4f, 15f, true),
    StarlightGlint(0.45f, 0.84f, 0.59f, 7.2f, 14f, false),
    StarlightGlint(0.72f, 0.91f, 0.61f, 9.0f, 16f, true),
    StarlightGlint(0.90f, 0.88f, 0.63f, 7.0f, 13f, false),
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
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
                modifier = Modifier.padding(start = 12.dp).size(32.dp).clip(CircleShape)
                    .background(LunariumColors.SurfaceElevated).border(1.dp, LunariumColors.Border, CircleShape),
            ) {
                Text("⌃", color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.Medium)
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
            sparkleAnim.animateTo(1f, tween(1500, easing = LinearEasing))
        }
    }

    val tips = remember(isRu) {
        if (isRu) listOf(
            "Проведите по Луне влево или вправо на главном экране — она плавно пройдёт сквозь дни и фазы.",
            "Коснитесь пролетающей кометы — её хвост вспыхнет золотистым шлейфом и подарит небу редкое небесное сияние.",
            "Поймайте Спутник-1 прямо в полёте: лёгкое касание отзовётся его радиосигналом «бип-бип» и украсит контур золотым ободком.",
            "Яркие метеоры оставляют лёгкий тактильный отклик, а три значка обсерватории вверху открывают Звёздное небо, Телескоп кратеров и Танец Луны.",
            "Вынесите Луну на рабочий стол: удержите пустое место на экране телефона → Виджеты → Лунариум.",
        ) else listOf(
            "Scrub the Moon left or right on the main screen to glide smoothly through days and phases.",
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
                .background(Color(0x9903050C))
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
                            Text(if (isRu) "Знаете ли вы?" else "Did you know?", color = LUNAR_WHITE, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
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
                                    Text(riddle, color = LunariumColors.Text, fontSize = 13.5.sp, lineHeight = 19.5.sp)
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
) {
    val view = LocalView.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(LunariumColors.SurfaceGlass)
            .border(1.dp, LunariumColors.Border, CircleShape)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .clickable(role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                onClick()
            },
    ) {
        Text("✕", color = LunariumColors.Text, fontSize = 14.sp)
    }
}

@Composable
private fun StarlightRevealCanvas(progress: Float, masterAlpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val starPath = Path()
        for (glint in STARLIGHT_GLINTS) {
            val u = (progress - glint.delayFrac) / 0.37f
            if (u <= 0f || u >= 1f) continue
            val env = sin(u * PI.toFloat()) * masterAlpha
            val center = Offset(w * glint.xFrac, h * glint.yFrac - glint.driftYDp * density * u)
            val arm = glint.maxRadiusDp * density * (0.35f + 0.65f * sin(u * PI.toFloat()))
            val waist = arm * 0.18f
            val glowR = arm * 2.0f
            val col = if (glint.isGold) LunariumColors.AccentGold else LUNAR_WHITE

            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.28f * env), Color.Transparent), center, glowR), glowR, center)
            starPath.reset()
            starPath.moveTo(center.x, center.y - arm)
            starPath.lineTo(center.x + waist, center.y - waist)
            starPath.lineTo(center.x + arm, center.y)
            starPath.lineTo(center.x + waist, center.y + waist)
            starPath.lineTo(center.x, center.y + arm)
            starPath.lineTo(center.x - waist, center.y + waist)
            starPath.lineTo(center.x - arm, center.y)
            starPath.lineTo(center.x - waist, center.y - waist)
            starPath.close()
            drawPath(starPath, col.copy(alpha = 0.84f * env))
            drawCircle(LUNAR_WHITE.copy(alpha = 0.9f * env), radius = 1.2f * density, center = center)
        }
    }
}