package app.lunarium.ui

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.data.LunarJournalStore
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.ui.companion.*
import app.lunarium.ui.components.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.screens.*
import app.lunarium.ui.sky.*
import app.lunarium.ui.theme.LunariumTheme
import app.lunarium.ui.welcome.rememberK08oOnboardingState
import app.lunarium.widget.LunariumWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"

enum class LunariumTab { MOON, CALENDAR, MOON_WORLD, MY_MOON }

@Composable
fun LunariumApp(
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
    var observatoryLaunchRecorded by rememberSaveable { mutableStateOf(false) }
    var observatoryAccentMode by rememberSaveable { mutableStateOf(OnboardingAccentMode.NONE) }
    val k08oState = rememberK08oOnboardingState(context)
    LaunchedEffect(Unit) {
        if (!observatoryLaunchRecorded) {
            observatoryLaunchRecorded = true
            val (count, tapped) = UserProfilePrefs.recordObservatoryIconLaunch(context); app.lunarium.notifications.LunarReminderPrefs.recordAppVisit(context); k08oState.refreshFromPrefs(context); LunariumWidgetUpdater.updateAll(context)
            observatoryAccentMode = if (reducedMotion) OnboardingAccentMode.NONE else evaluateOnboardingAccent(count, tapped)
        }
    }
    val strings = remember(lang) { stringsFor(lang) }
    val pagerState = remember {
        PagerState(currentPage = (requestedTab ?: LunariumTab.MOON).ordinal) { LunariumTab.entries.size }
    }
    val tabTransition = rememberTabTransitionState(pagerState, reducedMotion)
    val scope = rememberCoroutineScope()
    var overlayEpochMillis by remember { mutableStateOf<Long?>(null) }
    var lastOverlayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exploreOverlay by remember { mutableStateOf<ExploreOverlayState?>(null) }
    var showSettings by remember { mutableStateOf(false) }; var openSettingsTarget by remember { mutableStateOf(SettingsInitialSection.NONE) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showSecrets by remember { mutableStateOf(false) }
    var showCompanionRoom by remember { mutableStateOf(false) }
    var activeMyMoonSheet by remember { mutableStateOf<MyMoonSheetKind?>(null) }
    var activeMyMoonEval by remember { mutableStateOf<BirthDateEvaluation?>(null) }
    var activeMyMoonYmd by remember { mutableStateOf("") }
    var activeTarotLaunch by remember { mutableStateOf(TarotSanctuaryLaunch()) }
    var journalCount by remember { mutableIntStateOf(LunarJournalStore.load(context).size) }
    var journalRefreshTick by remember { mutableIntStateOf(0) }
    var calibrationRefreshTick by remember { mutableIntStateOf(0) }
    var userProfile by remember { mutableStateOf(UserProfilePrefs.load(context)) }
    var showWelcomeOverlay by remember { mutableStateOf(!userProfile.welcomeCompleted) }
    var backupRestoreTick by remember { mutableIntStateOf(0) }
    val backupController = rememberSettingsBackupController(
        lang = lang,
        onPrepareExternalPicker = { (context as? app.lunarium.MainActivity)?.suppressNextBackgroundReset() },
    ) { snap ->
        lang = snap.lang; hapticsEnabled = snap.hapticsEnabled; userProfile = snap.userProfile; journalCount = snap.journalCount
        journalRefreshTick++; calibrationRefreshTick++; backupRestoreTick++; showWelcomeOverlay = !snap.userProfile.welcomeCompleted
    }
    var welcomeWasVisible by remember { mutableStateOf(showWelcomeOverlay) }
    var welcomeCompletedViaSkip by remember { mutableStateOf(false) }
    var tab1MoonCenterPx by remember { mutableStateOf<Offset?>(null) }
    var tab1MoonDiskSizeDp by remember { mutableStateOf<Dp?>(null) }
    var welcomeGlideBirthYmd by remember { mutableStateOf<String?>(null) }
    var welcomeGlideToken by remember { mutableIntStateOf(0) }
    var welcomeChromeAlpha by remember { mutableFloatStateOf(1f) }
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
        overlayEpochMillis = null; exploreOverlay = null; showSettings = false; openSettingsTarget = SettingsInitialSection.NONE; showCityPicker = false; showSecrets = false; activeMyMoonSheet = null; showCompanionRoom = false; k08oState.dismissOverlays()
    }

    fun openObservatoryOverlay(kind: ExploreOverlayKind, millis: Long, featureId: String? = null) {
        UserProfilePrefs.markObservatoryIconTapped(context)
        observatoryAccentMode = OnboardingAccentMode.NONE
        exploreOverlay = ExploreOverlayState(kind, millis, featureId)
    }

    suspend fun navigateToPage(target: Int, animate: Boolean, playHaptic: Boolean) {
        val distance = (target - pagerState.currentPage).absoluteValue
        if (playHaptic && target != lastHapticPage && !(animate && !reducedMotion && distance >= 1)) {
            LunariumHaptics.tickTabSwitch(view)
        }
        lastHapticPage = target
        programmaticTargetPage = target
        try { tabTransition.navigateTo(target, animate, playHaptic) { step, total -> LunariumHaptics.tickTabJumpStep(view, step, total) } }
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
        isScrubbingMoon = false; welcomeGlideToken = 0; welcomeGlideBirthYmd = null; welcomeChromeAlpha = 1f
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
                delay(380L)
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

    LaunchedEffect(showWelcomeOverlay) {
        if (showWelcomeOverlay) { welcomeWasVisible = true; SkyParallaxBridge.suppressForWelcome = true }
        else if (welcomeWasVisible) { delay(1_000L); welcomeWasVisible = false; SkyParallaxBridge.suppressForWelcome = false }
    }
    DisposableEffect(Unit) { onDispose { SkyParallaxBridge.suppressForWelcome = false } }
    var didInitSettle by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.settledPage) {
        if (!didInitSettle) { didInitSettle = true; return@LaunchedEffect }
        val settled = pagerState.settledPage
        val fromJump = tabTransition.isJumping || tabTransition.consumeJumpArrivalSuppression(settled)
        if (settled == LunariumTab.MY_MOON.ordinal && !fromJump) triggerWelcomeDoubleHaptic(haptics, hapticsEnabled)
    }

    val companion = rememberCompanionChromeController(context, prefs, lang, userProfile, backupRestoreTick, showCompanionRoom) { showCompanionRoom = false }
    val currentTab = LunariumTab.entries[pagerState.currentPage]
    val showOverlaySputnik = pagerState.settledPage == LunariumTab.MOON.ordinal || currentTab == LunariumTab.MOON
    val hasModalOverlay = showWelcomeOverlay || exploreOverlay != null || showSettings || showCityPicker || overlayEpochMillis != null || showSecrets || activeMyMoonSheet != null || showCompanionRoom || k08oState.hasModalSheetOpen
    val hideChromeForOverlay = showSecrets || showCompanionRoom || activeMyMoonSheet != null; val hidePagerForOverlay = showSecrets || activeMyMoonSheet != null
    val chromeAlpha by key(overlayResetEpoch) { animateFloatAsState(if (hideChromeForOverlay) 0f else 1f, tween(if (reducedMotion) 0 else 300), label = "overlay_chrome_fade") }
    val pagerAlpha by key(overlayResetEpoch) { animateFloatAsState(if (hidePagerForOverlay) 0f else 1f, tween(if (reducedMotion) 0 else 300), label = "overlay_pager_fade") }

    CompositionLocalProvider(LocalTopObservatoryCueActive provides (observatoryAccentMode == OnboardingAccentMode.FULL_HINT), LocalObservatoryAccentMode provides observatoryAccentMode) {
    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize().skyCometTapPass(enabled = !hasModalOverlay && !reducedMotion, activeTabIndex = pagerState.currentPage)) {
            StarSkyCanvas(tabProgress = tabTransition.smoothStarTabProgress, suppressAmbientHaptics = isScrubbingMoon || hasModalOverlay, drawSputnik = !showOverlaySputnik, sputnikFlybyHapticsAllowed = (currentTab == LunariumTab.MOON && !isScrubbingMoon && !hasModalOverlay), blueSpaceBackdrop = userProfile.blueSpaceBackdrop, skyZoom = 1f, moonPhase = remember(overlayEpochMillis, moonShownMillis) { MoonCalculator.info(overlayEpochMillis ?: moonShownMillis).phase })

            val welcomeReveal = rememberWelcomeRevealAlpha(showWelcomeOverlay, welcomeCompletedViaSkip, reducedMotion); val effectiveChromeAlpha = welcomeReveal * welcomeChromeAlpha
            val chromeLocked = showWelcomeOverlay || welcomeChromeAlpha < 0.5f
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                Box(Modifier.graphicsLayer { alpha = chromeAlpha * effectiveChromeAlpha }.blockTouchesWhen(chromeLocked)) {
                    LunariumTopBar(
                        brand = strings.brand, settingsCd = strings.settingsTitle,
                        hasSeenObservatoryBadge = (observatoryAccentMode == OnboardingAccentMode.NONE), reducedMotion = reducedMotion,
                        skyAtlasCd = if (lang == AppLanguage.RU) "Небесный купол" else "Sky Dome",
                        telescopeCd = if (lang == AppLanguage.RU) "Телескоп" else "Telescope",
                        moonDanceCd = if (lang == AppLanguage.RU) "Танец Луны" else "Moon Dance",
                        onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, moonShownMillis) },
                        onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, moonShownMillis) },
                        onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, moonShownMillis) },
                        showCompanion = companion.showCompanion, companionAwakened = companion.isAwakened, companionIsFlower = companion.isFlower, companionGoldenHalo = companion.goldenHalo, companionCd = companion.contentDescription, onOpenCompanion = { companion.markHeaderHintSeen(); showCompanionRoom = true },
                        onOpenSettings = { openSettingsTarget = SettingsInitialSection.NONE; showSettings = true },
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { alpha = pagerAlpha * welcomeReveal }.blockTouchesWhen(showWelcomeOverlay)) {
                    HorizontalPager(
                        state = pagerState, beyondViewportPageCount = 3, modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = !isScrubbingMoon && !hasModalOverlay && !chromeLocked,
                        flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.32f, snapAnimationSpec = spring(dampingRatio = 1.0f, stiffness = 210f)),
                    ) { page ->
                        CompositionLocalProvider(LocalSkyExclusionTabIndex provides page) {
                        Box(Modifier.fillMaxSize().lunariumTabPageTransform(page, pagerState, tabTransition, 0f, reducedMotion)) {
                            when (LunariumTab.entries[page]) {
                                LunariumTab.MOON -> MoonTodayScreen(
                                    strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                    onScrubActiveChange = { isScrubbingMoon = it }, onOpenReminders = { showSettings = true },
                                    onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, it) },
                                    onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, it) },
                                    onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, it) },
                                    onShownMillisChange = { moonShownMillis = it }, birthYmd = userProfile.birthYmd, perceptionMode = userProfile.perceptionMode,
                                    welcomeGlideFromBirthYmd = welcomeGlideBirthYmd, welcomeGlideToken = welcomeGlideToken,
                                    cinematicChromeAlpha = welcomeChromeAlpha, onCinematicChromeAlphaChange = { welcomeChromeAlpha = it },
                                    onWelcomeGlideConsumed = { welcomeGlideToken = 0; welcomeGlideBirthYmd = null; welcomeChromeAlpha = 1f },
                                    onOpenMyMoon = { scope.launch { navigateToPage(LunariumTab.MY_MOON.ordinal, animate = true, playHaptic = true) } },
                                    welcomeCoversStage = showWelcomeOverlay,
                                    onMoonStageGeometry = { center, diskDp -> if (pagerState.currentPage == LunariumTab.MOON.ordinal && pagerState.currentPageOffsetFraction == 0f) { tab1MoonCenterPx = center; tab1MoonDiskSizeDp = diskDp } },
                                )
                                LunariumTab.CALENDAR -> CalendarScreen(
                                    strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                    onPreviewOnMoon = { millis -> lastOverlayMillis = millis; overlayEpochMillis = millis },
                                    onOpenSkyAtlas = { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, it) },
                                    onOpenTelescope = { openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, it) },
                                    onOpenMoonDance = { openObservatoryOverlay(ExploreOverlayKind.MOON_DANCE, it) },
                                    birthYmd = userProfile.birthYmd, perceptionMode = userProfile.perceptionMode,
                                )
                                LunariumTab.MY_MOON -> MyMoonScreen(
                                    strings = strings, prefs = prefs, birthYmd = userProfile.birthYmd, profileName = userProfile.name,
                                    pureAstronomy = userProfile.pureAstronomy, perceptionMode = userProfile.perceptionMode, journalCount = journalCount,
                                    defaultVerdictLens = userProfile.defaultVerdictLens, gender = userProfile.gender,
                                    hapticsEnabled = hapticsEnabled, activeLens = activeMyMoonLens, journalRefreshTick = journalRefreshTick, calibrationRefreshTick = calibrationRefreshTick,
                                    guidanceVoice = userProfile.guidanceVoice, onOpenSettings = { showSettings = true },
                                    onActiveLensChange = { activeMyMoonLens = it }, onVerdictQuoteReady = { latestVerdictQuote = it },
                                    onOpenBreathing = { mode -> selectedBreathingMode = mode; activeMyMoonSheet = MyMoonSheetKind.BREATHING },
                                    onJournalEntriesChanged = { count -> journalCount = count; journalRefreshTick++; LunariumWidgetUpdater.updateAll(context) },
                                    onBirthYmdSaved = { ymd -> userProfile = UserProfilePrefs.saveBirthYmd(context, ymd); LunarAlarmScheduler.reschedule(context); LunariumWidgetUpdater.updateAll(context) },
                                    onOpenSheet = { kind, eval, ymd -> if (kind == MyMoonSheetKind.TAROT_DETAIL) activeTarotLaunch = TarotSanctuaryLaunch(); activeMyMoonEval = eval; activeMyMoonYmd = ymd; activeMyMoonSheet = kind },
                                    onOpenTarotSanctuary = { eval, ymd, launch -> activeMyMoonEval = eval; activeMyMoonYmd = ymd; activeTarotLaunch = launch; activeMyMoonSheet = MyMoonSheetKind.TAROT_DETAIL },
                                    firstVisitYmd = k08oState.firstVisitYmd, firstWeekStyleLensDone = k08oState.firstWeekStyleLensDone,
                                    onSelectPerceptionMode = { k08oState.applyPerceptionMode(context, it) { p -> userProfile = p } }, onMarkFirstWeekStyleLensDone = { k08oState.markFirstWeekStyleLensDone(context) },
                                    showCompanionInviteCard = companion.showMyMoonInviteCard, onOpenCompanion = { companion.markHeaderHintSeen(); showCompanionRoom = true }, onDismissCompanionInviteCard = { companion.dismissMyMoonInviteCard() },
                                )
                                LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(
                                    strings = strings, pureAstronomy = userProfile.pureAstronomy, onSecretsOverlayChange = { showSecrets = it },
                                    onOpenTelescopeFeature = { featureId -> openObservatoryOverlay(ExploreOverlayKind.TELESCOPE, System.currentTimeMillis(), featureId) },
                                )
                            }
                        }
                        }
                    }
                    CompanionHeaderInviteOverlay(companion.showHeaderInviteHint && !hasModalOverlay && !chromeLocked, lang == AppLanguage.RU, reducedMotion, { companion.markHeaderHintSeen(); showCompanionRoom = true }, { companion.markHeaderHintSeen() })
                }
                Box(Modifier.graphicsLayer { alpha = chromeAlpha * effectiveChromeAlpha }.blockTouchesWhen(chromeLocked)) {
                    LunariumBottomBar(currentTab, strings, tabProgress = tabTransition.smoothStarTabProgress) { tab ->
                        overlayEpochMillis = null
                        scope.launch { navigateToPage(tab.ordinal, animate = true, playHaptic = true) }
                    }
                }
            }

            if (showOverlaySputnik) {
                SputnikPassOverlay(Modifier.fillMaxSize().graphicsLayer { alpha = chromeAlpha * effectiveChromeAlpha }, suppressPasses = showWelcomeOverlay)
            }

            key(overlayResetEpoch) {
                LunariumAppOverlays(
                    context = context, prefs = prefs, lang = lang, strings = strings,
                    hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
                    userProfile = userProfile, cities = cities, selectedCity = selectedCity,
                    exploreOverlay = exploreOverlay, showSettings = showSettings, openSettingsNotifications = openSettingsTarget == SettingsInitialSection.NOTIFICATIONS, openSettingsWidgets = openSettingsTarget == SettingsInitialSection.WIDGETS,
                    showCityPicker = showCityPicker, overlayEpochMillis = overlayEpochMillis,
                    lastOverlayMillis = lastOverlayMillis, showSecrets = showSecrets,
                    activeMyMoonSheet = activeMyMoonSheet, activeMyMoonEval = activeMyMoonEval,
                    activeMyMoonYmd = activeMyMoonYmd, activeTarotLaunch = activeTarotLaunch, activeMyMoonLens = activeMyMoonLens,
                    latestVerdictQuote = latestVerdictQuote, selectedBreathingMode = selectedBreathingMode,
                    onUserProfileChange = { userProfile = it },
                    onLangChange = { lang = it },
                    onHapticsChange = { hapticsEnabled = it },
                    onClearExploreOverlay = { exploreOverlay = null },
                    onShowCityPicker = { showCityPicker = true },
                    onDismissCityPicker = { showCityPicker = false },
                    onDismissSettings = { showSettings = false; openSettingsTarget = SettingsInitialSection.NONE }, onOpenNotificationSettings = { openSettingsTarget = SettingsInitialSection.NOTIFICATIONS; showSettings = true }, onOpenWidgetSettings = { openSettingsTarget = SettingsInitialSection.WIDGETS; showSettings = true }, openSettingsPersonal = openSettingsTarget == SettingsInitialSection.PERSONAL,
                    backupController = backupController, backupRestoreTick = backupRestoreTick,
                    onDiscoveryAction = { t -> routeDiscoveryTarget(t, { openSettingsTarget = it; showSettings = true }, { scope.launch { navigateToPage(LunariumTab.MOON_WORLD.ordinal, true, true); showSecrets = true } }, { openObservatoryOverlay(ExploreOverlayKind.SKY_ATLAS, moonShownMillis) }) { tab -> scope.launch { navigateToPage(tab.ordinal, true, true) } } },
                    onDismissCalendarOverlay = { overlayEpochMillis = null },
                    onDismissSecrets = { showSecrets = false },
                    onDismissMyMoonSheet = { activeMyMoonSheet = null },
                    showCompanionRoom = showCompanionRoom, companionController = companion, onDismissCompanionRoom = { showCompanionRoom = false },
                    onCompanionDeepLink = { link ->
                        handleCompanionDeepLink(link, userProfile, { showCompanionRoom = false }, {}, { activeMyMoonEval = it; activeMyMoonYmd = it.ymdStorage }, { activeTarotLaunch = TarotSanctuaryLaunch() }, { activeMyMoonSheet = it }) {
                            scope.launch { navigateToPage(LunariumTab.MY_MOON.ordinal, animate = true, playHaptic = true) }
                        }
                    },
                    onJournalChanged = { count -> journalCount = count; journalRefreshTick++; LunariumWidgetUpdater.updateAll(context) },
                    onCalibrationChanged = { calibrationRefreshTick++; LunariumWidgetUpdater.updateAll(context) },
                    onOpenBreathing = { mode -> selectedBreathingMode = mode; activeMyMoonSheet = MyMoonSheetKind.BREATHING },
                    onOpenTarotFromCalibration = { eval, ymd, snap -> activeMyMoonEval = eval; activeMyMoonYmd = ymd; activeTarotLaunch = TarotSanctuaryLaunch(TarotSanctuaryTab.SPREADS, TarotSpreadKind.MOMENT_PULSE, snap); activeMyMoonSheet = MyMoonSheetKind.TAROT_DETAIL },
                    showWelcome = showWelcomeOverlay,
                    welcomeCompletedViaSkip = welcomeCompletedViaSkip,
                    isAppResumed = isResumed, isWelcomeGlideActive = welcomeGlideToken > 0, isScrubbingMoon = isScrubbingMoon,
                    isOnMoonTab = currentTab == LunariumTab.MOON, k08oState = k08oState,
                    tab1MoonCenterPx = tab1MoonCenterPx, tab1MoonDiskSizeDp = tab1MoonDiskSizeDp,
                    onCompleteWelcome = { birthYmd ->
                        welcomeCompletedViaSkip = false; k08oState.markWelcomeCompletedInSession(); SkySessionClock.forceFirstLaunchPremiere()
                        UserProfilePrefs.saveBirthYmd(context, birthYmd); userProfile = UserProfilePrefs.saveWelcomeCompleted(context, true)
                        LunarAlarmScheduler.reschedule(context); LunariumWidgetUpdater.updateAll(context)
                        welcomeGlideBirthYmd = birthYmd; welcomeGlideToken += 1
                        if (!reducedMotion) welcomeChromeAlpha = 0f
                        if (pagerState.currentPage != LunariumTab.MOON.ordinal) { lastHapticPage = LunariumTab.MOON.ordinal; tabTransition.snapToPageSync(LunariumTab.MOON.ordinal) }
                        showWelcomeOverlay = false
                    },
                    onSkipWelcome = {
                        welcomeCompletedViaSkip = true; k08oState.markWelcomeCompletedInSession(); app.lunarium.ui.discovery.DiscoveryStore.recordBirthSkipped(context, System.currentTimeMillis())
                        userProfile = UserProfilePrefs.saveWelcomeCompleted(context, true); welcomeChromeAlpha = 1f; showWelcomeOverlay = false
                    },
                    onReplayWelcome = {
                        dismissTransientOverlays()
                        app.lunarium.notifications.LunarReminderPrefs.clearNotificationPermissionPrompted(context); app.lunarium.notifications.LunarReminderPrefs.clearWidgetPromptShown(context); NotificationPromptSessionState.reset(); NotificationPromptSessionState.forceWidgetPreviewAfterReplay = true
                        SkySessionClock.forceFirstLaunchPremiere(); SkyParallaxBridge.suppressForWelcome = true; showWelcomeOverlay = true
                    },
                )
            }
        }
    }
    }
}
