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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private val CARD_BG = Color(0x661D1B21)
private val CARD_BG_REVEALED = Color(0x7A27232A)
private val CARD_BG_MASTERED = Color(0x3D17151A)
private val BADGE_BG = Color(0x28D9C89A)
private val BADGE_BG_MASTERED = Color(0x14B5A994)
private val SEALED_BG = Color(0x5418161C)
private val WARM_TITLE = Color(0xFFEBE4D6)
private val BODY_COPY = Color(0xFFCBBFA9)
private val WARM_MUTED = Color(0xFFB5A994)
private val WARM_BORDER = Color(0x2EE6CFA0)
private val MASTERED_BORDER = Color(0x1ACBBFA9)
private val MASTERED_CHIP_BG = Color(0x18B5A994)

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
    val unsealedIds = remember { mutableStateListOf<String>() }
    LaunchedEffect(discoveryState, visible) {
        if (!visible) return@LaunchedEffect
        mysteries.forEach { if (discoveryState.isMysteryMastered(it.id) && it.id !in unsealedIds) unsealedIds.add(it.id) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isRu) "Знаете ли вы?" else "Did you know?", color = WARM_TITLE.copy(alpha = 0.90f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(if (isRu) "Листайте →" else "Swipe →", color = WARM_MUTED.copy(alpha = 0.82f), fontSize = 11.sp)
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
                        .background(if (active) LunariumColors.AccentGold else WARM_MUTED.copy(alpha = 0.35f)),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        val revealedCount = unsealedIds.size
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isRu) "Полка тайн" else "Mystery Shelf", color = LunariumColors.AccentGold, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (isRu) "Открыто $revealedCount из ${mysteries.size}" else "Revealed $revealedCount of ${mysteries.size}",
                color = if (revealedCount > 0) LunariumColors.AccentGold.copy(alpha = 0.86f) else WARM_MUTED,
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
private fun MasteryBadge(label: String, modifier: Modifier = Modifier) {
    Text(
        text = "✓ $label",
        color = Color(0xFFCBC1AE).copy(alpha = 0.72f),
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
        border = BorderStroke(1.dp, if (mastered) MASTERED_BORDER else WARM_BORDER),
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
                    Text(card.title, color = WARM_TITLE.copy(alpha = if (mastered) 0.56f else 1f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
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
    val targetBorder = if (mastered) MASTERED_BORDER else if (revealed) LunariumColors.AccentGold.copy(alpha = 0.52f) else WARM_BORDER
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
                    val titleColor = if (mastered) (if (revealed) LunariumColors.AccentGold else WARM_TITLE).copy(alpha = 0.56f) else if (revealed) LunariumColors.AccentGold else WARM_TITLE
                        Text(item.title, color = titleColor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        if (!revealed) {
                            Text(if (isRu) "Нажмите, чтобы приоткрыть тайну" else "Tap to unseal", color = WARM_MUTED.copy(alpha = if (mastered) 0.54f else 1f), fontSize = 11.5.sp)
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
