package app.lunarium.ui.companion

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.companion.*
import app.lunarium.domain.companion.memory.*
import app.lunarium.ui.components.LunariumGoldIconCircleButton
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.theme.MyMoonDarkLeather
import app.lunarium.ui.theme.drawMyMoonLeatherTexture

private val WarmTwilightSwatch = Color(0xFF7B6756)
private val WarmClearSwatch = Color(0xFFDDB878)
private val WarmBusySwatch = Color(0xFF9C7B63)

/**
 * Warm-espresso leather Memory view («Память»): top-right back nav, single aligned stage card,
 * 3 collapsed-by-default matte spoilers, and anchored bottom «Знаете ли вы?» Lunarium discovery card.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun ResonanceAtlasView(
    state: CompanionState, todayEpochDay: Int, isRu: Boolean,
    onSwitchArchetype: (CompanionArchetype) -> Unit, onBack: () -> Unit,
    onClose: () -> Unit = onBack, modifier: Modifier = Modifier,
    wave8Snapshot: Wave8RoomSnapshot? = null,
    onConfirmTrait: (LearnedTraitKey) -> Unit = {}, onHideTrait: (LearnedTraitKey) -> Unit = {},
    onResetTrait: (LearnedTraitKey) -> Unit = {}, onResetAllTraits: () -> Unit = {},
    onAcknowledgeQuietFind: (String) -> Unit = {},
    onChangeTraitValue: (LearnedTraitKey, String) -> Unit = { _, _ -> },
    onOpenDiscovery: ((CompanionBridgeTarget) -> Unit)? = null,
    allowMystic: Boolean = true,
) {
    val view = LocalView.current
    val lang = if (isRu) AppLanguage.RU else AppLanguage.EN
    val phases = remember(lang) { stringsFor(lang).phases }
    val milestonesByStage = remember(state.milestones) { state.milestones.associateBy { it.stage } }
    val currentStage = state.stage.coerceIn(CompanionEngine.MIN_STAGE, CompanionEngine.MAX_STAGE)
    var selectedStage by remember(currentStage) { mutableIntStateOf(currentStage) }
    var traitsExpanded by remember { mutableStateOf(false) }
    var findsExpanded by remember { mutableStateOf(false) }
    var visitsExpanded by remember { mutableStateOf(false) }

    val stageFraction = (wave8Snapshot?.stageProgressFraction ?: CompanionEngine.stageProgressFraction(state)).coerceIn(0f, 1f)
    val daysLeftHint = wave8Snapshot?.daysLeftForNextStage ?: CompanionEngine.daysLeftForNextStageHint(state)
    val stageName = CompanionTraitsCopy.stageName(state.archetype, currentStage, isRu)
    val horizonHint = CompanionTraitsCopy.stageHorizonHint(state.archetype, currentStage, daysLeftHint, isRu)
    val closenessTier = wave8Snapshot?.closenessTier ?: ClosenessTier.fromEpisodeCount(state.recentEpisodes.size)
    val closenessLabel = CompanionTraitsCopy.closenessLabel(closenessTier, isRu)
    val traits = wave8Snapshot?.allTraits.orEmpty()
    val activeKeys = remember(wave8Snapshot) { wave8Snapshot?.activeTraits?.mapTo(HashSet()) { it.traitKey }.orEmpty() }
    val sortedFinds = remember(wave8Snapshot) {
        wave8Snapshot?.quietFinds.orEmpty().sortedWith(compareBy<SharedMilestone> { it.acknowledged }.thenByDescending { it.epochDay })
    }
    val wave8Episodes = remember(wave8Snapshot) {
        wave8Snapshot?.recentEpisodes?.sortedWith(compareByDescending<MemoryEpisode> { it.epochDay }.thenByDescending { it.createdMillis })?.take(6)
    }
    val legacyEpisodes = remember(state.recentEpisodes) { state.recentEpisodes.takeLast(5).reversed() }
    val visitCount = wave8Episodes?.size ?: legacyEpisodes.size
    val discoveryTip = remember(todayEpochDay, allowMystic) { CompanionDiscoveryTips.tipForDay(todayEpochDay, allowMystic) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().memoryWarmLeatherBackdrop()) {
        val minH = maxHeight
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = minH).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            CompanionTraitsCopy.memoryTitle(isRu), color = MemoryGoldAccent,
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterStart).padding(end = 52.dp),
                        )
                        LunariumGoldIconCircleButton(
                            LunariumIcons.ChevronLeft, if (isRu) "В комнату" else "Back to room",
                            onClick = { playMemoryHaptic(view, state.archetype, TactileMoment.MATCH_NEUTRAL); onBack() },
                            borderColor = MemoryControlBorder, fillColor = MemoryControlFill, tint = MemoryTextPrimary,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }

                    StageProgressCard(
                        state.archetype, currentStage, selectedStage, stageName, closenessLabel,
                        stageFraction, horizonHint, CompanionTraitsCopy.memoryUsageHint(isRu),
                    ) { stage ->
                        playMemoryHaptic(view, state.archetype, TactileMoment.MATCH_NEUTRAL)
                        selectedStage = stage
                    }

                    if (selectedStage != currentStage) {
                        val selectedMs = milestonesByStage[selectedStage]
                        when {
                            selectedMs != null -> MilestoneRowCard(selectedMs, state.archetype, phases, isRu)
                            selectedStage < currentStage -> MemorySectionEmptyCard(CompanionTraitsCopy.stageName(state.archetype, selectedStage, isRu))
                            else -> StagePreviewCard(state.archetype, selectedStage, isRu)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MemorySpoilerCard(
                            title = CompanionTraitsCopy.learnedTraitsHeader(isRu), count = traits.size, expanded = traitsExpanded,
                            archetype = state.archetype,
                            leadingBadge = { CompanionMemoryGlyphBadge(state.archetype, MemoryGoldAccent, badgeSize = 26.dp, glyphSize = 17.dp) },
                            onToggle = { traitsExpanded = !traitsExpanded },
                        ) {
                            CompanionLearnedTraitsList(traits, activeKeys, isRu, onConfirmTrait, onHideTrait, onResetAllTraits, onChangeTraitValue, state.archetype)
                        }
                        MemorySpoilerCard(
                            title = CompanionTraitsCopy.quietFindsHeader(isRu), count = sortedFinds.size, expanded = findsExpanded,
                            archetype = state.archetype, onToggle = { findsExpanded = !findsExpanded },
                        ) {
                            CompanionQuietFindsList(sortedFinds, isRu, onAcknowledgeQuietFind, state.archetype)
                        }
                        MemorySpoilerCard(
                            title = CompanionTraitsCopy.recentDaysHeader(isRu), count = visitCount, expanded = visitsExpanded,
                            archetype = state.archetype, onToggle = { visitsExpanded = !visitsExpanded },
                        ) {
                            when {
                                !wave8Episodes.isNullOrEmpty() -> wave8Episodes.forEach { EpisodeRowCard(it.topicKind, it.ymd, it.userNote, isRu) }
                                wave8Episodes == null && legacyEpisodes.isNotEmpty() -> legacyEpisodes.forEach { EpisodeRowCard(it.topicKey, it.ymd, it.userNote, isRu) }
                                else -> MemorySectionEmptyCard(CompanionTraitsCopy.recentDaysEmpty(isRu))
                            }
                        }
                    }
                }

                MemoryDiscoveryCard(discoveryTip, isRu) {
                    playMemoryHaptic(view, state.archetype, TactileMoment.MATCH_NEUTRAL)
                    onOpenDiscovery?.invoke(discoveryTip.target) ?: onClose()
                }
            }
        }
    }
}

private fun Modifier.memoryWarmLeatherBackdrop(): Modifier = drawBehind {
    if (size.width <= 2f || size.height <= 2f) return@drawBehind
    drawMyMoonLeatherTexture(MyMoonDarkLeather)
    val rim = Brush.horizontalGradient(listOf(Color.Transparent, MyMoonDarkLeather.topRimGlow, Color.Transparent))
    drawLine(rim, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), strokeWidth = 1.dp.toPx())
}

@Composable
private fun StageProgressCard(
    archetype: CompanionArchetype, currentStage: Int, selectedStage: Int, stageName: String,
    closenessLabel: String, stageFraction: Float, horizonHint: String, usageHint: String, onSelectStage: (Int) -> Unit,
) {
    Surface(
        color = MemoryCardFill, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.85.dp, MemoryBorder), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompanionMemoryGlyphBadge(archetype = archetype, glyphColor = MemoryGoldAccent, badgeSize = 36.dp, glyphSize = 22.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(stageName, color = MemoryTextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(closenessLabel, color = MemoryTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "$currentStage/${CompanionEngine.MAX_STAGE}", color = MemoryGoldAccent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.background(MemoryGoldFill, RoundedCornerShape(999.dp))
                        .border(0.8.dp, MemoryGoldBorder.copy(alpha = 0.55f), RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                for (i in CompanionEngine.MIN_STAGE..CompanionEngine.MAX_STAGE) {
                    val reached = i <= currentStage
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp).clip(CircleShape).clickable(role = Role.RadioButton) { onSelectStage(i) }) {
                        if (i == selectedStage) Box(Modifier.size(16.dp).border(1.dp, MemoryGoldBorder, CircleShape))
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (reached) MemoryGoldAccent else Color.Transparent).border(0.95.dp, if (reached) MemoryGoldAccent else MemoryBorder, CircleShape))
                    }
                }
            }
            LightThreadProgressBar(progress = stageFraction)
            Text(horizonHint, color = MemoryTextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            HorizontalDivider(color = MemoryBorder.copy(alpha = 0.65f))
            Text(usageHint, color = MemoryTextMuted, fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MemoryDiscoveryCard(tip: CompanionDiscoveryTip, isRu: Boolean, onTry: () -> Unit) {
    Surface(
        color = MemoryCardFill, shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, MemoryGoldBorder.copy(alpha = 0.48f)),
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(MemoryGoldAccent))
                Text(CompanionDiscoveryTips.kicker(isRu), color = MemoryGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp, modifier = Modifier.weight(1f))
                Text(
                    CompanionDiscoveryTips.sectionLabel(tip.target, isRu), color = MemoryTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.background(MemoryControlFill, RoundedCornerShape(999.dp))
                        .border(0.9.dp, MemoryControlBorder, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Text(tip.body(isRu), color = MemoryTextPrimary.copy(alpha = 0.94f), fontSize = 13.sp, lineHeight = 18.5.sp)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Surface(
                    color = MemoryGoldFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.9.dp, MemoryGoldBorder),
                    modifier = Modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onTry),
                ) {
                    Text(CompanionDiscoveryTips.actionLabel(isRu), color = MemoryGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun LightThreadProgressBar(progress: Float) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
        val trackH = 2.6.dp.toPx(); val cy = size.height * 0.5f; val top = cy - trackH * 0.5f
        val tickW = 0.9.dp.toPx(); val halfEnd = tickW * 0.5f; val radius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
        drawRoundRect(MemoryBorder.copy(alpha = 0.65f), Offset(0f, top), Size(size.width, trackH), radius)
        val fillW = (size.width * clamped).coerceAtLeast(trackH * 1.4f).coerceAtMost(size.width)
        drawRoundRect(Brush.horizontalGradient(listOf(MemoryGoldAccent.copy(alpha = 0.45f), MemoryGoldAccent)), Offset(0f, top), Size(fillW, trackH), radius)
        val endHalfH = 3.6.dp.toPx(); val tickHalfH = 3.0.dp.toPx()
        drawLine(MemoryBorder.copy(alpha = 0.72f), Offset(halfEnd, cy - endHalfH), Offset(halfEnd, cy + endHalfH), tickW, StrokeCap.Round)
        drawLine(MemoryBorder.copy(alpha = 0.72f), Offset(size.width - halfEnd, cy - endHalfH), Offset(size.width - halfEnd, cy + endHalfH), tickW, StrokeCap.Round)
        for (frac in listOf(0.25f, 0.5f, 0.75f)) {
            val tx = size.width * frac; val tint = if (frac <= clamped) MemoryGoldAccent.copy(alpha = 0.62f) else MemoryBorder.copy(alpha = 0.85f)
            drawLine(tint, Offset(tx, cy - tickHalfH), Offset(tx, cy + tickHalfH), tickW, StrokeCap.Round)
        }
        val beadX = fillW.coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
        drawCircle(MemoryGoldAccent.copy(alpha = 0.28f), 4.dp.toPx(), Offset(beadX, cy)); drawCircle(MemoryGoldAccent, 2.dp.toPx(), Offset(beadX, cy))
    }
}

@Composable
private fun StagePreviewCard(archetype: CompanionArchetype, stage: Int, isRu: Boolean) {
    Surface(color = MemoryInsetFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.85.dp, MemoryBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                if (isRu) "Впереди · ${CompanionTraitsCopy.stageName(archetype, stage, true)}" else "Ahead · ${CompanionTraitsCopy.stageName(archetype, stage, false)}",
                color = MemoryGoldAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(CompanionTraitsCopy.stageHorizonHint(archetype, stage, 5, isRu), color = MemoryTextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun MilestoneRowCard(ms: CompanionMilestone, archetype: CompanionArchetype, phases: List<String>, isRu: Boolean) {
    val bundle = if (isRu) CompanionCopyPoolsRu.BUNDLE else CompanionCopyPoolsEn.BUNDLE
    val phaseLabel = phases.getOrNull(((ms.phaseIndex % 8) + 8) % 8).orEmpty()
    val swatchColor = when (CompanionMoodChip.fromKey(ms.moodKey)) {
        CompanionMoodChip.LOW_ENERGY, CompanionMoodChip.NEED_QUIET -> WarmTwilightSwatch
        CompanionMoodChip.CLEAR_CALM -> WarmClearSwatch
        CompanionMoodChip.BUSY_MIND -> WarmBusySwatch
        null -> null
    }
    val caption = if (archetype == CompanionArchetype.FLOWER) bundle.milestonesFlower[ms.stage] else bundle.milestonesCrystal[ms.stage]
    Surface(color = MemoryCardFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.85.dp, MemoryBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(CompanionTraitsCopy.stageName(archetype, ms.stage, isRu), color = MemoryGoldAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("· ${formatMemoryYmd(ms.ymd, isRu)}", color = MemoryTextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (swatchColor != null) Box(Modifier.size(11.dp).clip(CircleShape).background(swatchColor).border(0.85.dp, MemoryTextPrimary.copy(alpha = 0.28f), CircleShape))
            }
            Text(if (isRu) "${ms.lunarDay}-й лунный день · $phaseLabel" else "Lunar day ${ms.lunarDay} · $phaseLabel", color = MemoryTextSecondary, fontSize = 12.sp)
            if (!caption.isNullOrBlank()) Text(caption, color = MemoryTextPrimary.copy(alpha = 0.92f), fontSize = 12.5.sp, lineHeight = 17.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EpisodeRowCard(topicKey: String, ymd: String, userNote: String?, isRu: Boolean) {
    Surface(color = MemoryCardFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.85.dp, MemoryBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(CompanionTraitsCopy.topicLabel(topicKey, isRu), color = MemoryTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.CenterVertically))
                Text(formatMemoryYmd(ymd, isRu), color = MemoryTextMuted, fontSize = 11.5.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }
            userNote?.takeIf { it.isNotBlank() }?.let { note -> Text(if (isRu) "«$note»" else "\"$note\"", color = MemoryTextSecondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2) }
        }
    }
}
