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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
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
        val profile = UserProfilePrefs.load(context)
        val isMystic = profile.perceptionMode == PerceptionMode.MYSTIC
        val birthPhase = if (profile.perceptionMode != PerceptionMode.SCIENCE) {
            PersonalResonanceMath.birthNoonMillis(profile.birthYmd)?.let { MoonCalculator.info(it).phase }
        } else {
            null
        }
        val bitmaps = model.days.map { day ->
            WidgetMoonRenderer.renderMiniBitmap(
                context = context,
                phase = day.moonInfo.phase,
                illum = day.moonInfo.illum,
            )
        }
        val waveBitmaps = birthPhase?.let { natalPhase ->
            model.days.map { day ->
                val alignmentFraction = PersonalResonanceMath.alignmentFraction(
                    PersonalResonanceMath.phaseDeltaDeg(natalPhase, day.moonInfo.phase),
                )
                val waveStrength = (
                    0.18f +
                        alignmentFraction * 0.54f +
                        PersonalResonanceMath.resonanceStrengthForPhase(natalPhase, day.moonInfo.phase) * 0.28f
                    ).coerceIn(0.18f, 1f)
                WidgetMoonRenderer.renderResonanceUnderlineBar(waveStrength, isMystic)
            }
        }
        provideContent {
            WeekAheadContent(model = model, copy = copy, bitmaps = bitmaps, waveBitmaps = waveBitmaps)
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
    waveBitmaps: List<Bitmap>?,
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
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            model.days.forEachIndexed { idx, day ->
                Box(
                    modifier = GlanceModifier.defaultWeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    WeekDayColumn(
                        day = day,
                        copy = copy,
                        bitmap = bitmaps[idx],
                        waveBitmap = waveBitmaps?.get(idx),
                    )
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
    waveBitmap: Bitmap?,
) {
    val bgModifier = if (day.isToday) {
        GlanceModifier
            .fillMaxWidth()
            .background(WidgetTheme.TodayHighlight)
            .cornerRadius(10.dp)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    } else {
        GlanceModifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)
    }
    val milestoneSymbol = when (day.quarter) {
        MoonQuarter.NEW, MoonQuarter.FULL -> " ${copy.quarterSymbol(day.quarter)}"
        else -> ""
    }
    val topLabel = "${copy.weekdayShort(day.weekdayIndex1Based)}$milestoneSymbol"
    val moonSize = if (waveBitmap == null) 42.dp else 40.dp

    Column(
        modifier = bgModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = topLabel,
            style = TextStyle(
                color = if (day.isToday) WidgetTheme.Gold else WidgetTheme.SecondaryText,
                fontSize = 9.5.sp,
                fontWeight = if (day.isToday) FontWeight.Medium else FontWeight.Normal,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(1.dp))
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = copy.phaseName(day.moonInfo.nameIndex),
            modifier = GlanceModifier.size(moonSize),
        )
        if (waveBitmap != null) {
            Spacer(GlanceModifier.height(2.dp))
            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height(4.5.dp),
                contentScale = ContentScale.FillBounds,
            )
        }
    }
}
