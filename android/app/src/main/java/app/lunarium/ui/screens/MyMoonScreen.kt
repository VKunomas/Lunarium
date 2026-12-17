package app.lunarium.ui.screens

import android.app.DatePickerDialog
import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.LunarCalibrationStore
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.components.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.passport.LunarPassportSheet
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val KEY_BIRTH_YMD = "birth_ymd"
private const val MS_PER_DAY_LONG = 86_400_000L

enum class MyMoonSheetKind { PASSPORT, COMPATIBILITY, JOURNAL, LOVED_ONE_FORECAST, BREATHING, BIORHYTHM_DETAIL, TAROT_DETAIL }

@Composable
fun MyMoonScreen(
    strings: LunariumStrings,
    prefs: SharedPreferences,
    birthYmd: String? = null,
    profileName: String = "",
    pureAstronomy: Boolean = false,
    journalCount: Int = 0,
    defaultVerdictLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    hapticsEnabled: Boolean = true,
    activeLens: VerdictFocusLens = defaultVerdictLens,
    journalRefreshTick: Int = 0,
    guidanceVoice: GuidanceVoice = GuidanceVoice.fromKey(prefs.getString("guidance_voice", null)),
    onOpenSettings: () -> Unit = {},
    onActiveLensChange: (VerdictFocusLens) -> Unit = {},
    onVerdictQuoteReady: (String) -> Unit = {},
    onOpenBreathing: (BreathingModeId) -> Unit = {},
    onJournalEntriesChanged: (Int) -> Unit = {},
    onBirthYmdSaved: (String) -> Unit = {},
    onOpenSheet: (MyMoonSheetKind, BirthDateEvaluation?, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isRu = strings.lang == AppLanguage.RU
    val astroCopy = remember(strings.lang) { astroCopyFor(strings.lang) }
    val k10Copy = remember(strings.lang) { myMoonK10CopyFor(strings.lang) }
    val k10bCopy = remember(strings.lang) { myMoonK10bCopyFor(strings.lang) }
    val k10cCopy = remember(strings.lang) { myMoonK10cCopyFor(strings.lang) }
    val calibrationStore = remember(context) { LunarCalibrationStore(context) }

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
    var journalEntries by remember { mutableStateOf(LunarJournalStore.load(context)) }
    var calibrationHistory by remember { mutableStateOf(calibrationStore.loadHistory()) }
    var showCalibrationSheet by remember { mutableStateOf(false) }
    var contextualTarotCalibration by remember { mutableStateOf<LunarCalibrationSnapshot?>(null) }
    var showFooterSanctuary by remember { mutableStateOf(false) }
    var seenTarotSanctuaryCue by remember { mutableStateOf(AmbientCuePrefs.isSeen(prefs, AmbientCueId.TAROT_SANCTUARY)) }

    LaunchedEffect(journalCount, journalRefreshTick) { journalEntries = LunarJournalStore.load(context) }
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
            evaluation = null; inputField = TextFieldValue(""); showError = false
        }
    }

    fun applyResult(result: BirthDateEvaluation) {
        evaluation = result; showError = false
        scope.launch { LunariumHaptics.playBirthdayReveal(view, reducedMotion) }
        prefs.edit().putString(KEY_BIRTH_YMD, result.ymdStorage).apply()
        onBirthYmdSaved(result.ymdStorage)
        val updated = formatBirthInputDate(result.year, result.month1Based, result.day, strings.lang)
        inputField = TextFieldValue(text = updated, selection = TextRange(updated.length), composition = null)
    }

    fun submitInput(raw: String) {
        val noon = LunarCalendarMath.parseAndValidateBirthDate(raw, isRussianFormat = isRu)
        if (noon == null) { showError = true; return }
        applyResult(LunarCalendarMath.evaluateBirthDate(noon)); focusManager.clearFocus()
    }

    fun openPicker() {
        val cal = Calendar.getInstance()
        val initY = evaluation?.year ?: 1995; val initM0 = (evaluation?.month1Based ?: (cal.get(Calendar.MONTH) + 1)) - 1; val initD = evaluation?.day ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, y, m0, d -> LunarCalendarMath.birthNoonMillis(y, m0 + 1, d)?.let { applyResult(LunarCalendarMath.evaluateBirthDate(it)) } }, initY, initM0, initD).apply {
            datePicker.minDate = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
            datePicker.maxDate = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }.timeInMillis
        }.show()
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val currentEval = evaluation
        if (currentEval == null) {
            if (profileName.isNotBlank()) Text("${astroCopy.personalForPrefix} ${profileName.trim()}", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            MyMoonBirthdayInputCard(inputField, showError, isRu, strings, { inputField = it; showError = false }, { submitInput(inputField.text) }, ::openPicker)
            MyMoonEmptyPreview(pureAstronomy = pureAstronomy, copy = k10Copy)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MyMoonEmptyActionButton(k10Copy.journalButton, badgeCount = journalCount, modifier = Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onOpenSheet(MyMoonSheetKind.JOURNAL, null, "") }
                MyMoonEmptyActionButton(k10bCopy.lovedOneButton, modifier = Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onOpenSheet(MyMoonSheetKind.LOVED_ONE_FORECAST, null, "") }
            }
        } else {
            val savedYmd = currentEval.ymdStorage
            val todayMillis = remember { System.currentTimeMillis() }
            val todayDayKey = todayMillis / MS_PER_DAY_LONG
            val todayYmd = remember(todayDayKey) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis)) }
            val synthesis = remember(currentEval.noonMillis, todayDayKey) { PersonalTarotMath.computeDailySynthesis(currentEval.noonMillis, todayMillis) }
            var activeCalibration by remember(todayYmd, calibrationHistory) { mutableStateOf(calibrationStore.loadToday(todayYmd)) }
            val openHeroSheet: (MyMoonSheetKind) -> Unit = { kind -> LunariumHaptics.tickSoftTap(view); onOpenSheet(kind, currentEval, savedYmd) }
            val suggestedMode = remember(activeLens, synthesis) { MyMoonLensVerdictMath.suggestBreathingMode(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), activeLens, synthesis) }

            MyMoonHeroSection(currentEval, synthesis, profileName, strings.lang, gender, strings, k10bCopy, guidanceVoice = guidanceVoice, pureAstronomy = pureAstronomy, copy = k10Copy)
            MyMoonVerdictCard(
                currentEval, synthesis, profileName, todayMillis, pureAstronomy, strings, k10Copy, k10bCopy,
                lang = strings.lang, initialLens = defaultVerdictLens, gender = gender, guidanceVoice = guidanceVoice,
                activeCalibration = activeCalibration, onOpenCalibration = { showCalibrationSheet = true },
                onResetCalibration = { calibrationHistory = calibrationStore.clearToday(todayYmd); activeCalibration = null },
                onActiveLensChange = onActiveLensChange, onVerdictSummaryReady = onVerdictQuoteReady,
            )

            val tarotBlock: @Composable () -> Unit = {
                if (!pureAstronomy) {
                    MyMoonTarotRevealCard(
                        synthesis, k10Copy, k10bCopy, reducedMotion, holdPrompt = k10cCopy.tarotHoldToReveal,
                        mysticDetail = MyMoonK10cVerdictCopy.tarotMysticDetail(strings.lang, gender, synthesis.arcanaIndex),
                        hapticsEnabled = hapticsEnabled, seenSanctuaryCue = seenTarotSanctuaryCue,
                        onOpenDetail = {
                            if (!seenTarotSanctuaryCue) {
                                seenTarotSanctuaryCue = true
                                AmbientCuePrefs.markSeen(prefs, AmbientCueId.TAROT_SANCTUARY)
                            }
                            openHeroSheet(MyMoonSheetKind.TAROT_DETAIL)
                        },
                        lang = strings.lang,
                    )
                }
            }
            val bioBlock: @Composable () -> Unit = {
                MyMoonBiorhythmsSectionCard(synthesis, k10Copy, k10bCopy, lang = strings.lang) { openHeroSheet(MyMoonSheetKind.BIORHYTHM_DETAIL) }
            }
            val breathingBlock: @Composable () -> Unit = {
                MyMoonBreathingCard(suggestedMode, strings.lang, { mode -> LunariumHaptics.tickSoftTap(view); onOpenBreathing(mode) }, guidanceVoice = guidanceVoice, gender = gender)
            }
            if (gender == ProfileGender.MALE) { bioBlock(); breathingBlock(); tarotBlock() } else { tarotBlock(); bioBlock(); breathingBlock() }

            MyMoonEveningEchoCard(strings.lang, gender, strings, k10Copy, onSaved = { count -> journalEntries = LunarJournalStore.load(context); onJournalEntriesChanged(count) }, guidanceVoice = guidanceVoice, activeCalibration = activeCalibration)
            MyMoonLunarPatternCard(journalEntries, strings.lang, gender, strings, calibrationHistory = calibrationHistory)
            MyMoonToolsFooterCard(
                journalCount, strings.lang, k10cCopy,
                { openHeroSheet(MyMoonSheetKind.PASSPORT) },
                { openHeroSheet(MyMoonSheetKind.LOVED_ONE_FORECAST) },
                { openHeroSheet(MyMoonSheetKind.COMPATIBILITY) },
                { openHeroSheet(MyMoonSheetKind.JOURNAL) },
                pureAstronomy = pureAstronomy,
                onOpenTarotSanctuary = if (!pureAstronomy) { { LunariumHaptics.tickSoftTap(view); showFooterSanctuary = true } } else null,
            )
            Text(
                text = MyMoonK10gCopy.settingsFooterHint(strings.lang),
                color = LunariumColors.Muted.copy(alpha = 0.78f), fontSize = 11.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onOpenSettings() }.padding(top = 4.dp, bottom = 8.dp),
            )

            if (showCalibrationSheet) {
                LunarCalibrationSheet(
                    synthesis, todayYmd, strings.lang, guidanceVoice, gender, pureAstronomy, strings, activeCalibration,
                    onSaveSnapshot = { snap -> calibrationHistory = calibrationStore.save(snap); activeCalibration = snap },
                    onResetSnapshot = { calibrationHistory = calibrationStore.clearToday(todayYmd); activeCalibration = null },
                    onLaunchBreathing = { mode -> showCalibrationSheet = false; onOpenBreathing(mode) },
                    onOpenTarotWithCalibration = { snap -> showCalibrationSheet = false; contextualTarotCalibration = snap },
                    onDismiss = { showCalibrationSheet = false },
                )
            }
            if (contextualTarotCalibration != null && !pureAstronomy) {
                LunarTarotSanctuarySheet(
                    synthesis = synthesis, lang = strings.lang, strings = strings,
                    onDismiss = { contextualTarotCalibration = null },
                    gender = gender, guidanceVoice = guidanceVoice,
                    activeCalibration = contextualTarotCalibration,
                    initialTab = TarotSanctuaryTab.SPREADS,
                    initialSpread = TarotSpreadKind.MOMENT_PULSE,
                    hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
                )
            }
            if (showFooterSanctuary && !pureAstronomy) {
                LunarTarotSanctuarySheet(
                    synthesis = synthesis, lang = strings.lang, strings = strings,
                    onDismiss = { showFooterSanctuary = false },
                    gender = gender, guidanceVoice = guidanceVoice,
                    activeCalibration = activeCalibration,
                    initialTab = TarotSanctuaryTab.DAILY,
                    hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
                )
            }
        }
    }
}

@Composable
fun MyMoonModalHost(
    activeSheet: MyMoonSheetKind?, evaluation: BirthDateEvaluation?, birthYmd: String, profileName: String,
    pureAstronomy: Boolean, strings: LunariumStrings, lang: AppLanguage = strings.lang,
    activeLens: VerdictFocusLens = VerdictFocusLens.GENERAL, gender: ProfileGender = ProfileGender.UNSPECIFIED,
    verdictQuote: String? = null, breathingMode: BreathingModeId = BreathingModeId.LUNAR_SLEEP,
    hapticsEnabled: Boolean = true, reducedMotion: Boolean = false,
    activeCalibration: LunarCalibrationSnapshot? = null, guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    onEntriesChanged: (Int) -> Unit, onDismiss: () -> Unit,
) {
    if (activeSheet == null) return
    val context = LocalContext.current
    val copy = remember(lang) { myMoonK10CopyFor(lang) }
    val k10bCopy = remember(lang) { myMoonK10bCopyFor(lang) }
    val modalSynthesis = remember(evaluation?.noonMillis) { evaluation?.let { PersonalTarotMath.computeDailySynthesis(it.noonMillis, System.currentTimeMillis()) } }
    val todayCalibration = remember(activeCalibration, activeSheet) {
        activeCalibration ?: if (activeSheet == MyMoonSheetKind.TAROT_DETAIL) {
            LunarCalibrationStore(context).loadToday(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
        } else null
    }
    when (activeSheet) {
        MyMoonSheetKind.PASSPORT -> evaluation?.let { LunarPassportSheet(it, birthYmd, profileName, strings, copy, onDismiss) }
        MyMoonSheetKind.COMPATIBILITY -> evaluation?.let { LunarCompatibilitySheet(it, birthYmd, pureAstronomy, strings, copy, onDismiss) }
        MyMoonSheetKind.JOURNAL -> LunarJournalSheet(strings, copy, onEntriesChanged, onDismiss, lang, activeLens, gender, verdictQuote)
        MyMoonSheetKind.LOVED_ONE_FORECAST -> MyMoonLovedOneForecastSheet(pureAstronomy, strings, copy, k10bCopy, onDismiss, lang, activeLens, reducedMotion)
        MyMoonSheetKind.BREATHING -> LunarBreathingSheet(breathingMode, lang, gender, hapticsEnabled, reducedMotion, onEntriesChanged, onDismiss)
        MyMoonSheetKind.BIORHYTHM_DETAIL -> modalSynthesis?.let { MyMoonBiorhythmDetailSheet(it, copy, k10bCopy, strings, onDismiss, lang, gender) }
        MyMoonSheetKind.TAROT_DETAIL -> if (!pureAstronomy) modalSynthesis?.let {
            MyMoonTarotDetailSheet(it, copy, k10bCopy, strings, onDismiss, lang, gender, todayCalibration, guidanceVoice, hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion)
        }
    }
}
