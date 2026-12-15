package app.lunarium.ui.screens

import android.app.DatePickerDialog
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.components.MyMoonInsightsCard
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatBirthInputDate
import app.lunarium.ui.i18n.formatPercent
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.launch
import java.util.Calendar

private const val KEY_BIRTH_YMD = "birth_ymd"

@Composable
fun MyMoonScreen(
    strings: LunariumStrings,
    prefs: SharedPreferences,
    birthYmd: String? = null,
    profileName: String = "",
    onBirthYmdSaved: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isRu = strings.lang == AppLanguage.RU
    val astroCopy = remember(strings.lang) { astroCopyFor(strings.lang) }

    var evaluation by remember {
        val savedYmd = birthYmd ?: prefs.getString(KEY_BIRTH_YMD, null)
        val savedNoon = savedYmd?.let { LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false) }
        mutableStateOf(savedNoon?.let { LunarCalendarMath.evaluateBirthDate(it) })
    }
    var inputField by remember {
        val initial = evaluation?.let { formatBirthInputDate(it.year, it.month1Based, it.day, strings.lang) } ?: ""
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }
    var showError by remember { mutableStateOf(false) }

    LaunchedEffect(birthYmd, strings.lang) {
        val syncedYmd = birthYmd ?: prefs.getString(KEY_BIRTH_YMD, null)
        if (syncedYmd != null) {
            val noon = LunarCalendarMath.parseAndValidateBirthDate(syncedYmd, isRussianFormat = false)
            if (noon != null) {
                val res = LunarCalendarMath.evaluateBirthDate(noon)
                evaluation = res
                val updated = formatBirthInputDate(res.year, res.month1Based, res.day, strings.lang)
                inputField = TextFieldValue(text = updated, selection = TextRange(updated.length), composition = null)
                showError = false
            }
        } else {
            evaluation = null
            inputField = TextFieldValue("")
            showError = false
        }
    }

    fun submitInput(raw: String) {
        val noon = LunarCalendarMath.parseAndValidateBirthDate(raw, isRussianFormat = isRu)
        if (noon == null) {
            showError = true
            return
        }
        val result = LunarCalendarMath.evaluateBirthDate(noon)
        evaluation = result
        showError = false
        scope.launch { LunariumHaptics.playBirthdayReveal(view, reducedMotion) }
        prefs.edit().putString(KEY_BIRTH_YMD, result.ymdStorage).apply()
        onBirthYmdSaved(result.ymdStorage)
        val updated = formatBirthInputDate(result.year, result.month1Based, result.day, strings.lang)
        inputField = TextFieldValue(text = updated, selection = TextRange(updated.length), composition = null)
        focusManager.clearFocus()
    }

    fun openPicker() {
        val cal = Calendar.getInstance()
        val initY = evaluation?.year ?: 1995
        val initM0 = (evaluation?.month1Based ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val initD = evaluation?.day ?: cal.get(Calendar.DAY_OF_MONTH)
        val dialog = DatePickerDialog(context, { _, y, m0, d ->
            val noon = LunarCalendarMath.birthNoonMillis(y, m0 + 1, d) ?: return@DatePickerDialog
            val result = LunarCalendarMath.evaluateBirthDate(noon)
            evaluation = result
            showError = false
            scope.launch { LunariumHaptics.playBirthdayReveal(view, reducedMotion) }
            prefs.edit().putString(KEY_BIRTH_YMD, result.ymdStorage).apply()
            onBirthYmdSaved(result.ymdStorage)
            val updated = formatBirthInputDate(y, m0 + 1, d, strings.lang)
            inputField = TextFieldValue(text = updated, selection = TextRange(updated.length), composition = null)
        }, initY, initM0, initD)

        val minCal = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }
        val maxCal = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }
        dialog.datePicker.minDate = minCal.timeInMillis
        dialog.datePicker.maxDate = maxCal.timeInMillis
        dialog.show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(strings.myMoonTitle, color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        if (profileName.isNotBlank()) {
            Text("${astroCopy.personalForPrefix} ${profileName.trim()}", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        GlassCard {
            Text(strings.birthdayTitle, color = LunariumColors.AccentGold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(strings.birthdayHint, color = LunariumColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputField,
                    onValueChange = { next ->
                        val formatted = if (isRu) {
                            LunarCalendarMath.formatAutoHyphenRuInput(next.text, inputField.text)
                        } else {
                            next.text.take(10)
                        }
                        inputField = if (formatted == next.text) {
                            next
                        } else {
                            val cursor = if (isRu) {
                                LunarCalendarMath.mapFormattedCursor(next.text, next.selection.end, formatted)
                            } else {
                                next.selection.end.coerceIn(0, formatted.length)
                            }
                            TextFieldValue(text = formatted, selection = TextRange(cursor), composition = null)
                        }
                        showError = false
                    },
                    placeholder = { Text(strings.birthdayPlaceholder, color = LunariumColors.Muted, fontSize = 14.sp) },
                    singleLine = true,
                    isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitInput(inputField.text) }),
                    trailingIcon = {
                        IconButton(onClick = ::openPicker) {
                            Icon(LunariumIcons.CalendarTab, contentDescription = strings.pickDateCd, tint = LunariumColors.Muted, modifier = Modifier.size(20.dp))
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LunariumColors.Text.copy(alpha = 0.86f),
                        unfocusedTextColor = LunariumColors.Text.copy(alpha = 0.68f),
                        focusedBorderColor = LunariumColors.AccentGold,
                        unfocusedBorderColor = LunariumColors.Border,
                        focusedContainerColor = LunariumColors.SurfaceElevated,
                        unfocusedContainerColor = LunariumColors.SurfaceElevated,
                        cursorColor = LunariumColors.AccentGold,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { submitInput(inputField.text) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.16f), contentColor = LunariumColors.AccentGold),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) { Text(strings.birthdayShow, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }

            if (showError) {
                Spacer(Modifier.height(6.dp))
                Text(strings.birthdayInvalid, color = Color(0xFFFF8A8A), fontSize = 12.sp)
            }

            AnimatedVisibility(visible = evaluation != null, enter = fadeIn(), exit = fadeOut()) {
                evaluation?.let { eval ->
                    Column {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = LunariumColors.Border)
                        Spacer(Modifier.height(14.dp))
                        BirthdayResultBlock(eval, strings)
                    }
                }
            }
        }

        MyMoonInsightsCard(evaluation = evaluation, strings = strings)
    }
}

@Composable
private fun BirthdayResultBlock(eval: BirthDateEvaluation, strings: LunariumStrings) {
    val info = eval.moonInfo
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        MoonDiskCanvas(
            phase = info.phase,
            illum = info.illum,
            diskSize = 112.dp,
            accessibilityLabel = strings.phases[info.nameIndex],
            interactive = false,
            animateIdle = false,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(formatShortDate(eval.noonMillis, strings.lang), color = LunariumColors.Muted, fontSize = 13.sp)
            Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${strings.illum}: ${formatPercent(info.illum)} · ${strings.age}: ${formatAgeDays(info.age, strings)}",
                color = LunariumColors.Muted, fontSize = 12.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = strings.birthdayLines[info.nameIndex],
                color = LunariumColors.AccentGold, fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 18.sp,
            )
        }
    }
}
