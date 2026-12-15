package app.lunarium.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.components.LunariumBottomBar
import app.lunarium.ui.components.LunariumTopBar
import app.lunarium.ui.components.SettingsDialog
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatEyebrowDate
import app.lunarium.ui.i18n.formatPercent
import app.lunarium.ui.i18n.stringsFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.screens.CalendarScreen
import app.lunarium.ui.screens.MoonTodayScreen
import app.lunarium.ui.screens.MoonWorldPlaceholderTab
import app.lunarium.ui.screens.MyMoonScreen
import app.lunarium.ui.sky.StarSkyCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.LunariumTheme
import app.lunarium.widget.LunariumWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private const val PREFS_NAME = "lunarium_prefs"
private const val KEY_LANG = "lang"

enum class LunariumTab { MOON, CALENDAR, MY_MOON, MOON_WORLD }

data class UpdateUiState(
    val version: String = "1.0.1",
    val autoCheck: Boolean = false,
    val status: String = "",
    val latestVersion: String = "",
    val available: Boolean = false,
)

@Composable
fun LunariumApp(
    updateState: UpdateUiState,
    requestedTab: LunariumTab? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadUpdate: () -> Unit,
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
    var previewEpochMillis by remember { mutableStateOf<Long?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var isScrubbingMoon by remember { mutableStateOf(false) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            if (requestedTab != LunariumTab.MOON) previewEpochMillis = null
            pagerState.animateScrollToPage(requestedTab.ordinal)
            onConsumeRequestedTab()
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != LunariumTab.MOON.ordinal) {
            previewEpochMillis = null
            isScrubbingMoon = false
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
                        LunariumTab.MOON -> {
                            val target = previewEpochMillis
                            if (target != null) {
                                CalendarMoonPreview(target, strings) { previewEpochMillis = null }
                            } else {
                                MoonTodayScreen(
                                    strings = strings,
                                    onScrubActiveChange = { isScrubbingMoon = it },
                                    onOpenReminders = { showSettings = true },
                                )
                            }
                        }
                        LunariumTab.CALENDAR -> CalendarScreen(
                            strings = strings,
                            onPreviewOnMoon = { millis ->
                                previewEpochMillis = millis
                                scope.launch { pagerState.animateScrollToPage(LunariumTab.MOON.ordinal) }
                            },
                        )
                        LunariumTab.MY_MOON -> MyMoonScreen(strings = strings, prefs = prefs)
                        LunariumTab.MOON_WORLD -> MoonWorldPlaceholderTab(strings = strings)
                    }
                }
                LunariumBottomBar(currentTab, strings) { tab ->
                    if (tab != LunariumTab.MOON) previewEpochMillis = null
                    scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                }
            }

            if (showSettings) {
                SettingsDialog(
                    strings = strings, lang = lang, updateState = updateState,
                    onSelectLang = { chosen ->
                        lang = chosen
                        prefs.edit().putString(KEY_LANG, chosen.code).apply()
                        LunariumWidgetUpdater.updateAll(context)
                    },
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
private fun CalendarMoonPreview(
    targetMillis: Long,
    strings: LunariumStrings,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val nowMillis = remember(targetMillis) { System.currentTimeMillis() }
    val startOffset = (targetMillis - nowMillis).toDouble() / MoonEphemerisTables.MS_PER_DAY
    var offsetDays by remember(targetMillis) { mutableDoubleStateOf(startOffset) }

    LaunchedEffect(targetMillis, reducedMotion) {
        delay(3000L)
        if (!reducedMotion) {
            val startMs = withFrameMillis { it }
            while (true) {
                val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                offsetDays = startOffset * (1.0 - MoonLighting.cubicEaseInOut(t))
                if (t >= 1.0) break
            }
        }
        onDone()
    }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(strings.previewBanner, color = LunariumColors.Muted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(formatEyebrowDate(shownMillis, strings.lang).uppercase(), color = LunariumColors.ScrubGold, fontSize = 12.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        MoonDiskCanvas(phase = info.phase, illum = info.illum, diskSize = 220.dp, accessibilityLabel = strings.phases[info.nameIndex], interactive = false, animateIdle = false)
        Spacer(Modifier.height(12.dp))
        Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("${strings.illum}: ${formatPercent(info.illum)} · ${strings.age}: ${formatAgeDays(info.age, strings)}", color = LunariumColors.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onDone, shape = CircleShape,
            border = BorderStroke(1.dp, LunariumColors.ScrubGold.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.ScrubGold.copy(alpha = 0.14f), contentColor = LunariumColors.ScrubGold),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) { Text(strings.todayPill, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
    }
}
