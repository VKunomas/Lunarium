package app.lunarium.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.LunarReminderConfig
import app.lunarium.domain.astronomy.LunarReminderMath
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.notifications.LunarReminderPrefs
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private enum class SettingsSectionId { PERSONAL, NOTIFICATIONS, WIDGETS, HAPTICS, ABOUT }

@Composable
fun SettingsDialog(
    strings: LunariumStrings,
    lang: AppLanguage,
    hapticsEnabled: Boolean,
    userProfile: UserProfileState,
    selectedCity: OfflineCity?,
    onNameChange: (String) -> Unit,
    onBirthYmdChange: (String?) -> Unit,
    onOpenCityPicker: () -> Unit,
    onClearCity: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectLang: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    onTogglePureAstronomy: (Boolean) -> Unit = {},
    onDefaultLensChange: (VerdictFocusLens) -> Unit = {},
    onGenderChange: (ProfileGender) -> Unit = {},
    onToggleBlueSpaceBackdrop: (Boolean) -> Unit = {},
    onGuidanceVoiceChange: (GuidanceVoice) -> Unit = {},
    perceptionMode: PerceptionMode = if (userProfile.pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM,
    onPerceptionModeChange: (PerceptionMode) -> Unit = { onTogglePureAstronomy(it.isPureAstronomy) },
    onReplayWelcome: () -> Unit = {},
    openNotificationsInitially: Boolean = false,
    openWidgetsInitially: Boolean = false,
    openPersonalInitially: Boolean = false,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    var overlayVisible by remember { mutableStateOf(true) }
    var isDismissing by remember { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val requestDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true; overlayVisible = false
            scope.launch {
                delay((if (reducedMotion) MODAL_REDUCED_EXIT_MS else MODAL_EXIT_MS) + 16L)
                currentOnDismiss()
            }
        }
    }
    BackHandler(onBack = requestDismiss)
    val isRu = lang == AppLanguage.RU
    val notifCopy = remember(lang) { notificationCopyFor(lang) }
    val myMoonCopy = remember(lang) { myMoonK10CopyFor(lang) }
    val initialCfg = remember(context) { LunarReminderPrefs.loadConfig(context) }

    val scrollState = rememberScrollState()
    val initSection = when { openPersonalInitially -> SettingsSectionId.PERSONAL; openWidgetsInitially -> SettingsSectionId.WIDGETS; openNotificationsInitially -> SettingsSectionId.NOTIFICATIONS; else -> null }
    var expandedSection by remember(openPersonalInitially, openWidgetsInitially, openNotificationsInitially) { mutableStateOf(initSection) }
    var installedWidgetCount by remember(context) { mutableIntStateOf(installedPreviewWidgetCount(context)) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var personalCardY by remember { mutableIntStateOf(-1) }; var personalCardH by remember { mutableIntStateOf(0) }
    var notifCardY by remember { mutableIntStateOf(-1) }; var notifCardH by remember { mutableIntStateOf(0) }
    var widgetsCardY by remember { mutableIntStateOf(-1) }; var widgetsCardH by remember { mutableIntStateOf(0) }
    LaunchedEffect(initSection) {
        if (initSection != SettingsSectionId.PERSONAL && initSection != SettingsSectionId.WIDGETS && initSection != SettingsSectionId.NOTIFICATIONS) return@LaunchedEffect
        fun targetY() = when (initSection) { SettingsSectionId.PERSONAL -> personalCardY; SettingsSectionId.WIDGETS -> widgetsCardY; else -> notifCardY }
        fun targetH() = when (initSection) { SettingsSectionId.PERSONAL -> personalCardH; SettingsSectionId.WIDGETS -> widgetsCardH; else -> notifCardH }
        val ready = withTimeoutOrNull(450L) { snapshotFlow { viewportHeightPx > 0 && targetH() > 0 && targetY() >= 0 && scrollState.maxValue > 0 }.first { it } } ?: return@LaunchedEffect
        if (!ready) return@LaunchedEffect
        delay(80L)
        scrollState.animateScrollTo((targetY() + targetH() / 2 - viewportHeightPx / 2).coerceIn(0, scrollState.maxValue), animationSpec = tween(if (reducedMotion) 0 else 360))
    }
    LaunchedEffect(expandedSection) {
        if (expandedSection == SettingsSectionId.ABOUT) {
            withTimeoutOrNull(320L) { snapshotFlow { scrollState.maxValue }.collect { max -> if (max > scrollState.value) scrollState.scrollTo(max) } }
            if (scrollState.value < scrollState.maxValue) scrollState.animateScrollTo(scrollState.maxValue, animationSpec = tween(140))
        }
    }
    var fullEnabled by remember { mutableStateOf(initialCfg.fullMoonEnabled) }
    var newEnabled by remember { mutableStateOf(initialCfg.newMoonEnabled) }
    var eclipseEnabled by remember { mutableStateOf(initialCfg.eclipseEnabled) }
    var lunarReturnEnabled by remember { mutableStateOf(initialCfg.lunarReturnEnabled) }
    var dailyPersonalEnabled by remember { mutableStateOf(initialCfg.dailyPersonalEnabled) }
    var dailyPersonalHour by remember { mutableIntStateOf(initialCfg.dailyPersonalHour) }
    var dailySecondEnabled by remember { mutableStateOf(initialCfg.dailySecondImpulseEnabled) }
    var dailySecondHour by remember { mutableIntStateOf(initialCfg.dailySecondImpulseHour) }
    var leadHours by remember { mutableIntStateOf(initialCfg.normalizedLeadHours) }
    val isPreset = initialCfg.normalizedLeadHours in LunarReminderConfig.PRESET_LEAD_HOURS
    var showCustomEditor by remember { mutableStateOf(!isPreset) }
    var customIsDays by remember { mutableStateOf(isPreset || initialCfg.normalizedLeadHours % 24 == 0) }
    var customInput by remember {
        mutableStateOf(
            if (isPreset) "" else if (initialCfg.normalizedLeadHours % 24 == 0) (initialCfg.normalizedLeadHours / 24).toString() else initialCfg.normalizedLeadHours.toString(),
        )
    }
    var permissionDeniedHint by remember { mutableStateOf(false) }
    var pendingEnable by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun toggleSection(id: SettingsSectionId) { expandedSection = if (expandedSection == id) null else id }

    fun applyReminderChange(full: Boolean, newM: Boolean, eclipse: Boolean, lead: Int) {
        fullEnabled = full; newEnabled = newM; eclipseEnabled = eclipse
        leadHours = LunarReminderConfig.clampLeadHours(lead)
        LunarReminderPrefs.saveTogglesAndLead(context, full, newM, eclipse, leadHours)
        LunarAlarmScheduler.reschedule(context)
    }

    fun applyPersonalChange(
        lunarReturn: Boolean, dailyPersonal: Boolean, hour: Int,
        secondEnabled: Boolean = dailySecondEnabled, secondHour: Int = dailySecondHour,
    ) {
        lunarReturnEnabled = lunarReturn; dailyPersonalEnabled = dailyPersonal
        dailyPersonalHour = hour.coerceIn(0, 23); dailySecondEnabled = secondEnabled; dailySecondHour = secondHour.coerceIn(0, 23)
        LunarReminderPrefs.savePersonalConfig(context, lunarReturnEnabled, dailyPersonalEnabled, dailyPersonalHour, dailySecondEnabled, dailySecondHour)
        LunarAlarmScheduler.reschedule(context)
    }

    fun applyCustomLead() {
        val raw = customInput.toIntOrNull() ?: return
        if (raw <= 0) return
        val clamped = (if (customIsDays) raw * 24 else raw).coerceIn(1, LunarReminderConfig.MAX_LEAD_HOURS)
        if (customIsDays && raw * 24 > clamped) customInput = (clamped / 24).toString()
        else if (!customIsDays && raw > clamped) customInput = clamped.toString()
        applyReminderChange(fullEnabled, newEnabled, eclipseEnabled, clamped)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingEnable; pendingEnable = null; permissionDeniedHint = !granted
        if (granted) action?.invoke()
    }

    fun requestEnableWithPermission(enableAction: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingEnable = enableAction; permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDeniedHint = false; enableAction()
        }
    }

    val hasBirthDate = !userProfile.birthYmd.isNullOrBlank()
    val birthNoonMillis = remember(userProfile.birthYmd) {
        userProfile.birthYmd?.let { LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false) }
    }
    val masterEnabled = fullEnabled || newEnabled || eclipseEnabled
    val currentConfig = LunarReminderConfig(
        fullMoonEnabled = fullEnabled, newMoonEnabled = newEnabled, eclipseEnabled = eclipseEnabled,
        leadHours = leadHours, lastFiredEventKey = initialCfg.lastFiredEventKey,
        lunarReturnEnabled = lunarReturnEnabled, dailyPersonalEnabled = dailyPersonalEnabled,
        dailyPersonalHour = dailyPersonalHour, dailySecondImpulseEnabled = dailyPersonalEnabled && dailySecondEnabled,
        dailySecondImpulseHour = dailySecondHour, birthNoonMillis = birthNoonMillis,
        pureAstronomy = userProfile.pureAstronomy, utcOffsetMillis = initialCfg.utcOffsetMillis,
    )
    val nextReminder = remember(currentConfig) {
        LunarReminderMath.nextReminder(System.currentTimeMillis(), currentConfig)
    }
    val nextSummary = if (nextReminder != null) {
        "${notifCopy.nextPrefix} ${notifCopy.categoryLabel(nextReminder.category)} · ${formatDateTime(nextReminder.triggerAtMillis, lang)} (${notifCopy.formatLead(nextReminder.leadHours, lang)})"
    } else notifCopy.remindersOff

    val missingPersonal = missingPersonalProfileFields(userProfile.name, userProfile.birthYmd, selectedCity, userProfile.gender)
    val personalBadge = buildPersonalCompletionBadge(4 - missingPersonal.size, 4, lang)
    val isPersonalIncomplete = missingPersonal.isNotEmpty()
    val personalSummary = buildPersonalSectionSummary(userProfile.name, userProfile.birthYmd, selectedCity, userProfile.gender, lang)
    val notifSummary = if (nextReminder != null) {
        "${notifCopy.categoryLabel(nextReminder.category)} · ${notifCopy.formatLead(nextReminder.leadHours, lang)}"
    } else notifCopy.remindersOff
    val widgetsSummary = if (installedWidgetCount > 0) (if (isRu) "$installedWidgetCount из 2 на экране" else "$installedWidgetCount of 2 on home screen") else (if (isRu) "2 виджета · офлайн" else "2 widgets · offline")
    val hapticsSummary = if (isRu) (if (hapticsEnabled) "Отклик включён" else "Отклик выключен") else (if (hapticsEnabled) "Haptics On" else "Haptics Off")
    val appVersion = app.lunarium.BuildConfig.VERSION_NAME
    val aboutSummary = "${strings.brand} · v$appVersion"

    val settingsTheme = rememberAnimatedSettingsTheme(perceptionMode, reducedMotion)
    CompositionLocalProvider(LocalSettingsTheme provides settingsTheme) {
    LunariumDimmerOverlay(targetState = if (overlayVisible) Unit else null) {
        Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClick = requestDismiss), contentAlignment = Alignment.Center) {
            Surface(
                color = settingsTheme.glass, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, settingsTheme.border),
                modifier = Modifier.fillMaxWidth().safeDrawingPadding().imePadding().padding(horizontal = 12.dp, vertical = 14.dp)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {}),
            ) {
            Column(Modifier.fillMaxWidth().settingsTopGlow(settingsTheme.glow)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(strings.settingsTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    LunariumModalActionPair(topic = ModalHelpTopic.SETTINGS, lang = strings.lang, onClose = requestDismiss)
                }
                Column(
                    modifier = Modifier.weight(1f, fill = false).onGloballyPositioned { viewportHeightPx = it.size.height }
                        .verticalScroll(scrollState).padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsPerceptionModeCard(perceptionMode, lang, onPerceptionModeChange, onReplayWelcome, accent = settingsTheme.accent, border = settingsTheme.border)
                SettingsAccordionCard(
                    title = if (isRu) "Персональное" else "Personal", summary = personalSummary,
                    expanded = expandedSection == SettingsSectionId.PERSONAL, onToggle = { toggleSection(SettingsSectionId.PERSONAL) },
                    accentDot = isPersonalIncomplete && personalBadge == null, badgeText = personalBadge,
                    modifier = Modifier.onGloballyPositioned { personalCardY = it.positionInParent().y.roundToInt(); personalCardH = it.size.height },
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.langLabel, color = LunariumColors.Text, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsPillChip("RU", lang == AppLanguage.RU) { onSelectLang(AppLanguage.RU) }
                            SettingsPillChip("EN", lang == AppLanguage.EN) { onSelectLang(AppLanguage.EN) }
                        }
                    }
                PersonalProfileSection(
                    name = userProfile.name, birthYmd = userProfile.birthYmd, selectedCity = selectedCity, lang = lang,
                    onNameChange = onNameChange, onBirthYmdChange = onBirthYmdChange, onOpenCityPicker = onOpenCityPicker, onClearCity = onClearCity,
                    defaultVerdictLens = userProfile.defaultVerdictLens, gender = userProfile.gender, onDefaultLensChange = onDefaultLensChange,
                    onGenderChange = onGenderChange, guidanceVoice = userProfile.guidanceVoice, onGuidanceVoiceChange = onGuidanceVoiceChange,
                )
                }

                SettingsAccordionCard(
                    title = if (isRu) "Уведомления" else "Notifications", summary = notifSummary,
                    expanded = expandedSection == SettingsSectionId.NOTIFICATIONS,
                    onToggle = { toggleSection(SettingsSectionId.NOTIFICATIONS) },
                    modifier = Modifier.onGloballyPositioned { notifCardY = it.positionInParent().y.roundToInt(); notifCardH = it.size.height },
                ) {
                    SettingsSwitchRow(notifCopy.masterLabel, notifCopy.masterSubtitle, masterEnabled) { checked ->
                        if (checked) requestEnableWithPermission { applyReminderChange(true, true, true, leadHours) }
                        else applyReminderChange(false, false, false, leadHours)
                    }
                    Text(notifCopy.leadLabel, color = LunariumColors.Muted, fontSize = 13.sp)
                    val presets = notifCopy.leadChips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.take(2).forEach { (hours, label) ->
                                SettingsGridChip(label, !showCustomEditor && leadHours == hours, Modifier.weight(1f)) {
                                    showCustomEditor = false; applyReminderChange(fullEnabled, newEnabled, eclipseEnabled, hours)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val third = presets[2]
                            SettingsGridChip(third.second, !showCustomEditor && leadHours == third.first, Modifier.weight(1f)) {
                                showCustomEditor = false; applyReminderChange(fullEnabled, newEnabled, eclipseEnabled, third.first)
                            }
                            SettingsGridChip(notifCopy.customChipLabel, showCustomEditor || leadHours !in LunarReminderConfig.PRESET_LEAD_HOURS, Modifier.weight(1f)) {
                                showCustomEditor = true
                            }
                        }
                    }
                    if (showCustomEditor || leadHours !in LunarReminderConfig.PRESET_LEAD_HOURS) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = customInput,
                                onValueChange = { next -> customInput = next.filter { it.isDigit() }.take(3) },
                                placeholder = { Text("7", color = LunariumColors.Muted, fontSize = 13.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { applyCustomLead() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = LunariumColors.Text, unfocusedTextColor = LunariumColors.Text,
                                    focusedBorderColor = settingsTheme.accent, unfocusedBorderColor = settingsTheme.border,
                                    focusedContainerColor = settingsTheme.trackBg, unfocusedContainerColor = settingsTheme.trackBg, cursorColor = settingsTheme.accent,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            )
                            SettingsPillChip(notifCopy.customHoursUnit, !customIsDays) { customIsDays = false }
                            SettingsPillChip(notifCopy.customDaysUnit, customIsDays) { customIsDays = true }
                            OutlinedButton(
                                onClick = { applyCustomLead() },
                                enabled = (customInput.toIntOrNull() ?: 0) > 0,
                                border = BorderStroke(1.dp, settingsTheme.accent.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) { Text(notifCopy.customApplyLabel, color = settingsTheme.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    HorizontalDivider(color = settingsTheme.border)
                    SettingsImpulseControls(
                        lang = lang, hasBirthDate = hasBirthDate, myMoonCopy = myMoonCopy,
                        lunarReturnEnabled = lunarReturnEnabled, dailyPersonalEnabled = dailyPersonalEnabled, dailyPersonalHour = dailyPersonalHour,
                        dailySecondImpulseEnabled = dailySecondEnabled, dailySecondImpulseHour = dailySecondHour,
                        onToggleLunarReturn = { checked -> if (checked) requestEnableWithPermission { applyPersonalChange(true, dailyPersonalEnabled, dailyPersonalHour) } else applyPersonalChange(false, dailyPersonalEnabled, dailyPersonalHour) },
                        onToggleDailyPersonal = { checked -> if (checked) requestEnableWithPermission { applyPersonalChange(lunarReturnEnabled, true, dailyPersonalHour) } else applyPersonalChange(lunarReturnEnabled, false, dailyPersonalHour) },
                        onSelectFirstHour = { h -> applyPersonalChange(lunarReturnEnabled, dailyPersonalEnabled, h) },
                        onToggleSecondImpulse = { checked -> if (checked) requestEnableWithPermission { applyPersonalChange(lunarReturnEnabled, dailyPersonalEnabled, dailyPersonalHour, true, dailySecondHour) } else applyPersonalChange(lunarReturnEnabled, dailyPersonalEnabled, dailyPersonalHour, false, dailySecondHour) },
                        onSelectSecondHour = { h -> applyPersonalChange(lunarReturnEnabled, dailyPersonalEnabled, dailyPersonalHour, dailySecondEnabled, h) },
                    )
                    Text(nextSummary, color = if (nextReminder != null) settingsTheme.accent else LunariumColors.Muted, fontSize = 12.sp)
                    if (permissionDeniedHint) Text(notifCopy.permissionHint, color = LunariumColors.ScrubGold, fontSize = 11.sp, lineHeight = 15.sp)
                    Text(offlinePrivacyCaption(lang), color = LunariumColors.Muted.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = 15.sp)
                }

                SettingsAccordionCard(
                    title = if (isRu) "Виджеты" else "Widgets", summary = widgetsSummary,
                    expanded = expandedSection == SettingsSectionId.WIDGETS,
                    onToggle = { toggleSection(SettingsSectionId.WIDGETS) },
                    modifier = Modifier.onGloballyPositioned { widgetsCardY = it.positionInParent().y.roundToInt(); widgetsCardH = it.size.height },
                ) {
                    SettingsWidgetsSection(strings = strings, lang = lang, onInstalledCountChange = { installedWidgetCount = it })
                }

                SettingsAccordionCard(
                    title = if (isRu) "Оформление и отклик" else "Haptics & Display", summary = hapticsSummary,
                    expanded = expandedSection == SettingsSectionId.HAPTICS, onToggle = { toggleSection(SettingsSectionId.HAPTICS) },
                ) {
                    SettingsSwitchRow(strings.hapticsLabel, strings.hapticsSubtitle, hapticsEnabled) { checked ->
                        onToggleHaptics(checked)
                        if (checked) LunariumHaptics.tickSoftTap(view)
                    }
                    SettingsSwitchRow(
                        if (isRu) "Синий оттенок космоса" else "Midnight blue cosmos",
                        if (isRu) "По умолчанию — глубокий бархатный чёрный" else "Default is deep velvet black",
                        userProfile.blueSpaceBackdrop,
                        onCheckedChange = onToggleBlueSpaceBackdrop,
                    )
                }

                SettingsAccordionCard(
                    title = if (isRu) "О приложении" else "About", summary = aboutSummary,
                    expanded = expandedSection == SettingsSectionId.ABOUT, onToggle = { toggleSection(SettingsSectionId.ABOUT) },
                    autoBringIntoView = false,
                ) {
                    AboutAppSection(strings = strings, version = appVersion, isRu = isRu)
                }
                }
            }
        }
    }
    }
    }
}
