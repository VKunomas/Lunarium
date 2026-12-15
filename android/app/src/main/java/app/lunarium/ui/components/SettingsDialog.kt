package app.lunarium.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import app.lunarium.domain.astronomy.LunarReminderConfig
import app.lunarium.domain.astronomy.LunarReminderMath
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.notifications.LunarReminderPrefs
import app.lunarium.ui.UpdateUiState
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.notificationCopyFor
import app.lunarium.ui.theme.LunariumColors

@Composable
fun SettingsDialog(
    strings: LunariumStrings,
    lang: AppLanguage,
    updateState: UpdateUiState,
    onSelectLang: (AppLanguage) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val notifCopy = remember(lang) { notificationCopyFor(lang) }
    val initialCfg = remember(context) { LunarReminderPrefs.loadConfig(context) }

    var fullEnabled by remember { mutableStateOf(initialCfg.fullMoonEnabled) }
    var newEnabled by remember { mutableStateOf(initialCfg.newMoonEnabled) }
    var eclipseEnabled by remember { mutableStateOf(initialCfg.eclipseEnabled) }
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

    fun applyReminderChange(full: Boolean, newM: Boolean, eclipse: Boolean, lead: Int) {
        fullEnabled = full; newEnabled = newM; eclipseEnabled = eclipse
        leadHours = LunarReminderConfig.clampLeadHours(lead)
        LunarReminderPrefs.saveTogglesAndLead(context, full, newM, eclipse, leadHours)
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
        val action = pendingEnable
        pendingEnable = null
        permissionDeniedHint = !granted
        if (granted) action?.invoke()
    }

    fun requestEnableWithPermission(enableAction: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingEnable = enableAction
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDeniedHint = false
            enableAction()
        }
    }

    val masterEnabled = fullEnabled || newEnabled || eclipseEnabled
    val currentConfig = LunarReminderConfig(fullEnabled, newEnabled, eclipseEnabled, leadHours, initialCfg.lastFiredEventKey)
    val nextReminder = remember(fullEnabled, newEnabled, eclipseEnabled, leadHours) {
        LunarReminderMath.nextReminder(System.currentTimeMillis(), currentConfig)
    }
    val nextSummary = if (nextReminder != null) {
        "${notifCopy.nextPrefix} ${notifCopy.categoryLabel(nextReminder.category)} · ${formatDateTime(nextReminder.triggerAtMillis, lang)} (${notifCopy.formatLead(nextReminder.leadHours, lang)})"
    } else {
        notifCopy.remindersOff
    }

    val statusText = when {
        updateState.available -> "${strings.updateAvailable}${if (updateState.latestVersion.isNotEmpty()) " v${updateState.latestVersion}" else ""}"
        updateState.status == "checking" -> strings.checking
        updateState.status == "up_to_date" -> strings.upToDate
        updateState.status == "offline" -> strings.updateOffline
        else -> ""
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, LunariumColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(strings.settingsTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.langLabel, color = LunariumColors.Text, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingChip("RU", lang == AppLanguage.RU) { onSelectLang(AppLanguage.RU) }
                        SettingChip("EN", lang == AppLanguage.EN) { onSelectLang(AppLanguage.EN) }
                    }
                }
                HorizontalDivider(color = LunariumColors.Border)
                Text(notifCopy.sectionTitle, color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(notifCopy.masterLabel, color = LunariumColors.Text, fontSize = 14.sp)
                        Text(notifCopy.masterSubtitle, color = LunariumColors.Muted, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                    Switch(
                        checked = masterEnabled,
                        onCheckedChange = { checked ->
                            if (checked) requestEnableWithPermission { applyReminderChange(true, true, true, leadHours) }
                            else applyReminderChange(false, false, false, leadHours)
                        },
                        colors = goldSwitchColors(),
                    )
                }
                Text(notifCopy.leadLabel, color = LunariumColors.Muted, fontSize = 13.sp)
                val presets = notifCopy.leadChips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.take(2).forEach { (hours, label) ->
                            GridChip(label, !showCustomEditor && leadHours == hours, Modifier.weight(1f)) {
                                showCustomEditor = false
                                applyReminderChange(fullEnabled, newEnabled, eclipseEnabled, hours)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val third = presets[2]
                        GridChip(third.second, !showCustomEditor && leadHours == third.first, Modifier.weight(1f)) {
                            showCustomEditor = false
                            applyReminderChange(fullEnabled, newEnabled, eclipseEnabled, third.first)
                        }
                        GridChip(notifCopy.customChipLabel, showCustomEditor || leadHours !in LunarReminderConfig.PRESET_LEAD_HOURS, Modifier.weight(1f)) {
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
                                focusedBorderColor = LunariumColors.AccentGold, unfocusedBorderColor = LunariumColors.Border,
                                focusedContainerColor = LunariumColors.Bg, unfocusedContainerColor = LunariumColors.Bg,
                                cursorColor = LunariumColors.AccentGold,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        )
                        SettingChip(notifCopy.customHoursUnit, !customIsDays) { customIsDays = false }
                        SettingChip(notifCopy.customDaysUnit, customIsDays) { customIsDays = true }
                        OutlinedButton(
                            onClick = { applyCustomLead() },
                            enabled = (customInput.toIntOrNull() ?: 0) > 0,
                            border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text(notifCopy.customApplyLabel, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
                Text(nextSummary, color = if (nextReminder != null) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.sp)
                if (permissionDeniedHint) Text(notifCopy.permissionHint, color = LunariumColors.ScrubGold, fontSize = 11.sp, lineHeight = 15.sp)
                HorizontalDivider(color = LunariumColors.Border)
                Text(strings.updatesTitle.uppercase(), color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.autoUpdate, color = LunariumColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = updateState.autoCheck, onCheckedChange = onToggleAutoUpdate, colors = goldSwitchColors())
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("v${updateState.version}", color = LunariumColors.Muted, fontSize = 13.sp)
                    OutlinedButton(onClick = onCheckUpdatesNow, border = BorderStroke(1.dp, LunariumColors.Border), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(strings.checkNow, color = LunariumColors.Text, fontSize = 13.sp)
                    }
                }
                if (statusText.isNotEmpty()) Text(statusText, color = if (updateState.available) LunariumColors.ScrubGold else LunariumColors.Muted, fontSize = 12.sp)
                if (updateState.available) {
                    Button(onClick = onDownloadUpdate, colors = ButtonDefaults.buttonColors(containerColor = LunariumColors.AccentGold, contentColor = LunariumColors.Bg), modifier = Modifier.fillMaxWidth()) {
                        Text(strings.downloadUpdate, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(color = LunariumColors.Border)
                Text(strings.offlineNote, color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 16.sp)
                Text(strings.credit, color = LunariumColors.Muted, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.close, color = LunariumColors.AccentBlue) }
                }
            }
        }
    }
}

@Composable
private fun goldSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = LunariumColors.AccentGold,
    checkedTrackColor = LunariumColors.AccentGold.copy(alpha = 0.35f),
)

@Composable
private fun GridChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LunariumColors.AccentGold.copy(alpha = 0.2f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) LunariumColors.AccentGold else LunariumColors.Border),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
private fun SettingChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) LunariumColors.AccentGold.copy(alpha = 0.2f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) LunariumColors.AccentGold else LunariumColors.Border),
    ) {
        Text(label, color = if (selected) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
    }
}
