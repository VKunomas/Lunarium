package app.lunarium.ui.companion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.companion.CompanionCopyBundle
import app.lunarium.domain.companion.CompanionConversationSession
import app.lunarium.domain.companion.CompanionReplyOption
import app.lunarium.domain.companion.MatchDetailAxis
import app.lunarium.domain.companion.MatchVerdict
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LunariumColors

private const val MAX_FREE_INPUT_CHARS = 120

/**
 * Chamber 2–3-turn conversation surface over smoked-bronze glass.
 * Transitions smoothly between turns on one screen without growing into a chat log.
 */
@Composable
fun CompanionRoomDialogueView(
    session: CompanionConversationSession, bundle: CompanionCopyBundle, isRu: Boolean, reducedMotion: Boolean,
    pendingVerdict: MatchVerdict?, matchReply: String?,
    onSelectOption: (CompanionReplyOption) -> Unit, onSubmitFreeInput: (String) -> Unit,
    onSelectVerdict: (MatchVerdict) -> Unit, onSelectAxis: (MatchVerdict, MatchDetailAxis) -> Unit,
    onResetMatch: () -> Unit, modifier: Modifier = Modifier,
) {
    val turn = session.currentTurn
    val microHeader = remember(session.timeLabel, session.phaseLabel) {
        if (session.phaseLabel.isBlank()) session.timeLabel else "${session.timeLabel} · ${session.phaseLabel}"
    }
    var freeInputOpen by remember(turn.turnIndex, turn.promptId) { mutableStateOf(false) }
    var draftText by remember(turn.turnIndex, turn.promptId) { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(
            color = DarkLeatherTextPalette.insetSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder),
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
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp)) {
                    Text(
                        microHeader, color = DarkLeatherTextPalette.sectionHeaderGold.copy(alpha = 0.88f),
                        fontSize = 11.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 3.dp),
                    )
                    if (turn.turnIndex > 0 && session.userHistory.isNotEmpty()) {
                        val lastReply = session.userHistory.last()
                        Text(
                            if (isRu) "Вы: $lastReply" else "You: $lastReply",
                            color = DarkLeatherTextPalette.muted, fontSize = 11.5.sp, lineHeight = 15.sp,
                            maxLines = 2, modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(text, color = DarkLeatherTextPalette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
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
                )
            }
        } else if (turn.showMatchBar) {
            InlineMatchBar(bundle, isRu, pendingVerdict, matchReply, onSelectVerdict, onSelectAxis, onResetMatch)
        }
    }
}

@Composable
private fun DialogueReplyPill(option: CompanionReplyOption, onClick: () -> Unit) {
    val quiet = option.closesImmediately
    Surface(
        color = if (quiet) DarkLeatherTextPalette.insetSurface.copy(alpha = 0.58f) else DarkLeatherTextPalette.badgeBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder.copy(alpha = if (quiet) 0.65f else 1f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)) {
            Text(
                option.label,
                color = if (quiet) DarkLeatherTextPalette.secondary else DarkLeatherTextPalette.primary,
                fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = if (quiet) FontWeight.Normal else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun FreeInputSection(
    expanded: Boolean, draft: String, isRu: Boolean,
    onToggle: () -> Unit, onDraftChange: (String) -> Unit, onSend: () -> Unit,
) {
    if (!expanded) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                if (isRu) "Своими словами" else "In your own words",
                color = DarkLeatherTextPalette.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        return
    }
    val sendEnabled = draft.isNotBlank()
    val sendCd = if (isRu) "Отправить" else "Send"
    val closeCd = if (isRu) "Скрыть поле" else "Close input"
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(DarkLeatherTextPalette.insetSurface)
            .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.weight(1f).heightIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
            if (draft.isEmpty()) {
                Text(
                    if (isRu) "Пара слов о том, как вы сейчас" else "A few words on how you are",
                    color = DarkLeatherTextPalette.muted.copy(alpha = 0.78f), fontSize = 12.5.sp, maxLines = 1,
                )
            }
            BasicTextField(
                value = draft, onValueChange = onDraftChange, singleLine = true,
                textStyle = TextStyle(color = DarkLeatherTextPalette.primary, fontSize = 12.5.sp, lineHeight = 16.sp),
                cursorBrush = SolidColor(LunariumColors.AccentGold),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onToggle).semantics { contentDescription = closeCd },
        ) { Text("×", color = DarkLeatherTextPalette.muted, fontSize = 15.sp, textAlign = TextAlign.Center) }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(999.dp))
                .background(if (sendEnabled) LunariumColors.AccentGold.copy(alpha = 0.24f) else DarkLeatherTextPalette.badgeBg.copy(alpha = 0.5f))
                .border(1.dp, if (sendEnabled) LunariumColors.AccentGold.copy(alpha = 0.70f) else DarkLeatherTextPalette.innerBorder, RoundedCornerShape(999.dp))
                .clickable(enabled = sendEnabled, role = Role.Button, onClick = onSend).semantics { contentDescription = sendCd },
        ) {
            Text("→", color = if (sendEnabled) DarkLeatherTextPalette.badgeText else DarkLeatherTextPalette.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineMatchBar(
    bundle: CompanionCopyBundle, isRu: Boolean, pendingVerdict: MatchVerdict?, matchReply: String?,
    onSelectVerdict: (MatchVerdict) -> Unit, onSelectAxis: (MatchVerdict, MatchDetailAxis) -> Unit, onReset: () -> Unit,
) {
    Surface(
        color = DarkLeatherTextPalette.insetSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DarkLeatherTextPalette.innerBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (matchReply != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(matchReply, color = DarkLeatherTextPalette.muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
                    DialogueMiniChip(if (isRu) "Изменить" else "Change", onReset)
                }
            } else {
                Text(
                    if (isRu) "Откликнулось ли сегодня?" else "Did this ring true today?",
                    color = DarkLeatherTextPalette.sectionHeaderGold, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    MatchVerdict.entries.forEach { v ->
                        DialogueMiniChip(verdictLabel(v, isRu), { onSelectVerdict(v) }, highlighted = pendingVerdict == v)
                    }
                }
                pendingVerdict?.let { chosen ->
                    Text(if (isRu) "Что именно не совпало?" else "What felt off?", color = DarkLeatherTextPalette.secondary, fontSize = 11.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MatchDetailAxis.entries.forEach { a -> DialogueMiniChip(bundle.matchAxisLabels[a].orEmpty(), { onSelectAxis(chosen, a) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogueMiniChip(label: String, onClick: () -> Unit, highlighted: Boolean = false) {
    val bg = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.24f) else DarkLeatherTextPalette.badgeBg
    val br = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.72f) else DarkLeatherTextPalette.innerBorder
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).border(1.dp, br, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(label, color = if (highlighted) DarkLeatherTextPalette.badgeText else DarkLeatherTextPalette.primary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

private fun verdictLabel(v: MatchVerdict, isRu: Boolean): String = when (v) {
    MatchVerdict.HIT -> if (isRu) "Точно" else "Spot on"
    MatchVerdict.PARTIAL -> if (isRu) "Отчасти" else "Partly"
    MatchVerdict.MISS -> if (isRu) "Мимо" else "Missed"
}
