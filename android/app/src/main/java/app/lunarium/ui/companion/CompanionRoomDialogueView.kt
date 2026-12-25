package app.lunarium.ui.companion

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.companion.*
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle
import kotlinx.coroutines.delay

private const val MAX_FREE_INPUT_CHARS = 120

/**
 * Chamber 1–2-turn conversation surface over canonical warm espresso leather.
 * Transitions smoothly between turns on one screen without growing into a chat log.
 */
@Composable
fun CompanionRoomDialogueView(
    session: CompanionConversationSession, bundle: CompanionCopyBundle, isRu: Boolean, reducedMotion: Boolean,
    pendingVerdict: MatchVerdict?, matchReply: String?,
    onSelectOption: (CompanionReplyOption) -> Unit, onSubmitFreeInput: (String) -> Unit,
    onSelectVerdict: (MatchVerdict) -> Unit, onSelectAxis: (MatchVerdict, MatchDetailAxis) -> Unit,
    onResetMatch: () -> Unit, modifier: Modifier = Modifier,
    wave8Session: Wave8SessionState? = null,
    onHypothesisFeedback: (MatchVerdict) -> Unit = {},
    onQuietFinaleAction: (CompanionQuietFinaleAction) -> Unit = {},
    askSnapshot: Wave8RoomSnapshot? = null,
    forecastTense: Boolean = false,
    isFullMoon: Boolean = false,
    allowMystic: Boolean = false,
    bridgeSuggestion: CompanionBridgeSuggestion? = null,
    onOpenBridge: (CompanionBridgeTarget) -> Unit = {},
    onQuietExit: (() -> Unit)? = null,
    onFreeInputExpandedChanged: (Boolean) -> Unit = {},
    epochDay: Long = askSnapshot?.coreState?.lastContactEpochDay?.coerceAtLeast(0)?.toLong() ?: 0L,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val turn = session.currentTurn
    var freeInputOpen by remember(turn.turnIndex, turn.promptId) { mutableStateOf(false) }
    var draftText by remember(turn.turnIndex, turn.promptId) { mutableStateOf("") }
    LaunchedEffect(freeInputOpen) { onFreeInputExpandedChanged(freeInputOpen) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            color = CompanionSurfaceTokens.CardFill, shape = RoundedCornerShape(16.dp),
            border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = Triple(turn.turnIndex, turn.promptId, turn.text),
                transitionSpec = {
                    val dur = if (reducedMotion) 0 else 220
                    if (dur == 0) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { it / 7 }) togetherWith
                        (fadeOut(tween(dur / 2)) + slideOutVertically(tween(dur / 2)) { -it / 10 })
                },
                label = "companionTurn",
            ) { (_, _, text) ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp)) {
                    if (session.timeLabel.isNotBlank()) {
                        Text(session.timeLabel, color = CompanionSurfaceTokens.SoftGoldAccent.copy(alpha = 0.90f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 2.dp))
                    }
                    if (turn.turnIndex > 0 && session.userHistory.isNotEmpty()) {
                        val lastReply = session.userHistory.last()
                        Text(if (isRu) "Вы: $lastReply" else "You: $lastReply", color = CompanionSurfaceTokens.TextMuted, fontSize = 11.5.sp, lineHeight = 14.5.sp, maxLines = 2, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Text(text, color = CompanionSurfaceTokens.TextPrimary, fontSize = 13.5.sp, lineHeight = 18.sp)
                }
            }
        }

        if (!turn.isTerminal) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                turn.options.forEach { option ->
                    DialogueReplyPill(option) { freeInputOpen = false; draftText = ""; onSelectOption(option) }
                }
            }
            if (turn.allowFreeInput) {
                FreeInputSection(
                    expanded = freeInputOpen, draft = draftText, isRu = isRu,
                    onToggle = { freeInputOpen = !freeInputOpen },
                    onDraftChange = { draftText = it.take(MAX_FREE_INPUT_CHARS) },
                    onSend = {
                        val cleaned = draftText.trim()
                        if (cleaned.isNotEmpty()) { freeInputOpen = false; draftText = ""; onSubmitFreeInput(cleaned) }
                    },
                    tactileStyle = tactileStyle, vibration = vibration,
                )
            }
        } else {
            if (wave8Session != null) {
                if (wave8Session.showHypothesisCheck && !wave8Session.hypothesisResolved) {
                    val labels = wave8Session.hypothesisLabels ?: CompanionBeatComposer.hypothesisLabelsFor(if (isRu) "ru" else "en")
                    Wave8HypothesisBar(labels, onHypothesisFeedback)
                }
                val finale = wave8Session.quietFinaleAction
                val finaleLabel = wave8Session.quietFinaleLabel?.takeIf { it.isNotBlank() } ?: finale?.label
                if (finale != null && finaleLabel != null) QuietFinalePill(finaleLabel, tactileStyle, vibration) { onQuietFinaleAction(finale) }
            } else if (turn.showMatchBar) {
                InlineMatchBar(bundle, isRu, pendingVerdict, matchReply, onSelectVerdict, onSelectAxis, onResetMatch, tactileStyle, vibration)
            }
            if (askSnapshot != null) {
                CompanionAskSection(askSnapshot, forecastTense, isFullMoon, allowMystic, isRu, reducedMotion, resetKey = session.sessionId, epochDay = epochDay, tactileStyle = tactileStyle, vibration = vibration)
            }
            if (bridgeSuggestion != null) CompanionBridgeChip(bridgeSuggestion, { onOpenBridge(bridgeSuggestion.target) }, tactileStyle = tactileStyle, vibration = vibration)
            if (onQuietExit != null) CompanionQuietExitButton(CompanionAskEngine.quietExitLabel(isRu), onQuietExit, tactileStyle = tactileStyle, vibration = vibration)
        }
    }
}

@Composable
private fun DialogueReplyPill(option: CompanionReplyOption, onClick: () -> Unit) {
    Surface(
        color = CompanionSurfaceTokens.ControlFill, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder),
        modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { onClick() },
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)) {
            Text(option.label, color = CompanionSurfaceTokens.TextPrimary, fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FreeInputSection(
    expanded: Boolean, draft: String, isRu: Boolean, onToggle: () -> Unit, onDraftChange: (String) -> Unit, onSend: () -> Unit,
    tactileStyle: TactileStyle, vibration: BreathingVibrationLevel,
) {
    val bringIntoView = remember { BringIntoViewRequester() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) { withFrameNanos { }; runCatching { focusRequester.requestFocus() }; keyboardController?.show(); delay(180L); bringIntoView.bringIntoView() }
    }
    LaunchedEffect(isFocused) { if (isFocused) { delay(180L); bringIntoView.bringIntoView() } }
    if (!expanded) {
        Surface(
            color = CompanionSurfaceTokens.ControlFill, shape = RoundedCornerShape(14.dp),
            border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder),
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) {
                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onToggle()
            },
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)) {
                Text(if (isRu) "Написать своими словами" else "Write in your own words", color = CompanionSurfaceTokens.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        return
    }
    val sendEnabled = draft.isNotBlank()
    Column(modifier = Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(RoundedCornerShape(14.dp))
                .background(CompanionSurfaceTokens.InsetFill).border(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ActiveGoldBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (draft.isEmpty()) Text(if (isRu) "Пара слов о том, как вы сейчас" else "A few words on how you are", color = CompanionSurfaceTokens.TextMuted.copy(alpha = 0.85f), fontSize = 12.5.sp, maxLines = 1)
            BasicTextField(
                value = draft, onValueChange = onDraftChange, singleLine = true,
                textStyle = TextStyle(color = CompanionSurfaceTokens.TextPrimary, fontSize = 12.5.sp, lineHeight = 16.sp),
                cursorBrush = SolidColor(CompanionSurfaceTokens.SoftGoldAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged { isFocused = it.isFocused },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionRoundedButton(if (isRu) "Отмена" else "Cancel", false, true, { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onToggle() }, Modifier.weight(1f))
            ActionRoundedButton(if (isRu) "Отправить" else "Send", sendEnabled, sendEnabled, onSend, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ActionRoundedButton(label: String, highlighted: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = if (highlighted) CompanionSurfaceTokens.ActiveGoldFill else CompanionSurfaceTokens.ControlFill.copy(alpha = if (enabled) 1f else 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, if (highlighted) CompanionSurfaceTokens.ActiveGoldBorder else CompanionSurfaceTokens.ControlBorder),
        modifier = modifier.heightIn(min = 38.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, role = Role.Button) { onClick() },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, color = when { highlighted -> CompanionSurfaceTokens.BadgeText; enabled -> CompanionSurfaceTokens.TextPrimary; else -> CompanionSurfaceTokens.TextMuted })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineMatchBar(
    bundle: CompanionCopyBundle, isRu: Boolean, pendingVerdict: MatchVerdict?, matchReply: String?,
    onSelectVerdict: (MatchVerdict) -> Unit, onSelectAxis: (MatchVerdict, MatchDetailAxis) -> Unit, onReset: () -> Unit,
    tactileStyle: TactileStyle, vibration: BreathingVibrationLevel,
) = Surface(
    color = CompanionSurfaceTokens.CardFill, shape = RoundedCornerShape(14.dp),
    border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder), modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (matchReply != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(matchReply, color = CompanionSurfaceTokens.TextMuted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
                DialogueMiniChip(if (isRu) "Изменить" else "Change", { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onReset() })
            }
        } else {
            Text(if (isRu) "Откликнулось ли сегодня?" else "Did this ring true today?", color = CompanionSurfaceTokens.GoldText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MatchVerdict.entries.forEach { v -> DialogueMiniChip(verdictLabel(v, isRu), { onSelectVerdict(v) }, highlighted = pendingVerdict == v) }
            }
            pendingVerdict?.let { chosen ->
                Text(if (isRu) "Что именно не совпало?" else "What felt off?", color = CompanionSurfaceTokens.TextSecondary, fontSize = 11.5.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MatchDetailAxis.entries.forEach { a -> DialogueMiniChip(bundle.matchAxisLabels[a].orEmpty(), { onSelectAxis(chosen, a) }) }
                }
            }
        }
    }
}

@Composable
private fun DialogueMiniChip(label: String, onClick: () -> Unit, highlighted: Boolean = false) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (highlighted) CompanionSurfaceTokens.ActiveGoldFill else CompanionSurfaceTokens.ControlFill)
            .border(CompanionSurfaceTokens.ControlBorderWidth, if (highlighted) CompanionSurfaceTokens.ActiveGoldBorder else CompanionSurfaceTokens.ControlBorder, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button) { onClick() }.padding(horizontal = 11.dp, vertical = 6.dp),
    ) { Text(label, color = if (highlighted) CompanionSurfaceTokens.BadgeText else CompanionSurfaceTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) }
}

private fun verdictLabel(v: MatchVerdict, isRu: Boolean): String = when (v) {
    MatchVerdict.HIT -> if (isRu) "Точно" else "Spot on"
    MatchVerdict.PARTIAL -> if (isRu) "Отчасти" else "Partly"
    MatchVerdict.MISS -> if (isRu) "Мимо" else "Missed"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Wave8HypothesisBar(labels: HypothesisPromptLabels, onFeedback: (MatchVerdict) -> Unit) = Surface(
    color = CompanionSurfaceTokens.CardFill, shape = RoundedCornerShape(14.dp),
    border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder), modifier = Modifier.fillMaxWidth(),
) {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(labels.prompt, color = CompanionSurfaceTokens.GoldText, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.CenterVertically))
        Box(Modifier.align(Alignment.CenterVertically)) { DialogueMiniChip(labels.confirmLabel, { onFeedback(MatchVerdict.HIT) }, highlighted = true) }
        Box(Modifier.align(Alignment.CenterVertically)) { DialogueMiniChip(labels.rejectLabel, { onFeedback(MatchVerdict.MISS) }) }
    }
}

@Composable
private fun QuietFinalePill(label: String, tactileStyle: TactileStyle, vibration: BreathingVibrationLevel, onClick: () -> Unit) {
    val context = LocalContext.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = CompanionSurfaceTokens.ActiveGoldFill, shape = RoundedCornerShape(999.dp),
            border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ActiveGoldBorder),
            modifier = Modifier.heightIn(min = 38.dp).clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick() },
        ) { Text(label, color = CompanionSurfaceTokens.BadgeText, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)) }
    }
}
