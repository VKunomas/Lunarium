package app.lunarium.ui.companion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionHapticMoment
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.Wave8RoomSnapshot
import app.lunarium.domain.companion.memory.SharedMilestone
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle

/**
 * Quiet presence mode and shared room chrome helpers extracted from [CompanionRoomSheet]
 * using canonical warm espresso leather styling and unified 36.dp top controls.
 */
@Composable
internal fun CompanionRoomSilenceView(
    state: CompanionState,
    snapshot: Wave8RoomSnapshot,
    moon: MoonInfo,
    isSleeping: Boolean,
    holdProgress: Float,
    rippleSeq: Int,
    nodSeq: Int,
    tiltX: Float,
    tiltY: Float,
    reducedMotion: Boolean,
    isRu: Boolean,
    forecastTense: Boolean,
    isFullMoon: Boolean,
    allowMystic: Boolean,
    sessionId: String,
    activeQuietFind: SharedMilestone?,
    onQuietFindTap: () -> Unit,
    onFindFeedback: (SharedMilestone, Boolean) -> Unit,
    onTap: () -> Unit,
    onGlide: () -> Unit,
    onHold: (Boolean, Float) -> Unit,
    onReturn: () -> Unit,
    epochDay: Long = snapshot.coreState.lastContactEpochDay.coerceAtLeast(0).toLong(),
    auraMood: CompanionAuraMood = CompanionAuraMood.CALM,
    tactileStyle: TactileStyle = if (state.archetype == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) = BoxWithConstraints(Modifier.fillMaxSize().companionLeatherModalGlow()) {
    val minH = maxHeight
    val heroHeight = when { maxHeight < 580.dp -> 212.dp; maxHeight < 660.dp -> 248.dp; else -> 278.dp }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = minH).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (snapshot.microState.hasUnreadQuietFind) {
                        QuietFindBeaconPill(
                            isRu = isRu,
                            isFlower = state.archetype == CompanionArchetype.FLOWER,
                            reducedMotion = reducedMotion,
                            onClick = onQuietFindTap,
                            fixedHeight = 36.dp,
                            vibration = vibration,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    RoomCircleIconButton(
                        icon = LunariumIcons.ChevronLeft,
                        contentDescription = if (isRu) "Вернуться" else "Back",
                        onClick = onReturn,
                        tactileStyle = tactileStyle,
                        vibration = vibration,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(heroHeight)) {
                    CompanionVisualCanvas(
                        state.archetype == CompanionArchetype.FLOWER, state.stage, isSleeping,
                        moon.illum.toFloat(), moon.phase.toFloat(), isFullMoon, moon.nameIndex == 0,
                        holdProgress, rippleSeq, tiltX, tiltY, reducedMotion,
                        onTapRipple = onTap, onGlideTick = onGlide, onHoldChanged = onHold,
                        nodSeq = nodSeq, microState = snapshot.microState,
                        onQuietFindTap = null, isRu = isRu, showInlineQuietFindPill = false,
                        auraMood = auraMood,
                    )
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeQuietFind?.let { find ->
                    CompanionQuietFindCard(
                        find = find, isRu = isRu,
                        onAcknowledge = { onFindFeedback(find, true) },
                        onFeedback = { resonates -> onFindFeedback(find, resonates) },
                        moonPhase = moon.phase, moonIllum = moon.illum,
                        tactileStyle = tactileStyle, vibration = vibration,
                    )
                }
                CompanionAskSection(
                    snapshot, forecastTense, isFullMoon, allowMystic, isRu, reducedMotion,
                    resetKey = sessionId, epochDay = epochDay,
                    tactileStyle = tactileStyle, vibration = vibration,
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RoomPillChip(if (isRu) "Вернуться" else "Return", onReturn, tactileStyle = tactileStyle, vibration = vibration)
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun RoomHeroHelperNote(shareFeedback: String?, energyShareCount: Int, isRu: Boolean) {
    val text = shareFeedback ?: if (isRu) {
        "Удерживайте, чтобы поделиться теплом"
    } else {
        "Hold gently to share warmth"
    }
    Text(
        text = text,
        color = if (shareFeedback != null) {
            CompanionSurfaceTokens.SoftGoldAccent.copy(alpha = 0.92f)
        } else {
            CompanionSurfaceTokens.TextMuted.copy(alpha = 0.86f)
        },
        fontSize = 11.5.sp, lineHeight = 14.5.sp, textAlign = TextAlign.Center,
        maxLines = if (shareFeedback != null) 2 else 1,
        modifier = Modifier.fillMaxWidth().padding(top = 1.dp, bottom = 4.dp),
    )
}

@Composable
internal fun RoomCircleIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    glyph: String? = null,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CompanionSurfaceTokens.ControlFill)
            .border(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder, CircleShape)
            .clickable(role = Role.Button) { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CompanionSurfaceTokens.TextPrimary,
                modifier = Modifier.size(18.dp),
            )
        } else if (glyph != null) {
            Text(
                text = glyph,
                color = CompanionSurfaceTokens.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
internal fun SilenceToggleCornerButton(
    isRu: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val cd = if (isRu) "Побыть в тишине" else "Stay in silence"
    val context = LocalContext.current
    Box(
        modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CompanionSurfaceTokens.ControlFill)
            .border(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder, CircleShape)
            .clickable(role = Role.Button) { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick() }
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.38f
            val tint = CompanionSurfaceTokens.TextPrimary.copy(alpha = 0.90f)
            drawCircle(tint, r, c, style = Stroke(1.3.dp.toPx()))
            drawLine(tint, Offset(c.x - r * 0.48f, c.y), Offset(c.x + r * 0.48f, c.y), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
internal fun RoomPillChip(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, fixedHeight: Dp? = null,
    tactileStyle: TactileStyle = TactileStyle.FLOWER_ORGANIC,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val context = LocalContext.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.then(if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier)
            .clip(RoundedCornerShape(999.dp))
            .background(CompanionSurfaceTokens.ControlFill)
            .border(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button) { CompanionHaptics.playMoment(context, tactileStyle, TactileMoment.MATCH_NEUTRAL, vibration); onClick() }
            .padding(horizontal = 11.dp, vertical = if (fixedHeight != null) 0.dp else 7.dp),
    ) {
        Text(label, color = CompanionSurfaceTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

internal fun energySharedMessage(archetype: CompanionArchetype, isRu: Boolean): String = when (archetype) {
    CompanionArchetype.FLOWER -> if (isRu) {
        "Вы поделились теплом с Цветком — он запоминает ваш ритм и понемногу растёт рядом с вами."
    } else {
        "You shared warmth with the Flower — it remembers your rhythm and quietly grows beside you."
    }
    CompanionArchetype.CRYSTAL -> if (isRu) {
        "Вы поделились теплом с Кристаллом — он вбирает ваш ритм, крепнет и со временем станет точнее слышать вас."
    } else {
        "You shared warmth with the Crystal — it takes in your rhythm, steadies, and learns to hear you more clearly."
    }
}

internal fun CompanionHapticMoment.toTactileMoment(): TactileMoment = when (this) {
    CompanionHapticMoment.SILENT -> TactileMoment.SILENT
    CompanionHapticMoment.EXACT_MATCH -> TactileMoment.EXACT_MATCH
    CompanionHapticMoment.WAKE_FROM_SLEEP -> TactileMoment.WAKE_FROM_SLEEP
    CompanionHapticMoment.BREATH_HOLD -> TactileMoment.BREATH_INHALE_STEP
    CompanionHapticMoment.GLIDE_TICK -> TactileMoment.GLIDE_TICK
    CompanionHapticMoment.MATCH_HIT -> TactileMoment.MATCH_HIT
    CompanionHapticMoment.MATCH_NEUTRAL -> TactileMoment.MATCH_NEUTRAL
    CompanionHapticMoment.RITUAL_MILESTONE -> TactileMoment.RITUAL_MILESTONE
}
