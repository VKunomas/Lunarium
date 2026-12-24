package app.lunarium.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.companion.*
import app.lunarium.ui.components.LunariumGoldCloseButton
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.myMoonBronzeModalGlow

private val TwilightSwatch = Color(0xFF3F5070)
private val ClearSwatch = Color(0xFFD6B982)
private val BusySwatch = Color(0xFF6B6E94)
private val STAGE_POINT_GOALS = intArrayOf(0, 3, 8, 16, 28)

/**
 * History view («История»): clickable Stage 1..5 preview/milestones,
 * confirmed personal patterns, and quiet archetype switching with a lunar-week moratorium.
 */
@Composable
fun ResonanceAtlasView(
    state: CompanionState, todayEpochDay: Int, isRu: Boolean,
    onSwitchArchetype: (CompanionArchetype) -> Unit, onBack: () -> Unit, onClose: () -> Unit = onBack, modifier: Modifier = Modifier,
) {
    val lang = if (isRu) AppLanguage.RU else AppLanguage.EN
    val phases = remember(lang) { stringsFor(lang).phases }
    val milestonesByStage = remember(state.milestones) { state.milestones.associateBy { it.stage } }
    val patterns = remember(state.combinatorics) {
        state.combinatorics.filter { it.count >= 2 }
            .sortedWith(compareByDescending<CombinatoricsBucket> { it.hitCount * 2 + it.count }.thenByDescending { it.lastEpochDay })
    }
    var selectedStage by remember(state.stage) { mutableIntStateOf(state.stage.coerceIn(1, CompanionEngine.MAX_STAGE)) }
    var showSwitchPanel by remember(state.archetype) { mutableStateOf(false) }

    val opp = if (state.archetype == CompanionArchetype.FLOWER) CompanionArchetype.CRYSTAL else CompanionArchetype.FLOWER
    val daysLeft = CompanionEngine.daysUntilArchetypeSwitch(state, todayEpochDay)
    val canSwitch = CompanionEngine.canSwitchArchetype(state, todayEpochDay)
    val stageName = stageLabel(state.archetype, selectedStage, isRu)
    val stageText = if (isRu) "Стадия $selectedStage из 5 · $stageName" else "Stage $selectedStage of 5 · $stageName"

    Column(modifier = modifier.fillMaxWidth().myMoonBronzeModalGlow().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isRu) "История" else "History", color = DarkLeatherTextPalette.sectionHeaderGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            LunariumGoldCloseButton(onClick = onBack, contentDescription = if (isRu) "Закрыть" else "Close", fillColor = DarkLeatherTextPalette.badgeBg)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stageText, color = DarkLeatherTextPalette.primary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 1..CompanionEngine.MAX_STAGE) {
                    val reached = i <= state.stage
                    val isSel = i == selectedStage
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(26.dp).clip(CircleShape).clickable(role = Role.RadioButton) { selectedStage = i }) {
                        if (isSel) Box(Modifier.size(18.dp).border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.72f), CircleShape))
                        Box(Modifier.size(9.dp).clip(CircleShape).background(if (reached) LunariumColors.ScrubGold else Color.Transparent).border(1.dp, if (reached) LunariumColors.ScrubGold else DarkLeatherTextPalette.innerBorder, CircleShape))
                    }
                }
            }
        }
        Text(
            if (isRu) "Нажмите на любую точку стадии — прогресс не сгорает" else "Tap any stage dot to preview — progress never fades",
            color = DarkLeatherTextPalette.muted, fontSize = 11.5.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 2.dp),
        )

        Spacer(Modifier.height(10.dp))
        val selectedMs = milestonesByStage[selectedStage]
        when {
            selectedStage <= state.stage && selectedMs != null -> MilestoneRowCard(selectedMs, state.archetype, phases, isRu)
            selectedStage <= state.stage -> AtlasEmptyNote(if (isRu) "Стадия $selectedStage пройдена · $stageName." else "Stage $selectedStage reached · $stageName.")
            else -> StagePreviewCard(state.archetype, selectedStage, state.carePoints, isRu)
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader(if (isRu) "Личные сочетания" else "Personal patterns")
        Spacer(Modifier.height(7.dp))
        if (patterns.isEmpty()) AtlasEmptyNote(if (isRu) "После 2–3 похожих дней здесь появятся ваши личные совпадения фазы Луны и биоритмов" else "After 2–3 similar days, your Moon phase and biorhythm pairings will appear here")
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { patterns.forEach { PatternRowCard(it, isRu) } }

        val recentEps = remember(state.recentEpisodes) { state.recentEpisodes.takeLast(5).reversed() }
        if (recentEps.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionHeader(if (isRu) "Недавние темы" else "Recent topics")
            Spacer(Modifier.height(7.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                recentEps.forEach { EpisodeRowCard(it, isRu) }
            }
        }

        Spacer(Modifier.height(14.dp))
        SwitchFormSection(state.archetype, opp, canSwitch, daysLeft, showSwitchPanel, isRu, { showSwitchPanel = !showSwitchPanel }, { showSwitchPanel = false }) { showSwitchPanel = false; onSwitchArchetype(opp) }

        Spacer(Modifier.height(12.dp))
        Surface(color = DarkLeatherTextPalette.badgeBg, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onBack)) {
            Text(if (isRu) "Вернуться в комнату" else "Back to room", color = DarkLeatherTextPalette.badgeText, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
        }
    }
}

@Composable
private fun StagePreviewCard(archetype: CompanionArchetype, stage: Int, carePoints: Int, isRu: Boolean) {
    val goalPts = STAGE_POINT_GOALS.getOrElse(stage - 1) { 28 }
    val meetingsLeft = ((goalPts - carePoints).coerceAtLeast(1) + 1) / 2
    val desc = stageUnlockDescription(archetype, stage, isRu)
    Surface(color = DarkLeatherTextPalette.insetSurface.copy(alpha = 0.8f), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.30f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isRu) "Впереди · ${stageLabel(archetype, stage, true)}" else "Ahead · ${stageLabel(archetype, stage, false)}", color = DarkLeatherTextPalette.badgeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(if (isRu) "~$meetingsLeft встреч" else "~$meetingsLeft visits", color = DarkLeatherTextPalette.muted, fontSize = 11.5.sp)
            }
            Text(desc, color = DarkLeatherTextPalette.secondary, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun SwitchFormSection(
    current: CompanionArchetype, opp: CompanionArchetype, canSwitch: Boolean, daysLeft: Int, expanded: Boolean, isRu: Boolean,
    onToggle: () -> Unit, onCancel: () -> Unit, onConfirm: () -> Unit,
) {
    if (!expanded) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(Color(0x281B1410)).border(1.dp, DarkLeatherTextPalette.innerBorder.copy(alpha = 0.7f), RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onToggle).padding(vertical = 8.dp),
        ) { Text(if (isRu) "Сменить облик" else "Change form", color = DarkLeatherTextPalette.secondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) }
        return
    }
    Surface(color = DarkLeatherTextPalette.insetSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!canSwitch) {
                val curDative = if (current == CompanionArchetype.FLOWER) "Цветку" else "Кристаллу"
                val curEn = if (current == CompanionArchetype.FLOWER) "Flower" else "Crystal"
                Text(
                    if (isRu) "Дайте $curDative хотя бы одну лунную неделю — облик можно будет сменить через $daysLeft дн., чтобы сложилась первая связь."
                    else "Give the $curEn at least one lunar week — you can change form in $daysLeft d so a first bond can settle.",
                    color = DarkLeatherTextPalette.secondary, fontSize = 12.sp, lineHeight = 17.sp,
                )
                Text(if (isRu) "Понятно" else "Got it", color = DarkLeatherTextPalette.badgeText, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onCancel).padding(horizontal = 6.dp, vertical = 2.dp))
            } else {
                val oppRu = if (opp == CompanionArchetype.FLOWER) "Цветок" else "Кристалл"
                val oppEn = if (opp == CompanionArchetype.FLOWER) "Flower" else "Crystal"
                Text(
                    if (isRu) "Сменить на $oppRu? Все записи и стадии сохранятся." else "Switch to $oppEn? All entries and stages stay saved.",
                    color = DarkLeatherTextPalette.primary, fontSize = 12.5.sp, lineHeight = 17.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = LunariumColors.AccentGold.copy(alpha = 0.22f), shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.65f)), modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onConfirm)) {
                        Text(if (isRu) "Подтвердить" else "Confirm", color = DarkLeatherTextPalette.badgeText, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(color = DarkLeatherTextPalette.badgeBg, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onCancel)) {
                        Text(if (isRu) "Отмена" else "Cancel", color = DarkLeatherTextPalette.secondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) = Text(title, color = DarkLeatherTextPalette.sectionHeaderGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MilestoneRowCard(ms: CompanionMilestone, archetype: CompanionArchetype, phases: List<String>, isRu: Boolean) {
    val bundle = if (isRu) CompanionCopyPoolsRu.BUNDLE else CompanionCopyPoolsEn.BUNDLE
    val phaseLabel = phases.getOrNull(((ms.phaseIndex % 8) + 8) % 8).orEmpty()
    val swatchColor = when (CompanionMoodChip.fromKey(ms.moodKey)) { CompanionMoodChip.LOW_ENERGY, CompanionMoodChip.NEED_QUIET -> TwilightSwatch; CompanionMoodChip.CLEAR_CALM -> ClearSwatch; CompanionMoodChip.BUSY_MIND -> BusySwatch; null -> null }
    val caption = if (archetype == CompanionArchetype.FLOWER) bundle.milestonesFlower[ms.stage] else bundle.milestonesCrystal[ms.stage]
    Surface(color = DarkLeatherTextPalette.insetSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isRu) "Этап ${ms.stage}" else "Stage ${ms.stage}", color = DarkLeatherTextPalette.badgeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("· ${formatAtlasYmd(ms.ymd, isRu)}", color = DarkLeatherTextPalette.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (swatchColor != null) Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(swatchColor).border(1.dp, Color(0x40FFFFFF), CircleShape))
            }
            Spacer(Modifier.height(4.dp))
            Text(if (isRu) "${ms.lunarDay}-й лунный день · $phaseLabel" else "Lunar day ${ms.lunarDay} · $phaseLabel", color = DarkLeatherTextPalette.secondary, fontSize = 12.sp)
            if (!caption.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(caption, color = DarkLeatherTextPalette.primary.copy(alpha = 0.92f), fontSize = 12.5.sp, lineHeight = 17.sp)
            }
            if (ms.physPct != null || ms.emoPct != null || ms.intelPct != null) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ms.physPct?.let { BioMiniChip(if (isRu) "Тело ${signed(it)}%" else "Body ${signed(it)}%") }
                    ms.emoPct?.let { BioMiniChip(if (isRu) "Чувства ${signed(it)}%" else "Emotion ${signed(it)}%") }
                    ms.intelPct?.let { BioMiniChip(if (isRu) "Ум ${signed(it)}%" else "Mind ${signed(it)}%") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternRowCard(bucket: CombinatoricsBucket, isRu: Boolean) {
    val bundle = if (isRu) CompanionCopyPoolsRu.BUNDLE else CompanionCopyPoolsEn.BUNDLE
    val mood = CompanionMoodChip.fromKey(bucket.observedMoodKey)
    val swatch = if (mood == CompanionMoodChip.LOW_ENERGY || mood == CompanionMoodChip.NEED_QUIET) TwilightSwatch else ClearSwatch
    val tags = remember(bucket.signatureKey, isRu) { describeSignatureTags(bucket.signatureKey, isRu) }
    val countText = when { bucket.hitCount > 0 && isRu -> "×${bucket.count} · в точку ${bucket.hitCount}"; bucket.hitCount > 0 -> "×${bucket.count} · fit ${bucket.hitCount}"; else -> "×${bucket.count}" }
    Surface(color = DarkLeatherTextPalette.insetSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(swatch))
                Text(mood?.let { bundle.moodChipLabels[it] } ?: bucket.observedMoodKey, color = DarkLeatherTextPalette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(countText, color = DarkLeatherTextPalette.badgeText, fontSize = 12.sp)
            }
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { tags.forEach { BioMiniChip(it) } }
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(ep: CompanionEpisodeMemory, isRu: Boolean) {
    Surface(color = DarkLeatherTextPalette.insetSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(topicLabel(ep.topicKey, isRu), color = DarkLeatherTextPalette.primary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(formatAtlasYmd(ep.ymd, isRu), color = DarkLeatherTextPalette.muted, fontSize = 11.5.sp)
            }
            ep.userNote?.takeIf { it.isNotBlank() }?.let { note ->
                Text(if (isRu) "«$note»" else "\"$note\"", color = DarkLeatherTextPalette.secondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            }
        }
    }
}

private fun topicLabel(key: String, isRu: Boolean): String = when (CompanionTopicKind.fromKey(key)) {
    CompanionTopicKind.UNFINISHED_TASKS -> if (isRu) "Незакрытые дела" else "Open tasks"
    CompanionTopicKind.HEAVY_TALK -> if (isRu) "Тяжёлый разговор" else "Heavy talk"
    CompanionTopicKind.LOW_ENERGY -> if (isRu) "Мало сил" else "Low energy"
    CompanionTopicKind.RACING_MIND -> if (isRu) "Шум в мыслях" else "Busy mind"
    CompanionTopicKind.QUIET_CALM -> if (isRu) "Спокойно и ровно" else "Calm and steady"
    CompanionTopicKind.UNEXPECTED_LIFT -> if (isRu) "Неожиданный подъём" else "Light lift"
    CompanionTopicKind.HARD_CHOICE -> if (isRu) "Непростой выбор" else "Hard choice"
    CompanionTopicKind.NEED_SILENCE -> if (isRu) "Тишина и покой" else "Need quiet"
    CompanionTopicKind.MIXED_WAVES -> if (isRu) "День волнами" else "Mixed waves"
    CompanionTopicKind.SOCIAL_WARMTH -> if (isRu) "Живое тепло" else "Warm company"
    CompanionTopicKind.UNKNOWN -> if (isRu) "Своя заметка" else "Personal note"
}

@Composable
private fun BioMiniChip(text: String) = Text(text, color = DarkLeatherTextPalette.secondary, fontSize = 11.sp, modifier = Modifier.background(Color(0x28D4DAE6), RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp))

@Composable
private fun AtlasEmptyNote(text: String) = Surface(color = DarkLeatherTextPalette.insetSurface.copy(alpha = 0.65f), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
    Text(text, color = DarkLeatherTextPalette.muted, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
}

private val RU_MONTHS = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
private val EN_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun formatAtlasYmd(ymd: String, isRu: Boolean): String {
    val parts = ymd.split('-'); if (parts.size != 3) return ymd
    val day = parts[2].toIntOrNull() ?: return ymd; val monthIdx = (parts[1].toIntOrNull() ?: return ymd) - 1
    return "$day ${(if (isRu) RU_MONTHS else EN_MONTHS).getOrNull(monthIdx) ?: return ymd} ${parts[0]}"
}

private fun stageLabel(archetype: CompanionArchetype, stage: Int, isRu: Boolean): String = when (archetype) {
    CompanionArchetype.FLOWER -> (if (isRu) listOf("Росток", "Листья", "Бутон", "Раскрытие", "Цветение") else listOf("Sprout", "Leaves", "Bud", "Opening", "Full bloom")).getOrElse(stage - 1) { if (isRu) "Цветение" else "Full bloom" }
    CompanionArchetype.CRYSTAL -> (if (isRu) listOf("Зерно", "Грань", "Глубина", "Свет", "Огранка") else listOf("Seed", "Facet", "Depth", "Clarity", "Full cut")).getOrElse(stage - 1) { if (isRu) "Огранка" else "Full cut" }
}

private fun stageUnlockDescription(archetype: CompanionArchetype, stage: Int, isRu: Boolean): String = when (archetype) {
    CompanionArchetype.FLOWER -> when (stage) {
        2 -> if (isRu) "Появятся первые листья, а наблюдения начнут учитывать повторяющиеся дни." else "First leaves appear, and notes begin referencing recurring days."
        3 -> if (isRu) "Сформируется бутон, а сопоставления фаз и биоритмов станут точнее." else "A bud forms, and phase-biorhythm reflections grow sharper."
        4 -> if (isRu) "Лепестки приоткроются, появятся личные паттерны по времени суток." else "Petals open wider, surfacing personal time-of-day patterns."
        else -> if (isRu) "Полное цветение: глубокий образ и цельная карта ваших циклов." else "Full bloom: mature form and a complete map of your cycles."
    }
    CompanionArchetype.CRYSTAL -> when (stage) {
        2 -> if (isRu) "Проступит новая грань, а заметки начнут опираться на повторы." else "A new facet emerges, and notes begin echoing recurring days."
        3 -> if (isRu) "Углубится свет внутри, а связи фаз и ритмов станут яснее." else "Inner depth sharpens, clarifying links across phases and rhythms."
        4 -> if (isRu) "Соберётся ровная ясность, откроются личные сочетания по часам дня." else "Clarity steadies, highlighting personal patterns by time of day."
        else -> if (isRu) "Полная огранка: спокойный чистый образ и зрелые наблюдения." else "Full cut: calm luminous form and mature cycle observations."
    }
}

private fun signed(v: Int): String = if (v > 0) "+$v" else "$v"

private fun describeSignatureTags(sig: String, isRu: Boolean): List<String> {
    val map = sig.split('|').mapNotNull { it.split('=').takeIf { p -> p.size == 2 }?.let { p -> p[0] to p[1] } }.toMap()
    val out = ArrayList<String>(4)
    when (map["pb"]) { "0" -> out += if (isRu) "Новолуние" else "New Moon"; "1" -> out += if (isRu) "Растущая" else "Waxing"; "2" -> out += if (isRu) "Полнолуние" else "Full Moon"; "3" -> out += if (isRu) "Убывающая" else "Waning" }
    out += when (CompanionDayWindow.fromKey(map["w"])) { CompanionDayWindow.MORNING -> if (isRu) "Утро" else "Morning"; CompanionDayWindow.DAY -> if (isRu) "День" else "Day"; CompanionDayWindow.EVENING -> if (isRu) "Вечер" else "Evening"; CompanionDayWindow.MIDNIGHT -> if (isRu) "Полночь" else "Midnight" }
    when (map["ph"]) { "hi" -> out += if (isRu) "Подъём сил" else "High energy"; "lo" -> out += if (isRu) "Спад сил" else "Low energy"; "mid" -> out += if (isRu) "Ровные силы" else "Steady energy" }
    return out
}
