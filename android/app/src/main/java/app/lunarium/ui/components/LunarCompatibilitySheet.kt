package app.lunarium.ui.components

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.LunarCompatibilityMath
import app.lunarium.domain.astronomy.LunarCompatibilityResult
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.formatBirthInputDate
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar

@Composable
fun LunarCompatibilitySheet(
    primaryEvaluation: BirthDateEvaluation,
    primaryBirthYmd: String,
    pureAstronomy: Boolean,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val isRu = strings.lang == AppLanguage.RU
    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    var partnerField by remember { mutableStateOf(TextFieldValue("")) }
    var partnerEvaluation by remember { mutableStateOf<BirthDateEvaluation?>(null) }
    var showError by remember { mutableStateOf(false) }

    val compatibilityResult = remember(primaryEvaluation.noonMillis, partnerEvaluation) {
        partnerEvaluation?.let {
            LunarCompatibilityMath.evaluate(primaryEvaluation.noonMillis, it.noonMillis, System.currentTimeMillis())
        }
    }

    fun applyPartnerEvaluation(eval: BirthDateEvaluation) {
        LunariumHaptics.tickSoftTap(view)
        partnerEvaluation = eval
        showError = false
        val formatted = formatBirthInputDate(eval.year, eval.month1Based, eval.day, strings.lang)
        partnerField = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
    }

    fun submitPartnerInput(raw: String) {
        val noon = LunarCalendarMath.parseAndValidateBirthDate(raw, isRussianFormat = isRu)
        if (noon == null) {
            showError = true
            return
        }
        applyPartnerEvaluation(LunarCalendarMath.evaluateBirthDate(noon))
        focusManager.clearFocus()
    }

    fun openPartnerPicker() {
        val cal = Calendar.getInstance()
        val initY = partnerEvaluation?.year ?: 1995
        val initM0 = (partnerEvaluation?.month1Based ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val initD = partnerEvaluation?.day ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, y, m0, d ->
            LunarCalendarMath.birthNoonMillis(y, m0 + 1, d)?.let { noon ->
                applyPartnerEvaluation(LunarCalendarMath.evaluateBirthDate(noon))
            }
        }, initY, initM0, initD).apply {
            datePicker.minDate = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
            datePicker.maxDate = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }.timeInMillis
        }.show()
    }

    val palette = LocalMyMoonTextPalette.current
    val scrimColor = remember(palette) {
        lerp(Color(0xFF050608), palette.elevatedCardSurface.copy(alpha = 1f), 0.58f).copy(alpha = 0.92f)
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(interactionSource = scrimInteraction, indication = null, onClick = onDismiss)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = palette.elevatedCardSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.outerHeroBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(interactionSource = cardInteraction, indication = null, onClick = {}),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(copy.compatTitle, color = LunariumColors.AccentGold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(copy.compatSubtitle, color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    LunariumModalActionPair(topic = ModalHelpTopic.COMPATIBILITY, lang = strings.lang, onClose = onDismiss)
                }

                Text(copy.partnerBirthLabel, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = partnerField,
                        onValueChange = { next ->
                            val formatted = if (isRu) LunarCalendarMath.formatAutoHyphenRuInput(next.text, partnerField.text) else next.text.take(10)
                            partnerField = if (formatted == next.text) {
                                next
                            } else {
                                val cursor = if (isRu) {
                                    LunarCalendarMath.mapFormattedCursor(next.text, next.selection.end, formatted)
                                } else {
                                    next.selection.end.coerceIn(0, formatted.length)
                                }
                                TextFieldValue(text = formatted, selection = TextRange(cursor))
                            }
                            showError = false
                        },
                        placeholder = { Text(strings.birthdayPlaceholder, color = palette.muted, fontSize = 14.sp) },
                        singleLine = true,
                        isError = showError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitPartnerInput(partnerField.text) }),
                        trailingIcon = {
                            IconButton(onClick = ::openPartnerPicker) {
                                Icon(LunariumIcons.CalendarTab, contentDescription = strings.pickDateCd, tint = palette.muted, modifier = Modifier.size(20.dp))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.primary.copy(alpha = 0.9f),
                            unfocusedTextColor = palette.primary.copy(alpha = 0.72f),
                            focusedBorderColor = LunariumColors.AccentGold,
                            unfocusedBorderColor = palette.innerBorder,
                            focusedContainerColor = palette.insetSurface,
                            unfocusedContainerColor = palette.insetSurface,
                            cursorColor = LunariumColors.AccentGold,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { submitPartnerInput(partnerField.text) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.16f), contentColor = LunariumColors.AccentGold),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    ) { Text(copy.compatCalculateButton, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }

                if (showError) {
                    Text(strings.birthdayInvalid, color = Color(0xFFFF8A8A), fontSize = 12.sp)
                }

                val partnerEval = partnerEvaluation
                if (compatibilityResult == null || partnerEval == null) {
                    Text(copy.partnerPickHint, color = palette.muted, fontSize = 13.sp, lineHeight = 18.sp)
                } else {
                    HorizontalDivider(color = palette.divider)
                    CompatibilityResultBlock(primaryEvaluation, primaryBirthYmd, partnerEval, compatibilityResult, pureAstronomy, strings, copy)
                }
            }
        }
    }
}

@Composable
private fun CompatibilityResultBlock(
    primaryEvaluation: BirthDateEvaluation,
    primaryBirthYmd: String,
    partnerEvaluation: BirthDateEvaluation,
    result: LunarCompatibilityResult,
    pureAstronomy: Boolean,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
) {
    val palette = LocalMyMoonTextPalette.current
    val primaryLabel = primaryBirthYmd.ifBlank { formatShortDate(primaryEvaluation.noonMillis, strings.lang) }
    val partnerLabel = formatShortDate(partnerEvaluation.noonMillis, strings.lang)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
        PartnerMoonColumn(result.moonA, primaryLabel, strings, Modifier.weight(1f))
        PartnerMoonColumn(result.moonB, partnerLabel, strings, Modifier.weight(1f))
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("${result.scorePercent}%", color = LunariumColors.AccentGold, fontSize = 36.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
        Text(copy.compatScoreLabel, color = palette.muted, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = String.format(localeFor(strings.lang), copy.compatAngleTemplate, result.phaseAngleDeg),
            color = palette.secondary,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }

    CompatibilityMetricBar(copy.compatPhaseResonance, result.phaseResonancePercent)
    CompatibilityMetricBar(copy.compatIllumBalance, result.illuminationBalancePercent)
    CompatibilityMetricBar(copy.compatBioSync, result.biorhythmSyncPercent)

    val archetypeTitle = copy.archetypeTitles[result.archetype.name].orEmpty()
    val archetypeSummary = if (pureAstronomy) {
        copy.archetypePureAstroSummaries[result.archetype.name].orEmpty()
    } else {
        copy.archetypeSummaries[result.archetype.name].orEmpty()
    }

    Column(
        modifier = Modifier.fillMaxWidth().background(palette.cardSurface, RoundedCornerShape(14.dp))
            .border(0.7.dp, palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(archetypeTitle, color = LunariumColors.AccentGold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(archetypeSummary, color = palette.primary.copy(alpha = 0.88f), fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun PartnerMoonColumn(moon: MoonInfo, dateLabel: String, strings: LunariumStrings, modifier: Modifier = Modifier) {
    val palette = LocalMyMoonTextPalette.current
    val phaseName = strings.phases[moon.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        MoonDiskCanvas(moon.phase, moon.illum, 92.dp, phaseName, interactive = false, animateIdle = false)
        Spacer(Modifier.height(6.dp))
        Text(phaseName, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Text(dateLabel, color = palette.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CompatibilityMetricBar(label: String, percent: Int) {
    val palette = LocalMyMoonTextPalette.current
    val safePct = percent.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = palette.muted, fontSize = 12.sp)
            Text("$safePct%", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.divider)) {
            Box(Modifier.fillMaxWidth(safePct / 100f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(LunariumColors.AccentGold))
        }
    }
}
