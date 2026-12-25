package app.lunarium.ui.companion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.companion.CompanionAskEngine
import app.lunarium.domain.companion.CompanionAskQuestion
import app.lunarium.domain.companion.CompanionBridgeSuggestion
import app.lunarium.domain.companion.Wave8RoomSnapshot
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle

/**
 * Post-dialogue Ask panel exposing live questions with inline CompanionAskEngine replies,
 * plus the contextual Lunarium bridge chip and calm room exit button.
 */
@Composable
fun CompanionAskSection(
    snapshot: Wave8RoomSnapshot, forecastTense: Boolean, isFullMoon: Boolean, allowMystic: Boolean,
    isRu: Boolean, reducedMotion: Boolean, modifier: Modifier = Modifier, resetKey: Any? = null,
    epochDay: Long = snapshot.coreState.lastContactEpochDay.coerceAtLeast(0).toLong(),
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    var expanded by remember(resetKey) { mutableStateOf(false) }
    var selectedQuestion by remember(resetKey) { mutableStateOf<CompanionAskQuestion?>(null) }
    var drawRound by remember(resetKey) { mutableIntStateOf(0) }
    var askedKeys by remember(epochDay, isRu) { mutableStateOf<Set<String>>(emptySet()) }
    val visitCount = snapshot.coreState.activeDays.size +
        snapshot.coreState.recentDialogueIds.size +
        snapshot.coreState.recentEpisodes.size
    val questions = remember(epochDay, visitCount, isFullMoon, forecastTense, allowMystic, drawRound) {
        CompanionAskEngine.pickFreshQuestions(
            epochDay = epochDay,
            visitCount = visitCount + drawRound,
            isFullMoon = isFullMoon,
            forecastTense = forecastTense,
            allowMystic = allowMystic,
            excludeKeys = askedKeys,
        )
    }
    val animDur = if (reducedMotion) 0 else 200
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            color = if (expanded) CompanionSurfaceTokens.ActiveGoldFill else CompanionSurfaceTokens.ControlFill,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                CompanionSurfaceTokens.ControlBorderWidth,
                if (expanded) CompanionSurfaceTokens.ActiveGoldBorder else CompanionSurfaceTokens.ControlBorder,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) {
                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
                expanded = !expanded
            },
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    CompanionAskEngine.askButtonLabel(isRu),
                    color = if (expanded) CompanionSurfaceTokens.BadgeText else CompanionSurfaceTokens.TextPrimary,
                    fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
                )
                Text(if (expanded) "▴" else "▾", color = CompanionSurfaceTokens.GoldText.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(animDur)) + expandVertically(tween(animDur)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(animDur)) + shrinkVertically(tween(animDur)),
        ) {
            Surface(
                color = CompanionSurfaceTokens.CardFill,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    questions.forEach { q ->
                        val active = selectedQuestion == q
                        Surface(
                            color = if (active) CompanionSurfaceTokens.ActiveGoldFill else CompanionSurfaceTokens.ControlFill,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                CompanionSurfaceTokens.ControlBorderWidth,
                                if (active) CompanionSurfaceTokens.ActiveGoldBorder else CompanionSurfaceTokens.ControlBorder,
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
                                selectedQuestion = q
                                askedKeys = askedKeys + q.key
                            },
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    CompanionAskEngine.questionLabel(q, isRu),
                                    color = if (active) CompanionSurfaceTokens.BadgeText else CompanionSurfaceTokens.TextPrimary,
                                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            if (isRu) "Другие вопросы" else "Other questions",
                            color = CompanionSurfaceTokens.GoldText.copy(alpha = 0.88f),
                            fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, softWrap = false,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) {
                                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration)
                                askedKeys = askedKeys + questions.map { it.key }
                                selectedQuestion = null
                                drawRound += 1
                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    AnimatedContent(selectedQuestion, transitionSpec = { fadeIn(tween(animDur)) togetherWith fadeOut(tween(animDur / 2)) }, label = "askReply") { q ->
                        if (q != null) {
                            val reply = remember(q, snapshot, forecastTense, isFullMoon, allowMystic, isRu) {
                                CompanionAskEngine.answerQuestion(q, snapshot, forecastTense, isFullMoon, allowMystic, isRu)
                            }
                            Surface(
                                color = CompanionSurfaceTokens.InsetFill,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            ) {
                                Text(reply, color = CompanionSurfaceTokens.TextPrimary, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompanionBridgeChip(
    suggestion: CompanionBridgeSuggestion, onClick: () -> Unit, modifier: Modifier = Modifier,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val hasPrompt = suggestion.prompt.isNotBlank() && suggestion.prompt != suggestion.label
    val context = LocalContext.current
    Surface(
        color = CompanionSurfaceTokens.CardFill,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) {
            CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick()
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (hasPrompt) {
                Text(
                    suggestion.prompt,
                    color = CompanionSurfaceTokens.TextSecondary,
                    fontSize = 12.sp, lineHeight = 16.sp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = CompanionSurfaceTokens.ControlFill,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder),
                ) {
                    Text(
                        "${suggestion.label} →",
                        color = CompanionSurfaceTokens.TextPrimary,
                        fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun CompanionQuietExitButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val context = LocalContext.current
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = CompanionSurfaceTokens.ControlFill,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder),
            modifier = Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) {
                CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick()
            },
        ) {
            Text(label, color = CompanionSurfaceTokens.TextSecondary, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}
