package app.lunarium.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.lunarium.ui.components.CalendarMoonOverlay
import app.lunarium.ui.components.LunariumBottomBar
import app.lunarium.ui.components.LunariumTopBar
import app.lunarium.ui.components.SettingsDialog
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.screens.CalendarScreen
import app.lunarium.ui.screens.MoonTodayScreen
import app.lunarium.ui.screens.MoonWorldPlaceholderTab
import app.lunarium.ui.screens.MyMoonScreen
import app.lunarium.ui.sky.StarSkyCanvas
import app.lunarium.ui.theme.LunariumTheme
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateDownloadState
import app.lunarium.widget.LunariumWidgetUpdater
import kotlinx.coroutines.launch

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"

enum class LunariumTab { MOON, CALENDAR, MY_MOON, MOON_WORLD }

data class UpdateUiState(
    val version: String = "1.0.3",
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
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf(AppLanguage.fromCode(prefs.getString(KEY_LANG, "ru"))) }
    val strings = remember(lang) { stringsFor(lang) }
    val pagerState = rememberPagerState(
        initialPage = (requestedTab ?: LunariumTab.MOON).ordinal,
        pageCount = { LunariumTab.entries.size },
    )
    val scope = rememberCoroutineScope()
    var overlayEpochMillis by remember { mutableStateOf<Long?>(null) }
    var lastOverlayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSettings by remember { mutableStateOf(false) }
    var isScrubbingMoon by remember { mutableStateOf(false) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            overlayEpochMillis = null
            pagerState.animateScrollToPage(requestedTab.ordinal)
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

    val currentTab = LunariumTab.entries[pagerState.currentPage]
    val tabProgress = pagerState.currentPage + pagerState.currentPageOffsetFraction

    LunariumTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            StarSkyCanvas(tabProgress = tabProgress)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                LunariumTopBar(strings.brand, strings.settingsTitle, updateState.available) { showSettings = true }
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isScrubbingMoon,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    when (LunariumTab.entries[page]) {
                        LunariumTab.MOON -> MoonTodayScreen(
                            strings = strings,
                            onScrubActiveChange = { isScrubbingMoon = it },
                            onOpenReminders = { showSettings = true },
                        )
                        LunariumTab.CALENDAR -> CalendarScreen(
                            strings = strings,
                            onPreviewOnMoon = { millis ->
                                lastOverlayMillis = millis
                                overlayEpochMillis = millis
                            },
                        )
                        LunariumTab.MY_MOON -> MyMoonScreen(strings = strings, prefs = prefs)
                        LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(strings = strings)
                    }
                }
                LunariumBottomBar(currentTab, strings) { tab ->
                    overlayEpochMillis = null
                    scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                }
            }

            if (showSettings) {
                SettingsDialog(
                    strings = strings,
                    lang = lang,
                    updateState = updateState,
                    downloadState = downloadState,
                    updateActions = updateActions,
                    onSelectLang = { chosen ->
                        lang = chosen
                        prefs.edit().putString(KEY_LANG, chosen.code).apply()
                        LunariumWidgetUpdater.updateAll(context)
                    },
                    onDismiss = { showSettings = false },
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
