package app.lunarium.ui

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import app.lunarium.ui.haptics.SuppressSkyAmbientHaptics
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
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"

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
    onConsumeRequestedTab: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf(AppLanguage.fromCode(prefs.getString(KEY_LANG, "ru"))) }
    var hapticsEnabled by remember { mutableStateOf(LunariumHaptics.load(context)) }
    LaunchedEffect(Unit) { LunariumHaptics.playWelcomePulse(view, reducedMotion) }
    val strings = remember(lang) { stringsFor(lang) }
    val pagerState = rememberPagerState(
        initialPage = (requestedTab ?: LunariumTab.MOON).ordinal,
        pageCount = { LunariumTab.entries.size },
    )
    val scope = rememberCoroutineScope()
    var overlayEpochMillis by remember { mutableStateOf<Long?>(null) }
    var lastOverlayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exploreOverlay by remember { mutableStateOf<Pair<ExploreOverlayKind, Long>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var userProfile by remember { mutableStateOf(UserProfilePrefs.load(context)) }
    val cities = remember(context) { UserProfilePrefs.loadCities(context) }
    val selectedCity = remember(cities, userProfile.cityId) { OfflineCityMath.findById(cities, userProfile.cityId) }
    var isScrubbingMoon by remember { mutableStateOf(false) }
    var lastHapticPage by remember { mutableIntStateOf(pagerState.currentPage) }
    var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            overlayEpochMillis = null
            val target = requestedTab.ordinal
            if (target != lastHapticPage) {
                lastHapticPage = target
                programmaticTargetPage = target
                LunariumHaptics.tickTabSwitch(view)
            }
            try {
                pagerState.animateScrollToPage(target)
            } finally {
                if (programmaticTargetPage == target) programmaticTargetPage = null
            }
            onConsumeRequestedTab()
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != LunariumTab.MOON.ordinal) {
            isScrubbingMoon = false
        }
        if (pagerState.currentPage != LunariumTab.CALENDAR.ordinal) {
            overlayEpochMillis = null
        }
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
    if (currentTab != LunariumTab.MOON) SuppressSkyAmbientHaptics()

    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            StarSkyCanvas(tabProgress = tabProgress, suppressAmbientHaptics = isScrubbingMoon, drawSputnik = (currentTab != LunariumTab.MOON))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                LunariumTopBar(strings.brand, strings.settingsTitle, updateState.available) { showSettings = true }
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isScrubbingMoon,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.32f,
                        snapAnimationSpec = spring(dampingRatio = 1.0f, stiffness = 210f),
                    ),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            if (!reducedMotion) {
                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                                alpha = 1f - 0.62f * pageOffset
                                val s = 1f - 0.045f * pageOffset
                                scaleX = s
                                scaleY = s
                            }
                        },
                    ) {
                        when (LunariumTab.entries[page]) {
                            LunariumTab.MOON -> MoonTodayScreen(
                                strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                onScrubActiveChange = { isScrubbingMoon = it }, onOpenReminders = { showSettings = true },
                                onOpenSkyAtlas = { exploreOverlay = ExploreOverlayKind.SKY_ATLAS to it },
                                onOpenTelescope = { exploreOverlay = ExploreOverlayKind.TELESCOPE to it }, onOpenMoonDance = { exploreOverlay = ExploreOverlayKind.MOON_DANCE to it },
                            )
                            LunariumTab.CALENDAR -> CalendarScreen(
                                strings = strings, selectedCity = selectedCity, onOpenCityPicker = { showCityPicker = true },
                                onPreviewOnMoon = { millis -> lastOverlayMillis = millis; overlayEpochMillis = millis },
                                onOpenSkyAtlas = { exploreOverlay = ExploreOverlayKind.SKY_ATLAS to it },
                                onOpenTelescope = { exploreOverlay = ExploreOverlayKind.TELESCOPE to it },
                                onOpenMoonDance = { exploreOverlay = ExploreOverlayKind.MOON_DANCE to it },
                            )
                            LunariumTab.MY_MOON -> MyMoonScreen(
                                strings = strings, prefs = prefs, birthYmd = userProfile.birthYmd, profileName = userProfile.name,
                                onBirthYmdSaved = { ymd -> userProfile = UserProfilePrefs.saveBirthYmd(context, ymd) },
                            )
                            LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(strings = strings)
                        }
                    }
                }
                LunariumBottomBar(currentTab, strings) { tab ->
                    overlayEpochMillis = null
                    val target = tab.ordinal
                    if (target != lastHapticPage) {
                        lastHapticPage = target
                        programmaticTargetPage = target
                        LunariumHaptics.tickTabSwitch(view)
                    }
                    scope.launch {
                        try {
                            if (reducedMotion) pagerState.scrollToPage(target)
                            else pagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
                        } finally {
                            if (programmaticTargetPage == target) programmaticTargetPage = null
                        }
                    }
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
