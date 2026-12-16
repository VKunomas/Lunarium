package app.lunarium.ui

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.OfflineCityMath
import app.lunarium.ui.components.CalendarMoonOverlay
import app.lunarium.ui.components.CityPickerDialog
import app.lunarium.ui.components.LunariumBottomBar
import app.lunarium.ui.components.LunariumTopBar
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.MoonDanceDialog
import app.lunarium.ui.components.SettingsDialog
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.screens.CalendarScreen
import app.lunarium.ui.screens.MoonTodayScreen
import app.lunarium.ui.screens.MoonWorldPlaceholderTab
import app.lunarium.ui.screens.MyMoonScreen
import app.lunarium.ui.sky.StarSkyCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumTheme
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateDownloadState
import app.lunarium.widget.LunariumWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"
private const val KEY_SEEN_TOP_OBSERVATORY_BADGE = "seen_top_observatory_badge"

enum class LunariumTab { MOON, CALENDAR, MY_MOON, MOON_WORLD }
private enum class ExploreOverlayKind { SKY_ATLAS, TELESCOPE, MOON_DANCE }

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
    val scope = rememberCoroutineScope()
    var overlayEpochMillis by remember { mutableStateOf<Long?>(null) }
    var lastOverlayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exploreOverlay by remember { mutableStateOf<Pair<ExploreOverlayKind, Long>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showSecrets by remember { mutableStateOf(false) }
    var userProfile by remember { mutableStateOf(UserProfilePrefs.load(context)) }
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

    fun dismissTransientOverlays() {
        overlayEpochMillis = null
        exploreOverlay = null
        showSettings = false
        showCityPicker = false
        showSecrets = false
    }

    fun openObservatoryOverlay(kind: ExploreOverlayKind, millis: Long) {
        if (!hasSeenObservatoryBadge) {
            hasSeenObservatoryBadge = true
            prefs.edit().putBoolean(KEY_SEEN_TOP_OBSERVATORY_BADGE, true).apply()
        }
        exploreOverlay = kind to millis
    }

    suspend fun navigateToPage(target: Int, animate: Boolean, playHaptic: Boolean) {
        if (playHaptic && target != lastHapticPage) {
            lastHapticPage = target
            programmaticTargetPage = target
            LunariumHaptics.tickTabSwitch(view)
        } else {
            lastHapticPage = target
            programmaticTargetPage = target
        }
        try {
            if (animate && !reducedMotion) {
                pagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
            } else {
                pagerState.scrollToPage(target)
            }
        } finally {
            if (programmaticTargetPage == target) programmaticTargetPage = null
        }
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

    LaunchedEffect(moonResetSignal) {
        if (moonResetSignal > 0) {
            dismissTransientOverlays()
            isScrubbingMoon = false
            navigateToPage(LunariumTab.MOON.ordinal, animate = false, playHaptic = false)
            welcomePending = true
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
        if (pagerState.currentPage != LunariumTab.MOON_WORLD.ordinal) showSecrets = false
    }
    LaunchedEffect(pagerState.targetPage, programmaticTargetPage) {
        val target = pagerState.targetPage
        if (programmaticTargetPage == null && target != lastHapticPage) {
            lastHapticPage = target
            LunariumHaptics.tickTabSwitch(view)
        }
    }

    val currentTab = LunariumTab.entries[pagerState.currentPage]
    val tabProgress = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val hasModalOverlay = exploreOverlay != null || showSettings || showCityPicker || overlayEpochMillis != null || showSecrets

    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            StarSkyCanvas(tabProgress = tabProgress, suppressAmbientHaptics = isScrubbingMoon || hasModalOverlay, drawSputnik = (currentTab != LunariumTab.MOON))

            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                        userScrollEnabled = !isScrubbingMoon && !hasModalOverlay,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapPositionalThreshold = 0.32f,
                            snapAnimationSpec = spring(dampingRatio = 1.0f, stiffness = 210f),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        Box(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (!reducedMotion) {
                                    val rawOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    val pageOffset = rawOffset.absoluteValue.coerceIn(0f, 1f)
                                    alpha = (1f - 0.68f * pageOffset).coerceIn(0f, 1f)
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
                                    onBirthYmdSaved = { ymd -> userProfile = UserProfilePrefs.saveBirthYmd(context, ymd) },
                                )
                                LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(
                                    strings = strings,
                                    onSecretsOverlayChange = { showSecrets = it },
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

            exploreOverlay?.let { (kind, millis) ->
                when (kind) {
                    ExploreOverlayKind.SKY_ATLAS -> MoonAstronomySheet(millis, selectedCity, lang, { showCityPicker = true }) { exploreOverlay = null }
                    ExploreOverlayKind.TELESCOPE -> MoonBinocularsOverlay(millis, lang) { exploreOverlay = null }
                    ExploreOverlayKind.MOON_DANCE -> MoonDanceDialog(millis, lang) { exploreOverlay = null }
                }
            }

            if (showSettings) {
                SettingsDialog(
                    strings = strings, lang = lang, updateState = updateState, downloadState = downloadState,
                    updateActions = updateActions, hapticsEnabled = hapticsEnabled,
                    userProfile = userProfile, selectedCity = selectedCity,
                    onNameChange = { userProfile = UserProfilePrefs.saveName(context, it) },
                    onBirthYmdChange = { userProfile = UserProfilePrefs.saveBirthYmd(context, it) },
                    onOpenCityPicker = { showCityPicker = true },
                    onClearCity = { userProfile = UserProfilePrefs.saveCityId(context, null); LunariumWidgetUpdater.updateAll(context) },
                    onToggleHaptics = { chosen -> hapticsEnabled = chosen; LunariumHaptics.setEnabled(context, chosen) },
                    onSelectLang = { chosen ->
                        lang = chosen; prefs.edit().putString(KEY_LANG, chosen.code).apply()
                        LunariumWidgetUpdater.updateAll(context)
                    },
                    onDismiss = { showSettings = false },
                )
            }
            if (showCityPicker) {
                CityPickerDialog(
                    cities = cities, selectedCityId = userProfile.cityId, lang = lang,
                    onSelectCity = { city -> userProfile = UserProfilePrefs.saveCityId(context, city?.id); LunariumWidgetUpdater.updateAll(context) },
                    onDismiss = { showCityPicker = false },
                )
            }

            CalendarMoonOverlay(
                visible = overlayEpochMillis != null,
                anchorEpochMillis = overlayEpochMillis ?: lastOverlayMillis,
                strings = strings,
                onDismiss = { overlayEpochMillis = null },
            )
        }
    }
}
