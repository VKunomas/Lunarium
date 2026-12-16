package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.*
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
    val yDp: Float,
    val delayFrac: Float,
    val maxRadiusDp: Float,
    val isGold: Boolean,
)

private val STARLIGHT_GLINTS = listOf(
    StarlightGlint(0.08f, 20f, 0.00f, 9.5f, false),
    StarlightGlint(0.21f, 12f, 0.11f, 7.5f, true),
    StarlightGlint(0.37f, 26f, 0.22f, 6.5f, false),
    StarlightGlint(0.53f, 14f, 0.34f, 8.5f, true),
    StarlightGlint(0.70f, 22f, 0.46f, 7.0f, false),
    StarlightGlint(0.86f, 15f, 0.58f, 9.0f, true),
    StarlightGlint(0.93f, 44f, 0.67f, 6.5f, false),
    StarlightGlint(0.11f, 56f, 0.75f, 7.5f, true),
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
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
    LaunchedEffect(visible, reducedMotion) {
        if (visible && !reducedMotion) {
            sparkleAnim.snapTo(0f)
            sparkleAnim.animateTo(1f, tween(1400, easing = LinearEasing))
        } else {
            sparkleAnim.snapTo(0f)
        }
    }

    val tips = remember(isRu) {
        if (isRu) listOf(
            "Проведите по Луне влево или вправо на главном экране — она плавно пройдёт сквозь дни и фазы.",
            "По небу пролетает Спутник-1 со своим радиопульсом, а яркие метеоры оставляют лёгкий тактильный отклик.",
            "Три значка обсерватории вверху Календаря открывают живое Звёздное небо, Телескоп кратеров и Танец Луны.",
            "Вынесите Луну на рабочий стол: удержите пустое место на экране телефона → Виджеты → Лунариум.",
        ) else listOf(
            "Scrub the Moon left or right on the main screen to glide smoothly through days and phases.",
            "Sputnik-1 glides across the sky with its radio pulse, and bright meteors leave a gentle tactile ripple.",
            "The 3 observatory icons at the top of Calendar open the live Starry Sky Dome, crater Telescope, and Moon Dance.",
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
        enter = if (reducedMotion) fadeIn(snap()) else {
            slideInVertically(tween(560, easing = FastOutSlowInEasing)) { (it * 0.45f).roundToInt() } +
                fadeIn(tween(480, easing = FastOutSlowInEasing))
        },
        exit = if (reducedMotion) fadeOut(snap()) else {
            slideOutVertically(tween(440, easing = FastOutSlowInEasing)) { (it * 0.45f).roundToInt() } +
                fadeOut(tween(380))
        },
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Surface(
                color = PANEL_GLASS,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.42f), LunariumColors.Border))),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isRu) "Секреты Лунариума" else "Secrets of Lunarium", color = LunariumColors.AccentGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(2.dp))
                                Text(if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets", color = LunariumColors.Muted, fontSize = 12.sp)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(start = 12.dp).size(34.dp).clip(CircleShape)
                                    .background(LunariumColors.SurfaceElevated).border(1.dp, LunariumColors.Border, CircleShape)
                                    .semantics { contentDescription = strings.close }
                                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDismiss() },
                            ) {
                                Text("⌄", color = LunariumColors.AccentGold, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LunariumColors.Border.copy(alpha = 0.55f)))
                        Spacer(Modifier.height(12.dp))
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    if (!reducedMotion && sparkleAnim.value > 0f && sparkleAnim.value < 1f) {
                        StarlightRevealCanvas(progress = sparkleAnim.value, modifier = Modifier.matchParentSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun StarlightRevealCanvas(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        if (w <= 0f) return@Canvas
        val starPath = Path()
        for (glint in STARLIGHT_GLINTS) {
            val u = (progress - glint.delayFrac) / 0.36f
            if (u <= 0f || u >= 1f) continue
            val env = sin(u * PI.toFloat())
            val center = Offset(w * glint.xFrac, glint.yDp * density)
            val arm = glint.maxRadiusDp * density * (0.35f + 0.65f * env)
            val waist = arm * 0.18f
            val glowR = arm * 1.95f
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