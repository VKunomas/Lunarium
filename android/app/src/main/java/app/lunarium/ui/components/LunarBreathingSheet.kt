package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunarBreathingHaptics
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.floor
import kotlin.math.roundToInt


/**
 * Full-screen 4-mode nocturnal Breathing Studio with live Moon phase, 3 visual themes,
 * persisted 3-level tactile breathing waves, KeepScreenOn, OLED ultra-dim sleep mode, and 1-tap check-in.
 */
@Composable
fun LunarBreathingSheet(
    initialMode: BreathingModeId, lang: AppLanguage, gender: ProfileGender,
    hapticsEnabled: Boolean, reducedMotion: Boolean,
    onJournalEntriesChanged: (Int) -> Unit = {}, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isRu = lang == AppLanguage.RU
    val strings = remember(lang) { stringsFor(lang) }
    val copy = remember(lang) { myMoonK10cCopyFor(lang) }
    val locale = remember(lang) { localeFor(lang) }

    var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedTheme by remember { mutableStateOf(BreathingVisualTheme.fromKey(UserProfilePrefs.loadBreathingTheme(context))) }
    var vibrationLevel by remember { mutableStateOf(UserProfilePrefs.loadBreathingVibration(context)) }
    var isRunning by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var showCheckIn by remember { mutableStateOf(false) }
    var checkInSavedLabel by remember { mutableStateOf<String?>(null) }

    val nowMillis = remember { System.currentTimeMillis() }
    val moonInfo = remember(nowMillis) { MoonCalculator.info(nowMillis) }
    val subsolarLatDeg = remember(nowMillis) { LunarLibrationAndBinocularsMath.computeLibration(nowMillis).subsolarLatDeg }
    val moonBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = MoonLighting.quantizePhaseKey(moonInfo.phase, moonInfo.illum),
        key2 = (subsolarLatDeg * 10.0).roundToInt(),
    ) {
        value = withContext(Dispatchers.Default) {
            MoonTextureCache.renderMoonImageBitmap(context, 256, moonInfo.phase, moonInfo.illum, subsolarLatDeg)
        }
    }

    val protocol = remember(selectedMode) { LunarBreathingEngine.protocolFor(selectedMode) }
    val hasTopUp = remember(protocol) { protocol.segments.any { it.kind == BreathPhaseKind.INHALE_TOP_UP } }
    val modeCopy = copy.breathingModes[selectedMode]
    val frame = remember(protocol, elapsedMs) { LunarBreathingEngine.evaluateFrame(protocol, elapsedMs) }

    DisposableEffect(isRunning, view, context) {
        view.keepScreenOn = isRunning
        if (!isRunning) LunarBreathingHaptics.cancel(context)
        onDispose { view.keepScreenOn = false; LunarBreathingHaptics.cancel(context) }
    }

    LaunchedEffect(isRunning, selectedMode, hapticsEnabled, vibrationLevel) {
        if (!isRunning) { LunarBreathingHaptics.cancel(context); return@LaunchedEffect }
        var startNanos = -1L; var lastSegKey = -1
        while (isRunning) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                val nextElapsed = (frameNanos - startNanos) / 1_000_000L
                elapsedMs = nextElapsed
                val cur = LunarBreathingEngine.evaluateFrame(protocol, nextElapsed)
                val segKey = cur.cycleIndex * 10 + cur.segmentIndex
                if (!cur.isCompleted && segKey != lastSegKey) {
                    lastSegKey = segKey
                    if (hapticsEnabled && vibrationLevel != BreathingVibrationLevel.OFF) {
                        val segDur = protocol.segments.getOrNull(cur.segmentIndex)?.durationMs ?: 1_000L
                        LunarBreathingHaptics.playSegmentWave(context, cur.kind, segDur, hasTopUp, vibrationLevel)
                    } else LunarBreathingHaptics.cancel(context)
                }
                if (cur.isCompleted) { LunarBreathingHaptics.cancel(context); isRunning = false; showCheckIn = true }
            }
        }
    }

    val toggleRun: () -> Unit = {
        if (hapticsEnabled) LunariumHaptics.tickSoftTap(view)
        if (isRunning) {
            isRunning = false; LunarBreathingHaptics.cancel(context)
            if (frame.cycleIndex >= 1 || frame.isCompleted) showCheckIn = true
        } else {
            elapsedMs = 0L; showCheckIn = false; checkInSavedLabel = null; isRunning = true
        }
    }
    val oledDim = protocol.ultraDimOled
    val palette = LocalMyMoonTextPalette.current
    val handleDismiss: () -> Unit = { LunarBreathingHaptics.cancel(context); onDismiss() }

    val textPrimary = if (oledDim) palette.primary.copy(alpha = 0.76f) else palette.primary
    val textMuted = if (oledDim) palette.muted.copy(alpha = 0.78f) else palette.muted
    val goldAccent = if (oledDim) Color(0xFFB8A274) else LunariumColors.AccentGold
    val idleInvite = if (isRu) "Нажмите, чтобы начать" else "Tap Start to begin"
    val secSuffix = if (isRu) " с" else "s"
    val textShadow = Shadow(Color(0xD9050508), Offset(0f, 1.5f), 8f)

    LunariumDimmerDialog(onDismiss = handleDismiss, scrimAlpha = if (oledDim) 1f else 0.94f) { requestDismiss ->
        val dismissSheet = { isRunning = false; LunarBreathingHaptics.cancel(context); requestDismiss() }
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(if (oledDim) Color.Black else Color.Transparent)) {
            val sheetMinHeight = maxHeight
            LunarBreathingCanvas(protocol, frame, isRunning, reducedMotion, Modifier.fillMaxSize(), selectedTheme, moonBitmap, moonInfo.phase, moonInfo.illum)

            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = sheetMinHeight).statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.fillMaxWidth().breathingBronzeBar(oledDim), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(copy.breathingStudioTitle, color = goldAccent, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(2.dp))
                                Text(copy.breathingStudioSubtitle, color = textMuted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            LunariumModalActionPair(topic = ModalHelpTopic.BREATHING, lang = lang, onClose = dismissSheet)
                        }
                        BreathingPillRow(BreathingModeId.entries, selectedMode, oledDim, compact = false, labelOf = { copy.breathingModes[it]?.title ?: it.name }) { nextMode ->
                            if (hapticsEnabled) LunariumHaptics.tickSoftTap(view)
                            LunarBreathingHaptics.cancel(context)
                            selectedMode = nextMode; isRunning = false; elapsedMs = 0L; showCheckIn = false; checkInSavedLabel = null
                        }
                        if (modeCopy != null) {
                            Text(modeCopy.subtitle, color = textPrimary.copy(alpha = if (oledDim) 0.72f else 0.88f), fontSize = 12.5.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp))
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 16.dp).size(236.dp).clip(CircleShape)
                            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = toggleRun),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 14.dp)) {
                            val cue = if (isRunning) copy.breathingPhaseCues[frame.kind].orEmpty() else modeCopy?.title.orEmpty()
                            Text(cue, color = textPrimary, fontSize = 23.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, style = TextStyle(shadow = textShadow))
                            Spacer(Modifier.height(6.dp))
                            if (isRunning) {
                                Text("${frame.remainingSecInSegment}$secSuffix", color = goldAccent, fontSize = 36.sp, fontWeight = FontWeight.Light, style = TextStyle(fontFeatureSettings = "tnum", shadow = textShadow))
                                Spacer(Modifier.height(4.dp))
                                Text(String.format(locale, copy.breathingCycleTemplate, frame.cycleIndex + 1, protocol.defaultCycles), color = textMuted, fontSize = 12.5.sp, style = TextStyle(fontFeatureSettings = "tnum", shadow = textShadow))
                            } else {
                                if (modeCopy != null) { Text(modeCopy.timingBadge, color = goldAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium, style = TextStyle(shadow = textShadow)); Spacer(Modifier.height(6.dp)) }
                                Text(idleInvite, color = textMuted, fontSize = 12.5.sp, textAlign = TextAlign.Center, style = TextStyle(shadow = textShadow))
                            }
                        }
                    }

                    BreathingControlsStack(
                        lang, copy, oledDim, showCheckIn, checkInSavedLabel, isRunning, vibrationLevel, selectedTheme, goldAccent, textPrimary, textMuted,
                        onSelectChip = { idx, label ->
                            if (hapticsEnabled) LunariumHaptics.tickSoftTap(view)
                            val updated = LunarJournalStore.upsert(context, buildBreathingEntry(idx, modeCopy?.title.orEmpty(), label))
                            onJournalEntriesChanged(updated.size); checkInSavedLabel = label
                        },
                        onSelectVibration = { nextLevel ->
                            if (hapticsEnabled) LunariumHaptics.tickSoftTap(view)
                            vibrationLevel = nextLevel; UserProfilePrefs.saveBreathingVibration(context, nextLevel)
                            if (nextLevel == BreathingVibrationLevel.OFF) LunarBreathingHaptics.cancel(context)
                        },
                        onSelectTheme = { nextTheme ->
                            if (hapticsEnabled) LunariumHaptics.tickSoftTap(view)
                            selectedTheme = nextTheme; UserProfilePrefs.saveBreathingTheme(context, nextTheme.key)
                        },
                        onToggleRun = toggleRun,
                    )
                }
            }
        }
    }
}

private fun buildBreathingEntry(chipIdx: Int, modeTitle: String, label: String): LunarJournalEntry {
    val now = System.currentTimeMillis(); val info = MoonCalculator.info(now)
    val mood = when (chipIdx) { 0 -> JournalMood.CALM; 1 -> JournalMood.REFLECTIVE; else -> JournalMood.ENERGIZED }
    return LunarJournalEntry(
        id = UUID.randomUUID().toString(), ymd = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now)),
        epochMillis = now, phaseNameIndex = info.nameIndex, illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
        lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1, mood = mood, note = "$modeTitle · $label", updatedAtMillis = now,
    )
}
