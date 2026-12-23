package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun LunariumTopBar(
    brand: String,
    settingsCd: String,
    hasSeenObservatoryBadge: Boolean = true,
    reducedMotion: Boolean = false,
    skyAtlasCd: String = "",
    telescopeCd: String = "",
    moonDanceCd: String = "",
    onOpenSkyAtlas: () -> Unit = {},
    onOpenTelescope: () -> Unit = {},
    onOpenMoonDance: () -> Unit = {},
    onOpenSettings: () -> Unit,
) {
    val isRu = skyAtlasCd.any { it in '\u0400'..'\u04FF' } || brand.any { it in '\u0400'..'\u04FF' }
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
            Text(brand, color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ObservatoryTopCapsule(
                hasSeenObservatoryBadge = hasSeenObservatoryBadge,
                reducedMotion = reducedMotion,
                isRu = isRu,
                skyAtlasCd = skyAtlasCd,
                telescopeCd = telescopeCd,
                moonDanceCd = moonDanceCd,
                onOpenSkyAtlas = onOpenSkyAtlas,
                onOpenTelescope = onOpenTelescope,
                onOpenMoonDance = onOpenMoonDance,
            )
            LunariumGoldIconCircleButton(
                icon = LunariumIcons.SettingsGear,
                contentDescription = settingsCd,
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun ObservatoryTopCapsule(
    hasSeenObservatoryBadge: Boolean,
    reducedMotion: Boolean,
    isRu: Boolean,
    skyAtlasCd: String,
    telescopeCd: String,
    moonDanceCd: String,
    onOpenSkyAtlas: () -> Unit,
    onOpenTelescope: () -> Unit,
    onOpenMoonDance: () -> Unit,
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(22.dp)
    val fx = rememberObservatoryCapsuleFxState(hasSeenObservatoryBadge, reducedMotion)
    val capsulePath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    val capsulePulse = (fx.iconSparkles.maxOrNull() ?: 0f).coerceIn(0f, 1f)
    val capsuleBorder = lerp(LunariumColors.Border, LunariumColors.AccentGold.copy(alpha = 0.62f), capsulePulse * 0.48f)

    Box(contentAlignment = Alignment.Center) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(shape)
                    .background(LunariumColors.SurfaceGlass)
                    .border((0.85f + 0.25f * capsulePulse).dp, capsuleBorder, shape)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ObservatoryInstrumentButton(skyAtlasCd, fx.iconSparkles[0], { LunariumHaptics.tickLensDetent(view); onOpenSkyAtlas() }) { c ->
                    BigDipperIcon(c, Modifier.size(LunariumNavTokens.IconSize))
                }
                ObservatoryInstrumentButton(telescopeCd, fx.iconSparkles[1], { LunariumHaptics.tickLensDetent(view); onOpenTelescope() }) { c ->
                    TelescopeIcon(c, Modifier.size(LunariumNavTokens.IconSize))
                }
                ObservatoryInstrumentButton(moonDanceCd, fx.iconSparkles[2], { LunariumHaptics.tickLensDetent(view); onOpenMoonDance() }) { c ->
                    MoonDanceOrbitalIcon(c, Modifier.size(LunariumNavTokens.IconSize))
                }
            }
            if (fx.sweepAlpha > 0.01f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokePx = 1.7.dp.toPx()
                    val inset = 0.425.dp.toPx()
                    if (size.width <= inset * 2f || size.height <= inset * 2f) return@Canvas
                    val radius = (22.dp.toPx() - inset).coerceAtLeast(0f)
                    capsulePath.reset()
                    capsulePath.addRoundRect(
                        RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(radius, radius)),
                        Path.Direction.Clockwise,
                    )
                    pathMeasure.setPath(capsulePath, forceClosed = true)
                    val totalLen = pathMeasure.length
                    if (totalLen <= 0f) return@Canvas
                    val headDist = (fx.sweepProgress.coerceIn(0f, 1f) * totalLen).coerceIn(0f, totalLen)
                    val tailLen = totalLen * 0.28f
                    val drawSeg: (Float, Float, Color, Float) -> Unit = { s, e, col, w ->
                        segmentPath.reset()
                        if (pathMeasure.getSegment(s.coerceIn(0f, totalLen), e.coerceIn(0f, totalLen), segmentPath, true)) {
                            drawPath(segmentPath, col, style = Stroke(width = w, cap = StrokeCap.Round))
                        }
                    }
                    for (i in 0 until 16) {
                        val d0 = headDist - tailLen * (1f - i / 16f)
                        val d1 = headDist - tailLen * (1f - (i + 1) / 16f)
                        val frac = (i + 0.5f) / 16f
                        val segCol = lerp(LunariumColors.AccentGold, Color(0xFFFFF0BD), frac).copy(alpha = fx.sweepAlpha * frac * frac * 0.94f)
                        val segW = strokePx * (0.40f + 0.72f * frac)
                        when {
                            d1 <= 0f -> drawSeg(totalLen + d0, totalLen + d1, segCol, segW)
                            d0 < 0f -> { drawSeg(totalLen + d0, totalLen, segCol, segW); drawSeg(0f, d1, segCol, segW) }
                            else -> drawSeg(d0, d1, segCol, segW)
                        }
                    }
                    val headPos = pathMeasure.getPosition(headDist)
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFFFFE59E).copy(alpha = fx.sweepAlpha * 0.52f), Color.Transparent), headPos, strokePx * 3.0f),
                        radius = strokePx * 3.0f,
                        center = headPos,
                    )
                    drawCircle(Color(0xFFFFF8DF).copy(alpha = fx.sweepAlpha), radius = strokePx * 1.05f, center = headPos)
                }
            }
        }
        ObservatoryInviteHint(
            alpha = fx.hintAlpha,
            isRu = isRu,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = 13.dp),
        )
    }
}

internal val LUNARIUM_CONTROL_HEIGHT = 36.dp
internal val LUNARIUM_BADGE_HEIGHT = 24.dp

@Composable
fun LunariumCloseCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = LunariumGoldCloseButton(onClick = onClick, contentDescription = contentDescription, modifier = modifier)

@Composable
fun LunariumExpandCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    allowPeriodicBreath: Boolean = false,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val staggerMs = remember { Random.nextLong(180L, 680L) }
    val gleam = remember { Animatable(0f) }
    LaunchedEffect(reducedMotion, allowPeriodicBreath) {
        if (reducedMotion) { gleam.snapTo(0f); return@LaunchedEffect }
        delay(staggerMs)
        gleam.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        gleam.animateTo(0f, tween(680, easing = FastOutSlowInEasing))
        if (allowPeriodicBreath) {
            while (true) {
                delay(15_000L)
                gleam.animateTo(0.65f, tween(650, easing = FastOutSlowInEasing))
                gleam.animateTo(0f, tween(750, easing = FastOutSlowInEasing))
            }
        }
    }
    val g = gleam.value.coerceIn(0f, 1f)
    val borderCol = lerp(LunariumNavTokens.GoldBorder, Color(0xFFFFE59E), g * 0.85f)
    val fillCol = lerp(LunariumNavTokens.DarkCircleFill, LunariumColors.AccentGold.copy(alpha = 0.16f), g * 0.55f)
    val arrowCol = lerp(LunariumColors.AccentGold, Color(0xFFFFF4CF), g * 0.70f)
    Box(
        modifier = modifier.size(LUNARIUM_CONTROL_HEIGHT).clip(CircleShape).background(fillCol)
            .border((1.0f + 0.55f * g).dp, borderCol, CircleShape)
            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(14.5.dp)) {
            val s = size.minDimension; val stroke = 1.55.dp.toPx()
            drawLine(arrowCol, Offset(s * 0.24f, s * 0.76f), Offset(s * 0.76f, s * 0.24f), stroke, StrokeCap.Round)
            val head = Path().apply { moveTo(s * 0.34f, s * 0.24f); lineTo(s * 0.76f, s * 0.24f); lineTo(s * 0.76f, s * 0.66f) }
            drawPath(head, arrowCol, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun LunariumBottomBar(
    selectedTab: LunariumTab,
    strings: LunariumStrings,
    tabProgress: Float = selectedTab.ordinal.toFloat(),
    onSelectTab: (LunariumTab) -> Unit,
) {
    val tabs = listOf(
        Triple(LunariumTab.MOON, strings.tabMoon, LunariumIcons.MoonTab),
        Triple(LunariumTab.CALENDAR, strings.tabCalendar, LunariumIcons.CalendarTab),
        Triple(LunariumTab.MOON_WORLD, strings.tabWorld, LunariumIcons.MoonWorldTab),
        Triple(LunariumTab.MY_MOON, strings.tabMyMoon, LunariumIcons.MyMoonTab),
    )
    Surface(
        color = Color(0x540F121D),
        border = BorderStroke(1.dp, LunariumColors.Border),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
            val slotWidth = maxWidth / tabs.size
            val clampedProgress = tabProgress.coerceIn(0f, (tabs.size - 1).toFloat())
            var prevProgress by remember { mutableFloatStateOf(clampedProgress) }
            var motionDir by remember { mutableFloatStateOf(1f) }
            SideEffect {
                val delta = clampedProgress - prevProgress
                if (abs(delta) > 0.002f) { motionDir = if (delta > 0f) 1f else -1f; prevProgress = clampedProgress }
            }
            val isMoving = abs(clampedProgress - clampedProgress.roundToInt()) > 0.008f || abs(clampedProgress - selectedTab.ordinal) > 0.008f
            val motionAlpha by animateFloatAsState(
                targetValue = if (isMoving) 1f else 0f,
                animationSpec = tween(durationMillis = if (isMoving) 90 else 220, easing = FastOutSlowInEasing),
                label = "bottom_bar_shimmer",
            )
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier.offset(x = slotWidth * clampedProgress).width(slotWidth).fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.17f + 0.05f * motionAlpha), LunariumColors.AccentGold.copy(alpha = 0.08f + 0.03f * motionAlpha))))
                        .drawBehind {
                            if (motionAlpha > 0.01f) {
                                val c = Offset(size.width * (0.5f + motionDir * 0.28f), size.height * 0.45f)
                                val r = size.maxDimension * 0.72f
                                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF2C9).copy(alpha = 0.24f * motionAlpha), Color.Transparent), c, r), r, c)
                            }
                        }
                        .border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.28f + 0.16f * motionAlpha), RoundedCornerShape(14.dp)),
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                            .width(24.dp).height(2.dp).clip(CircleShape).background(LunariumColors.ScrubGold.copy(alpha = 0.82f)),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                tabs.forEachIndexed { idx, (tab, label, icon) ->
                    val glowFraction = (1f - abs(clampedProgress - idx)).coerceIn(0f, 1f)
                    val passPulse = ((1f - abs(clampedProgress - idx) / 0.85f).coerceIn(0f, 1f)) * motionAlpha
                    BottomTabItem(label, icon, selectedTab == tab, glowFraction, passPulse, { onSelectTab(tab) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String, icon: ImageVector, selected: Boolean, activeFraction: Float,
    passPulse: Float, onClick: () -> Unit, modifier: Modifier = Modifier,
) {
    val baseTint = lerp(LunariumColors.Muted, LunariumColors.AccentGold, activeFraction.coerceIn(0f, 1f))
    val tint = lerp(baseTint, Color(0xFFFFF0C4), (passPulse * 0.45f).coerceIn(0f, 1f))
    Column(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Tab, onClick = onClick)
            .drawBehind {
                if (passPulse > 0.01f) {
                    val c = Offset(size.width * 0.5f, size.height * 0.40f)
                    val r = size.minDimension * 0.62f
                    drawCircle(Brush.radialGradient(listOf(LunariumColors.ScrubGold.copy(alpha = 0.22f * passPulse), Color.Transparent), c, r), r, c)
                }
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
