package app.lunarium.ui.screens

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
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
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.LunarCalibrationStore
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.components.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.passport.LunarPassportSheet
import app.lunarium.ui.sky.excludeFromSkyTaps
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.myMoonPaletteFor
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val KEY_BIRTH_YMD = "birth_ymd"
private val sharedTodayMillisState = mutableLongStateOf(System.currentTimeMillis())

private fun refreshSharedTodayMillisIfDayChanged() {
    val now = System.currentTimeMillis()
    if (PersonalTarotMath.localDayIndex(now) != PersonalTarotMath.localDayIndex(sharedTodayMillisState.longValue)) sharedTodayMillisState.longValue = now
}

@Composable
private fun rememberSharedLocalTodayMillis(): Long {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { refreshSharedTodayMillisIfDayChanged() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refreshSharedTodayMillisIfDayChanged() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return sharedTodayMillisState.longValue
}

enum class MyMoonSheetKind { PASSPORT, COMPATIBILITY, JOURNAL, LOVED_ONE_FORECAST, BREATHING, BIORHYTHM_DETAIL, TAROT_DETAIL, CALIBRATION }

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
    calibrationRefreshTick: Int = 0,
    guidanceVoice: GuidanceVoice = GuidanceVoice.fromKey(prefs.getString("guidance_voice", null)),
    onOpenSettings: () -> Unit = {},
    onActiveLensChange: (VerdictFocusLens) -> Unit = {},
    onVerdictQuoteReady: (String) -> Unit = {},
    onOpenBreathing: (BreathingModeId) -> Unit = {},
    onJournalEntriesChanged: (Int) -> Unit = {},
    onBirthYmdSaved: (String) -> Unit = {},
    onOpenSheet: (MyMoonSheetKind, BirthDateEvaluation?, String) -> Unit = { _, _, _ -> },
    onOpenTarotSanctuary: (BirthDateEvaluation, String, TarotSanctuaryLaunch) -> Unit = { e, y, _ -> onOpenSheet(MyMoonSheetKind.TAROT_DETAIL, e, y) },
    perceptionMode: PerceptionMode = if (pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM,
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
    val copyCoreStore = remember(context) { CopyCoreStore(context) }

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
    var showBirthPicker by remember { mutableStateOf(false) }
    var seenTarotSanctuaryCue by remember { mutableStateOf(AmbientCuePrefs.isSeen(prefs, AmbientCueId.TAROT_SANCTUARY)) }

    LaunchedEffect(journalCount, journalRefreshTick) { journalEntries = LunarJournalStore.load(context) }
    LaunchedEffect(calibrationRefreshTick) { calibrationHistory = calibrationStore.loadHistory() }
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
        showBirthPicker = true
    }

    CompositionLocalProvider(
        LocalMyMoonTextPalette provides myMoonPaletteFor(perceptionMode),
    ) {
        val textPalette = LocalMyMoonTextPalette.current
        Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val currentEval = evaluation
        if (currentEval == null) {
            if (profileName.isNotBlank()) Text("${astroCopy.personalForPrefix} ${profileName.trim()}", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_input")) {
                MyMoonBirthdayInputCard(inputField, showError, isRu, strings, { inputField = it; showError = false }, { submitInput(inputField.text) }, ::openPicker, pureAstronomy = pureAstronomy)
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_empty_preview")) {
                MyMoonEmptyPreview(pureAstronomy = pureAstronomy, copy = k10Copy)
            }
            Row(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_empty_actions"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MyMoonEmptyActionButton(k10Copy.journalButton, badgeCount = journalCount, modifier = Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onOpenSheet(MyMoonSheetKind.JOURNAL, null, "") }
                MyMoonEmptyActionButton(k10bCopy.lovedOneButton, modifier = Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onOpenSheet(MyMoonSheetKind.LOVED_ONE_FORECAST, null, "") }
            }
        } else {
            val savedYmd = currentEval.ymdStorage
            val todayMillis = rememberSharedLocalTodayMillis()
            val todayDayKey = PersonalTarotMath.localDayIndex(todayMillis)
            val todayYmd = remember(todayDayKey) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis)) }
            val synthesis = remember(currentEval.noonMillis, todayDayKey) { PersonalTarotMath.computeDailySynthesis(currentEval.noonMillis, todayMillis) }
            var revealedDailyYmd by remember { mutableStateOf(app.lunarium.data.UserProfilePrefs.loadTarotRevealedDailyYmd(context)) }
            var tarotTurnedEnabled by remember { mutableStateOf(app.lunarium.data.UserProfilePrefs.loadTarotTurnedAspect(context)) }
            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == "tarot_turned_aspect") tarotTurnedEnabled = app.lunarium.data.UserProfilePrefs.loadTarotTurnedAspect(context)
                    else if (key == "tarot_revealed_daily_ymd") revealedDailyYmd = app.lunarium.data.UserProfilePrefs.loadTarotRevealedDailyYmd(context)
                }
                prefs.registerOnSharedPreferenceChangeListener(listener); onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            val lunarDay = remember(todayDayKey) { kotlin.math.floor(MoonCalculator.info(todayMillis).age).toInt().coerceIn(0, 29) + 1 }
            val isDailyTurned = remember(synthesis.arcanaIndex, lunarDay, synthesis.resonanceScorePercent, tarotTurnedEnabled) { LunarTarotEngine.computeDailyTurnedFlag(synthesis.arcanaIndex, lunarDay, synthesis.resonanceScorePercent, tarotTurnedEnabled) }
            var activeCalibration by remember(todayYmd, calibrationHistory) { mutableStateOf(calibrationStore.loadToday(todayYmd)) }
            val dailyContext = remember(currentEval.ymdStorage, synthesis, todayDayKey, perceptionMode, guidanceVoice, activeCalibration, copyCoreStore) {
                buildMyMoonDailyContext(context, copyCoreStore, currentEval, synthesis, todayMillis, perceptionMode, guidanceVoice, activeCalibration)
            }
            val openHeroSheet: (MyMoonSheetKind) -> Unit = { kind -> LunariumHaptics.tickSoftTap(view); onOpenSheet(kind, currentEval, savedYmd) }
            val suggestedMode = remember(activeLens, synthesis) { MyMoonLensVerdictMath.suggestBreathingMode(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), activeLens, synthesis) }

            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_hero")) {
                MyMoonHeroSection(currentEval, synthesis, profileName, strings.lang, gender, strings, k10bCopy, guidanceVoice = guidanceVoice, pureAstronomy = pureAstronomy, copy = k10Copy, dailyContext = dailyContext, copyCoreStore = copyCoreStore, perceptionMode = perceptionMode)
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_verdict")) {
                MyMoonVerdictCard(
                    currentEval, synthesis, profileName, todayMillis, pureAstronomy, strings, k10Copy, k10bCopy,
                    lang = strings.lang, initialLens = defaultVerdictLens, gender = gender, guidanceVoice = guidanceVoice,
                    activeCalibration = activeCalibration, onOpenCalibration = { openHeroSheet(MyMoonSheetKind.CALIBRATION) },
                    onResetCalibration = { calibrationHistory = calibrationStore.clearToday(todayYmd); activeCalibration = null; app.lunarium.widget.LunariumWidgetUpdater.updateAll(context) },
                    onActiveLensChange = onActiveLensChange, onVerdictSummaryReady = onVerdictQuoteReady,
                    dailyContext = dailyContext, copyCoreStore = copyCoreStore, perceptionMode = perceptionMode,
                )
            }

            val tarotBlock: @Composable () -> Unit = {
                if (perceptionMode != PerceptionMode.SCIENCE) {
                    Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_tarot")) {
                        MyMoonTarotRevealCard(
                            synthesis, k10Copy, k10bCopy, reducedMotion, holdPrompt = k10cCopy.tarotHoldToReveal,
                            mysticDetail = MyMoonK10cVerdictCopy.tarotMysticDetail(strings.lang, gender, synthesis.arcanaIndex),
                            hapticsEnabled = hapticsEnabled, seenSanctuaryCue = seenTarotSanctuaryCue,
                            initialRevealed = isDailyTarotRevealedForDay(revealedDailyYmd, todayYmd),
                            isTurned = isDailyTurned,
                            onRevealed = { app.lunarium.data.UserProfilePrefs.saveTarotRevealedDailyYmd(context, todayYmd); revealedDailyYmd = todayYmd },
                            onOpenDetail = {
                                if (!seenTarotSanctuaryCue) {
                                    seenTarotSanctuaryCue = true
                                    AmbientCuePrefs.markSeen(prefs, AmbientCueId.TAROT_SANCTUARY)
                                }
                                openHeroSheet(MyMoonSheetKind.TAROT_DETAIL)
                            },
                            pureAstronomy = pureAstronomy,
                            lang = strings.lang,
                        )
                    }
                }
            }
            val bioBlock: @Composable () -> Unit = {
                Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_bio")) {
                    MyMoonBiorhythmsSectionCard(synthesis, k10Copy, k10bCopy, lang = strings.lang, pureAstronomy = pureAstronomy) { openHeroSheet(MyMoonSheetKind.BIORHYTHM_DETAIL) }
                }
            }
            val breathingBlock: @Composable () -> Unit = {
                Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_breathing")) {
                    MyMoonBreathingCard(suggestedMode, strings.lang, { mode -> LunariumHaptics.tickSoftTap(view); onOpenBreathing(mode) }, guidanceVoice = guidanceVoice, gender = gender, pureAstronomy = pureAstronomy, dailyContext = dailyContext, copyCoreStore = copyCoreStore)
                }
            }
            tarotBlock(); bioBlock(); breathingBlock()

            val echoHourNow = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            if (echoHourNow >= 19) {
                Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_echo")) {
                    MyMoonEveningEchoCard(strings.lang, gender, strings, k10Copy, onSaved = { count -> journalEntries = LunarJournalStore.load(context); onJournalEntriesChanged(count) }, guidanceVoice = guidanceVoice, activeCalibration = activeCalibration, pureAstronomy = pureAstronomy, dailyContext = dailyContext, copyCoreStore = copyCoreStore)
                }
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_pattern")) {
                MyMoonLunarPatternCard(journalEntries, strings.lang, gender, strings, calibrationHistory = calibrationHistory, pureAstronomy = pureAstronomy)
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mm_footer")) {
                MyMoonToolsFooterCard(
                    journalCount, strings.lang, k10cCopy,
                    { openHeroSheet(MyMoonSheetKind.PASSPORT) },
                    { openHeroSheet(MyMoonSheetKind.LOVED_ONE_FORECAST) },
                    { openHeroSheet(MyMoonSheetKind.COMPATIBILITY) },
                    { openHeroSheet(MyMoonSheetKind.JOURNAL) },
                    pureAstronomy = pureAstronomy,
                    onOpenTarotSanctuary = {
                        LunariumHaptics.tickSoftTap(view)
                        if (!isDailyTarotRevealedForDay(revealedDailyYmd, todayYmd)) {
                            app.lunarium.data.UserProfilePrefs.saveTarotRevealedDailyYmd(context, todayYmd)
                            revealedDailyYmd = todayYmd
                        }
                        onOpenTarotSanctuary(currentEval, savedYmd, TarotSanctuaryLaunch(TarotSanctuaryTab.DAILY, TarotSpreadKind.MOMENT_PULSE, activeCalibration))
                    },
                )
            }
            Text(
                text = MyMoonK10gCopy.settingsFooterHint(strings.lang),
                color = textPalette.muted.copy(alpha = 0.78f), fontSize = 11.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onOpenSettings() }.padding(top = 4.dp, bottom = 8.dp),
            )
        }
    }
        if (showBirthPicker) {
            SmokyBirthDateDialog(
                initialYmd = evaluation?.ymdStorage ?: birthYmd,
                lang = strings.lang,
                title = if (isRu) "Дата рождения" else "Birth date",
                onConfirm = { y, m, d ->
                    LunarCalendarMath.birthNoonMillis(y, m, d)?.let { applyResult(LunarCalendarMath.evaluateBirthDate(it)) }
                },
                onDismiss = { showBirthPicker = false },
            )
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
    perceptionMode: PerceptionMode = if (pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM,
    tarotLaunch: TarotSanctuaryLaunch = TarotSanctuaryLaunch(),
    onEntriesChanged: (Int) -> Unit, onDismiss: () -> Unit,
    onCalibrationChanged: () -> Unit = {},
    onOpenBreathing: (BreathingModeId) -> Unit = {},
    onOpenTarotFromCalibration: (BirthDateEvaluation, String, LunarCalibrationSnapshot) -> Unit = { _, _, _ -> },
) {
    val activeFullScreenSheet = activeSheet?.takeIf {
        it == MyMoonSheetKind.PASSPORT || it == MyMoonSheetKind.COMPATIBILITY ||
            it == MyMoonSheetKind.JOURNAL || it == MyMoonSheetKind.LOVED_ONE_FORECAST ||
            it == MyMoonSheetKind.BIORHYTHM_DETAIL || it == MyMoonSheetKind.CALIBRATION
    }
    val activeTarotState = if (activeSheet == MyMoonSheetKind.TAROT_DETAIL && evaluation != null) {
        Triple(evaluation, birthYmd, tarotLaunch)
    } else null
    val context = LocalContext.current
    val copy = remember(lang) { myMoonK10CopyFor(lang) }
    val k10bCopy = remember(lang) { myMoonK10bCopyFor(lang) }
    val todayMillis = rememberSharedLocalTodayMillis()
    val todayDayKey = PersonalTarotMath.localDayIndex(todayMillis)
    val todayYmd = remember(todayDayKey) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(todayMillis)) }
    BackHandler(enabled = activeFullScreenSheet != null) { onDismiss() }
    LunariumDimmerOverlay(targetState = activeFullScreenSheet, scrimAlpha = 0.08f) { sheet ->
        when (sheet) {
            MyMoonSheetKind.PASSPORT -> evaluation?.let { LunarPassportSheet(it, birthYmd, profileName, strings, copy, onDismiss) }
            MyMoonSheetKind.COMPATIBILITY -> evaluation?.let { LunarCompatibilitySheet(it, birthYmd, pureAstronomy, strings, copy, onDismiss) }
            MyMoonSheetKind.JOURNAL -> LunarJournalSheet(strings, copy, onEntriesChanged, onDismiss, lang, activeLens, gender, verdictQuote)
            MyMoonSheetKind.LOVED_ONE_FORECAST -> MyMoonLovedOneForecastSheet(pureAstronomy, strings, copy, k10bCopy, onDismiss, lang, activeLens, reducedMotion)
            MyMoonSheetKind.BIORHYTHM_DETAIL -> evaluation?.let { eval ->
                val bioSynth = remember(eval.noonMillis, todayDayKey) { PersonalTarotMath.computeDailySynthesis(eval.noonMillis, todayMillis) }
                MyMoonBiorhythmDetailSheet(bioSynth, copy, k10bCopy, strings, onDismiss, lang, gender)
            }
            MyMoonSheetKind.CALIBRATION -> evaluation?.let { eval ->
                val calStore = remember(context) { LunarCalibrationStore(context) }
                val calSynth = remember(eval.noonMillis, todayDayKey) { PersonalTarotMath.computeDailySynthesis(eval.noonMillis, todayMillis) }
                var sheetCal by remember(todayYmd, activeCalibration) { mutableStateOf(activeCalibration ?: calStore.loadToday(todayYmd)) }
                LaunchedEffect(activeSheet, todayYmd) {
                    if (activeSheet == MyMoonSheetKind.CALIBRATION) sheetCal = activeCalibration ?: calStore.loadToday(todayYmd)
                }
                LunarCalibrationSheet(
                    calSynth, todayYmd, lang, guidanceVoice, gender, pureAstronomy, strings, sheetCal,
                    onSaveSnapshot = { snap -> calStore.save(snap); sheetCal = snap; onCalibrationChanged() },
                    onResetSnapshot = { calStore.clearToday(todayYmd); sheetCal = null; onCalibrationChanged() },
                    onLaunchBreathing = onOpenBreathing,
                    onOpenTarotWithCalibration = { snap -> if (!pureAstronomy) onOpenTarotFromCalibration(eval, birthYmd, snap) },
                    onDismiss = onDismiss,
                )
            }
            else -> Unit
        }
    }
    BackHandler(enabled = activeTarotState != null) { onDismiss() }
    LunariumDimmerOverlay(targetState = activeTarotState, scrimAlpha = 0f) { (eval, ymd, launch) ->
        val tarotSynthesis = remember(eval.noonMillis, todayDayKey) { PersonalTarotMath.computeDailySynthesis(eval.noonMillis, todayMillis) }
        val resolvedCalibration = remember(launch.calibration, activeCalibration, todayYmd) {
            launch.calibration ?: activeCalibration ?: LunarCalibrationStore(context).loadToday(todayYmd)
        }
        MyMoonTarotDetailSheet(
            tarotSynthesis, copy, k10bCopy, strings, onDismiss, lang, gender, resolvedCalibration, guidanceVoice,
            hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
            perceptionMode = perceptionMode, birthYmd = ymd.takeIf { s -> s.isNotBlank() },
            launch = launch.copy(calibration = resolvedCalibration),
        )
    }
    if (activeSheet == null || activeFullScreenSheet != null || activeSheet == MyMoonSheetKind.TAROT_DETAIL) return
    if (activeSheet == MyMoonSheetKind.BREATHING) {
        LunarBreathingSheet(breathingMode, lang, gender, hapticsEnabled, reducedMotion, onEntriesChanged, onDismiss)
    }
}
