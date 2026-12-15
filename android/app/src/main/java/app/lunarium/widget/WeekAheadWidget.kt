package app.lunarium.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.domain.astronomy.WeekAheadDayModel
import app.lunarium.domain.astronomy.WeekAheadWidgetModel
import app.lunarium.domain.astronomy.WidgetForecastMath
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class WeekAheadWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val firstDay = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
        val model = WidgetForecastMath.buildWeekAheadModel(nowMillis, TimeZone.getDefault(), firstDay)
        val copy = WidgetStrings.load(context)
        val bitmaps = model.days.map { day ->
            WidgetMoonRenderer.renderMiniBitmap(
                context = context,
                phase = day.moonInfo.phase,
                illum = day.moonInfo.illum,
            )
        }
        provideContent {
            WeekAheadContent(model = model, copy = copy, bitmaps = bitmaps)
        }
    }
}

class WeekAheadWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekAheadWidget()
}

@Composable
private fun WeekAheadContent(
    model: WeekAheadWidgetModel,
    copy: WidgetCopy,
    bitmaps: List<Bitmap>,
) {
    val prefs = currentState<Preferences>()
    val opacityLevel = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
    val bgRes = WidgetOpacityState.backgroundDrawableFor(opacityLevel)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgRes))
            .clickable(WidgetStrings.openTabAction("CALENDAR")),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            model.days.forEachIndexed { idx, day ->
                Box(
                    modifier = GlanceModifier.defaultWeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    WeekDayColumn(day = day, copy = copy, bitmap = bitmaps[idx])
                }
            }
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(top = 2.dp, end = 2.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            OpacityToggleButton(WidgetOpacityState.KIND_WEEK)
        }
    }
}

@Composable
private fun WeekDayColumn(
    day: WeekAheadDayModel,
    copy: WidgetCopy,
    bitmap: Bitmap,
) {
    val bgModifier = if (day.isToday) {
        GlanceModifier
            .background(WidgetTheme.TodayHighlight)
            .cornerRadius(10.dp)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    } else {
        GlanceModifier.padding(horizontal = 2.dp, vertical = 2.dp)
    }
    val hasQuarter = day.quarter != null
    val dayColor = if (day.isToday || hasQuarter) WidgetTheme.Gold else WidgetTheme.SecondaryText
    val dayLabel = if (day.quarter != null) {
        "${day.dayOfMonth}${copy.quarterSymbol(day.quarter)}"
    } else {
        day.dayOfMonth.toString()
    }

    Column(
        modifier = bgModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = copy.weekdayShort(day.weekdayIndex1Based),
            style = TextStyle(
                color = if (day.isToday) WidgetTheme.Gold else WidgetTheme.SecondaryText,
                fontSize = 9.sp,
                fontWeight = if (day.isToday) FontWeight.Medium else FontWeight.Normal,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = copy.phaseName(day.moonInfo.nameIndex),
            modifier = GlanceModifier.size(36.dp),
        )
        Text(
            text = dayLabel,
            style = TextStyle(
                color = dayColor,
                fontSize = 9.sp,
                fontWeight = if (day.isToday || hasQuarter) FontWeight.Medium else FontWeight.Normal,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}
