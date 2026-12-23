package app.lunarium.ui.components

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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import java.util.Locale

private val CalmProfileActionBorder = LunariumColors.AccentGold.copy(alpha = 0.36f)
private val CalmProfileActionText = Color(0xFFE6DCC2)

internal enum class PersonalProfileField { NAME, BIRTH_DATE, CITY, GENDER }

internal fun missingPersonalProfileFields(
    name: String,
    birthYmd: String?,
    selectedCity: OfflineCity?,
    gender: ProfileGender,
): List<PersonalProfileField> = buildList {
    if (name.isBlank()) add(PersonalProfileField.NAME)
    if (birthYmd.isNullOrBlank()) add(PersonalProfileField.BIRTH_DATE)
    if (selectedCity == null) add(PersonalProfileField.CITY)
    if (gender == ProfileGender.UNSPECIFIED) add(PersonalProfileField.GENDER)
}

internal fun isPersonalProfileIncomplete(
    name: String,
    birthYmd: String?,
    selectedCity: OfflineCity?,
    gender: ProfileGender,
): Boolean = missingPersonalProfileFields(name, birthYmd, selectedCity, gender).isNotEmpty()

internal fun buildPersonalCompletionBadge(filledCount: Int, total: Int, lang: AppLanguage): String? {
    val safeTotal = total.coerceAtLeast(1)
    val safeFilled = filledCount.coerceIn(0, safeTotal)
    if (safeFilled >= safeTotal) return null
    return if (lang == AppLanguage.RU) "Заполнено $safeFilled/$safeTotal" else "$safeFilled/$safeTotal filled"
}

internal fun buildPersonalSectionSummary(
    name: String,
    birthYmd: String?,
    selectedCity: OfflineCity?,
    gender: ProfileGender,
    lang: AppLanguage,
): String {
    val isRu = lang == AppLanguage.RU
    val missing = missingPersonalProfileFields(name, birthYmd, selectedCity, gender)
    if (missing.isEmpty()) return "${name.trim()} · ${selectedCity!!.displayName(isRu)}"
    return when {
        PersonalProfileField.BIRTH_DATE in missing ->
            if (isRu) "Укажите дату рождения для личных подсказок" else "Add your birth date for personal cues"
        PersonalProfileField.NAME in missing ->
            if (isRu) "Укажите имя для личных подсказок" else "Add your name for personal cues"
        PersonalProfileField.CITY in missing ->
            if (isRu) "Укажите город для точного неба" else "Select a city for exact sky times"
        else ->
            if (isRu) "Укажите пол для точного обращения" else "Set profile form for accurate phrasing"
    }
}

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
    val view = LocalView.current
    val copy = remember(lang) { astroCopyFor(lang) }
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val isRu = lang == AppLanguage.RU
    var showBirthDateDialog by remember { mutableStateOf(false) }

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
        showBirthDateDialog = true
    }

    val missingFields = missingPersonalProfileFields(name, birthYmd, selectedCity, gender)
    val isProfileIncomplete = missingFields.isNotEmpty()
    val incompleteHintText = if (missingFields.size == 1) {
        buildPersonalSectionSummary(name, birthYmd, selectedCity, gender, lang)
    } else {
        copy.incompleteProfileHint
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(copy.profileSectionTitle, color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp)
            Text(copy.profilePrivacyNote, color = LunariumColors.Muted.copy(alpha = 0.8f), fontSize = 11.sp)
        }
        if (isProfileIncomplete) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LunariumColors.AccentGold.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = incompleteHintText,
                    color = LunariumColors.AccentSilver,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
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
                focusedContainerColor = Color(0x38090B12),
                unfocusedContainerColor = Color(0x38090B12),
                focusedLabelColor = LunariumColors.AccentGold,
                unfocusedLabelColor = LunariumColors.Muted,
                cursorColor = LunariumColors.AccentGold,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(copy.birthDateLabel, color = LunariumColors.Muted, fontSize = 11.sp)
            Text(
                text = birthDisplay,
                color = if (birthYmd != null) LunariumColors.Text else LunariumColors.Muted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = ::openBirthDatePicker,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = CalmProfileActionText,
                    ),
                    border = BorderStroke(1.dp, CalmProfileActionBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(if (birthYmd == null) copy.setBirthDateLabel else copy.changeCityLabel, color = CalmProfileActionText, fontSize = 12.sp)
                }
                if (birthYmd != null) {
                    TextButton(onClick = { onBirthYmdChange(null) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(copy.clearLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(copy.cityLabel, color = LunariumColors.Muted, fontSize = 11.sp)
            Text(
                text = selectedCity?.displayName(isRu) ?: copy.notSetMasculineLabel,
                color = if (selectedCity != null) LunariumColors.Text else LunariumColors.Muted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onOpenCityPicker,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = CalmProfileActionText,
                    ),
                    border = BorderStroke(1.dp, CalmProfileActionBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(if (selectedCity == null) copy.pickCityLabel else copy.changeCityLabel, color = CalmProfileActionText, fontSize = 12.sp)
                }
                if (selectedCity != null) {
                    TextButton(onClick = onClearCity, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(copy.clearLabel, color = LunariumColors.Muted, fontSize = 11.sp)
                    }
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
            Text(
                text = k10cCopy.defaultLensHelperCaption,
                color = LunariumColors.Muted.copy(alpha = 0.85f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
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
                    color = if (selected) Color(0x1FFFFFFF) else Color(0x14FFFFFF),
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
                        Text(
                            text = MyMoonK10gCopy.voicePreview(voice, lang),
                            color = if (selected) LunariumColors.AccentGold.copy(alpha = 0.88f) else LunariumColors.Muted.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 14.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
    if (showBirthDateDialog) {
        SmokyBirthDateDialog(
            initialYmd = birthYmd,
            lang = lang,
            title = if (isRu) "Дата рождения" else "Birth date",
            onConfirm = { y, m, d ->
                LunarCalendarMath.birthNoonMillis(y, m, d) ?: return@SmokyBirthDateDialog
                onBirthYmdChange(String.format(Locale.US, "%04d-%02d-%02d", y, m, d))
            },
            onDismiss = { showBirthDateDialog = false },
            theme = LocalSettingsTheme.current,
        )
    }
}
