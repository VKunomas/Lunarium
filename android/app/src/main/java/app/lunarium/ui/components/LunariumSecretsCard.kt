package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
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
import kotlin.math.roundToInt

private val SILVER_COPY = LunariumColors.AccentSilver.copy(alpha = 0.76f)
private val PANEL_GLASS = Color(0xA6090E1B)
private val SCRIM_GLASS = Color(0x4803050C)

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
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            SecretsSkyRevealFx(
                visible = visible,
                reducedMotion = reducedMotion,
                modifier = Modifier.matchParentSize(),
            )
            Surface(
                color = PANEL_GLASS,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.42f), LunariumColors.Border))),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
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