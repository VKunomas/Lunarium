package app.lunarium.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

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
    val view = LocalView.current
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

private const val WAVE_CYCLE_MS = 4800
private const val WAVE_STEP_MS = 420f
private const val WAVE_HALF_SPAN_MS = 420f

private fun observatoryWaveIntensity(waveClockMs: Float, index: Int, hasSeen: Boolean, reducedMotion: Boolean): Float {
    if (hasSeen) return 0f
    if (reducedMotion) return 0.45f
    val centerMs = 460f + index * WAVE_STEP_MS
    val dist = abs(waveClockMs - centerMs)
    if (dist >= WAVE_HALF_SPAN_MS) return 0f
    return 0.5f * (1f + cos(PI.toFloat() * dist / WAVE_HALF_SPAN_MS))
}

@Composable
private fun ObservatoryTopCapsule(
    hasSeenObservatoryBadge: Boolean,
    reducedMotion: Boolean,
    skyAtlasCd: String,
    telescopeCd: String,
    moonDanceCd: String,
    onOpenSkyAtlas: () -> Unit,
    onOpenTelescope: () -> Unit,
    onOpenMoonDance: () -> Unit,
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(22.dp)
    val waveClockMs = if (hasSeenObservatoryBadge || reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "observatoryWave")
        val clock by transition.animateFloat(
            initialValue = 0f,
            targetValue = WAVE_CYCLE_MS.toFloat(),
            animationSpec = infiniteRepeatable(tween(WAVE_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "waveClockMs",
        )
        clock
    }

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
        val intensities = Array(3) { i -> observatoryWaveIntensity(waveClockMs, i, hasSeenObservatoryBadge, reducedMotion) }
        CapsuleInstrumentButton(skyAtlasCd, intensities[0], { LunariumHaptics.tickLensDetent(view); onOpenSkyAtlas() }) { c ->
            BigDipperIcon(c, Modifier.size(LunariumNavTokens.IconSize))
        }
        CapsuleInstrumentButton(telescopeCd, intensities[1], { LunariumHaptics.tickLensDetent(view); onOpenTelescope() }) { c ->
            TelescopeIcon(c, Modifier.size(LunariumNavTokens.IconSize))
        }
        CapsuleInstrumentButton(moonDanceCd, intensities[2], { LunariumHaptics.tickLensDetent(view); onOpenMoonDance() }) { c ->
            MoonDanceOrbitalIcon(c, Modifier.size(LunariumNavTokens.IconSize))
        }
    }
}

@Composable
private fun CapsuleInstrumentButton(
    cd: String,
    waveIntensity: Float,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val borderColor = lerp(LunariumNavTokens.GoldBorder, Color(0xFFFFE59E), waveIntensity * 0.92f)
    val borderWidth: Dp = (1f + 0.75f * waveIntensity).dp
    val fillColor = lerp(LunariumNavTokens.DarkCircleFill, LunariumColors.AccentGold.copy(alpha = 0.22f), waveIntensity * 0.65f)
    val iconColor = lerp(LunariumNavTokens.GoldTint, Color(0xFFFFF2C8), waveIntensity * 0.7f)
    Box(
        modifier = Modifier
            .size(LunariumNavTokens.CircleDiameter)
            .clip(CircleShape)
            .background(fillColor)
            .border(borderWidth, borderColor, CircleShape)
            .semantics { contentDescription = cd }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(iconColor)
    }
}

@Composable
fun LunariumCloseCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = LunariumGoldCloseButton(onClick = onClick, contentDescription = contentDescription, modifier = modifier)

@Composable
fun LunariumBottomBar(selectedTab: LunariumTab, strings: LunariumStrings, onSelectTab: (LunariumTab) -> Unit) {
    val tabs = listOf(
        Triple(LunariumTab.MOON, strings.tabMoon, LunariumIcons.MoonTab),
        Triple(LunariumTab.CALENDAR, strings.tabCalendar, LunariumIcons.CalendarTab),
        Triple(LunariumTab.MY_MOON, strings.tabMyMoon, LunariumIcons.MyMoonTab),
        Triple(LunariumTab.MOON_WORLD, strings.tabWorld, LunariumIcons.MoonWorldTab),
    )
    Surface(
        color = Color(0x540F121D),
        border = BorderStroke(1.dp, LunariumColors.Border),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEach { (tab, label, icon) ->
                BottomTabItem(label, icon, selectedTab == tab, { onSelectTab(tab) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BottomTabItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tint = if (selected) LunariumColors.AccentGold else LunariumColors.Muted
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
