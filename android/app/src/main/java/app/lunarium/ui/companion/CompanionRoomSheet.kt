package app.lunarium.ui.companion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.*
import app.lunarium.data.companion.CompanionWave8Store
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.companion.*
import app.lunarium.domain.companion.memory.*
import app.lunarium.domain.copy.*
import app.lunarium.ui.haptics.*
import app.lunarium.ui.sky.rememberSkyGyroTilt
import kotlinx.coroutines.delay
import kotlin.math.floor

/**
 * Private Companion sanctuary sheet using canonical warm espresso leather over the live sky.
 * Backed by [CompanionWave8Store] (4-layer SQLite memory + single-bus compatibility).
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun CompanionRoomSheet(
    state: CompanionState, loadedCopy: LoadedCopyContext, moon: MoonInfo, dayYmd: String, isRu: Boolean,
    reducedMotion: Boolean, skyCatches: Int, quizCorrect: Int, hasBirthMoon: Boolean,
    onStateChanged: (CompanionState) -> Unit, onOpenBiorhythms: () -> Unit, onOpenTarot: () -> Unit,
    onOpenBreathing: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier,
    onOpenMyMoon: () -> Unit = {}, onOpenSky: () -> Unit = {},
) {
    val context = LocalContext.current; val wave8Store = remember(context) { CompanionWave8Store(context) }
    val copyCoreStore = remember(context) { CopyCoreStore(context) }; val tilt = rememberSkyGyroTilt(reducedMotion)
    val vibration = loadedCopy.profile.breathingVibration; val todayEpochDay = loadedCopy.context.localEpochDay
    val todayEpochDayLong = todayEpochDay.toLong(); val lunarDay = floor(moon.age).toInt().coerceIn(0, 29) + 1
    val phaseIndex = ((moon.nameIndex % 8) + 8) % 8; val isFullMoon = moon.nameIndex == 4
    val window = remember(loadedCopy.window) { CompanionDayWindow.fromIntraday(loadedCopy.window) }
    val bundle = if (isRu) CompanionCopyPoolsRu.BUNDLE else CompanionCopyPoolsEn.BUNDLE; val langTag = if (isRu) "ru" else "en"
    val userName = loadedCopy.profile.name.takeIf { it.isNotBlank() }; val ctx = loadedCopy.context
    val forecastTense = ctx.criticalChannels.isNotEmpty() || ctx.polarity == EnergyPolarity.RESTORE ||
        ctx.physicalPct <= -20 || ctx.emotionalPct <= -20
    val isPeakWindow = ctx.polarity == EnergyPolarity.RISE ||
        (ctx.physicalPct >= 25 && ctx.emotionalPct >= 25) || ctx.intellectualPct >= 35
    val tactileStyle = if (state.archetype == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS
    val isSleeping = CompanionEngine.resonanceState(state, todayEpochDay) == CompanionResonanceState.LUNAR_SLEEP
    val currentState by rememberUpdatedState(state)
    val currentStyle by rememberUpdatedState(tactileStyle)

    val loadSnapshot: () -> Wave8RoomSnapshot = {
        wave8Store.loadRoomSnapshot(todayEpochDayLong, window, forecastTense, isFullMoon, isPeakWindow, userName = userName)
    }
    var roomSnapshot by remember(state.awakened, state.archetype, dayYmd, window, forecastTense, isFullMoon, isPeakWindow, userName) {
        mutableStateOf(loadSnapshot())
    }
    val refreshSnapshot: () -> Unit = { roomSnapshot = loadSnapshot() }

    var showAtlas by remember { mutableStateOf(false) }; var inSilence by remember { mutableStateOf(false) }
    var freeInputExpanded by remember { mutableStateOf(false) }
    var activeQuietFind by remember { mutableStateOf<SharedMilestone?>(null) }
    var rippleSeq by remember { mutableIntStateOf(0) }; var nodSeq by remember { mutableIntStateOf(0) }
    var holdProgress by remember { mutableFloatStateOf(0f) }; var peakHoldProg by remember { mutableFloatStateOf(0f) }
    var pulseStage by remember { mutableIntStateOf(0) }; var holdCompletionFired by remember { mutableStateOf(false) }
    var wasHolding by remember { mutableStateOf(false) }; var shareFeedback by remember { mutableStateOf<String?>(null) }
    var pendingGratitudeOnRelease by remember { mutableStateOf(false) }; var fireGratitudeAfterLift by remember { mutableStateOf(false) }
    LaunchedEffect(fireGratitudeAfterLift) {
        if (fireGratitudeAfterLift) { delay(80L); nodSeq += 1; CompanionHaptics.playMoment(context, currentStyle, TactileMoment.DIALOGUE_NOD, vibration); fireGratitudeAfterLift = false }
    }

    val mirrorWord = remember(context, dayYmd, isRu) {
        val notes = runCatching { LunarJournalStore.load(context).take(8).map { it.note } }.getOrDefault(emptyList())
        ExtractiveWordMirror.extractTopMirrors(notes, maxCount = 1, minOccurrences = 2, isRu = isRu).firstOrNull()?.raw
    }
    val baseSelection = remember(state.awakened, state.archetype, dayYmd, window, isRu, mirrorWord) {
        CompanionDialogueEngine.selectDialogue(state, ctx, moon, window, isRu, mirrorWord, isSleeping, null)
    }
    var wave8Session by remember(state.awakened, state.archetype, dayYmd, window, isRu) {
        mutableStateOf(wave8Store.startConversation(loadedCopy, moon, window, isRu, yesterdayMirrorWord = mirrorWord, wakingFromSleep = isSleeping, baseSelection = baseSelection))
    }
    val session = wave8Session.baseSession
    var episodePersisted by remember(session.sessionId) { mutableStateOf(false) }
    var pendingVerdict by remember(session.sessionId) { mutableStateOf<MatchVerdict?>(null) }
    var matchReply by remember(session.sessionId) { mutableStateOf<String?>(null) }
    val saveWarmthLabel = remember(langTag) { CompanionBeatComposer.familiesFor(langTag).quietFinaleLabels[QuietFinaleKind.SAVE_WARMTH] }

    LaunchedEffect(state.awakened, session.sessionId) {
        val openPromptId = session.currentTurn.promptId
        if (state.awakened && (state.lastDialogueDay != todayEpochDay || state.lastDialogueWindowKey != window.key || state.lastDialogueId != openPromptId)) {
            val openingSel = baseSelection.copy(id = openPromptId, text = session.currentTurn.text)
            val next = CompanionEngine.recordDialogueShown(state, openingSel, todayEpochDay, window)
            wave8Store.saveCoreState(next); onStateChanged(next); refreshSnapshot()
            baseSelection.hapticMoment.toTactileMoment().takeIf { it != TactileMoment.SILENT }?.let {
                CompanionHaptics.playMoment(context, tactileStyle, it, vibration)
            }
        }
    }

    val completeEnergyShare: (Float, Boolean) -> Unit = { prog, deferGratitude ->
        val latest = currentState
        CompanionHaptics.playMoment(context, currentStyle, TactileMoment.ENERGY_ACCEPTED, vibration, prog)
        val next = wave8Store.recordWarmthAfterglow(todayEpochDayLong, dayYmd, lunarDay, phaseIndex, window, isFullMoon, isRu)
        onStateChanged(next); refreshSnapshot()
        if (deferGratitude) pendingGratitudeOnRelease = true else nodSeq += 1
        if (latest.energyShareCount < 3 || shareFeedback == null) shareFeedback = energySharedMessage(latest.archetype, isRu)
    }
    val handleHold: (Boolean, Float) -> Unit = { holding, prog ->
        if (holding) {
            if (!wasHolding) { wasHolding = true; holdCompletionFired = false; peakHoldProg = 0f; pulseStage = 0 }
            holdProgress = prog; if (prog > peakHoldProg) peakHoldProg = prog
            if (prog >= 0.96f && !holdCompletionFired) { holdCompletionFired = true; completeEnergyShare(prog, true) }
            else if (!holdCompletionFired) {
                val nextStage = when { prog >= 0.85f -> 3; prog >= 0.58f -> 2; prog >= 0.28f -> 1; else -> 0 }
                if (nextStage > pulseStage) { pulseStage = nextStage; CompanionHaptics.playMoment(context, currentStyle, TactileMoment.ENERGY_PULSE, vibration, prog) }
            }
        } else {
            if (!holdCompletionFired && peakHoldProg >= 0.52f) completeEnergyShare(peakHoldProg, true)
            if (pendingGratitudeOnRelease) { pendingGratitudeOnRelease = false; fireGratitudeAfterLift = true }
            holdProgress = 0f; peakHoldProg = 0f; pulseStage = 0; holdCompletionFired = false; wasHolding = false
        }
    }
    val handleGlide = { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.GLIDE_TICK, vibration) }
    val applyTurnAdvance: (Wave8SessionState) -> Unit = { next ->
        wave8Session = next; nodSeq++
        if (next.baseSession.currentTurn.isTerminal && !episodePersisted) {
            episodePersisted = true
            val res = wave8Store.recordConversationEpisode(next, dayYmd, moon, window, loadedCopy, isRu)
            onStateChanged(res.state); refreshSnapshot()
            val moment = when { res.advancedToStage != null -> TactileMoment.RITUAL_MILESTONE; res.wokeFromSleep -> TactileMoment.WAKE_FROM_SLEEP; else -> TactileMoment.DIALOGUE_NOD }
            CompanionHaptics.playMoment(context, currentStyle, moment, vibration)
        } else CompanionHaptics.playMoment(context, currentStyle, TactileMoment.DIALOGUE_NOD, vibration)
    }
    val commitMatch: (MatchVerdict, MatchDetailAxis?) -> Unit = { verdict, axis ->
        val sel = baseSelection.copy(id = session.currentTurn.promptId, text = session.currentTurn.text)
        onStateChanged(wave8Store.recordMatchToSingleBus(verdict, axis, sel, window, loadedCopy, topicKey = session.selectedTopic?.key))
        refreshSnapshot(); pendingVerdict = null; matchReply = bundle.matchResponses[verdict]
    }
    val onQuietFindTap: () -> Unit = {
        if (activeQuietFind != null) activeQuietFind = null else {
            val targetId = roomSnapshot.microState.unreadQuietFindId
            val find = roomSnapshot.quietFinds.firstOrNull { it.milestoneId == targetId && !it.acknowledged }
                ?: roomSnapshot.quietFinds.firstOrNull { !it.acknowledged }
            if (find != null) activeQuietFind = find
        }
    }
    val handleQuietFindFeedback: (SharedMilestone, Boolean) -> Unit = { find, resonates ->
        wave8Store.recordQuietFindFeedback(find.milestoneId, resonates, todayEpochDayLong)
        val triggers = buildSet {
            add(CycleTrigger.SKY_PHASE)
            if (find.topicKey == CompanionQuietFindsEngine.TRIGGER_WARM_VISITS || find.topicKey == CompanionQuietFindsEngine.TRIGGER_RESOLVED_ARC) add(CycleTrigger.EMOTIONAL)
            if (ctx.criticalChannels.isNotEmpty()) addAll(ctx.criticalChannels)
        }
        copyCoreStore.recordVerdictFeedback(todayEpochDay, if (resonates) VerdictFeedback.RESONATES else VerdictFeedback.NOT_ME, triggers)
        activeQuietFind = null; refreshSnapshot()
    }
    val allowMystic = LensManifest.forMode(loadedCopy.profile.perceptionMode).allowArcanaBridge
    val bridgeSuggestion = remember(todayEpochDayLong, state.activeDays.size, forecastTense, isFullMoon, allowMystic, isRu) {
        CompanionAskEngine.pickContextualBridge(todayEpochDayLong, state.activeDays.size, forecastTense, isFullMoon, allowMystic, isRu)
    }

    val auraMood = resolveCompanionAuraMood(session.selectedMood, wave8Session.activeTopic ?: session.selectedTopic, forecastTense, isFullMoon, isPeakWindow, window, isSleeping)
    Box(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        val sheetShape = RoundedCornerShape(24.dp)
        Surface(color = if (state.awakened && !showAtlas) Color.Transparent else CompanionSurfaceTokens.SheetFill, shape = sheetShape, border = BorderStroke(CompanionSurfaceTokens.SheetBorderWidth, CompanionSurfaceTokens.SheetBorder), modifier = Modifier.fillMaxSize().widthIn(max = 460.dp).clip(sheetShape)) {
            when {
                !state.awakened -> CompanionAwakeningView(
                    state, loadedCopy.profile.perceptionMode, moon, dayYmd, todayEpochDay,
                    loadedCopy.biorhythm?.physicalPercent, loadedCopy.biorhythm?.emotionalPercent, loadedCopy.biorhythm?.intellectualPercent,
                    isRu, reducedMotion, skyCatches, quizCorrect, tilt.x, tilt.y, vibration,
                    onAwaken = { wave8Store.saveCoreState(it); onStateChanged(it); refreshSnapshot() }, onDismiss = onDismiss, userName = loadedCopy.profile.name,
                )
                showAtlas -> ResonanceAtlasView(
                    state = state, todayEpochDay = todayEpochDay, isRu = isRu,
                    onSwitchArchetype = { nextArch ->
                        val next = CompanionEngine.switchArchetype(state, nextArch, todayEpochDay)
                        wave8Store.saveCoreState(next); onStateChanged(next); refreshSnapshot()
                        CompanionHaptics.playMoment(context, if (nextArch == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS, TactileMoment.RITUAL_MILESTONE, vibration)
                    },
                    onBack = { showAtlas = false }, onClose = onDismiss, wave8Snapshot = roomSnapshot,
                    onConfirmTrait = { wave8Store.confirmTrait(it, todayEpochDayLong); refreshSnapshot() },
                    onHideTrait = { wave8Store.hideTrait(it, todayEpochDayLong, permanent = true); refreshSnapshot() },
                    onResetTrait = { wave8Store.resetTrait(it); refreshSnapshot() },
                    onResetAllTraits = { wave8Store.resetAllTraits(); refreshSnapshot() },
                    onAcknowledgeQuietFind = { id -> wave8Store.acknowledgeQuietFind(id); if (activeQuietFind?.milestoneId == id) activeQuietFind = null; refreshSnapshot() },
                    onChangeTraitValue = { key, value -> wave8Store.overrideTraitValue(key, value, todayEpochDayLong); refreshSnapshot() },
                    allowMystic = allowMystic,
                    onOpenDiscovery = { target ->
                        showAtlas = false
                        when (target) {
                            CompanionBridgeTarget.MY_MOON -> onOpenMyMoon(); CompanionBridgeTarget.SKY -> onOpenSky()
                            CompanionBridgeTarget.BIORHYTHMS -> onOpenBiorhythms(); CompanionBridgeTarget.TAROT -> onOpenTarot()
                        }
                    },
                )
                inSilence -> CompanionRoomSilenceView(
                    state, roomSnapshot, moon, isSleeping, holdProgress, rippleSeq, nodSeq, tilt.x, tilt.y, reducedMotion, isRu,
                    forecastTense, isFullMoon, allowMystic, session.sessionId, activeQuietFind, onQuietFindTap,
                    handleQuietFindFeedback, { rippleSeq++ }, handleGlide, handleHold, { inSilence = false },
                    epochDay = todayEpochDayLong, auraMood = auraMood, tactileStyle = tactileStyle, vibration = vibration,
                )
                else -> BoxWithConstraints(Modifier.fillMaxSize().companionLeatherModalGlow()) {
                    val minH = maxHeight
                    val heroHeight = when { maxHeight < 560.dp -> 200.dp; maxHeight < 620.dp -> 212.dp; maxHeight < 690.dp -> 248.dp; else -> 278.dp }
                    val bottomCushion = if (freeInputExpanded) 12.dp else 4.dp
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Column(Modifier.fillMaxWidth().heightIn(min = minH).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SilenceToggleCornerButton(isRu = isRu, onClick = { inSilence = true }, tactileStyle = tactileStyle, vibration = vibration)
                                    if (roomSnapshot.microState.hasUnreadQuietFind) {
                                        QuietFindBeaconPill(isRu, state.archetype == CompanionArchetype.FLOWER, reducedMotion, onQuietFindTap, fixedHeight = 36.dp, vibration = vibration)
                                        Spacer(Modifier.weight(1f))
                                    } else {
                                        Text(bundle.archetypeLabels[state.archetype].orEmpty(), color = CompanionSurfaceTokens.SoftGoldAccent, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 2.dp))
                                    }
                                    RoomPillChip(CompanionTraitsCopy.memoryButtonLabel(isRu), { showAtlas = true }, fixedHeight = 36.dp, tactileStyle = tactileStyle, vibration = vibration)
                                    RoomCircleIconButton(if (isRu) "Закрыть" else "Close", onDismiss, glyph = "✕", tactileStyle = tactileStyle, vibration = vibration)
                                }
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.fillMaxWidth().height(heroHeight)) {
                                    CompanionVisualCanvas(
                                        state.archetype == CompanionArchetype.FLOWER, state.stage, isSleeping, moon.illum.toFloat(), moon.phase.toFloat(),
                                        isFullMoon, moon.nameIndex == 0, holdProgress, rippleSeq, tilt.x, tilt.y, reducedMotion,
                                        onTapRipple = {
                                            rippleSeq++
                                            if (isSleeping) {
                                                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.WAKE_FROM_SLEEP, vibration)
                                                val woke = CompanionEngine.recordPassiveVisit(state, todayEpochDay, window == CompanionDayWindow.MIDNIGHT, isFullMoon)
                                                wave8Store.saveCoreState(woke); onStateChanged(woke); refreshSnapshot()
                                            } else CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.GLIDE_TICK, vibration)
                                        },
                                        onGlideTick = handleGlide, onHoldChanged = handleHold, nodSeq = nodSeq,
                                        microState = roomSnapshot.microState, onQuietFindTap = null, isRu = isRu,
                                        showInlineQuietFindPill = false, auraMood = auraMood,
                                    )
                                }
                                RoomHeroHelperNote(shareFeedback, state.energyShareCount, isRu)
                            }
                            AnimatedContent(
                                targetState = activeQuietFind,
                                transitionSpec = { val d = if (reducedMotion) 0 else 200; fadeIn(tween(d)) togetherWith fadeOut(tween(d / 2)) },
                                label = "roomBottomDock",
                                modifier = Modifier.fillMaxWidth().padding(bottom = bottomCushion),
                            ) { find ->
                                if (find != null) {
                                    CompanionQuietFindCard(find, isRu, { handleQuietFindFeedback(find, true) }, onFeedback = { handleQuietFindFeedback(find, it) }, moonPhase = moon.phase, moonIllum = moon.illum, tactileStyle = tactileStyle, vibration = vibration)
                                } else CompanionRoomDialogueView(
                                    session = session, bundle = bundle, isRu = isRu, reducedMotion = reducedMotion,
                                    pendingVerdict = pendingVerdict, matchReply = matchReply,
                                    onSelectOption = { opt -> applyTurnAdvance(wave8Store.advanceWithOption(wave8Session, opt, loadedCopy, moon, isRu, mirrorWord)) },
                                    onSubmitFreeInput = { raw -> applyTurnAdvance(wave8Store.advanceWithFreeInput(wave8Session, raw, loadedCopy, moon, isRu)) },
                                    onSelectVerdict = { v ->
                                        if (v == MatchVerdict.HIT) { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_HIT, vibration); commitMatch(v, null) }
                                        else { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); pendingVerdict = v }
                                    },
                                    onSelectAxis = { chosen, axis -> CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); commitMatch(chosen, axis) },
                                    onResetMatch = { matchReply = null; pendingVerdict = null }, wave8Session = wave8Session,
                                    onHypothesisFeedback = { verdict ->
                                        CompanionHaptics.playMoment(context, currentStyle, if (verdict == MatchVerdict.HIT) TactileMoment.MATCH_HIT else TactileMoment.MATCH_NEUTRAL, vibration)
                                        wave8Session = wave8Store.recordHypothesisFeedback(wave8Session, verdict, todayEpochDayLong); refreshSnapshot()
                                    },
                                    onQuietFinaleAction = { action ->
                                        when {
                                            action.action == CompanionActionHint.BREATHING -> onOpenBreathing()
                                            action.action == CompanionActionHint.SILENCE && action.label == saveWarmthLabel -> completeEnergyShare(1f, false)
                                            else -> inSilence = true
                                        }
                                    },
                                    askSnapshot = roomSnapshot, forecastTense = forecastTense, isFullMoon = isFullMoon, allowMystic = allowMystic, bridgeSuggestion = bridgeSuggestion,
                                    onOpenBridge = { when (it) {
                                        CompanionBridgeTarget.MY_MOON -> onOpenMyMoon(); CompanionBridgeTarget.SKY -> onOpenSky()
                                        CompanionBridgeTarget.BIORHYTHMS -> onOpenBiorhythms(); CompanionBridgeTarget.TAROT -> onOpenTarot()
                                    } },
                                    onQuietExit = onDismiss, onFreeInputExpandedChanged = { freeInputExpanded = it }, epochDay = todayEpochDayLong, tactileStyle = tactileStyle, vibration = vibration,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
