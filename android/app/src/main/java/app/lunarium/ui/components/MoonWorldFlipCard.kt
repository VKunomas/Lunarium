package app.lunarium.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.os.*
import android.view.View
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.lunarium.data.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_QUIZ_DISCOVERED = "moon_world_quiz_discovered"
private val SILVER_TEXT = Color(0xFFD2D8E4)
private val PEARL_WHITE = Color(0xFFF0F2F7)

@Composable
fun MoonWorldFlipCard(
    strings: LunariumStrings,
    facts: List<String>,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isRu = strings.lang == AppLanguage.RU

    val factDeck = remember(facts) { facts.indices.shuffled() }
    var factStep by remember(facts) { mutableIntStateOf(0) }
    val factIdx = factDeck[((factStep % factDeck.size) + factDeck.size) % factDeck.size]

    val quizDeck = remember { MoonWorldQuizRepository.allQuestions().shuffled() }
    var quizStep by remember { mutableIntStateOf(0) }
    val quizItem = quizDeck[((quizStep % quizDeck.size) + quizDeck.size) % quizDeck.size]
    var selectedOption by remember(quizStep) { mutableStateOf<Int?>(null) }

    val celebrationAnim = remember(quizStep) { Animatable(0f) }
    val shakeAnim = remember(quizStep) { Animatable(0f) }
    LaunchedEffect(quizStep, selectedOption) {
        val chosen = selectedOption ?: return@LaunchedEffect
        if (reducedMotion) return@LaunchedEffect
        if (chosen == quizItem.correctIndex) { celebrationAnim.snapTo(0f); celebrationAnim.animateTo(1f, tween(850, easing = LinearEasing)) }
        else { shakeAnim.snapTo(0f); shakeAnim.animateTo(1f, tween(360, easing = LinearEasing)) }
    }

    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var discoveredIds by remember { mutableStateOf(loadDiscoveredIds(prefs)) }
    var isQuizMode by remember { mutableStateOf(false) }

    val flipAngle by animateFloatAsState(
        targetValue = if (isQuizMode) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "world_coin_flip",
    )
    val showQuizFace = flipAngle >= 90f
    val displayRotation = if (showQuizFace) flipAngle - 180f else flipAngle
    val activeCategory = if (showQuizFace) quizItem.category else MoonWorldQuizRepository.classifyFactCategory(facts[factIdx])

    Surface(
        color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth().graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density },
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    CategoryPill(category = activeCategory, isRu = isRu)
                    CoinFlipToken(showQuizFace, if (isRu) "Переключить факты и викторину" else "Flip between facts and quiz") { playCoinFlipHaptic(view); isQuizMode = !isQuizMode }
                }
                Spacer(Modifier.height(10.dp))
                if (!showQuizFace) {
                    FactsFace(strings, facts, factIdx, reducedMotion, { LunariumHaptics.tickSoftTap(view); factStep-- }, { LunariumHaptics.tickSoftTap(view); factStep++ })
                } else {
                    QuizFace(
                        isRu, quizItem, selectedOption, discoveredIds.size, quizDeck.size,
                        celebrationAnim.value, shakeAnim.value, reducedMotion,
                        onSelectOption = { idx ->
                            if (selectedOption == null) {
                                selectedOption = idx
                                if (idx == quizItem.correctIndex) playQuizCorrectHaptic(view) else playQuizWrongHaptic(view)
                                if (quizItem.id !in discoveredIds) (discoveredIds + quizItem.id).let { discoveredIds = it; saveDiscoveredIds(prefs, it) }
                            }
                        },
                        onNextQuestion = { LunariumHaptics.tickSoftTap(view); quizStep++ },
                    )
                }
            }
            if (showQuizFace && !reducedMotion && celebrationAnim.value > 0f && celebrationAnim.value < 1f) {
                QuizCelebrationOverlay(celebrationAnim.value, Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun CategoryPill(category: LunarStoryCategory, isRu: Boolean) {
    val tint = when (category) {
        LunarStoryCategory.SCIENCE -> SILVER_TEXT
        LunarStoryCategory.MYTH -> LunariumColors.AccentGold
        LunarStoryCategory.MYSTERY -> PEARL_WHITE
    }
    Surface(color = LunariumColors.SurfaceElevated, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))) {
        Text("${category.glyph} ${category.label(isRu)}", color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun CoinFlipToken(isQuizFace: Boolean, cd: String, onClick: () -> Unit) {
    val rimColor = if (isQuizFace) LunariumColors.AccentGold else SILVER_TEXT.copy(alpha = 0.65f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(34.dp).clip(CircleShape).background(LunariumColors.SurfaceElevated)
            .border(1.2.dp, rimColor, CircleShape).semantics { contentDescription = cd }.clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(if (isQuizFace) "✦" else "?", color = if (isQuizFace) LunariumColors.AccentGold else PEARL_WHITE, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FactsFace(strings: LunariumStrings, facts: List<String>, factIdx: Int, reducedMotion: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    val isRu = strings.lang == AppLanguage.RU
    Text(strings.factTitle, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().heightIn(min = 128.dp).clickable(role = Role.Button, onClick = onNext), contentAlignment = Alignment.CenterStart) {
        Crossfade(targetState = factIdx, modifier = Modifier.fillMaxWidth(), animationSpec = if (reducedMotion) snap() else tween(420), label = "story_fade") { idx ->
            Box(Modifier.fillMaxWidth().heightIn(min = 128.dp), contentAlignment = Alignment.CenterStart) { Text(facts[idx], color = LunariumColors.Text, fontSize = 14.5.sp, lineHeight = 20.sp) }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = onPrev, modifier = Modifier.size(36.dp).clip(CircleShape).background(LunariumColors.SurfaceElevated).border(1.dp, LunariumColors.Border, CircleShape)) {
            Icon(LunariumIcons.ChevronLeft, contentDescription = if (isRu) "Предыдущая история" else "Previous story", tint = LunariumColors.Text, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onNext, modifier = Modifier.size(36.dp).clip(CircleShape).background(LunariumColors.SurfaceElevated).border(1.dp, LunariumColors.Border, CircleShape)) {
            Icon(LunariumIcons.ChevronRight, contentDescription = if (isRu) "Следующая история" else "Next story", tint = LunariumColors.AccentGold, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun QuizFace(
    isRu: Boolean, item: LunarQuizItem, selectedOption: Int?, discoveredCount: Int, totalCount: Int,
    celebrationProgress: Float, shakeProgress: Float, reducedMotion: Boolean, onSelectOption: (Int) -> Unit, onNextQuestion: () -> Unit,
) {
    val kindLabel = if (item.kind == QuizKind.TRUE_OR_MYTH) (if (isRu) "Правда или миф" else "Fact or Myth") else (if (isRu) "Угадай" else "Guess")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(kindLabel, color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(if (isRu) "Открыто $discoveredCount из $totalCount" else "Discovered $discoveredCount of $totalCount", color = LunariumColors.Muted, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))
    Text(if (isRu) item.promptRu else item.promptEn, color = LunariumColors.Text, fontSize = 15.sp, lineHeight = 22.sp)
    Spacer(Modifier.height(12.dp))
    val options = if (isRu) item.optionsRu else item.optionsEn
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { idx, label ->
            val answered = selectedOption != null
            val isCorrect = idx == item.correctIndex
            val isChosen = idx == selectedOption
            val wrongChosen = answered && isChosen && !isCorrect
            val badge = when {
                answered && isCorrect && isChosen -> if (isRu) "✓ Верно" else "✓ Correct"
                answered && isCorrect -> "✓"
                wrongChosen -> if (isRu) "✕ Не совсем" else "✕ Not quite"
                else -> null
            }
            val bump = if (answered && isCorrect && isChosen && !reducedMotion) 1f + 0.03f * sin((celebrationProgress * 2.2f).coerceIn(0f, 1f) * PI.toFloat()) else 1f
            val shakeDp = if (wrongChosen && !reducedMotion && shakeProgress < 1f) sin(shakeProgress * 4f * PI.toFloat()) * (1f - shakeProgress) * 9f else 0f
            val border = when { answered && isCorrect -> LunariumColors.AccentGold; wrongChosen -> SILVER_TEXT.copy(alpha = 0.28f); else -> LunariumColors.Border }
            val bg = when { answered && isCorrect -> LunariumColors.AccentGold.copy(alpha = 0.16f); wrongChosen -> Color(0xFF0A0F1C); else -> LunariumColors.SurfaceElevated }
            val textColor = when { answered && isCorrect -> LunariumColors.AccentGold; answered -> LunariumColors.Muted; else -> LunariumColors.Text }
            Surface(
                color = bg, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    scaleX = bump; scaleY = bump; translationX = shakeDp * density; alpha = if (answered && !isCorrect && !isChosen) 0.58f else 1f
                }.clip(RoundedCornerShape(12.dp)).clickable(enabled = !answered, role = Role.Button) { onSelectOption(idx) },
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = textColor, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(badge, color = if (isCorrect) LunariumColors.AccentGold else SILVER_TEXT.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    AnimatedVisibility(visible = selectedOption != null, enter = fadeIn()) {
        Column {
            Spacer(Modifier.height(12.dp))
            Text(if (isRu) item.explanationRu else item.explanationEn, color = SILVER_TEXT, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ActionGoldPill(label = if (isRu) "Следующий вопрос" else "Next question", onClick = onNextQuestion)
            }
        }
    }
}

@Composable
private fun QuizCelebrationOverlay(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        fun arcPt(u: Float): Offset {
            val inv = 1f - u
            return Offset(inv * inv * w * 0.06f + 2f * inv * u * w * 0.46f + u * u * w * 0.94f, inv * inv * h * 0.78f + 2f * inv * u * h * 0.12f + u * u * h * 0.24f)
        }
        val t = (progress / 0.72f).coerceIn(0f, 1f)
        val meteorFade = 1f - ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)
        if (meteorFade > 0.01f && t > 0.02f) {
            val startU = max(0f, t - 0.28f)
            for (s in 0 until 10) {
                val f0 = s / 10f; val f1 = (s + 1) / 10f
                drawLine(Color(0xFFFFE599).copy(alpha = f1 * 0.9f * meteorFade), arcPt(startU + (t - startU) * f0), arcPt(startU + (t - startU) * f1), (0.8f + 2.1f * f1) * density, StrokeCap.Round)
            }
            val head = arcPt(t); val glowR = 14f * density
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8DF).copy(alpha = 0.95f * meteorFade), Color(0xFFFFD878).copy(alpha = 0.4f * meteorFade), Color.Transparent), head, glowR), glowR, head)
        }
        for (i in 0 until 12) {
            val origin = arcPt((0.12f + i * 0.072f).coerceIn(0.08f, 0.92f))
            val ang = i * 2.39996f; val drift = (14f + (i % 4) * 8f) * density * progress
            val pos = Offset(origin.x + cos(ang) * drift, origin.y + sin(ang) * drift - 8f * density * progress)
            val alpha = (sin(progress * PI.toFloat()) * (0.55f + 0.45f * sin(progress * 14f + i * 1.3f))).coerceIn(0f, 1f)
            val col = if (i % 2 == 0) Color(0xFFFFD878) else Color(0xFFFFF7E2)
            drawCircle(col.copy(alpha = alpha * 0.3f), 5.5f * density, pos)
            drawCircle(col.copy(alpha = alpha), (1.4f + (i % 3) * 0.45f) * density, pos)
        }
    }
}

@Composable
private fun ActionGoldPill(label: String, onClick: () -> Unit) {
    Surface(
        color = LunariumColors.AccentGold.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onClick),
    ) { Text(label, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) }
}

private fun loadDiscoveredIds(prefs: SharedPreferences): Set<String> =
    prefs.getString(KEY_QUIZ_DISCOVERED, "").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

private fun saveDiscoveredIds(prefs: SharedPreferences, ids: Set<String>) {
    prefs.edit().putString(KEY_QUIZ_DISCOVERED, ids.sorted().joinToString(",")).apply()
}

private fun playCoinFlipHaptic(view: View) { if (!vibrateDirect(view, longArrayOf(0L, 14L, 40L, 10L), intArrayOf(0, 165, 0, 110))) LunariumHaptics.tickLensDetent(view) }
private fun playQuizCorrectHaptic(view: View) { if (!vibrateDirect(view, longArrayOf(0L, 18L, 48L, 26L), intArrayOf(0, 145, 0, 210))) LunariumHaptics.accentMilestone(view) }
private fun playQuizWrongHaptic(view: View) { if (!vibrateDirect(view, longArrayOf(0L, 20L), intArrayOf(0, 88))) LunariumHaptics.tickSoftTap(view) }

@Suppress("DEPRECATION")
private fun vibrateDirect(view: View, timings: LongArray, amps: IntArray): Boolean {
    if (!LunariumHaptics.enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    return runCatching {
        val appCtx = view.context.applicationContext
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (vib == null || !vib.hasVibrator()) return@runCatching false
        val effect = if (vib.hasAmplitudeControl()) VibrationEffect.createWaveform(timings, amps, -1) else VibrationEffect.createWaveform(timings, -1)
        vib.vibrate(effect)
        true
    }.getOrDefault(false)
}
