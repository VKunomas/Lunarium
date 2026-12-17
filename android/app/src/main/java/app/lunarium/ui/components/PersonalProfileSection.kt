package app.lunarium.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.i18n.formatBirthInputDate
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalProfileSection(
    name: String,
    birthYmd: String?,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    onNameChange: (String) -> Unit,
    onBirthYmdChange: (String?) -> Unit,
    onOpenCityPicker: () -> Unit,
    onClearCity: () -> Unit,
    defaultVerdictLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    onDefaultLensChange: (VerdictFocusLens) -> Unit = {},
    onGenderChange: (ProfileGender) -> Unit = {},
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    onGuidanceVoiceChange: (GuidanceVoice) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val copy = remember(lang) { astroCopyFor(lang) }
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val isRu = lang == AppLanguage.RU

    val birthParts = remember(birthYmd) {
        val raw = birthYmd ?: return@remember null
        val p = raw.split('-')
        if (p.size != 3) null else Triple(p[0].toIntOrNull(), p[1].toIntOrNull(), p[2].toIntOrNull())
    }
    val birthDisplay = remember(birthParts, lang) {
        val y = birthParts?.first
        val m = birthParts?.second
        val d = birthParts?.third
        if (y != null && m != null && d != null) formatBirthInputDate(y, m, d, lang) else copy.notSetLabel
    }

    fun openBirthDatePicker() {
        val cal = Calendar.getInstance()
        val initY = birthParts?.first ?: 1995
        val initM0 = (birthParts?.second ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val initD = birthParts?.third ?: cal.get(Calendar.DAY_OF_MONTH)
        val dialog = DatePickerDialog(context, { _, y, m0, d ->
            LunarCalendarMath.birthNoonMillis(y, m0 + 1, d) ?: return@DatePickerDialog
            onBirthYmdChange(String.format(Locale.US, "%04d-%02d-%02d", y, m0 + 1, d))
        }, initY, initM0, initD)
        val minCal = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }
        val maxCal = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }
        dialog.datePicker.minDate = minCal.timeInMillis
        dialog.datePicker.maxDate = maxCal.timeInMillis
        dialog.show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(copy.profileSectionTitle, color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp)
            Text(copy.profilePrivacyNote, color = LunariumColors.Muted.copy(alpha = 0.8f), fontSize = 11.sp)
        }
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(copy.nameLabel, fontSize = 12.sp) },
            placeholder = { Text(copy.namePlaceholder, color = LunariumColors.Muted, fontSize = 13.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = LunariumColors.Text,
                unfocusedTextColor = LunariumColors.Text,
                focusedBorderColor = LunariumColors.AccentGold,
                unfocusedBorderColor = LunariumColors.Border,
                focusedContainerColor = LunariumColors.Bg,
                unfocusedContainerColor = LunariumColors.Bg,
                focusedLabelColor = LunariumColors.AccentGold,
                unfocusedLabelColor = LunariumColors.Muted,
                cursorColor = LunariumColors.AccentGold,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(copy.birthDateLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                Text(birthDisplay, color = if (birthYmd != null) LunariumColors.Text else LunariumColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (birthYmd != null) {
                    TextButton(onClick = { onBirthYmdChange(null) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(copy.clearLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = ::openBirthDatePicker,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LunariumColors.Border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(if (birthYmd == null) copy.notSetLabel else copy.changeCityLabel, color = LunariumColors.AccentGold, fontSize = 12.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(copy.cityLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                Text(
                    text = selectedCity?.displayName(isRu) ?: copy.notSetLabel,
                    color = if (selectedCity != null) LunariumColors.Text else LunariumColors.Muted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (selectedCity != null) {
                    TextButton(onClick = onClearCity, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(copy.clearLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = onOpenCityPicker,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(if (selectedCity == null) copy.pickCityLabel else copy.changeCityLabel, color = LunariumColors.AccentGold, fontSize = 12.sp)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(k10cCopy.defaultLensLabel, color = LunariumColors.Muted, fontSize = 11.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VerdictFocusLens.entries.forEach { lens ->
                    SettingsPillChip(
                        label = k10cCopy.lensLabels[lens] ?: lens.name,
                        selected = lens == defaultVerdictLens,
                        onClick = { onDefaultLensChange(lens) },
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(k10cCopy.genderLabel, color = LunariumColors.Muted, fontSize = 11.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProfileGender.entries.forEach { item ->
                    SettingsPillChip(
                        label = k10cCopy.genderSettingsLabels[item] ?: item.name,
                        selected = item == gender,
                        onClick = { onGenderChange(item) },
                    )
                }
            }
            Text(
                text = k10cCopy.genderHelperCaption,
                color = LunariumColors.Muted.copy(alpha = 0.85f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(MyMoonK10gCopy.voiceSectionTitle(lang), color = LunariumColors.Muted, fontSize = 11.sp)
            GuidanceVoice.entries.forEach { voice ->
                val selected = voice == guidanceVoice
                Surface(
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        onGuidanceVoiceChange(voice)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) Color(0x1FFFFFFF) else Color(0x120E1322),
                    border = BorderStroke(
                        1.dp,
                        if (selected) LunariumColors.AccentGold.copy(alpha = 0.55f) else LunariumColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = MyMoonK10gCopy.voiceTitle(voice, lang),
                                color = if (selected) LunariumColors.Text else LunariumColors.AccentSilver,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(LunariumColors.AccentGold),
                                )
                            }
                        }
                        Text(
                            text = MyMoonK10gCopy.voiceDescription(voice, lang),
                            color = if (selected) LunariumColors.AccentSilver else LunariumColors.Muted,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        }
    }
}
