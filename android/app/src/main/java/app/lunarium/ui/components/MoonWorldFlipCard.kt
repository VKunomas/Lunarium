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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.data.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_QUIZ_DISCOVERED = "moon_world_quiz_discovered"
private const val KEY_QUIZ_CORRECT_IDS = "moon_world_quiz_correct_ids"
private const val KEY_REWARD_QUIZ_CORRECT = "reward_quiz_correct"
private val SILVER_TEXT = LunariumColors.AccentSilver.copy(alpha = 0.76f)
private val SOFT_SILVER = LunariumColors.AccentSilver.copy(alpha = 0.68f)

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

    val factDeck = remember(facts) { facts.indices.shuffled() }; var factStep by remember(facts) { mutableIntStateOf(0) }
    val factIdx = factDeck[((factStep % factDeck.size) + factDeck.size) % factDeck.size]
    val quizDeck = remember { MoonWorldQuizRepository.allQuestions().shuffled() }; var quizStep by remember { mutableIntStateOf(0) }
    val quizItem = quizDeck[((quizStep % quizDeck.size) + quizDeck.size) % quizDeck.size]

    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var discoveredIds by remember { mutableStateOf(loadIdSet(prefs, KEY_QUIZ_DISCOVERED)) }
    var correctIds by remember { mutableStateOf(loadIdSet(prefs, KEY_QUIZ_CORRECT_IDS)) }
    var seenQuizFlipCue by remember { mutableStateOf(AmbientCuePrefs.isSeen(prefs, AmbientCueId.MOON_WORLD_QUIZ_FLIP)) }
    var isQuizMode by remember { mutableStateOf(false) }; var flipSeq by remember { mutableIntStateOf(0) }
    var isFlipping by remember { mutableStateOf(false) }; var celebrationSeq by remember { mutableIntStateOf(0) }
    val tokenTwistAngle = remember { Animatable(0f) }; val cardFlipAngle = remember { Animatable(0f) }

    LaunchedEffect(flipSeq) {
        if (flipSeq == 0) return@LaunchedEffect
        val toQuiz = isQuizMode
        if (reducedMotion) { tokenTwistAngle.snapTo(0f); cardFlipAngle.snapTo(if (toQuiz) 180f else 0f); return@LaunchedEffect }
        isFlipping = true
        try {
            tokenTwistAngle.snapTo(0f)
            coroutineScope {
                launch { tokenTwistAngle.animateTo(if (toQuiz) -180f else 180f, tween(840, easing = EaseInOut)) }
                launch { delay(140L); cardFlipAngle.animateTo(if (toQuiz) 180f else 0f, tween(560, easing = EaseInOut)) }
            }
        } finally { tokenTwistAngle.snapTo(0f); isFlipping = false }
    }

    val flipAngle = cardFlipAngle.value
    val showQuizFace = flipAngle >= 90f; val displayRotation = if (showQuizFace) flipAngle - 180f else flipAngle
    val rawTokenAngle = tokenTwistAngle.value; val tokenPastHalf = abs(rawTokenAngle) >= 90f
    val tokenShowQuiz = if (isFlipping) (if (tokenPastHalf) isQuizMode else !isQuizMode) else showQuizFace
    val displayTokenRotation = if (tokenPastHalf) rawTokenAngle - sign(rawTokenAngle) * 180f else rawTokenAngle
    val activeCategory = if (showQuizFace) quizItem.category else MoonWorldQuizRepository.classifyFactCategory(facts[factIdx])
    val quizTitle = if (quizItem.kind == QuizKind.TRUE_OR_MYTH) (if (isRu) "Правда или миф" else "Fact or Myth") else (if (isRu) "Угадай" else "Guess")
    val cardTitle = if (showQuizFace) quizTitle else strings.factTitle
    val cardKicker = if (showQuizFace) (if (isRu) "ПРОВЕРЬ СЕБЯ" else "SELF-CHECK QUIZ") else (if (isRu) "АСТРОНОМИЯ И ФАКТЫ" else "ASTRONOMY & FACTS")
    val quizCueActive = !seenQuizFlipCue && !isQuizMode && !showQuizFace
    val quizCuePulse = rememberAmbientCuePulse(active = quizCueActive, reducedMotion = reducedMotion)
    val onFlipCard = {
        if (!isFlipping) {
            playCoinFlipHaptic(view)
            if (!seenQuizFlipCue) { seenQuizFlipCue = true; AmbientCuePrefs.markSeen(prefs, AmbientCueId.MOON_WORLD_QUIZ_FLIP) }
            isQuizMode = !isQuizMode
            flipSeq++
        }
    }

    Surface(
        color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth()
            .animateContentSize(if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(cardKicker, color = LunariumColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (quizCueActive) {
                        AmbientCueMicroHint(text = if (isRu) "Проверь себя" else "Test yourself", alpha = if (reducedMotion) 1f else 0.78f + 0.22f * quizCuePulse, onClick = onFlipCard)
                    }
                    Box(modifier = Modifier.size(LunariumNavTokens.CircleDiameter), contentAlignment = Alignment.Center) {
                        if (quizCueActive) AmbientGoldPulseRing(pulse = quizCuePulse, targetDiameter = LunariumNavTokens.CircleDiameter)
                        CoinFlipToken(tokenShowQuiz, displayTokenRotation, quizCuePulse, if (isRu) "Переключить факты и викторину" else "Flip between facts and quiz", onFlipCard)
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(cardTitle, color = LunariumColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                CategoryPill(category = activeCategory, isRu = isRu)
            }
            Spacer(Modifier.height(8.dp))
            if (!showQuizFace) {
                FactsFace(strings, facts, factIdx, reducedMotion, { factStep-- }, { factStep++ })
            } else {
                AnimatedContent(
                    targetState = quizStep,
                    transitionSpec = {
                        if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                        else (fadeIn(tween(280, delayMillis = 60)) + slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 12 })
                            .togetherWith(fadeOut(tween(200)) + slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 14 })
                    },
                    label = "quiz_step_transition",
                ) { step ->
                    val stepItem = quizDeck[((step % quizDeck.size) + quizDeck.size) % quizDeck.size]
                    var selectedOption by remember(step) { mutableStateOf<Int?>(null) }
                    val celebrationAnim = remember(step) { Animatable(0f) }
                    val shakeAnim = remember(step) { Animatable(0f) }
                    LaunchedEffect(step, selectedOption) {
                        val chosen = selectedOption ?: return@LaunchedEffect
                        if (reducedMotion) return@LaunchedEffect
                        if (chosen == stepItem.correctIndex) { celebrationAnim.snapTo(0f); celebrationAnim.animateTo(1f, tween(920, easing = LinearEasing)) }
                        else { shakeAnim.snapTo(0f); shakeAnim.animateTo(1f, tween(360, easing = LinearEasing)) }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            QuizFace(
                                isRu, stepItem, selectedOption, discoveredIds.size, quizDeck.size,
                                celebrationAnim.value, shakeAnim.value, reducedMotion,
                                onSelectOption = { idx ->
                                    if (selectedOption == null) {
                                        selectedOption = idx
                                        if (idx == stepItem.correctIndex) {
                                            celebrationSeq++; playQuizCorrectHaptic(view)
                                            if (stepItem.id !in correctIds) (correctIds + stepItem.id).let { correctIds = it; recordQuizCorrectReward(prefs, it) }
                                        } else playQuizWrongHaptic(view)
                                        if (stepItem.id !in discoveredIds) (discoveredIds + stepItem.id).let { discoveredIds = it; saveIdSet(prefs, KEY_QUIZ_DISCOVERED, it) }
                                    }
                                },
                                onNextQuestion = { LunariumHaptics.tickSoftTap(view); quizStep++ },
                            )
                        }
                        if (!reducedMotion && celebrationAnim.value > 0f && celebrationAnim.value < 1f) {
                            QuizCelebrationOverlay(celebrationAnim.value, step * 31 + celebrationSeq, Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(category: LunarStoryCategory, isRu: Boolean) {
    val tint = when (category) {
        LunarStoryCategory.SCIENCE -> SILVER_TEXT
        LunarStoryCategory.MYTH -> LunariumColors.AccentGold
        LunarStoryCategory.MYSTERY -> LunariumColors.AccentBlue
    }
    Surface(color = LunariumColors.SurfaceElevated, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))) {
        Text("${category.glyph} ${category.label(isRu)}", color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun CoinFlipToken(isQuizFace: Boolean, rotationYDeg: Float, glow: Float, cd: String, onClick: () -> Unit) {
    val g = glow.coerceIn(0f, 1f)
    val fill = lerp(LunariumNavTokens.DarkCircleFill, LunariumColors.AccentGold.copy(alpha = 0.24f), g * 0.55f)
    val border = lerp(LunariumNavTokens.GoldBorderStrong, Color(0xFFFFE69F), g * 0.85f)
    val textTint = lerp(LunariumNavTokens.GoldTint, Color(0xFFFFF4CF), g * 0.72f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(LunariumNavTokens.CircleDiameter).graphicsLayer { rotationY = rotationYDeg; cameraDistance = 8f * density }
            .clip(CircleShape).background(fill).border(1.2.dp, border, CircleShape)
            .semantics { contentDescription = cd }.clickable(role = Role.Button, onClick = onClick),
    ) { Text(if (isQuizFace) "✦" else "?", color = textTint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun FactsFace(strings: LunariumStrings, facts: List<String>, factIdx: Int, reducedMotion: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    val isRu = strings.lang == AppLanguage.RU
    Box(Modifier.fillMaxWidth().height(178.dp).clickable(role = Role.Button, onClick = onNext)) {
        Crossfade(targetState = factIdx, modifier = Modifier.fillMaxSize(), animationSpec = if (reducedMotion) snap() else tween(420), label = "story_fade") { idx ->
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.CenterStart) {
                Text(facts[idx], color = SILVER_TEXT, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(bottom = 34.dp))
            }
        }
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(0.0f to Color.Transparent, 0.45f to Color(0x38121728), 1.0f to Color(0x82121728)))
                .padding(top = 10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                LunariumGoldCircleButton(onClick = onPrev, contentDescription = if (isRu) "Предыдущая история" else "Previous story") {
                    Icon(LunariumIcons.ChevronLeft, contentDescription = null, tint = LunariumNavTokens.GoldTint, modifier = Modifier.size(22.dp))
                }
                LunariumGoldCircleButton(onClick = onNext, contentDescription = if (isRu) "Следующая история" else "Next story") {
                    Icon(LunariumIcons.ChevronRight, contentDescription = null, tint = LunariumNavTokens.GoldTint, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun QuizFace(
    isRu: Boolean, item: LunarQuizItem, selectedOption: Int?, discoveredCount: Int, totalCount: Int,
    celebrationProgress: Float, shakeProgress: Float, reducedMotion: Boolean, onSelectOption: (Int) -> Unit, onNextQuestion: () -> Unit,
) {
    Text(
        if (isRu) "Открыто $discoveredCount из $totalCount" else "Discovered $discoveredCount of $totalCount",
        color = LunariumColors.Muted,
        fontSize = 11.5.sp,
    )
    Spacer(Modifier.height(6.dp))
    Text(if (isRu) item.promptRu else item.promptEn, color = SILVER_TEXT, fontSize = 15.sp, lineHeight = 22.sp)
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
            val textColor = when { answered && isCorrect -> LunariumColors.AccentGold; answered -> LunariumColors.Muted; else -> SILVER_TEXT }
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
    AnimatedVisibility(
        visible = selectedOption != null,
        enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(240)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
        exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(180)) + shrinkVertically(tween(200)),
    ) {
        Column {
            Spacer(Modifier.height(12.dp))
            Text(if (isRu) item.explanationRu else item.explanationEn, color = SOFT_SILVER, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ActionGoldPill(label = if (isRu) "Следующий вопрос" else "Next question", onClick = onNextQuestion)
            }
        }
    }
}

private data class SparkleArc(
    val delay: Float, val duration: Float, val sx: Float, val sy: Float, val cx: Float, val cy: Float,
    val ex: Float, val ey: Float, val scale: Float, val freq: Float, val phase: Float, val warmGold: Boolean,
)

@Composable
private fun QuizCelebrationOverlay(progress: Float, seed: Int, modifier: Modifier = Modifier) {
    val arcs = remember(seed) {
        val rng = Random(seed)
        List(2 + rng.nextInt(2)) { idx ->
            val sx = 0.08f + rng.nextFloat() * 0.84f; val sy = 0.62f + rng.nextFloat() * 0.28f
            val dir = if (sx < 0.5f) 1f else -1f
            val ex = (sx + dir * (0.24f + rng.nextFloat() * 0.48f)).coerceIn(0.06f, 0.94f)
            val ey = 0.06f + rng.nextFloat() * 0.28f
            val cx = ((sx + ex) * 0.5f + (rng.nextFloat() - 0.5f) * 0.40f).coerceIn(0.04f, 0.96f)
            val cy = (min(sy, ey) - 0.14f - rng.nextFloat() * 0.22f).coerceIn(0.02f, 0.78f)
            SparkleArc(idx * 0.11f + rng.nextFloat() * 0.07f, 0.54f + rng.nextFloat() * 0.18f, sx, sy, cx, cy, ex, ey,
                0.80f + rng.nextFloat() * 0.52f, 11f + rng.nextFloat() * 7f, rng.nextFloat() * (2f * PI.toFloat()), rng.nextBoolean())
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val starPath = Path()
        for (arc in arcs) {
            val u = (progress - arc.delay) / arc.duration
            if (u <= 0f || u >= 1f) continue
            val env = sin(u * PI.toFloat())
            fun pt(t: Float): Offset {
                val inv = 1f - t
                return Offset((inv * inv * arc.sx + 2f * inv * t * arc.cx + t * t * arc.ex) * w, (inv * inv * arc.sy + 2f * inv * t * arc.cy + t * t * arc.ey) * h)
            }
            val startU = max(0f, u - 0.28f)
            val tailCol = if (arc.warmGold) Color(0xFFFFDF88) else Color(0xFFFFECB3)
            for (s in 0 until 8) {
                val f0 = s / 8f; val f1 = (s + 1) / 8f
                drawLine(tailCol.copy(alpha = f1 * 0.85f * env), pt(startU + (u - startU) * f0), pt(startU + (u - startU) * f1), (0.7f + 1.8f * f1) * arc.scale * density, StrokeCap.Round)
            }
            for (m in 0 until 4) {
                val mu = (u - 0.05f - m * 0.065f).coerceIn(0f, 1f)
                if (mu <= 0.01f) continue
                val tw = 0.45f + 0.55f * sin(progress * arc.freq + arc.phase + m * 1.9f)
                drawCircle(Color(0xFFFFF4D2).copy(alpha = env * tw * (0.75f - m * 0.14f)), (1.1f + (1 - m % 2) * 0.5f) * arc.scale * density, pt(mu))
            }
            val head = pt(u); val twinkle = 0.72f + 0.28f * sin(progress * arc.freq + arc.phase)
            val arm = 8.5f * arc.scale * twinkle * density; val waist = arm * 0.22f; val glowR = 13f * arc.scale * density
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8E2).copy(alpha = 0.92f * env), Color(0xFFFFD878).copy(alpha = 0.42f * env), Color.Transparent), head, glowR), glowR, head)
            starPath.reset()
            starPath.moveTo(head.x, head.y - arm); starPath.lineTo(head.x + waist, head.y - waist)
            starPath.lineTo(head.x + arm, head.y); starPath.lineTo(head.x + waist, head.y + waist)
            starPath.lineTo(head.x, head.y + arm); starPath.lineTo(head.x - waist, head.y + waist)
            starPath.lineTo(head.x - arm, head.y); starPath.lineTo(head.x - waist, head.y - waist)
            starPath.close()
            drawPath(starPath, Color(0xFFFFF6D6).copy(alpha = 0.95f * env))
        }
    }
}

@Composable
private fun ActionGoldPill(label: String, onClick: () -> Unit) = Surface(
    color = LunariumColors.AccentGold.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onClick),
) { Text(label, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) }

private fun loadIdSet(prefs: SharedPreferences, key: String): Set<String> =
    prefs.getString(key, "").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

private fun saveIdSet(prefs: SharedPreferences, key: String, ids: Set<String>) =
    prefs.edit().putString(key, ids.sorted().joinToString(",")).apply()

private fun recordQuizCorrectReward(prefs: SharedPreferences, correctIds: Set<String>) =
    prefs.edit().putString(KEY_QUIZ_CORRECT_IDS, correctIds.sorted().joinToString(","))
        .putInt(KEY_REWARD_QUIZ_CORRECT, prefs.getInt(KEY_REWARD_QUIZ_CORRECT, 0) + 1).apply()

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
