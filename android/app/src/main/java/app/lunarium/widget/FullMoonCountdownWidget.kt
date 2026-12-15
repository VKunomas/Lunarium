package app.lunarium.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import java.util.TimeZone

private data class SkyRadarWidgetModel(
    val daysUntil: Long,
    val title: String,
    val shortDate: String,
    val subtitle: String,
    val moonPhase: Double,
    val moonIllum: Double,
)

class FullMoonCountdownWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(56.dp, 56.dp), DpSize(140.dp, 56.dp), DpSize(240.dp, 56.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val copy = WidgetStrings.load(context)
        val countdown = WidgetForecastMath.buildFullMoonCountdownModel(nowMillis)
        val city = UserProfilePrefs.loadSelectedCity(context)
        val schedule = city?.let {
            RiseSetSunMoonMath.computeDaySchedule(it.latDeg, it.lonDeg, nowMillis, TimeZone.getTimeZone(it.timeZoneId))
        }
        val topEvent = SkyRadarMath.topHighlight(nowMillis, horizonDays = 90)
        val model = if (topEvent != null) {
            val days = ((topEvent.epochMillis - nowMillis).coerceAtLeast(0L)) / MoonEphemerisTables.MS_PER_DAY_LONG
            val sub = copy.skyEventSub(topEvent, city, schedule)
            SkyRadarWidgetModel(
                daysUntil = days,
                title = copy.skyEventTitle(topEvent),
                shortDate = copy.formatShort(topEvent.epochMillis),
                subtitle = sub.ifBlank { "${copy.illumShort} ${countdown.illumPercent}%" },
                moonPhase = countdown.moonInfo.phase,
                moonIllum = countdown.moonInfo.illum,
            )
        } else {
            SkyRadarWidgetModel(
                daysUntil = countdown.remainingDays,
                title = copy.phaseName(4),
                shortDate = copy.formatShort(countdown.targetFullMillis),
                subtitle = "${copy.illumShort} ${countdown.illumPercent}%",
                moonPhase = countdown.moonInfo.phase,
                moonIllum = countdown.moonInfo.illum,
            )
        }
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(context, model.moonPhase, model.moonIllum)
        provideContent {
            SkyRadarContent(model = model, copy = copy, moonBitmap = moonBitmap)
        }
    }
}

class FullMoonCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FullMoonCountdownWidget()
}

@Composable
private fun SkyRadarContent(
    model: SkyRadarWidgetModel,
    copy: WidgetCopy,
    moonBitmap: Bitmap,
) {
    val prefs = currentState<Preferences>()
    val opacityLevel = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
    val bgRes = WidgetOpacityState.backgroundDrawableFor(opacityLevel)
    val width = LocalSize.current.width

    Box(
        modifier = GlanceModifier.fillMaxSize().background(ImageProvider(bgRes)).clickable(WidgetStrings.openTabAction("MOON")),
        contentAlignment = Alignment.Center,
    ) {
        when {
            width < 130.dp -> {
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = copy.skyRadarHeader, modifier = GlanceModifier.size(44.dp))
                    Text(
                        text = copy.formatDaysBadge(model.daysUntil),
                        style = TextStyle(color = WidgetTheme.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        maxLines = 1,
                    )
                }
            }
            width < 230.dp -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = copy.skyRadarHeader, modifier = GlanceModifier.size(48.dp))
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = model.title,
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = model.shortDate,
                            style = TextStyle(color = WidgetTheme.Gold, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = copy.skyRadarHeader, modifier = GlanceModifier.size(56.dp))
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = copy.skyRadarHeader,
                            style = TextStyle(color = WidgetTheme.Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(1.dp))
                        Text(
                            text = model.title,
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = "${model.shortDate} · ${model.subtitle}",
                            style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = 10.sp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Box(modifier = GlanceModifier.fillMaxSize().padding(top = 3.dp, end = 3.dp), contentAlignment = Alignment.TopEnd) {
            OpacityToggleButton(WidgetOpacityState.KIND_COUNTDOWN)
        }
    }
}
