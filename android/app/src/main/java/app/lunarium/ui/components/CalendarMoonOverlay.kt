package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToLong

@Composable
fun CalendarMoonOverlay(
    visible: Boolean,
    anchorEpochMillis: Long,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }

    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(380)) + scaleIn(initialScale = 0.92f, animationSpec = tween(380)),
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(280)) + scaleOut(targetScale = 0.95f, animationSpec = tween(280)),
    ) {
        val scrimInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        var dayOffset by remember(anchorEpochMillis) { mutableIntStateOf(0) }
        val animatedOffset by animateFloatAsState(
            targetValue = dayOffset.toFloat(),
            animationSpec = if (reducedMotion) snap() else tween(520, easing = FastOutSlowInEasing),
            label = "moonWindowOffset",
        )
        val diskMillis = anchorEpochMillis + (animatedOffset.toDouble() * MoonEphemerisTables.MS_PER_DAY).roundToLong()
        val diskInfo = MoonCalculator.info(diskMillis)
        val targetMillis = anchorEpochMillis + dayOffset.toLong() * MoonEphemerisTables.MS_PER_DAY.toLong()
        val targetInfo = MoonCalculator.info(targetMillis)

        val haloAlpha = if (reducedMotion) 0.16f else {
            val haloTransition = rememberInfiniteTransition(label = "moonOverlayHalo")
            val pulse by haloTransition.animateFloat(
                initialValue = 0.12f,
                targetValue = 0.22f,
                animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "haloAlpha",
            )
            pulse
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD6050814))
                .clickable(interactionSource = scrimInteraction, indication = null, onClick = onDismiss)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = LunariumColors.SurfaceElevated,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, LunariumColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = cardInteraction, indication = null, onClick = {}),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OverlayStepButton(LunariumIcons.ChevronLeft, strings.prevDayCd) { dayOffset-- }
                        Crossfade(
                            targetState = targetMillis,
                            animationSpec = if (reducedMotion) snap() else tween(320),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            label = "overlayEyebrow",
                        ) { ms ->
                            Text(
                                text = formatEyebrowDate(ms, strings.lang).uppercase(),
                                color = LunariumColors.AccentSilver, fontSize = 11.sp,
                                fontWeight = FontWeight.Medium, letterSpacing = 1.sp,
                                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        OverlayStepButton(LunariumIcons.ChevronRight, strings.nextDayCd) { dayOffset++ }
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(236.dp)) {
                            val r = size.minDimension * 0.5f
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0xFFD8DEE8).copy(alpha = haloAlpha), Color.Transparent), center, r),
                                radius = r, center = center,
                            )
                        }
                        MoonDiskCanvas(
                            phase = diskInfo.phase, illum = diskInfo.illum, diskSize = 200.dp,
                            accessibilityLabel = strings.phases[targetInfo.nameIndex],
                            interactive = false, animateIdle = false,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Crossfade(
                        targetState = targetMillis,
                        animationSpec = if (reducedMotion) snap() else tween(320),
                        label = "overlayLabels",
                    ) { ms ->
                        val info = MoonCalculator.info(ms)
                        val q = rememberQuarterForMillis(ms)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(4.dp))
                            Text("${formatPercent(info.illum)} · ${formatAgeDays(info.age, strings)}", color = LunariumColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                                if (q != null) Text(strings.quarters[q.index], color = LunariumColors.ScrubGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onDismiss) {
                        Text(strings.close, color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayStepButton(icon: ImageVector, cd: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(36.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape),
    ) { Icon(icon, contentDescription = cd, tint = LunariumColors.Text, modifier = Modifier.size(16.dp)) }
}

@Composable
private fun rememberQuarterForMillis(epochMillis: Long): MoonQuarter? {
    val cal = remember(epochMillis) { Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = epochMillis } }
    val year = cal.get(Calendar.YEAR); val month1 = cal.get(Calendar.MONTH) + 1; val day = cal.get(Calendar.DAY_OF_MONTH)
    val quarterMap = remember(year, month1) { MoonCalculator.quarterMarksForMonth(year, month1, TimeZone.getDefault()).associateBy { it.day } }
    return quarterMap[day]?.quarter
}
