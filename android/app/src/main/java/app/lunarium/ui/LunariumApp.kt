package app.lunarium.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.screens.CalendarPlaceholderTab
import app.lunarium.ui.screens.MoonTodayScreen
import app.lunarium.ui.screens.MoonWorldPlaceholderTab
import app.lunarium.ui.screens.MyMoonPlaceholderTab
import app.lunarium.ui.sky.StarSkyCanvas
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.LunariumTheme

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"

enum class LunariumTab { MOON, CALENDAR, MY_MOON, MOON_WORLD }

data class UpdateUiState(
    val version: String = "1.0.0",
    val autoCheck: Boolean = true,
    val status: String = "",
    val latestVersion: String = "",
    val available: Boolean = false,
)

@Composable
fun LunariumApp(
    updateState: UpdateUiState,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf(AppLanguage.fromCode(prefs.getString(KEY_LANG, "ru"))) }
    val strings = remember(lang) { stringsFor(lang) }
    var selectedTab by remember { mutableStateOf(LunariumTab.MOON) }
    var showSettings by remember { mutableStateOf(false) }

    val tabProgress by animateFloatAsState(
        targetValue = selectedTab.ordinal.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "tab_parallax",
    )
    val slideOffsetPx = with(LocalDensity.current) { 18.dp.roundToPx() }

    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            StarSkyCanvas(tabProgress = tabProgress)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                LunariumTopBar(strings.brand, strings.settingsTitle, updateState.available) { showSettings = true }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(tween(260)) + slideInHorizontally(tween(280)) { dir * slideOffsetPx }) togetherWith
                                (fadeOut(tween(190)) + slideOutHorizontally(tween(230)) { -dir * slideOffsetPx })
                        },
                        label = "tab_content",
                    ) { tab ->
                        when (tab) {
                            LunariumTab.MOON -> MoonTodayScreen(strings = strings)
                            LunariumTab.CALENDAR -> CalendarPlaceholderTab(strings = strings)
                            LunariumTab.MY_MOON -> MyMoonPlaceholderTab(strings = strings)
                            LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(strings = strings)
                        }
                    }
                }
                LunariumBottomBar(selectedTab, strings) { selectedTab = it }
            }

            if (showSettings) {
                SettingsDialog(
                    strings = strings, lang = lang, updateState = updateState,
                    onSelectLang = { chosen -> lang = chosen; prefs.edit().putString(KEY_LANG, chosen.code).apply() },
                    onToggleAutoUpdate = onToggleAutoUpdate,
                    onCheckUpdatesNow = onCheckUpdatesNow,
                    onDownloadUpdate = onDownloadUpdate,
                    onDismiss = { showSettings = false },
                )
            }
        }
    }
}

@Composable
private fun LunariumTopBar(brand: String, settingsCd: String, updateAvailable: Boolean, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val r = size.minDimension / 2f
                if (r <= 0f) return@Canvas
                drawCircle(Brush.radialGradient(listOf(Color(0xFFF4EFDC), Color(0xFFC9C2A8)), Offset(size.width * 0.35f, size.height * 0.35f), r * 1.4f), r)
                drawCircle(Color(0xFF1A2033), r * 0.85f, Offset(size.width * 0.72f, size.height * 0.45f))
            }
            Text(brand, color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Box {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape),
            ) {
                Icon(LunariumIcons.SettingsGear, contentDescription = settingsCd, tint = LunariumColors.Muted, modifier = Modifier.size(20.dp))
            }
            if (updateAvailable) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(7.dp).size(8.dp).clip(CircleShape).background(LunariumColors.ScrubGold))
            }
        }
    }
}

@Composable
private fun LunariumBottomBar(selectedTab: LunariumTab, strings: LunariumStrings, onSelectTab: (LunariumTab) -> Unit) {
    val tabs = listOf(
        Triple(LunariumTab.MOON, strings.tabMoon, LunariumIcons.MoonTab),
        Triple(LunariumTab.CALENDAR, strings.tabCalendar, LunariumIcons.CalendarTab),
        Triple(LunariumTab.MY_MOON, strings.tabMyMoon, LunariumIcons.MyMoonTab),
        Triple(LunariumTab.MOON_WORLD, strings.tabWorld, LunariumIcons.MoonWorldTab),
    )
    Surface(
        color = LunariumColors.SurfaceElevated,
        border = BorderStroke(1.dp, LunariumColors.Border),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEach { (tab, label, icon) ->
                BottomTabItem(label, icon, selectedTab == tab, { onSelectTab(tab) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BottomTabItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tint = if (selected) LunariumColors.AccentGold else LunariumColors.Muted
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SettingsDialog(
    strings: LunariumStrings, lang: AppLanguage, updateState: UpdateUiState,
    onSelectLang: (AppLanguage) -> Unit, onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit, onDownloadUpdate: () -> Unit, onDismiss: () -> Unit,
) {
    val statusText = when {
        updateState.available -> "${strings.updateAvailable}${if (updateState.latestVersion.isNotEmpty()) " v${updateState.latestVersion}" else ""}"
        updateState.status == "checking" -> strings.checking
        updateState.status == "up_to_date" -> strings.upToDate
        updateState.status == "offline" -> strings.updateOffline
        else -> ""
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = LunariumColors.SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.settingsTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.langLabel, color = LunariumColors.Text, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LangChip("RU", lang == AppLanguage.RU) { onSelectLang(AppLanguage.RU) }
                        LangChip("EN", lang == AppLanguage.EN) { onSelectLang(AppLanguage.EN) }
                    }
                }
                HorizontalDivider(color = LunariumColors.Border)
                Text(strings.updatesTitle.uppercase(), color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.autoUpdate, color = LunariumColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = updateState.autoCheck, onCheckedChange = onToggleAutoUpdate, colors = SwitchDefaults.colors(checkedThumbColor = LunariumColors.AccentGold, checkedTrackColor = LunariumColors.AccentGold.copy(alpha = 0.35f)))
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
private fun LangChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = CircleShape,
        color = if (selected) LunariumColors.AccentGold.copy(alpha = 0.2f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) LunariumColors.AccentGold else LunariumColors.Border),
    ) {
        Text(label, color = if (selected) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
    }
}
