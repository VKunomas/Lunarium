package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

private val CARD_BG = Color(0x28121728)
private val CARD_BG_REVEALED = Color(0x36121728)
private val CARD_BG_MASTERED = Color(0x1E121728)
private val BADGE_BG = Color(0x24D9C89A)
private val BADGE_BG_MASTERED = Color(0x18A8B4C8)
private val SEALED_BG = Color(0x24121728)
private val GLASS_TITLE = LunariumColors.Text
private val BODY_COPY = LunariumColors.AccentSilver.copy(alpha = 0.88f)
private val GLASS_MUTED = LunariumColors.Muted
private val GLASS_BORDER = LunariumColors.Border
private val MASTERED_BORDER = Color(0x20A0A7B4)
private val MASTERED_CHIP_BG = Color(0x1AA0A7B4)
private val SWIPE_WAVE_GOLD = Color(0xFFFFE8A6)

private data class SecretDiscoveryCard(val glyph: String, val title: String, val body: String)
private data class SealedMysteryItem(val id: String, val title: String, val secret: String)

private fun secretsDiscoveries(isRu: Boolean): List<SecretDiscoveryCard> = if (isRu) {
    listOf(
        SecretDiscoveryCard("◐", "Время прямо на Луне", "Проведите по самой Луне влево или вправо — она плавно скользнёт сквозь дни и фазы."),
        SecretDiscoveryCard("☄", "Небесные гости", "Ловите взглядом метеоры, кометы и Спутник: лёгкое касание будит радиоволну и отклик."),
        SecretDiscoveryCard("◎", "Три зала обсерватории", "Верхние значки открывают Небесный купол, Телескоп кратеров и живой Танец Луны."),
        SecretDiscoveryCard("▦", "Виджеты на экране", "Удержите пустое место рабочего стола → Виджеты → Лунариум, чтобы видеть фазу сразу."),
        SecretDiscoveryCard("✦", "Луна рождения и тон", "Укажите дату рождения в «Моей Луне» и выберите настрой: Наука, Пульс или Мистика."),
    )
} else {
    listOf(
        SecretDiscoveryCard("◐", "Scrub Time on the Moon", "Swipe straight across the Moon left or right to glide smoothly through days and phases."),
        SecretDiscoveryCard("☄", "Celestial Guests", "Watch for meteors, comets, and Sputnik — tapping wakes quiet radio ripples and haptics."),
        SecretDiscoveryCard("◎", "Three Observatory Halls", "Top icons open the Sky Dome, crater Telescope, and the orbital Moon Dance view."),
        SecretDiscoveryCard("▦", "Home-Screen Widgets", "Long-press your launcher → Widgets → Lunarium to keep tonight's phase at a glance."),
        SecretDiscoveryCard("✦", "Birth Moon & Modes", "Save your birth date in My Moon and switch between Science, Pulse, and Mystic tones."),
    )
}

private fun secretsMysteries(isRu: Boolean): List<SealedMysteryItem> = if (isRu) {
    listOf(
        SealedMysteryItem(
            "deep_night",
            "Тихая глубина ночи",
            "Откройте Лунариум глубокой ночью: небесная сцена становится спокойнее и глубже, откликаясь на поздний час мягким свечением.",
        ),
        SealedMysteryItem(
            "sputnik_signal",
            "Голос Спутника",
            "Когда над куполом проплывает Спутник, коснитесь его — скрытые радиоузоры и деликатный тактильный импульс ответят на ваш знак.",
        ),
        SealedMysteryItem(
            "birth_flight",
            "Полёт к дню рождения",
            "Первый полёт к Луне вашего рождения можно пережить снова: загляните в Настройки и запустите повтор изящного перелёта.",
        ),
    )
} else {
    listOf(
        SealedMysteryItem(
            "deep_night",
            "Late-Night Deep Sky",
            "Open Lunarium in the quiet late-night hours: the sky scene settles deeper, answering patient stargazers with a softer glow.",
        ),
        SealedMysteryItem(
            "sputnik_signal",
            "Sputnik's Voice",
            "When Sputnik glides across the sky, tap it to awaken subtle hidden radio wave patterns and a delicate tactile pulse.",
        ),
        SealedMysteryItem(
            "birth_flight",
            "Birth-Moon Flight",
            "Want to relive the flight to your birth Moon? Open Settings to replay the arrival glide whenever you wish.",
        ),
    )
}

@Composable
internal fun LunariumSecretsInnerContent(
    isRu: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    discoveryState: SecretsDiscoveryState = SecretsDiscoveryState(),
) {
    val view = LocalView.current
    val discoveries = remember(isRu) { secretsDiscoveries(isRu) }
    val mysteries = remember(isRu) { secretsMysteries(isRu) }
    val pagerState = rememberPagerState(pageCount = { discoveries.size })
    var hasSwiped by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (pagerState.currentPage > 0 || pagerState.isScrollInProgress) hasSwiped = true
    }
    val unsealedIds = remember { mutableStateListOf<String>() }
    LaunchedEffect(discoveryState, visible) {
        if (!visible) return@LaunchedEffect
        mysteries.forEach { if (discoveryState.isMysteryMastered(it.id) && it.id !in unsealedIds) unsealedIds.add(it.id) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isRu) "Знаете ли вы?" else "Did you know?", color = GLASS_TITLE.copy(alpha = 0.92f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            SecretsSwipeHint(isRu = isRu, visible = visible, reducedMotion = reducedMotion, stopped = hasSwiped)
        }
        Spacer(Modifier.height(8.dp))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(end = 26.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page -> DiscoveryPagerCard(discoveries[page], isRu, discoveryState.isDiscoveryMastered(page)) }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(discoveries.size) { idx ->
                val active = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 16.dp else 5.dp,
                    animationSpec = if (reducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                    label = "secrets_dot_w",
                )
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(5.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(if (active) LunariumColors.AccentGold else GLASS_MUTED.copy(alpha = 0.35f)),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        val revealedCount = unsealedIds.size
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isRu) "Полка тайн" else "Mystery Shelf", color = LunariumColors.AccentGold, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (isRu) "Открыто $revealedCount из ${mysteries.size}" else "Revealed $revealedCount of ${mysteries.size}",
                color = if (revealedCount > 0) LunariumColors.AccentGold.copy(alpha = 0.86f) else GLASS_MUTED,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mysteries.forEachIndexed { index, item ->
                val isRevealed = item.id in unsealedIds
                val isMastered = discoveryState.isMysteryMastered(item.id)
                SealedMysteryCard(
                    item = item,
                    index = index,
                    isRu = isRu,
                    revealed = isRevealed,
                    mastered = isMastered,
                    visible = visible,
                    reducedMotion = reducedMotion,
                    onToggle = {
                        LunariumHaptics.tickSoftTap(view)
                        if (isRevealed) unsealedIds.remove(item.id) else unsealedIds.add(item.id)
                    },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SecretsSwipeHint(
    isRu: Boolean,
    visible: Boolean,
    reducedMotion: Boolean,
    stopped: Boolean,
) {
    val wave = remember { Animatable(-1f) }
    LaunchedEffect(visible, reducedMotion, stopped) {
        if (!visible || reducedMotion || stopped) {
            wave.snapTo(-1f)
            return@LaunchedEffect
        }
        delay(1_000L)
        repeat(2) { sweepIndex ->
            if (sweepIndex > 0) delay(10_000L)
            wave.snapTo(-0.65f)
            wave.animateTo(1.65f, tween(durationMillis = 2_400, easing = FastOutSlowInEasing))
            wave.snapTo(-1f)
        }
    }
    val baseColor = GLASS_MUTED.copy(alpha = 0.86f)
    val p = wave.value
    val shimmerActive = !reducedMotion && !stopped && p in -0.64f..1.64f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.drawBehind {
            if (shimmerActive && size.width > 0f && size.height > 0f) {
                val cx = size.width * p; val rx = size.width * 0.575f; val c = Offset(cx, size.height * 0.5f)
                scale(1f, (size.height * 1.15f) / rx, pivot = c) {
                    val halo = Brush.radialGradient(
                        0f to SWIPE_WAVE_GOLD.copy(alpha = 0.22f), 0.45f to SWIPE_WAVE_GOLD.copy(alpha = 0.14f), 1f to Color.Transparent,
                        center = c, radius = rx,
                    )
                    drawCircle(brush = halo, radius = rx, center = c)
                }
            }
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .graphicsLayer { if (shimmerActive) compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (shimmerActive) {
                        val band = size.width * 1.15f; val cx = size.width * p
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent, 0.26f to SWIPE_WAVE_GOLD.copy(alpha = 1f),
                                0.74f to SWIPE_WAVE_GOLD.copy(alpha = 1f), 1f to Color.Transparent,
                                startX = cx - band * 0.5f, endX = cx + band * 0.5f,
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        ) {
            Text(if (isRu) "Листайте" else "Swipe", color = baseColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            LunariumVectorArrow(direction = LunariumArrowDirection.Right, color = baseColor, sizeDp = 11.dp, strokeWidthDp = 1.4.dp)
        }
    }
}

@Composable
private fun MasteryBadge(label: String, modifier: Modifier = Modifier) {
    Text(
        text = "✓ $label",
        color = GLASS_MUTED.copy(alpha = 0.84f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MASTERED_CHIP_BG)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun DiscoveryPagerCard(card: SecretDiscoveryCard, isRu: Boolean, mastered: Boolean) {
    Surface(
        color = if (mastered) CARD_BG_MASTERED else CARD_BG,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (mastered) MASTERED_BORDER else GLASS_BORDER),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (mastered) BADGE_BG_MASTERED else BADGE_BG), contentAlignment = Alignment.Center) {
                Text(card.glyph, color = LunariumColors.AccentGold.copy(alpha = if (mastered) 0.52f else 1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(card.title, color = GLASS_TITLE.copy(alpha = if (mastered) 0.56f else 1f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (mastered) MasteryBadge(if (isRu) "Освоено" else "Known")
                }
                Text(card.body, color = BODY_COPY.copy(alpha = if (mastered) 0.52f else 1f), fontSize = 12.sp, lineHeight = 16.5.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SealedMysteryCard(
    item: SealedMysteryItem,
    index: Int,
    isRu: Boolean,
    revealed: Boolean,
    mastered: Boolean,
    visible: Boolean,
    reducedMotion: Boolean,
    onToggle: () -> Unit,
) {
    val targetBg = if (mastered) CARD_BG_MASTERED else if (revealed) CARD_BG_REVEALED else SEALED_BG
    val targetBorder = if (mastered) MASTERED_BORDER else if (revealed) LunariumColors.AccentGold.copy(alpha = 0.52f) else GLASS_BORDER
    val bgColor by animateColorAsState(targetBg, if (reducedMotion) snap() else tween(260), label = "mystery_bg")
    val borderColor by animateColorAsState(targetBorder, if (reducedMotion) snap() else tween(260), label = "mystery_border")
    val chevronRotation by animateFloatAsState(
        targetValue = if (revealed) 90f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "mystery_chevron",
    )
    val waveProgress = remember { Animatable(-1f) }
    LaunchedEffect(visible, reducedMotion, mastered, index) {
        if (!visible || reducedMotion || mastered) {
            waveProgress.snapTo(-1f)
            return@LaunchedEffect
        }
        waveProgress.snapTo(-0.4f)
        delay(350L + index * 140L)
        waveProgress.animateTo(1.4f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        waveProgress.snapTo(-1f)
    }
    val shape = RoundedCornerShape(13.dp)
    val borderBrush = if (revealed && !mastered) {
        Brush.horizontalGradient(listOf(borderColor, LunariumColors.AccentGold.copy(alpha = 0.24f)))
    } else {
        Brush.horizontalGradient(listOf(borderColor, borderColor))
    }
    Surface(
        color = bgColor,
        shape = shape,
        border = BorderStroke(1.dp, borderBrush),
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button, onClick = onToggle),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!reducedMotion && !mastered && waveProgress.value in -0.39f..1.39f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawDiagonalGoldenSheen(waveProgress.value, peakAlpha = 0.20f)
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val titleColor = if (mastered) (if (revealed) LunariumColors.AccentGold else GLASS_TITLE).copy(alpha = 0.56f) else if (revealed) LunariumColors.AccentGold else GLASS_TITLE
                        Text(item.title, color = titleColor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        if (!revealed) {
                            Text(if (isRu) "Нажмите, чтобы приоткрыть тайну" else "Tap to unseal", color = GLASS_MUTED.copy(alpha = if (mastered) 0.54f else 1f), fontSize = 11.5.sp)
                        }
                    }
                    if (mastered) MasteryBadge(if (isRu) "Открыто" else "Found")
                    Icon(LunariumIcons.ChevronRight, null, tint = LunariumColors.AccentGold.copy(alpha = if (mastered) 0.45f else 1f), modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = chevronRotation })
                }
                AnimatedVisibility(
                    visible = revealed,
                    enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(240)) + expandVertically(tween(260)),
                    exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(180)) + shrinkVertically(tween(200)),
                ) {
                    Text(item.secret, color = BODY_COPY.copy(alpha = if (mastered) 0.55f else 1f), fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 7.dp))
                }
            }
        }
    }
}
