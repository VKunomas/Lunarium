package app.lunarium.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lunarium.data.UserProfilePrefs
import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.ui.components.CalendarMoonOverlay
import app.lunarium.ui.components.CityPickerDialog
import app.lunarium.ui.components.LunariumSecretsUpwardOverlay
import app.lunarium.ui.components.MODAL_COLLAPSE_ORIGIN
import app.lunarium.ui.components.MODAL_REDUCED_ENTER_MS
import app.lunarium.ui.components.MODAL_REDUCED_EXIT_MS
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.MoonDanceDialog
import app.lunarium.ui.components.OBSERVATORY_DARK_VEIL
import app.lunarium.ui.components.OBSERVATORY_HALLS_EXIT_MS
import app.lunarium.ui.components.PLANETARIUM_DIMMER_EASING
import app.lunarium.ui.components.PostBirthNotificationPermissionGate
import app.lunarium.ui.components.SettingsDialog
import app.lunarium.ui.components.TarotSanctuaryLaunch
import app.lunarium.ui.components.computeModalCollapseMetrics
import app.lunarium.ui.discovery.DiscoveryHost
import app.lunarium.ui.discovery.DiscoveryTarget
import app.lunarium.ui.components.lunariumTopLeftCollapseMask
import app.lunarium.ui.components.rememberAnimatedSettingsTheme
import app.lunarium.ui.components.resolveCalendarTimeZone
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.screens.MyMoonModalHost
import app.lunarium.ui.screens.MyMoonSheetKind
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.welcome.WelcomeFlowOverlay
import app.lunarium.widget.LunariumWidgetUpdater
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal enum class ExploreOverlayKind { SKY_ATLAS, TELESCOPE, MOON_DANCE }
internal enum class SettingsInitialSection { NONE, PERSONAL, WIDGETS, NOTIFICATIONS }

internal data class ExploreOverlayState(
    val kind: ExploreOverlayKind,
    val millis: Long,
    val featureId: String? = null,
)

@Composable
internal fun LunariumAppOverlays(
    context: Context,
    prefs: SharedPreferences,
    lang: AppLanguage,
    strings: LunariumStrings,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    userProfile: UserProfileState,
    cities: List<OfflineCity>,
    selectedCity: OfflineCity?,
    exploreOverlay: ExploreOverlayState?,
    showSettings: Boolean,
    openSettingsNotifications: Boolean = false,
    openSettingsWidgets: Boolean = false,
    openSettingsPersonal: Boolean = false,
    showCityPicker: Boolean,
    overlayEpochMillis: Long?,
    lastOverlayMillis: Long,
    showSecrets: Boolean,
    activeMyMoonSheet: MyMoonSheetKind?,
    activeMyMoonEval: BirthDateEvaluation?,
    activeMyMoonYmd: String,
    activeTarotLaunch: TarotSanctuaryLaunch = TarotSanctuaryLaunch(),
    activeMyMoonLens: VerdictFocusLens,
    latestVerdictQuote: String?,
    selectedBreathingMode: BreathingModeId,
    onUserProfileChange: (UserProfileState) -> Unit,
    onLangChange: (AppLanguage) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onClearExploreOverlay: () -> Unit,
    onShowCityPicker: () -> Unit,
    onDismissCityPicker: () -> Unit,
    onDismissSettings: () -> Unit,
    onDismissCalendarOverlay: () -> Unit,
    onDismissSecrets: () -> Unit,
    onDismissMyMoonSheet: () -> Unit,
    onJournalChanged: (Int) -> Unit,
    onCalibrationChanged: () -> Unit = {},
    onOpenBreathing: (BreathingModeId) -> Unit = {},
    onOpenTarotFromCalibration: (BirthDateEvaluation, String, LunarCalibrationSnapshot) -> Unit = { _, _, _ -> },
    showWelcome: Boolean,
    welcomeCompletedViaSkip: Boolean,
    isAppResumed: Boolean = true,
    isWelcomeGlideActive: Boolean = false,
    isScrubbingMoon: Boolean = false,
    tab1MoonCenterPx: Offset?,
    tab1MoonDiskSizeDp: Dp?,
    onCompleteWelcome: (String) -> Unit,
    onSkipWelcome: () -> Unit,
    onReplayWelcome: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenWidgetSettings: () -> Unit = {},
    onDiscoveryAction: (DiscoveryTarget) -> Unit = {},
) {
    var cityPickerFromSettings by remember { mutableStateOf(false) }
    LaunchedEffect(showCityPicker) { if (!showCityPicker) cityPickerFromSettings = false }

    ObservatoryHallsOverlay(
        exploreOverlay = exploreOverlay,
        reducedMotion = reducedMotion,
        selectedCity = selectedCity,
        lang = lang,
        blueSpaceBackdrop = userProfile.blueSpaceBackdrop,
        onShowCityPicker = { cityPickerFromSettings = false; onShowCityPicker() },
        onClearExploreOverlay = onClearExploreOverlay,
    )

    if (showSettings) {
        SettingsDialog(
            strings = strings,
            lang = lang,
            hapticsEnabled = hapticsEnabled,
            userProfile = userProfile,
            selectedCity = selectedCity,
            onNameChange = { onUserProfileChange(UserProfilePrefs.saveName(context, it)) },
            onBirthYmdChange = {
                onUserProfileChange(UserProfilePrefs.saveBirthYmd(context, it))
                LunarAlarmScheduler.reschedule(context)
                LunariumWidgetUpdater.updateAll(context)
            },
            perceptionMode = userProfile.perceptionMode,
            onPerceptionModeChange = { mode ->
                onUserProfileChange(UserProfilePrefs.savePerceptionMode(context, mode))
                LunarAlarmScheduler.reschedule(context)
                LunariumWidgetUpdater.updateAll(context)
            },
            onReplayWelcome = onReplayWelcome,
            onDefaultLensChange = { onUserProfileChange(UserProfilePrefs.saveDefaultVerdictLens(context, it)) },
            onGenderChange = { onUserProfileChange(UserProfilePrefs.saveGender(context, it)) },
            onGuidanceVoiceChange = { onUserProfileChange(UserProfilePrefs.saveGuidanceVoice(context, it)); LunariumWidgetUpdater.updateAll(context) },
            onToggleBlueSpaceBackdrop = { onUserProfileChange(UserProfilePrefs.saveBlueSpaceBackdrop(context, it)) },
            onOpenCityPicker = { cityPickerFromSettings = true; onShowCityPicker() },
            onClearCity = {
                onUserProfileChange(UserProfilePrefs.saveCityId(context, null))
                LunariumWidgetUpdater.updateAll(context)
            },
            onToggleHaptics = { chosen ->
                onHapticsChange(chosen)
                LunariumHaptics.setEnabled(context, chosen)
            },
            onSelectLang = { chosen ->
                onLangChange(chosen)
                prefs.edit().putString("lang", chosen.code).apply()
                LunariumWidgetUpdater.updateAll(context)
            },
            onDismiss = onDismissSettings,
            openNotificationsInitially = openSettingsNotifications,
            openWidgetsInitially = openSettingsWidgets,
            openPersonalInitially = openSettingsPersonal,
        )
    }

    if (showCityPicker) {
        val cityPickerTheme = if (cityPickerFromSettings) rememberAnimatedSettingsTheme(userProfile.perceptionMode, reducedMotion) else null
        CityPickerDialog(
            cities = cities,
            selectedCityId = userProfile.cityId,
            lang = lang,
            onSelectCity = { city ->
                onUserProfileChange(UserProfilePrefs.saveCityId(context, city?.id))
                LunariumWidgetUpdater.updateAll(context)
            },
            onDismiss = {
                cityPickerFromSettings = false
                onDismissCityPicker()
            },
            theme = cityPickerTheme,
        )
    }

    CalendarMoonOverlay(
        visible = overlayEpochMillis != null,
        anchorEpochMillis = overlayEpochMillis ?: lastOverlayMillis,
        strings = strings,
        onDismiss = onDismissCalendarOverlay,
        timeZone = resolveCalendarTimeZone(selectedCity?.timeZoneId),
    )

    LunariumSecretsUpwardOverlay(
        visible = showSecrets,
        strings = strings,
        onDismiss = onDismissSecrets,
    )

    CompositionLocalProvider(LocalMyMoonTextPalette provides DarkLeatherTextPalette) {
        MyMoonModalHost(
            activeSheet = activeMyMoonSheet,
            evaluation = activeMyMoonEval,
            birthYmd = activeMyMoonYmd,
            profileName = userProfile.name,
            pureAstronomy = userProfile.pureAstronomy,
            strings = strings,
            lang = lang,
            activeLens = activeMyMoonLens,
            gender = userProfile.gender,
            verdictQuote = latestVerdictQuote,
            breathingMode = selectedBreathingMode,
            hapticsEnabled = hapticsEnabled,
            reducedMotion = reducedMotion,
            perceptionMode = userProfile.perceptionMode,
            tarotLaunch = activeTarotLaunch,
            onEntriesChanged = onJournalChanged,
            onDismiss = onDismissMyMoonSheet,
            onCalibrationChanged = onCalibrationChanged,
            onOpenBreathing = onOpenBreathing,
            onOpenTarotFromCalibration = onOpenTarotFromCalibration,
        )
    }

    AnimatedVisibility(
        visible = showWelcome,
        enter = fadeIn(tween(if (reducedMotion) 0 else 320)),
        exit = if (welcomeCompletedViaSkip) fadeOut(tween(if (reducedMotion) 0 else 520, easing = FastOutSlowInEasing)) else ExitTransition.None,
    ) {
        WelcomeFlowOverlay(
            lang = lang,
            strings = strings,
            initialBirthYmd = userProfile.birthYmd,
            reducedMotion = reducedMotion,
            perceptionMode = userProfile.perceptionMode,
            tab1MoonCenterPx = tab1MoonCenterPx,
            tab1MoonDiskSizeDp = tab1MoonDiskSizeDp,
            onCompleteWithBirthDate = onCompleteWelcome,
            onSkip = onSkipWelcome,
        )
    }

    val suppressForModal = showSettings || showCityPicker || showSecrets || overlayEpochMillis != null || activeMyMoonSheet != null || exploreOverlay != null
    PostBirthNotificationPermissionGate(
        context = context,
        lang = lang,
        birthYmd = userProfile.birthYmd,
        showWelcome = showWelcome,
        reducedMotion = reducedMotion,
        isAppResumed = isAppResumed,
        isWelcomeGlideActive = isWelcomeGlideActive,
        isScrubbing = isScrubbingMoon,
        suppressForModal = suppressForModal,
        onOpenNotificationSettings = onOpenNotificationSettings,
        onOpenWidgetSettings = onOpenWidgetSettings,
    )

    DiscoveryHost(
        context = context,
        lang = lang,
        birthYmd = userProfile.birthYmd,
        showWelcome = showWelcome,
        suppressForModal = suppressForModal,
        isAppResumed = isAppResumed,
        isWelcomeGlideActive = isWelcomeGlideActive,
        isScrubbing = isScrubbingMoon,
        reducedMotion = reducedMotion,
        onAction = onDiscoveryAction,
    )
}

@Composable
private fun ObservatoryHallsOverlay(
    exploreOverlay: ExploreOverlayState?,
    reducedMotion: Boolean,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    blueSpaceBackdrop: Boolean,
    onShowCityPicker: () -> Unit,
    onClearExploreOverlay: () -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    var retainedOverlay by remember { mutableStateOf(exploreOverlay) }
    if (exploreOverlay != null) retainedOverlay = exploreOverlay

    val enterVeilAlpha = remember { Animatable(if (exploreOverlay != null) 1f else 0f) }
    val hallEnterAlpha = remember { Animatable(if (exploreOverlay != null) 1f else 0f) }
    val exitProgress = remember { Animatable(0f) }

    LaunchedEffect(exploreOverlay, reducedMotion) {
        if (exploreOverlay != null) {
            if (exitProgress.value > 0f) {
                val rem = (1f - exitProgress.value).coerceIn(0f, 1f)
                enterVeilAlpha.snapTo(rem)
                hallEnterAlpha.snapTo((hallEnterAlpha.value * rem).coerceIn(0f, 1f))
                exitProgress.snapTo(0f)
            }
            if (reducedMotion) {
                coroutineScope {
                    launch { enterVeilAlpha.animateTo(1f, tween(MODAL_REDUCED_ENTER_MS)) }
                    launch { hallEnterAlpha.animateTo(1f, tween(MODAL_REDUCED_ENTER_MS)) }
                }
            } else {
                coroutineScope {
                    launch { enterVeilAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
                    launch { hallEnterAlpha.animateTo(1f, tween(460, easing = FastOutSlowInEasing)) }
                }
            }
        } else if (retainedOverlay != null) {
            LunariumHaptics.tickSoftTap(view)
            exitProgress.snapTo(0f); enterVeilAlpha.snapTo(1f); hallEnterAlpha.snapTo(1f)
            val exitDuration = if (reducedMotion) MODAL_REDUCED_EXIT_MS else OBSERVATORY_HALLS_EXIT_MS
            exitProgress.animateTo(1f, tween(exitDuration, easing = PLANETARIUM_DIMMER_EASING))
            enterVeilAlpha.snapTo(0f); hallEnterAlpha.snapTo(0f); exitProgress.snapTo(0f)
            retainedOverlay = null
        }
    }

    val activeOverlay = retainedOverlay ?: return
    val p = exitProgress.value
    val collapse = computeModalCollapseMetrics(
        exitProgress = p,
        reducedMotion = reducedMotion,
        dismissViaSwipe = false,
        contentFadeEnd = 1f,
    )
    val veilAlpha = if (p > 0f) (if (reducedMotion) 1f - p else 1f) else enterVeilAlpha.value
    val hallAlpha = hallEnterAlpha.value * collapse.contentAlpha

    Box(
        modifier = Modifier
            .fillMaxSize()
            .lunariumTopLeftCollapseMask(
                exitProgress = p,
                statusBarTopPx = statusBarTopPx,
                reducedMotion = reducedMotion,
                dismissViaSwipe = false,
                veilColor = OBSERVATORY_DARK_VEIL,
                showLuminousSilhouette = false,
            ),
    ) {
        Box(Modifier.fillMaxSize().background(OBSERVATORY_DARK_VEIL.copy(alpha = veilAlpha.coerceIn(0f, 1f))))
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = hallAlpha.coerceIn(0f, 1f)
                scaleX = collapse.scale; scaleY = collapse.scale
                transformOrigin = if (reducedMotion) TransformOrigin.Center else MODAL_COLLAPSE_ORIGIN
                translationX = collapse.translationXDp.dp.toPx(); translationY = collapse.translationYDp.dp.toPx()
            },
        ) {
            AnimatedContent(
                targetState = activeOverlay,
                contentKey = { it.kind },
                transitionSpec = {
                    if (reducedMotion) EnterTransition.None togetherWith ExitTransition.None
                    else fadeIn(tween(400, delayMillis = 160, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(260, easing = FastOutSlowInEasing))
                },
                label = "observatoryHallTransition",
            ) { state ->
                when (state.kind) {
                    ExploreOverlayKind.SKY_ATLAS -> MoonAstronomySheet(state.millis, selectedCity, lang, onShowCityPicker, blueSpaceBackdrop) { onClearExploreOverlay() }
                    ExploreOverlayKind.TELESCOPE -> MoonBinocularsOverlay(state.millis, lang, state.featureId) { onClearExploreOverlay() }
                    ExploreOverlayKind.MOON_DANCE -> MoonDanceDialog(state.millis, lang) { onClearExploreOverlay() }
                }
            }
        }
    }
}
