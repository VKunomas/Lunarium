package app.lunarium.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.data.LunarJournalStore
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.OfflineCityMath
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.ui.components.LunariumBottomBar
import app.lunarium.ui.components.LunariumTopBar
import app.lunarium.ui.components.rememberTabTransitionState
import app.lunarium.ui.components.triggerWelcomeDoubleHaptic
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.screens.CalendarScreen
import app.lunarium.ui.screens.MoonTodayScreen
import app.lunarium.ui.screens.MoonWorldPlaceholderTab
import app.lunarium.ui.screens.MyMoonScreen
import app.lunarium.ui.screens.MyMoonSheetKind
import app.lunarium.ui.sky.StarSkyCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumTheme
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateDownloadState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"
private const val KEY_SEEN_TOP_OBSERVATORY_BADGE = "seen_top_observatory_badge"

enum class LunariumTab { MOON, CALENDAR, MOON_WORLD, MY_MOON }

data class UpdateUiState(
    val version: String = "1.0.4",
    val autoCheck: Boolean = false,
    val status: String = "",
    val latestVersion: String = "",
    val available: Boolean = false,
)

@Composable
fun LunariumApp(
    updateState: UpdateUiState,
    downloadState: UpdateDownloadState,
    updateActions: UpdateActions,
    requestedTab: LunariumTab? = null,
    moonResetSignal: Int = 0,
    onConsumeRequestedTab: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf(AppLanguage.fromCode(prefs.getString(KEY_LANG, "ru"))) }
    var hapticsEnabled by remember { mutableStateOf(LunariumHaptics.load(context)) }
    var hasSeenObservatoryBadge by remember { mutableStateOf(prefs.getBoolean(KEY_SEEN_TOP_OBSERVATORY_BADGE, false)) }
    val strings = remember(lang) { stringsFor(lang) }
    val pagerState = remember {
        PagerState(currentPage = (requestedTab ?: LunariumTab.MOON).ordinal) { LunariumTab.entries.size }
    }
    val tabTransition = rememberTabTransitionState(pagerState, reducedMotion)
    val scope = rememberCoroutineScope()
    var overlayEpochMillis by remember { mutableStateOf<Long?>(null) }
    var lastOverlayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exploreOverlay by remember { mutableStateOf<ExploreOverlayState?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showSecrets by remember { mutableStateOf(false) }
    var activeMyMoonSheet by remember { mutableStateOf<MyMoonSheetKind?>(null) }
    var activeMyMoonEval by remember { mutableStateOf<BirthDateEvaluation?>(null) }
    var activeMyMoonYmd by remember { mutableStateOf("") }
    var journalCount by remember { mutableIntStateOf(LunarJournalStore.load(context).size) }
    var journalRefreshTick by remember { mutableIntStateOf(0) }
    var userProfile by remember { mutableStateOf(UserProfilePrefs.load(context)) }
    var activeMyMoonLens by remember(userProfile.defaultVerdictLens) { mutableStateOf(userProfile.defaultVerdictLens) }
    var latestVerdictQuote by remember { mutableStateOf<String?>(null) }
    var selectedBreathingMode by remember { mutableStateOf(BreathingModeId.LUNAR_SLEEP) }
    val cities = remember(context) { UserProfilePrefs.loadCities(context) }
    val selectedCity = remember(cities, userProfile.cityId) { OfflineCityMath.findById(cities, userProfile.cityId) }
    var isScrubbingMoon by remember { mutableStateOf(false) }
    var moonShownMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastHapticPage by remember { mutableIntStateOf(pagerState.currentPage) }
    var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var stoppedSinceResume by remember { mutableStateOf(false) }
    var welcomePending by remember { mutableStateOf(true) }
    var lastHandledMoonReset by remember { mutableIntStateOf(moonResetSignal) }
    var overlayResetEpoch by remember { mutableIntStateOf(0) }

    fun dismissTransientOverlays() {
        overlayEpochMillis = null
        exploreOverlay = null
        showSettings = false
        showCityPicker = false
        showSecrets = false
        activeMyMoonSheet = null
    }

    fun openObservatoryOverlay(kind: ExploreOverlayKind, millis: Long, featureId: String? = null) {
        if (!hasSeenObservatoryBadge) {
            hasSeenObservatoryBadge = true
            prefs.edit().putBoolean(KEY_SEEN_TOP_OBSERVATORY_BADGE, true).apply()
        }
        exploreOverlay = ExploreOverlayState(kind, millis, featureId)
    }

    suspend fun navigateToPage(target: Int, animate: Boolean, playHaptic: Boolean) {
        if (playHaptic && target != lastHapticPage) LunariumHaptics.tickTabSwitch(view)
        lastHapticPage = target
        programmaticTargetPage = target
        try { tabTransition.navigateTo(target, animate = animate) }
        finally { if (programmaticTargetPage == target) programmaticTargetPage = null }
    }

    DisposableEffect(lifecycleOwner) {
        isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> stoppedSinceResume = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_DESTROY -> isResumed = false
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    if (stoppedSinceResume) {
                        stoppedSinceResume = false
                        welcomePending = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (moonResetSignal != lastHandledMoonReset) {
        lastHandledMoonReset = moonResetSignal
        dismissTransientOverlays()
        isScrubbingMoon = false
        overlayResetEpoch++
        if (requestedTab == null) {
            lastHapticPage = LunariumTab.MOON.ordinal
            programmaticTargetPage = null
            tabTransition.snapToPageSync(LunariumTab.MOON.ordinal)
            welcomePending = true
        } else {
            welcomePending = requestedTab == LunariumTab.MOON
        }
    }

    LaunchedEffect(moonResetSignal) {
        if (moonResetSignal > 0 && requestedTab == null &&
            (pagerState.currentPage != LunariumTab.MOON.ordinal || pagerState.currentPageOffsetFraction != 0f)
        ) {
            navigateToPage(LunariumTab.MOON.ordinal, animate = false, playHaptic = false)
        }
    }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            dismissTransientOverlays()
            if (requestedTab != LunariumTab.MOON) welcomePending = false
            navigateToPage(requestedTab.ordinal, animate = !reducedMotion, playHaptic = true)
            onConsumeRequestedTab()
        }
    }

    LaunchedEffect(isResumed, welcomePending, pagerState.currentPage, requestedTab) {
        if (!isResumed || !welcomePending) return@LaunchedEffect
        if (requestedTab != null && requestedTab != LunariumTab.MOON) {
            welcomePending = false
            return@LaunchedEffect
        }
        if (pagerState.currentPage == LunariumTab.MOON.ordinal) {
            welcomePending = false
            scope.launch {
                withFrameNanos { }
                delay(720L)
                if (isResumed && pagerState.currentPage == LunariumTab.MOON.ordinal) {
                    LunariumHaptics.playWelcomePulse(view, reducedMotion)
                }
            }
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != LunariumTab.MOON.ordinal) isScrubbingMoon = false
        if (pagerState.currentPage != LunariumTab.CALENDAR.ordinal) overlayEpochMillis = null
        if (pagerState.currentPage != LunariumTab.MY_MOON.ordinal) activeMyMoonSheet = null
        if (pagerState.currentPage != LunariumTab.MOON_WORLD.ordinal) showSecrets = false
    }
    LaunchedEffect(pagerState.targetPage, programmaticTargetPage) {
        val target = pagerState.targetPage
        if (programmaticTargetPage == null && target != lastHapticPage) {
            lastHapticPage = target
            LunariumHaptics.tickTabSwitch(view)
        }
    }

    var didInitSettle by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.settledPage) {
        if (!didInitSettle) { didInitSettle = true; return@LaunchedEffect }
        if (pagerState.settledPage == LunariumTab.MY_MOON.ordinal) triggerWelcomeDoubleHaptic(haptics, hapticsEnabled)
    }

    val currentTab = LunariumTab.entries[pagerState.currentPage]
    val hasModalOverlay = exploreOverlay != null || showSettings || showCityPicker || overlayEpochMillis != null || showSecrets || activeMyMoonSheet != null
    val chromeAlpha by key(overlayResetEpoch) {
        animateFloatAsState(
            targetValue = if (showSecrets) 0f else 1f,
            animationSpec = tween(if (reducedMotion) 0 else 300),
            label = "secrets_chrome_fade",
        )
    }

    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            StarSkyCanvas(tabProgress = tabTransition.smoothStarTabProgress, suppressAmbientHaptics = isScrubbingMoon || hasModalOverlay, drawSputnik = (currentTab != LunariumTab.MOON), blueSpaceBackdrop = userProfile.blueSpaceBackdrop)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = chromeAlpha }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                LunariumTopBar(
                    brand = strings.brand,
                    settingsCd = strings.settingsTitle,
                    updateAvailable = updateState.available,
                    hasSeenObservatoryBadge = hasSeenObservatoryBadge,
                    reducedMotion = reducedMotion,
                    skyAtlasCd = if (lang == AppLanguage.RU) "Звёздное небо" else "Starry sky",
                    telescopeCd = if (lang == AppLanguage.RU) "Телескоп" else "Telescope",
                    moonDanceCd = if (lang == AppLanguage.RU) "Танец Луны" else "Moon Dance",
                    onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, moonShownMillis) },
                    onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, moonShownMillis) },
                    onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, moonShownMillis) },
                    onOpenSettings = { showSettings = true },
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 2,
                        userScrollEnabled = !isScrubbingMoon && !hasModalOverlay,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapPositionalThreshold = 0.32f,
                            snapAnimationSpec = spring(dampingRatio = 1.0f, stiffness = 210f),
                        ),
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = tabTransition.jumpFadeAlpha; scaleX = tabTransition.jumpScale; scaleY = tabTransition.jumpScale },
                    ) { page ->
                        Box(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (!reducedMotion) {
                                    val rawOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    val pageOffset = rawOffset.absoluteValue.coerceIn(0f, 1f)
                                    alpha = ((1f - 0.68f * pageOffset).coerceIn(0f, 1f)) * tabTransition.intermediatePageAlphaFactor(page)
                                    val s = 1f - 0.085f * pageOffset
                                    scaleX = s
                                    scaleY = s
                                    cameraDistance = 16f * density
                                    rotationY = (-rawOffset * 6.5f).coerceIn(-8f, 8f)
                                    translationX = rawOffset * size.width * 0.10f
                                }
                            },
                        ) {
                            when (LunariumTab.entries[page]) {
                                LunariumTab.MOON -> MoonTodayScreen(
                                    strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                    onScrubActiveChange = { isScrubbingMoon = it }, onOpenReminders = { showSettings = true },
                                    onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, it) },
                                    onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, it) },
                                    onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, it) },
                                    onShownMillisChange = { moonShownMillis = it },
                                )
                                LunariumTab.CALENDAR -> CalendarScreen(
                                    strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                    onPreviewOnMoon = { millis -> lastOverlayMillis = millis; overlayEpochMillis = millis },
                                    onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, it) },
                                    onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, it) },
                                    onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, it) },
                                )
                                LunariumTab.MY_MOON -> MyMoonScreen(
                                    strings = strings, prefs = prefs, birthYmd = userProfile.birthYmd, profileName = userProfile.name,
                                    pureAstronomy = userProfile.pureAstronomy, journalCount = journalCount,
                                    defaultVerdictLens = userProfile.defaultVerdictLens, gender = userProfile.gender,
                                    hapticsEnabled = hapticsEnabled, activeLens = activeMyMoonLens, journalRefreshTick = journalRefreshTick,
                                    guidanceVoice = userProfile.guidanceVoice, onOpenSettings = { showSettings = true },
                                    onActiveLensChange = { activeMyMoonLens = it }, onVerdictQuoteReady = { latestVerdictQuote = it },
                                    onOpenBreathing = { mode -> selectedBreathingMode = mode; activeMyMoonSheet = MyMoonSheetKind.BREATHING },
                                    onJournalEntriesChanged = { count -> journalCount = count; journalRefreshTick++ },
                                    onBirthYmdSaved = { ymd ->
                                        userProfile = UserProfilePrefs.saveBirthYmd(context, ymd)
                                        LunarAlarmScheduler.reschedule(context)
                                    },
                                    onOpenSheet = { kind, eval, ymd ->
                                        activeMyMoonEval = eval; activeMyMoonYmd = ymd; activeMyMoonSheet = kind
                                    },
                                )
                                LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(
                                    strings = strings,
                                    pureAstronomy = userProfile.pureAstronomy,
                                    onSecretsOverlayChange = { showSecrets = it },
                                    onOpenTelescopeFeature = { featureId ->
                                        openObservatoryOverlay(
                                            ExploreOverlayKind.TELESCOPE,
                                            System.currentTimeMillis(),
                                            featureId,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
                LunariumBottomBar(currentTab, strings) { tab ->
                    overlayEpochMillis = null
                    scope.launch { navigateToPage(tab.ordinal, animate = true, playHaptic = true) }
                }
            }

            key(overlayResetEpoch) {
                LunariumAppOverlays(
                    context = context,
                    prefs = prefs,
                    lang = lang,
                    strings = strings,
                    updateState = updateState,
                    downloadState = downloadState,
                    updateActions = updateActions,
                    hapticsEnabled = hapticsEnabled,
                    reducedMotion = reducedMotion,
                    userProfile = userProfile,
                    cities = cities,
                    selectedCity = selectedCity,
                    exploreOverlay = exploreOverlay,
                    showSettings = showSettings,
                    showCityPicker = showCityPicker,
                    overlayEpochMillis = overlayEpochMillis,
                    lastOverlayMillis = lastOverlayMillis,
                    showSecrets = showSecrets,
                    activeMyMoonSheet = activeMyMoonSheet,
                    activeMyMoonEval = activeMyMoonEval,
                    activeMyMoonYmd = activeMyMoonYmd,
                    activeMyMoonLens = activeMyMoonLens,
                    latestVerdictQuote = latestVerdictQuote,
                    selectedBreathingMode = selectedBreathingMode,
                    onUserProfileChange = { userProfile = it },
                    onLangChange = { lang = it },
                    onHapticsChange = { hapticsEnabled = it },
                    onClearExploreOverlay = { exploreOverlay = null },
                    onShowCityPicker = { showCityPicker = true },
                    onDismissCityPicker = { showCityPicker = false },
                    onDismissSettings = { showSettings = false },
                    onDismissCalendarOverlay = { overlayEpochMillis = null },
                    onDismissSecrets = { showSecrets = false },
                    onDismissMyMoonSheet = { activeMyMoonSheet = null },
                    onJournalChanged = { count -> journalCount = count; journalRefreshTick++ },
                )
            }
        }
    }
}
