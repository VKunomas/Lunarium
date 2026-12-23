package app.lunarium.ui.components

import android.appwidget.AppWidgetManager
import android.content.*
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MiniMoonCanvas
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.widget.TodayPhaseWidgetReceiver
import app.lunarium.widget.WeekAheadWidgetReceiver
import app.lunarium.widget.WidgetMoonRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun isWidgetReceiverInstalled(context: Context, receiverClass: Class<*>): Boolean = runCatching {
    val mgr = AppWidgetManager.getInstance(context.applicationContext) ?: return@runCatching false
    mgr.getAppWidgetIds(ComponentName(context.applicationContext, receiverClass)).isNotEmpty()
}.getOrDefault(false)

internal fun installedPreviewWidgetCount(context: Context): Int =
    (if (isWidgetReceiverInstalled(context, TodayPhaseWidgetReceiver::class.java)) 1 else 0) +
        (if (isWidgetReceiverInstalled(context, WeekAheadWidgetReceiver::class.java)) 1 else 0)

private fun isWidgetPinSupported(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
    runCatching { AppWidgetManager.getInstance(context.applicationContext)?.isRequestPinAppWidgetSupported == true }.getOrDefault(false)

private fun requestPinWidget(context: Context, receiverClass: Class<*>): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    return runCatching {
        val mgr = AppWidgetManager.getInstance(context.applicationContext) ?: return@runCatching false
        mgr.isRequestPinAppWidgetSupported && mgr.requestPinAppWidget(ComponentName(context.applicationContext, receiverClass), null, null)
    }.getOrDefault(false)
}

@Composable
internal fun SettingsWidgetsSection(
    strings: LunariumStrings,
    lang: AppLanguage,
    onInstalledCountChange: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isRu = lang == AppLanguage.RU
    val nowMillis = remember { System.currentTimeMillis() }
    val todayModel = remember(nowMillis) { WidgetForecastMath.buildTodayModel(nowMillis) }
    val weekModel = remember(nowMillis) { WidgetForecastMath.buildWeekAheadModel(nowMillis) }
    val pinSupported = remember(context) { isWidgetPinSupported(context) }
    var todayInstalled by remember(context) { mutableStateOf(isWidgetReceiverInstalled(context, TodayPhaseWidgetReceiver::class.java)) }
    var weekInstalled by remember(context) { mutableStateOf(isWidgetReceiverInstalled(context, WeekAheadWidgetReceiver::class.java)) }

    fun refreshInstalled() {
        todayInstalled = isWidgetReceiverInstalled(context, TodayPhaseWidgetReceiver::class.java)
        weekInstalled = isWidgetReceiverInstalled(context, WeekAheadWidgetReceiver::class.java)
        onInstalledCountChange((if (todayInstalled) 1 else 0) + (if (weekInstalled) 1 else 0))
    }

    DisposableEffect(lifecycleOwner, context) {
        refreshInstalled()
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refreshInstalled() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun triggerPin(receiverClass: Class<*>) {
        LunariumHaptics.tickSoftTap(view)
        requestPinWidget(context, receiverClass)
        scope.launch { delay(500L); refreshInstalled(); delay(1_200L); refreshInstalled() }
    }

    WidgetPreviewCard(
        title = if (isRu) "Луна сегодня" else "Moon today",
        subtitle = if (isRu) "Текущая фаза, освещённость и возраст Луны." else "Current phase, illumination, and lunar age.",
        installed = todayInstalled, pinSupported = pinSupported, isRu = isRu,
        onAddClick = { triggerPin(TodayPhaseWidgetReceiver::class.java) },
    ) { TodayWidgetMiniPreview(todayModel, strings) }

    WidgetPreviewCard(
        title = if (isRu) "Неделя вперёд" else "Week ahead",
        subtitle = if (isRu) "Семь дней фаз Луны с отметкой сегодняшнего дня." else "Seven days of lunar phases highlighting today.",
        installed = weekInstalled, pinSupported = pinSupported, isRu = isRu,
        onAddClick = { triggerPin(WeekAheadWidgetReceiver::class.java) },
    ) { WeekWidgetMiniPreview(weekModel, strings) }

    if (!pinSupported) {
        Text(
            text = if (isRu) "Чтобы добавить виджет, удерживайте пустое место на рабочем столе и выберите «Виджеты» → Лунариум."
            else "To add a widget, long-press your home screen and choose Widgets → Lunarium.",
            color = LunariumColors.Muted, fontSize = 11.sp, lineHeight = 15.sp,
        )
    }
    Text(offlinePrivacyCaption(lang), color = LunariumColors.Muted.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = 15.sp)
}

@Composable
private fun WidgetPreviewCard(
    title: String,
    subtitle: String,
    installed: Boolean,
    pinSupported: Boolean,
    isRu: Boolean,
    onAddClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val theme = LocalSettingsTheme.current
    val previewBg = remember(theme.previewTop, theme.previewBottom) {
        Brush.verticalGradient(listOf(theme.previewTop, theme.previewBottom))
    }
    Surface(
        color = theme.cardGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.9.dp, if (installed) theme.accent.copy(alpha = 0.42f) else theme.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(previewBg)
                    .border(0.75.dp, theme.border, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) { preview() }
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title, color = LunariumColors.Text, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    if (pinSupported) {
                        OutlinedButton(
                            onClick = onAddClick, shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.9.dp, theme.accent.copy(alpha = 0.72f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = theme.accent.copy(alpha = 0.14f)),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 30.dp),
                        ) {
                            Text(
                                text = when {
                                    installed && isRu -> "Ещё на экран"
                                    installed -> "Add again"
                                    isRu -> "На экран"
                                    else -> "Add to home"
                                },
                                color = theme.accent, textAlign = TextAlign.Center,
                                fontSize = 11.5.sp, lineHeight = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
                            )
                        }
                    }
                }
                if (installed) {
                    Text(
                        text = if (isRu) "✓ Уже добавлен" else "✓ Already on home",
                        color = theme.accent.copy(alpha = 0.80f), fontSize = 11.sp, lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = subtitle, color = LunariumColors.Muted, fontSize = 11.5.sp, lineHeight = 15.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = if (installed) 2.dp else 4.dp),
                )
            }
        }
    }
}

@Composable
private fun TodayWidgetMiniPreview(model: TodayWidgetModel, strings: LunariumStrings) {
    val theme = LocalSettingsTheme.current
    val context = LocalContext.current
    val phaseName = strings.phases.getOrElse(model.moonInfo.nameIndex) { strings.phases.first() }
    val moonBitmap = remember(context, model.moonInfo.phase, model.moonInfo.illum) {
        runCatching { WidgetMoonRenderer.renderHeroBitmap(context, model.moonInfo.phase, model.moonInfo.illum).asImageBitmap() }.getOrNull()
    }
    val glowAlpha = (0.14f + 0.16f * model.moonInfo.illum.toFloat()).coerceIn(0.14f, 0.30f)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(
                0f to theme.accent.copy(alpha = glowAlpha),
                0.55f to LunariumColors.AccentSilver.copy(alpha = glowAlpha * 0.42f),
                1f to Color.Transparent,
            )))
            if (moonBitmap != null) {
                Image(bitmap = moonBitmap, contentDescription = phaseName, contentScale = ContentScale.Crop, modifier = Modifier.size(34.dp).clip(CircleShape))
            } else {
                MiniMoonCanvas(phase = model.moonInfo.phase, illum = model.moonInfo.illum, size = 34.dp)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(phaseName, color = LunariumColors.Text, fontSize = 12.5.sp, lineHeight = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${model.illumPercent}% · ${formatAgeDays(model.ageDays, strings)}", color = theme.accent.copy(alpha = 0.9f), fontSize = 11.sp, lineHeight = 13.5.sp, maxLines = 2)
        }
    }
}

@Composable
private fun WeekWidgetMiniPreview(model: WeekAheadWidgetModel, strings: LunariumStrings) {
    val theme = LocalSettingsTheme.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        model.days.forEach { day ->
            val label = strings.weekdays.getOrElse(day.weekdayIndex1Based - 1) { "" }
            val mod = if (day.isToday) {
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(theme.accent.copy(alpha = 0.14f))
                    .border(0.6.dp, theme.accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp)).padding(vertical = 4.dp)
            } else Modifier.weight(1f).padding(vertical = 4.dp)
            Column(mod, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = if (day.isToday) theme.accent else LunariumColors.Muted, fontSize = 9.sp, maxLines = 1)
                MiniMoonCanvas(phase = day.moonInfo.phase, illum = day.moonInfo.illum, size = 16.dp)
                Text(day.dayOfMonth.toString(), color = if (day.isToday) LunariumColors.Text else LunariumColors.AccentSilver.copy(alpha = 0.8f), fontSize = 9.5.sp, fontWeight = if (day.isToday) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}
