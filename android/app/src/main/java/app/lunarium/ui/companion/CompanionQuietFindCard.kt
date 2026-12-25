package app.lunarium.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.companion.CompanionTraitsCopy
import app.lunarium.domain.companion.memory.CompanionQuietFindsEngine
import app.lunarium.domain.companion.memory.SharedMilestone
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle
import app.lunarium.ui.moon.MiniMoonCanvas
import kotlin.math.PI
import kotlin.math.cos

/**
 * Calm warm espresso leather card showing a Quiet Find with a live mini-Moon
 * phase disc and two living-learning feedback responses.
 * D-13 safe on 360 dp widths and 1.2x fontScale without clipping or crowding.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanionQuietFindCard(
    find: SharedMilestone,
    isRu: Boolean,
    onAcknowledge: () -> Unit = {},
    modifier: Modifier = Modifier,
    onFeedback: ((Boolean) -> Unit)? = null,
    moonPhase: Double? = null,
    moonIllum: Double? = null,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val title = CompanionTraitsCopy.quietFindTitle(find.topicKey, isRu)
    val trigger = find.topicKey?.takeIf { it in CompanionQuietFindsEngine.ALL_TRIGGERS }
    val liveNote = trigger?.let { CompanionQuietFindsEngine.noteForTrigger(it, if (isRu) "ru" else "en") }.orEmpty()
    val note = liveNote.ifBlank { find.summaryNote.orEmpty() }.ifBlank {
        if (isRu) "Этот тихий след остался рядом с вашими днями."
        else "This quiet trace stayed softly beside your days."
    }
    val (resolvedPhase, resolvedIllum) = resolveFindMoon(find, moonPhase, moonIllum)
    val resonatesLabel = if (isRu) "Откликается" else "Resonates"
    val notQuiteLabel = if (isRu) "Не совсем" else "Not quite"
    val handleFeedback: (Boolean) -> Unit = { resonates ->
        if (onFeedback != null) onFeedback(resonates) else onAcknowledge()
    }

    Surface(
        color = CompanionSurfaceTokens.SheetFillElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(CompanionSurfaceTokens.CardBorderWidth, CompanionSurfaceTokens.CardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniMoonCanvas(
                    phase = resolvedPhase,
                    illum = resolvedIllum,
                    size = 26.dp,
                )
                Text(
                    text = title,
                    color = CompanionSurfaceTokens.GoldText,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = note,
                color = CompanionSurfaceTokens.TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.5.sp,
                maxLines = 4,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuietFindActionChip(
                    label = notQuiteLabel,
                    highlighted = false,
                    tactileStyle = tactileStyle,
                    vibration = vibration,
                    onClick = { handleFeedback(false) },
                )
                QuietFindActionChip(
                    label = resonatesLabel,
                    highlighted = true,
                    tactileStyle = tactileStyle,
                    vibration = vibration,
                    onClick = { handleFeedback(true) },
                )
            }
        }
    }
}

@Composable
private fun QuietFindActionChip(
    label: String,
    highlighted: Boolean,
    tactileStyle: TactileStyle,
    vibration: BreathingVibrationLevel,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        onClick = {
            CompanionHaptics.playMoment(
                context, tactileStyle,
                if (highlighted) TactileMoment.MATCH_HIT else TactileMoment.MATCH_NEUTRAL,
                vibration,
            )
            onClick()
        },
        color = if (highlighted) CompanionSurfaceTokens.ActiveGoldFill else CompanionSurfaceTokens.ControlFill,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(
            CompanionSurfaceTokens.ControlBorderWidth,
            if (highlighted) CompanionSurfaceTokens.ActiveGoldBorder else CompanionSurfaceTokens.ControlBorder,
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .semantics { role = Role.Button },
    ) {
        Text(
            text = label,
            color = if (highlighted) CompanionSurfaceTokens.BadgeText else CompanionSurfaceTokens.TextPrimary,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
        )
    }
}

private fun resolveFindMoon(
    find: SharedMilestone,
    moonPhase: Double?,
    moonIllum: Double?,
): Pair<Double, Double> {
    if (find.topicKey == CompanionQuietFindsEngine.TRIGGER_FULL_MOON) {
        return 0.5 to 1.0
    }
    if (moonPhase != null && moonIllum != null) {
        return moonPhase.coerceIn(0.0, 1.0) to moonIllum.coerceIn(0.0, 1.0)
    }
    val derivedPhase = ((find.lunarDay.coerceIn(1, 30) - 1) / 29.530588).coerceIn(0.0, 1.0)
    val derivedIllum = (0.5 * (1.0 - cos(2.0 * PI * derivedPhase))).coerceIn(0.0, 1.0)
    return derivedPhase to derivedIllum
}
