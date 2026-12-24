package app.lunarium.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CompanionStore
import app.lunarium.data.LoadedCopyContext
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.companion.*
import app.lunarium.domain.copy.ExtractiveWordMirror
import app.lunarium.ui.components.LunariumGoldCloseButton
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle
import app.lunarium.ui.sky.rememberSkyGyroTilt
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.myMoonBronzeModalGlow

/**
 * Private Companion sanctuary sheet using warm smoked-bronze glass over the live sky.
 * Houses the live 2–3-turn chamber conversation, tactile hold-to-share warmth, and 1-row quick bar.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun CompanionRoomSheet(
    state: CompanionState, loadedCopy: LoadedCopyContext, moon: MoonInfo, dayYmd: String, isRu: Boolean,
    reducedMotion: Boolean, skyCatches: Int, quizCorrect: Int, hasBirthMoon: Boolean,
    onStateChanged: (CompanionState) -> Unit, onOpenBiorhythms: () -> Unit, onOpenTarot: () -> Unit,
    onOpenBreathing: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val store = remember(context) { CompanionStore(context) }
    val tilt = rememberSkyGyroTilt(reducedMotion)
    val vibration = loadedCopy.profile.breathingVibration
    val todayEpochDay = loadedCopy.context.localEpochDay
    val window = remember(loadedCopy.window) { CompanionDayWindow.fromIntraday(loadedCopy.window) }
    val bundle = if (isRu) CompanionCopyPoolsRu.BUNDLE else CompanionCopyPoolsEn.BUNDLE
    val tactileStyle = if (state.archetype == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS
    val isSleeping = CompanionEngine.resonanceState(state, todayEpochDay) == CompanionResonanceState.LUNAR_SLEEP
    val warmFill = DarkLeatherTextPalette.badgeBg
    val currentState by rememberUpdatedState(state)
    val currentStyle by rememberUpdatedState(tactileStyle)

    var showAtlas by remember { mutableStateOf(false) }; var inSilence by remember { mutableStateOf(false) }
    var rippleSeq by remember { mutableIntStateOf(0) }; var nodSeq by remember { mutableIntStateOf(0) }
    var holdProgress by remember { mutableFloatStateOf(0f) }; var peakHoldProg by remember { mutableFloatStateOf(0f) }
    var pulseStage by remember { mutableIntStateOf(0) }; var holdCompletionFired by remember { mutableStateOf(false) }
    var wasHolding by remember { mutableStateOf(false) }; var shareFeedback by remember { mutableStateOf<String?>(null) }

    val mirrorWord = remember(context, dayYmd, isRu) {
        val notes = runCatching { LunarJournalStore.load(context).take(8).map { it.note } }.getOrDefault(emptyList())
        ExtractiveWordMirror.extractTopMirrors(notes, maxCount = 1, minOccurrences = 2, isRu = isRu).firstOrNull()?.raw
    }
    val baseSelection = remember(state.awakened, state.archetype, dayYmd, window, isRu, mirrorWord) {
        CompanionDialogueEngine.selectDialogue(state, loadedCopy.context, moon, window, isRu, mirrorWord, isSleeping, null)
    }
    var session by remember(state.awakened, state.archetype, dayYmd, window, isRu) {
        mutableStateOf(
            CompanionConversationEngine.startConversation(
                state = state, ctx = loadedCopy.context, moon = moon, window = window, isRu = isRu,
                yesterdayMirrorWord = mirrorWord, wakingFromSleep = isSleeping, newStageMilestone = null,
                baseSelection = baseSelection,
            ),
        )
    }
    var episodePersisted by remember(session.sessionId) { mutableStateOf(false) }
    var pendingVerdict by remember(session.sessionId) { mutableStateOf<MatchVerdict?>(null) }
    var matchReply by remember(session.sessionId) { mutableStateOf<String?>(null) }

    LaunchedEffect(state.awakened, session.sessionId) {
        val openPromptId = session.currentTurn.promptId
        if (state.awakened && (state.lastDialogueDay != todayEpochDay || state.lastDialogueWindowKey != window.key || state.lastDialogueId != openPromptId)) {
            val openingSel = baseSelection.copy(id = openPromptId, text = session.currentTurn.text)
            val next = CompanionEngine.recordDialogueShown(state, openingSel, todayEpochDay, window)
            store.save(next); onStateChanged(next)
            baseSelection.hapticMoment.toTactileMoment().takeIf { it != TactileMoment.SILENT }?.let {
                CompanionHaptics.playMoment(context, tactileStyle, it, vibration)
            }
        }
    }

    val completeEnergyShare: (Float) -> Unit = { prog ->
        val latest = currentState
        val prior = latest.energyShareCount
        CompanionHaptics.playMoment(context, currentStyle, TactileMoment.ENERGY_ACCEPTED, vibration, prog)
        val next = CompanionEngine.recordEnergyShare(latest, todayEpochDay)
        store.save(next); onStateChanged(next)
        if (prior < 3) shareFeedback = energySharedMessage(latest.archetype, isRu)
    }
    val handleHold: (Boolean, Float) -> Unit = { holding, prog ->
        if (holding) {
            if (!wasHolding) { wasHolding = true; holdCompletionFired = false; peakHoldProg = 0f; pulseStage = 0 }
            holdProgress = prog; if (prog > peakHoldProg) peakHoldProg = prog
            if (prog >= 0.96f && !holdCompletionFired) { holdCompletionFired = true; completeEnergyShare(prog) }
            else if (!holdCompletionFired) {
                val nextStage = when { prog >= 0.85f -> 3; prog >= 0.58f -> 2; prog >= 0.28f -> 1; else -> 0 }
                if (nextStage > pulseStage) { pulseStage = nextStage; CompanionHaptics.playMoment(context, currentStyle, TactileMoment.ENERGY_PULSE, vibration, prog) }
            }
        } else {
            if (!holdCompletionFired && peakHoldProg >= 0.52f) completeEnergyShare(peakHoldProg)
            holdProgress = 0f; peakHoldProg = 0f; pulseStage = 0; holdCompletionFired = false; wasHolding = false
        }
    }
    val handleGlide = { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.GLIDE_TICK, vibration) }
    val applyTurnAdvance: (CompanionConversationSession) -> Unit = { next ->
        session = next
        nodSeq++
        if (next.currentTurn.isTerminal && !episodePersisted) {
            episodePersisted = true
            val ep = CompanionConversationEngine.buildEpisodeToPersist(
                next, todayEpochDay, CompanionConversationEngine.lunarPhaseBucket(moon.nameIndex), dayYmd,
            )
            val res = store.recordConversationEpisode(
                state = currentState, episode = ep, mood = next.selectedMood ?: CompanionMoodChip.CLEAR_CALM,
                dayYmd = dayYmd, moon = moon, window = window, loadedCopyContext = loadedCopy,
                usedPromptIds = next.usedPromptIds, resolvedEpisodeId = next.recalledEpisode?.id,
            )
            onStateChanged(res.state)
            val moment = when {
                res.advancedToStage != null -> TactileMoment.RITUAL_MILESTONE
                res.wokeFromSleep -> TactileMoment.WAKE_FROM_SLEEP
                else -> TactileMoment.DIALOGUE_NOD
            }
            CompanionHaptics.playMoment(context, currentStyle, moment, vibration)
        } else {
            CompanionHaptics.playMoment(context, currentStyle, TactileMoment.DIALOGUE_NOD, vibration)
        }
    }
    val commitMatch: (MatchVerdict, MatchDetailAxis?) -> Unit = { verdict, axis ->
        val sel = baseSelection.copy(id = session.currentTurn.promptId, text = session.currentTurn.text)
        onStateChanged(store.recordMatchToSingleBus(currentState, verdict, axis, sel, window, loadedCopy, topicKey = session.selectedTopic?.key))
        pendingVerdict = null
        matchReply = bundle.matchResponses[verdict]
    }
    val onVerdict: (MatchVerdict) -> Unit = { verdict ->
        if (verdict == MatchVerdict.HIT) {
            CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_HIT, vibration)
            commitMatch(verdict, null)
        } else {
            CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
            pendingVerdict = verdict
        }
    }
    val onAxis: (MatchVerdict, MatchDetailAxis) -> Unit = { chosen, axis ->
        CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
        commitMatch(chosen, axis)
    }
    val recommended = if (session.currentTurn.isTerminal) session.currentTurn.recommendedAction else null
    val showTarot = loadedCopy.profile.perceptionMode != PerceptionMode.SCIENCE

    Box(modifier = modifier.fillMaxSize().systemBarsPadding().padding(14.dp), contentAlignment = Alignment.Center) {
        Surface(color = Color(0xE8211611), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.2.dp, Color(0xB8E6C282)), modifier = Modifier.fillMaxWidth().widthIn(max = 430.dp)) {
            when {
                !state.awakened -> CompanionAwakeningView(
                    state, loadedCopy.profile.perceptionMode, moon, dayYmd, todayEpochDay,
                    loadedCopy.biorhythm?.physicalPercent, loadedCopy.biorhythm?.emotionalPercent, loadedCopy.biorhythm?.intellectualPercent,
                    isRu, reducedMotion, skyCatches, quizCorrect, tilt.x, tilt.y, vibration,
                    onAwaken = { store.save(it); onStateChanged(it) }, onDismiss = onDismiss,
                )
                showAtlas -> ResonanceAtlasView(
                    state = state, todayEpochDay = todayEpochDay, isRu = isRu,
                    onSwitchArchetype = { nextArch ->
                        val next = CompanionEngine.switchArchetype(state, nextArch, todayEpochDay); store.save(next); onStateChanged(next)
                        CompanionHaptics.playMoment(context, if (nextArch == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS, TactileMoment.RITUAL_MILESTONE, vibration)
                    },
                    onBack = { showAtlas = false },
                    onClose = { showAtlas = false },
                )
                inSilence -> CompanionRoomSilenceView(state, moon, isSleeping, holdProgress, rippleSeq, nodSeq, tilt.x, tilt.y, reducedMotion, isRu, warmFill, { rippleSeq++ }, handleGlide, handleHold) { inSilence = false }
                else -> Column(Modifier.fillMaxWidth().myMoonBronzeModalGlow().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(bundle.archetypeLabels[state.archetype].orEmpty(), color = DarkLeatherTextPalette.sectionHeaderGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        RoomPillChip(if (isRu) "История" else "History", { showAtlas = true }, fixedHeight = 36.dp)
                        LunariumGoldCloseButton(onDismiss, if (isRu) "Закрыть" else "Close", fillColor = warmFill)
                    }
                    Box(Modifier.fillMaxWidth().height(182.dp)) {
                        CompanionVisualCanvas(
                            state.archetype == CompanionArchetype.FLOWER, state.stage, isSleeping, moon.illum.toFloat(), moon.phase.toFloat(),
                            moon.nameIndex == 4, moon.nameIndex == 0, holdProgress, rippleSeq, tilt.x, tilt.y, reducedMotion,
                            onTapRipple = {
                                rippleSeq++
                                if (isSleeping) {
                                    CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.WAKE_FROM_SLEEP, vibration)
                                    val woke = CompanionEngine.recordPassiveVisit(state, todayEpochDay, window == CompanionDayWindow.MIDNIGHT, moon.nameIndex == 4)
                                    store.save(woke); onStateChanged(woke)
                                } else CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
                            },
                            onGlideStep = handleGlide, onHoldChanged = handleHold, nodSeq = nodSeq,
                        )
                    }
                    val helperNote = shareFeedback ?: if (state.energyShareCount < 3) {
                        if (isRu) "Удерживайте палец 3–5 сек, чтобы поделиться теплом" else "Hold 3–5s to share warmth and breathe together"
                    } else null
                    if (helperNote != null) {
                        Text(
                            helperNote,
                            color = if (shareFeedback != null) DarkLeatherTextPalette.badgeText.copy(alpha = 0.92f) else DarkLeatherTextPalette.muted,
                            fontSize = 11.5.sp, lineHeight = 15.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                        )
                    } else Spacer(Modifier.height(4.dp))

                    CompanionRoomDialogueView(
                        session = session, bundle = bundle, isRu = isRu, reducedMotion = reducedMotion,
                        pendingVerdict = pendingVerdict, matchReply = matchReply,
                        onSelectOption = { opt -> applyTurnAdvance(CompanionConversationEngine.advanceWithOption(session, opt, currentState, loadedCopy.context, moon, isRu)) },
                        onSubmitFreeInput = { raw -> applyTurnAdvance(CompanionConversationEngine.advanceWithFreeInput(session, raw, currentState, loadedCopy.context, moon, isRu)) },
                        onSelectVerdict = onVerdict, onSelectAxis = onAxis,
                        onResetMatch = { matchReply = null; pendingVerdict = null },
                    )
                    Spacer(Modifier.height(10.dp))
                    BottomActionRow(
                        isRu = isRu, showTarot = showTarot, recommended = recommended,
                        onOpenBiorhythms = onOpenBiorhythms, onOpenTarot = onOpenTarot,
                        onOpenBreathing = onOpenBreathing, onEnterSilence = { inSilence = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomActionRow(
    isRu: Boolean, showTarot: Boolean, recommended: CompanionActionHint?,
    onOpenBiorhythms: () -> Unit, onOpenTarot: () -> Unit, onOpenBreathing: () -> Unit, onEnterSilence: () -> Unit,
) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    ActionRowChip(if (isRu) "Биоритмы" else "Biorhythms", onOpenBiorhythms, Modifier.weight(if (isRu) 1.18f else 1.28f), recommended == CompanionActionHint.BIORHYTHMS)
    if (showTarot) ActionRowChip(if (isRu) "Таро" else "Tarot", onOpenTarot, Modifier.weight(0.76f), recommended == CompanionActionHint.TAROT)
    ActionRowChip(if (isRu) "Дыхание" else "Breathing", onOpenBreathing, Modifier.weight(1.08f), recommended == CompanionActionHint.BREATHING)
    ActionRowChip(if (isRu) "В тишину" else "Stay quiet", onEnterSilence, Modifier.weight(1.14f), recommended == CompanionActionHint.SILENCE)
}

@Composable
private fun ActionRowChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val bg = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.24f) else DarkLeatherTextPalette.badgeBg
    val br = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.78f) else DarkLeatherTextPalette.innerBorder
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(999.dp)).background(bg).border(1.dp, br, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp, vertical = 7.dp),
    ) { Text(label, color = if (highlighted) DarkLeatherTextPalette.badgeText else DarkLeatherTextPalette.primary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, textAlign = TextAlign.Center) }
}

@Composable
private fun RoomPillChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false, fixedHeight: Dp? = null) {
    val bg = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.24f) else DarkLeatherTextPalette.badgeBg
    val br = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.72f) else DarkLeatherTextPalette.innerBorder
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.then(if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier).clip(RoundedCornerShape(999.dp)).background(bg).border(1.dp, br, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = if (fixedHeight != null) 0.dp else 7.dp),
    ) { Text(label, color = if (highlighted) DarkLeatherTextPalette.badgeText else DarkLeatherTextPalette.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) }
}

private fun energySharedMessage(archetype: CompanionArchetype, isRu: Boolean): String = when (archetype) {
    CompanionArchetype.FLOWER -> if (isRu) "Вы поделились теплом с Цветком — он запоминает ваш ритм и понемногу растёт рядом с вами."
    else "You shared warmth with the Flower — it remembers your rhythm and quietly grows beside you."
    CompanionArchetype.CRYSTAL -> if (isRu) "Вы поделились теплом с Кристаллом — он вбирает ваш ритм, крепнет и со временем станет точнее слышать вас."
    else "You shared warmth with the Crystal — it takes in your rhythm, steadies, and learns to hear you more clearly."
}

@Composable
private fun CompanionRoomSilenceView(
    state: CompanionState, moon: MoonInfo, isSleeping: Boolean, holdProgress: Float, rippleSeq: Int, nodSeq: Int,
    tiltX: Float, tiltY: Float, reducedMotion: Boolean, isRu: Boolean, warmFill: Color,
    onTap: () -> Unit, onGlide: () -> Unit, onHold: (Boolean, Float) -> Unit, onReturn: () -> Unit,
) = Box(Modifier.fillMaxWidth().height(420.dp).myMoonBronzeModalGlow().padding(14.dp)) {
    CompanionVisualCanvas(state.archetype == CompanionArchetype.FLOWER, state.stage, isSleeping, moon.illum.toFloat(), moon.phase.toFloat(), moon.nameIndex == 4, moon.nameIndex == 0, holdProgress, rippleSeq, tiltX, tiltY, reducedMotion, onTapRipple = onTap, onGlideStep = onGlide, onHoldChanged = onHold, nodSeq = nodSeq)
    LunariumGoldCloseButton(onReturn, if (isRu) "Вернуться" else "Back", Modifier.align(Alignment.TopEnd), fillColor = warmFill)
    RoomPillChip(if (isRu) "Вернуться" else "Return", onReturn, Modifier.align(Alignment.BottomCenter))
}

private fun CompanionHapticMoment.toTactileMoment(): TactileMoment = when (this) {
    CompanionHapticMoment.SILENT -> TactileMoment.SILENT; CompanionHapticMoment.EXACT_MATCH -> TactileMoment.EXACT_MATCH
    CompanionHapticMoment.WAKE_FROM_SLEEP -> TactileMoment.WAKE_FROM_SLEEP; CompanionHapticMoment.BREATH_HOLD -> TactileMoment.BREATH_INHALE_STEP
    CompanionHapticMoment.GLIDE_TICK -> TactileMoment.GLIDE_TICK; CompanionHapticMoment.MATCH_HIT -> TactileMoment.MATCH_HIT
    CompanionHapticMoment.MATCH_NEUTRAL -> TactileMoment.MATCH_NEUTRAL; CompanionHapticMoment.RITUAL_MILESTONE -> TactileMoment.RITUAL_MILESTONE
}
