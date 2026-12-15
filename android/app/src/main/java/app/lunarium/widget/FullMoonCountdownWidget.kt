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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.domain.astronomy.FullMoonCountdownModel
import app.lunarium.domain.astronomy.WidgetForecastMath

class FullMoonCountdownWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(56.dp, 56.dp), DpSize(140.dp, 56.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val model = WidgetForecastMath.buildFullMoonCountdownModel(nowMillis)
        val copy = WidgetStrings.load(context)
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(
            context = context,
            phase = model.moonInfo.phase,
            illum = model.moonInfo.illum,
        )
        provideContent {
            FullMoonCountdownContent(model = model, copy = copy, moonBitmap = moonBitmap)
        }
    }
}

class FullMoonCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FullMoonCountdownWidget()
}

@Composable
private fun FullMoonCountdownContent(
    model: FullMoonCountdownModel,
    copy: WidgetCopy,
    moonBitmap: Bitmap,
) {
    val prefs = currentState<Preferences>()
    val opacityLevel = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
    val bgRes = WidgetOpacityState.backgroundDrawableFor(opacityLevel)
    val isCompact = LocalSize.current.width < 130.dp

    val compactHeadline = if (model.isFullWindow) {
        copy.appStrings.phases[4]
    } else {
        copy.formatCountdownCompact(
            days = model.remainingDays,
            hours = model.remainingHours,
            minutes = model.remainingMinutes,
        )
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgRes))
            .clickable(WidgetStrings.openTabAction("MOON")),
        contentAlignment = Alignment.Center,
    ) {
        if (isCompact) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(moonBitmap),
                    contentDescription = copy.countdownHeader,
                    modifier = GlanceModifier.size(44.dp),
                )
                Text(
                    text = compactHeadline,
                    style = TextStyle(
                        color = WidgetTheme.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        } else {
            val headline = if (model.isFullWindow) copy.fullPeakHeadline else compactHeadline
            val dateLine = if (model.isFullWindow) {
                "${copy.nextFullLabel} ${copy.formatShort(model.followingFullMillis)}"
            } else {
                "${copy.peakDateLabel} ${copy.formatPeakDateTime(model.targetFullMillis)}"
            }
            val subLine = if (model.isFullWindow) {
                "${copy.fullPeakSub} · ${model.illumPercent}%"
            } else {
                "${copy.illumShort} ${model.illumPercent}%"
            }
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(moonBitmap),
                    contentDescription = copy.countdownHeader,
                    modifier = GlanceModifier.size(56.dp),
                )
                Spacer(GlanceModifier.width(10.dp))
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = copy.countdownHeader,
                        style = TextStyle(
                            color = WidgetTheme.Gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(1.dp))
                    Text(
                        text = headline,
                        style = TextStyle(
                            color = WidgetTheme.PrimaryText,
                            fontSize = if (model.isFullWindow) 13.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = dateLine,
                        style = TextStyle(
                            color = WidgetTheme.SecondaryText,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = subLine,
                        style = TextStyle(
                            color = WidgetTheme.Gold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(top = 3.dp, end = 3.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            OpacityToggleButton(WidgetOpacityState.KIND_COUNTDOWN)
        }
    }
}
