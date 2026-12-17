package app.lunarium.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.lunarium.data.UserProfilePrefs
import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.ui.components.CalendarMoonOverlay
import app.lunarium.ui.components.CityPickerDialog
import app.lunarium.ui.components.LunariumSecretsUpwardOverlay
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.MoonDanceDialog
import app.lunarium.ui.components.SettingsDialog
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.screens.MyMoonModalHost
import app.lunarium.ui.screens.MyMoonSheetKind
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateDownloadState
import app.lunarium.widget.LunariumWidgetUpdater

internal enum class ExploreOverlayKind { SKY_ATLAS, TELESCOPE, MOON_DANCE }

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
    updateState: UpdateUiState,
    downloadState: UpdateDownloadState,
    updateActions: UpdateActions,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    userProfile: UserProfileState,
    cities: List<OfflineCity>,
    selectedCity: OfflineCity?,
    exploreOverlay: ExploreOverlayState?,
    showSettings: Boolean,
    showCityPicker: Boolean,
    overlayEpochMillis: Long?,
    lastOverlayMillis: Long,
    showSecrets: Boolean,
    activeMyMoonSheet: MyMoonSheetKind?,
    activeMyMoonEval: BirthDateEvaluation?,
    activeMyMoonYmd: String,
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
) {
    ObservatoryHallsOverlay(
        exploreOverlay = exploreOverlay,
        reducedMotion = reducedMotion,
        selectedCity = selectedCity,
        lang = lang,
        blueSpaceBackdrop = userProfile.blueSpaceBackdrop,
        onShowCityPicker = onShowCityPicker,
        onClearExploreOverlay = onClearExploreOverlay,
    )

    if (showSettings) {
        SettingsDialog(
            strings = strings,
            lang = lang,
            updateState = updateState,
            downloadState = downloadState,
            updateActions = updateActions,
            hapticsEnabled = hapticsEnabled,
            userProfile = userProfile,
            selectedCity = selectedCity,
            onNameChange = { onUserProfileChange(UserProfilePrefs.saveName(context, it)) },
            onBirthYmdChange = {
                onUserProfileChange(UserProfilePrefs.saveBirthYmd(context, it))
                LunarAlarmScheduler.reschedule(context)
            },
            onTogglePureAstronomy = { enabled ->
                onUserProfileChange(UserProfilePrefs.savePureAstronomy(context, enabled))
                LunarAlarmScheduler.reschedule(context)
            },
            onDefaultLensChange = { onUserProfileChange(UserProfilePrefs.saveDefaultVerdictLens(context, it)) },
            onGenderChange = { onUserProfileChange(UserProfilePrefs.saveGender(context, it)) },
            onGuidanceVoiceChange = { onUserProfileChange(UserProfilePrefs.saveGuidanceVoice(context, it)) },
            onToggleBlueSpaceBackdrop = { onUserProfileChange(UserProfilePrefs.saveBlueSpaceBackdrop(context, it)) },
            onOpenCityPicker = onShowCityPicker,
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
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            cities = cities,
            selectedCityId = userProfile.cityId,
            lang = lang,
            onSelectCity = { city ->
                onUserProfileChange(UserProfilePrefs.saveCityId(context, city?.id))
                LunariumWidgetUpdater.updateAll(context)
            },
            onDismiss = onDismissCityPicker,
        )
    }

    CalendarMoonOverlay(
        visible = overlayEpochMillis != null,
        anchorEpochMillis = overlayEpochMillis ?: lastOverlayMillis,
        strings = strings,
        onDismiss = onDismissCalendarOverlay,
    )

    LunariumSecretsUpwardOverlay(
        visible = showSecrets,
        strings = strings,
        onDismiss = onDismissSecrets,
    )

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
        onEntriesChanged = onJournalChanged,
        onDismiss = onDismissMyMoonSheet,
    )
}

private val OBSERVATORY_DARK_VEIL = Color(0xFF04060D)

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
    AnimatedVisibility(
        visible = exploreOverlay != null,
        enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(280, easing = FastOutSlowInEasing)),
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(420, delayMillis = 200, easing = FastOutSlowInEasing)),
    ) {
        Box(Modifier.fillMaxSize().background(OBSERVATORY_DARK_VEIL))
    }

    AnimatedContent(
        targetState = exploreOverlay,
        contentKey = { it?.kind },
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else when {
                initialState == null && targetState != null ->
                    fadeIn(tween(440, delayMillis = 160, easing = FastOutSlowInEasing)) togetherWith ExitTransition.None
                initialState != null && targetState == null ->
                    EnterTransition.None togetherWith fadeOut(tween(380, easing = FastOutSlowInEasing))
                else ->
                    fadeIn(tween(400, delayMillis = 220, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(260, easing = FastOutSlowInEasing))
            }
        },
        label = "observatoryHallTransition",
    ) { state ->
        when (state?.kind) {
            ExploreOverlayKind.SKY_ATLAS -> MoonAstronomySheet(
                state.millis,
                selectedCity,
                lang,
                onShowCityPicker,
                blueSpaceBackdrop = blueSpaceBackdrop,
            ) { onClearExploreOverlay() }
            ExploreOverlayKind.TELESCOPE -> MoonBinocularsOverlay(
                shownMillis = state.millis,
                lang = lang,
                initialFeatureId = state.featureId,
            ) { onClearExploreOverlay() }
            ExploreOverlayKind.MOON_DANCE -> MoonDanceDialog(state.millis, lang) { onClearExploreOverlay() }
            null -> Unit
        }
    }
}
