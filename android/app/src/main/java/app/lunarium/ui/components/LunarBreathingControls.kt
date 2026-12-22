package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.BreathingVisualTheme
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

internal val BreathingBronzeSurface = Color(0xEB241913)
internal val BreathingBronzeBorder = Color(0x66E6C282)

/** Warm espresso-bronze leather/glass frame for header and footer bars; near-invisible in OLED ultra-dim. */
internal fun Modifier.breathingBronzeBar(ultraDim: Boolean): Modifier {
    val shape = RoundedCornerShape(20.dp)
    return this.clip(shape)
        .background(if (ultraDim) Color(0x33140F0B) else BreathingBronzeSurface)
        .border(1.dp, if (ultraDim) BreathingBronzeBorder.copy(alpha = 0.30f) else BreathingBronzeBorder, shape)
        .padding(horizontal = 14.dp, vertical = 12.dp)
}

/** Bottom bronze stack: post-session check-in card OR vibration/theme pickers, plus the Start/Stop button. */
@Composable
internal fun BreathingControlsStack(
    lang: AppLanguage, copy: MyMoonK10cCopy, oledDim: Boolean, showCheckIn: Boolean, checkInSavedLabel: String?, isRunning: Boolean,
    vibrationLevel: BreathingVibrationLevel, selectedTheme: BreathingVisualTheme, goldAccent: Color, textPrimary: Color, textMuted: Color,
    onSelectChip: (Int, String) -> Unit, onSelectVibration: (BreathingVibrationLevel) -> Unit,
    onSelectTheme: (BreathingVisualTheme) -> Unit, onToggleRun: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().breathingBronzeBar(oledDim), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showCheckIn) {
            BreathingPostCheckInCard(copy.breathingDoneTitle, copy.breathingCheckInPrompt, copy.breathingCheckInChips, checkInSavedLabel, goldAccent, textPrimary, textMuted, onSelectChip)
        } else {
            VibrationLevelBar(MyMoonK10gCopy.vibrationSectionLabel(lang), vibrationLevel, oledDim, { MyMoonK10gCopy.vibrationLevelLabel(it, lang) }, onSelectVibration)
            BreathingPillRow(BreathingVisualTheme.entries, selectedTheme, oledDim, compact = true, labelOf = { it.title(lang == AppLanguage.RU) }, onSelect = onSelectTheme)
        }
        OutlinedButton(
            onClick = onToggleRun, shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.72f)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = goldAccent.copy(alpha = if (oledDim) 0.10f else 0.18f), contentColor = goldAccent),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp), modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isRunning) copy.breathingStopButton else copy.breathingStartButton, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
internal fun VibrationLevelBar(label: String, selected: BreathingVibrationLevel, ultraDim: Boolean, labelOf: (BreathingVibrationLevel) -> String, onSelect: (BreathingVibrationLevel) -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    val gold = if (ultraDim) Color(0xFFB8A274) else LunariumColors.AccentGold
    val muted = if (ultraDim) palette.muted.copy(alpha = 0.78f) else palette.muted
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            BreathingVibrationLevel.entries.forEach { lvl ->
                val active = lvl == selected
                Surface(
                    color = if (active) gold.copy(alpha = if (ultraDim) 0.12f else 0.18f) else palette.insetSurface.copy(alpha = if (ultraDim) 0.45f else 0.90f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.8.dp, if (active) gold.copy(alpha = 0.75f) else if (ultraDim) palette.innerBorder.copy(alpha = 0.45f) else BreathingBronzeBorder),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.RadioButton) { onSelect(lvl) },
                ) { Text(labelOf(lvl), color = if (active) gold else muted, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) }
            }
        }
    }
}

@Composable
internal fun <T> BreathingPillRow(itemsList: List<T>, selectedItem: T, ultraDim: Boolean, compact: Boolean, labelOf: (T) -> String, onSelect: (T) -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    val gold = if (ultraDim) Color(0xFFB8A274) else LunariumColors.AccentGold
    LazyRow(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
        items(itemsList) { item ->
            val selected = item == selectedItem
            Surface(
                color = if (selected) gold.copy(alpha = if (ultraDim) 0.11f else 0.18f) else palette.insetSurface.copy(alpha = if (ultraDim) 0.45f else 0.90f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(if (compact) 0.85.dp else 1.dp, if (selected) gold else if (ultraDim) palette.innerBorder.copy(alpha = 0.45f) else BreathingBronzeBorder),
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.RadioButton) { onSelect(item) },
            ) {
                Text(
                    text = labelOf(item),
                    color = if (selected) gold else if (ultraDim) palette.muted.copy(alpha = 0.78f) else if (compact) palette.muted else palette.secondary,
                    fontSize = if (compact) 11.sp else 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
                    modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 5.dp else 7.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BreathingPostCheckInCard(doneTitle: String, prompt: String, chips: List<String>, savedLabel: String?, goldAccent: Color, textPrimary: Color, textMuted: Color, onSelectChip: (Int, String) -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Surface(color = palette.elevatedCardSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.42f)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(doneTitle, color = goldAccent, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            if (savedLabel != null) Text("✓ $savedLabel", color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            else {
                Text(prompt, color = textMuted, fontSize = 12.5.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEachIndexed { idx, label ->
                        Surface(color = goldAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)), modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) { onSelectChip(idx, label) }) {
                            Text(label, color = textPrimary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }
    }
}
