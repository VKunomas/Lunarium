package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale

private val HeroQuietSurface = Color(0xFF141826).copy(alpha = 0.34f)

/**
 * Unified Calm Luxury "My Moon Today" Hero with personal hook, diurnal window, resonance badge & lunar guidance.
 */
@Composable
fun MyMoonHeroSection(
    @Suppress("UNUSED_PARAMETER") evaluation: BirthDateEvaluation,
    synthesis: PersonalDailySynthesis,
    profileName: String,
    lang: AppLanguage,
    gender: ProfileGender,
    strings: LunariumStrings,
    @Suppress("UNUSED_PARAMETER") k10bCopy: MyMoonK10bCopy,
    modifier: Modifier = Modifier,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    pureAstronomy: Boolean = false,
    copy: MyMoonK10Copy? = null,
) {
    val todayInfo = remember(synthesis.todayPhaseIndex, synthesis.lunarDay) {
        MoonCalculator.info(System.currentTimeMillis())
    }
    val todayPhaseName = strings.phases[todayInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    val window = remember { IntradayLunarWindow.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val titlePrefix = MyMoonK10gCopy.heroTitle(lang)
    val headerLabel = if (profileName.isNotBlank()) "$titlePrefix · ${profileName.trim()}" else titlePrefix
    val hookLine = remember(window, guidanceVoice, gender, synthesis.todayPhaseIndex, lang) {
        MyMoonK10gCopy.heroHook(window, guidanceVoice, gender, synthesis.todayPhaseIndex, lang)
    }
    val resonanceBadge = "${MyMoonK10gCopy.resonanceSectionTitle(lang)} · ${synthesis.resonanceScorePercent}%"
    val guidanceLine = remember(copy, synthesis.horoscopeIndex, pureAstronomy) {
        if (pureAstronomy || copy == null || copy.horoscopeThemes.isEmpty()) ""
        else copy.horoscopeThemes[synthesis.horoscopeIndex % copy.horoscopeThemes.size]
    }
    val lunarDayCaption = remember(copy, synthesis.lunarDay) {
        copy?.let { String.format(Locale.US, it.passportLunarDayTemplate, synthesis.lunarDay) }.orEmpty()
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.95.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = headerLabel,
                    color = LunariumColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                Box(
                    modifier = Modifier
                        .background(LunariumColors.AccentGold.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
                        .border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = resonanceBadge,
                        color = LunariumColors.AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MoonDiskCanvas(
                    phase = todayInfo.phase,
                    illum = todayInfo.illum,
                    diskSize = 62.dp,
                    accessibilityLabel = todayPhaseName,
                    interactive = false,
                    animateIdle = false,
                    renderSizePx = 256,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = hookLine,
                        color = LunariumColors.Text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 21.sp,
                    )
                    Text(
                        text = MyMoonK10gCopy.windowTitle(window, lang),
                        color = LunariumColors.AccentSilver,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val techLine = listOfNotNull(
                        "$todayPhaseName · ${formatPercent(todayInfo.illum)}",
                        lunarDayCaption.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Text(
                        text = techLine,
                        color = LunariumColors.Muted,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (guidanceLine.isNotEmpty()) {
                Text(
                    text = guidanceLine,
                    color = LunariumColors.Text.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HeroQuietSurface, RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun MyMoonBirthdayInputCard(
    inputField: TextFieldValue,
    showError: Boolean,
    isRu: Boolean,
    strings: LunariumStrings,
    onFieldChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    Surface(
        color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(strings.birthdayTitle, color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(strings.birthdayHint, color = LunariumColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputField,
                    onValueChange = { next ->
                        val formatted = if (isRu) LunarCalendarMath.formatAutoHyphenRuInput(next.text, inputField.text) else next.text.take(10)
                        onFieldChange(
                            if (formatted == next.text) next else {
                                val cursor = if (isRu) LunarCalendarMath.mapFormattedCursor(next.text, next.selection.end, formatted) else next.selection.end.coerceIn(0, formatted.length)
                                TextFieldValue(text = formatted, selection = TextRange(cursor), composition = null)
                            },
                        )
                    },
                    placeholder = { Text(strings.birthdayPlaceholder, color = LunariumColors.Muted, fontSize = 14.sp) },
                    singleLine = true, isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    trailingIcon = {
                        IconButton(onClick = onOpenPicker) {
                            Icon(LunariumIcons.CalendarTab, contentDescription = strings.pickDateCd, tint = LunariumColors.Muted, modifier = Modifier.size(20.dp))
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LunariumColors.Text.copy(alpha = 0.86f), unfocusedTextColor = LunariumColors.Text.copy(alpha = 0.68f),
                        focusedBorderColor = LunariumColors.AccentGold, unfocusedBorderColor = LunariumColors.Border,
                        focusedContainerColor = LunariumColors.SurfaceElevated, unfocusedContainerColor = LunariumColors.SurfaceElevated,
                        cursorColor = LunariumColors.AccentGold,
                    ),
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onSubmit, shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) { Text(strings.birthdayShow, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
            if (showError) {
                Spacer(Modifier.height(6.dp))
                Text(strings.birthdayInvalid, color = Color(0xFFFF8A8A), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun MyMoonEmptyActionButton(label: String, badgeCount: Int = 0, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.8.dp, LunariumColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.SurfaceElevated.copy(alpha = 0.72f), contentColor = LunariumColors.Text),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp), modifier = modifier,
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (badgeCount > 0) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.background(LunariumColors.AccentGold.copy(alpha = 0.22f), CircleShape).padding(horizontal = 6.dp, vertical = 1.dp)) {
                Text("$badgeCount", color = LunariumColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
