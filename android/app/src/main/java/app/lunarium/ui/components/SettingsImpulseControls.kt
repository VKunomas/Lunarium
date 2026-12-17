package app.lunarium.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale

private val FIRST_IMPULSE_HOURS = listOf(8, 9, 10, 12)
private val SECOND_IMPULSE_HOURS = listOf(14, 18, 20, 21)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsImpulseControls(
    lang: AppLanguage,
    hasBirthDate: Boolean,
    myMoonCopy: MyMoonK10Copy,
    lunarReturnEnabled: Boolean,
    dailyPersonalEnabled: Boolean,
    dailyPersonalHour: Int,
    dailySecondImpulseEnabled: Boolean,
    dailySecondImpulseHour: Int,
    onToggleLunarReturn: (Boolean) -> Unit,
    onToggleDailyPersonal: (Boolean) -> Unit,
    onSelectFirstHour: (Int) -> Unit,
    onToggleSecondImpulse: (Boolean) -> Unit,
    onSelectSecondHour: (Int) -> Unit,
) {
    SettingsSwitchRow(
        title = myMoonCopy.lunarReturnLabel,
        subtitle = null,
        checked = lunarReturnEnabled,
        enabled = hasBirthDate,
        onCheckedChange = onToggleLunarReturn,
    )
    SettingsSwitchRow(
        title = myMoonCopy.dailyPersonalLabel,
        subtitle = null,
        checked = dailyPersonalEnabled,
        enabled = hasBirthDate,
        onCheckedChange = onToggleDailyPersonal,
    )
    if (dailyPersonalEnabled && hasBirthDate) {
        ImpulseHourSelectorRow(
            label = String.format(localeFor(lang), myMoonCopy.personalHourTemplate, dailyPersonalHour),
            selectedHour = dailyPersonalHour,
            presetHours = FIRST_IMPULSE_HOURS,
            onSelectHour = onSelectFirstHour,
        )
        SettingsSwitchRow(
            title = MyMoonK10gCopy.secondImpulseToggleTitle(lang),
            subtitle = null,
            checked = dailySecondImpulseEnabled,
            enabled = true,
            onCheckedChange = onToggleSecondImpulse,
        )
        if (dailySecondImpulseEnabled) {
            ImpulseHourSelectorRow(
                label = MyMoonK10gCopy.secondImpulseHourLabel(lang),
                selectedHour = dailySecondImpulseHour,
                presetHours = SECOND_IMPULSE_HOURS,
                onSelectHour = onSelectSecondHour,
            )
        }
    } else if (!hasBirthDate) {
        Text(
            text = myMoonCopy.personalNotifNeedsBirthdayHint,
            color = LunariumColors.Muted,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImpulseHourSelectorRow(
    label: String,
    selectedHour: Int,
    presetHours: List<Int>,
    onSelectHour: (Int) -> Unit,
) {
    val options = if (selectedHour in presetHours) presetHours else (presetHours + selectedHour).sorted()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = LunariumColors.Muted, fontSize = 12.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { hour ->
                SettingsPillChip(
                    label = String.format(Locale.US, "%02d:00", hour),
                    selected = selectedHour == hour,
                    onClick = { onSelectHour(hour) },
                )
            }
        }
    }
}
