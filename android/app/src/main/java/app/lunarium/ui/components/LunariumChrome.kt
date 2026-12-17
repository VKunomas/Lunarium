package app.lunarium.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors

@Composable
fun LunariumTopBar(
    brand: String,
    settingsCd: String,
    updateAvailable: Boolean,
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
            Box {
                LunariumGoldIconCircleButton(
                    icon = LunariumIcons.SettingsGear,
                    contentDescription = settingsCd,
                    onClick = onOpenSettings,
                )
                if (updateAvailable) {
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(8.dp).clip(CircleShape).background(LunariumColors.ScrubGold))
                }
            }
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

    Box(contentAlignment = Alignment.Center) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(shape)
                    .background(LunariumColors.SurfaceGlass)
                    .border(0.85.dp, LunariumColors.Border, shape)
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

@Composable
fun LunariumCloseCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = LunariumGoldCloseButton(onClick = onClick, contentDescription = contentDescription, modifier = modifier)

@Composable
fun LunariumExpandCircleButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    Box(
        modifier = modifier.size(32.dp).clip(CircleShape).background(LunariumNavTokens.DarkCircleFill)
            .border(0.9.dp, LunariumNavTokens.GoldBorder, CircleShape)
            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(13.dp)) {
            val s = size.minDimension; val stroke = 1.55.dp.toPx()
            drawLine(LunariumColors.AccentGold, Offset(s * 0.24f, s * 0.76f), Offset(s * 0.76f, s * 0.24f), stroke, StrokeCap.Round)
            val head = Path().apply { moveTo(s * 0.34f, s * 0.24f); lineTo(s * 0.76f, s * 0.24f); lineTo(s * 0.76f, s * 0.66f) }
            drawPath(head, LunariumColors.AccentGold, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun LunariumBottomBar(selectedTab: LunariumTab, strings: LunariumStrings, onSelectTab: (LunariumTab) -> Unit) {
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
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val selectedIdx = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIdx,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                label = "bottomBarCapsuleOffset",
            )
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    LunariumColors.AccentGold.copy(alpha = 0.17f),
                                    LunariumColors.AccentGold.copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 1.dp)
                            .width(24.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(LunariumColors.ScrubGold.copy(alpha = 0.82f)),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                tabs.forEach { (tab, label, icon) ->
                    BottomTabItem(label, icon, selectedTab == tab, { onSelectTab(tab) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BottomTabItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tint by animateColorAsState(
        targetValue = if (selected) LunariumColors.AccentGold else LunariumColors.Muted,
        animationSpec = tween(durationMillis = 180),
        label = "bottomTabTint",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
