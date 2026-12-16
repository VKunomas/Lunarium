package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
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
                IconButton(
                    onClick = { LunariumHaptics.tickSoftTap(view); onOpenSettings() },
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape),
                ) {
                    Icon(LunariumIcons.SettingsGear, contentDescription = settingsCd, tint = LunariumColors.Muted, modifier = Modifier.size(20.dp))
                }
                if (updateAvailable) {
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(7.dp).size(8.dp).clip(CircleShape).background(LunariumColors.ScrubGold))
                }
            }
        }
    }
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
    val rimPulse = if (hasSeenObservatoryBadge) {
        0f
    } else if (reducedMotion) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "observatoryBadgeRim")
        val pulse by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "rimPulse",
        )
        pulse
    }
    val circleBorderColor = if (hasSeenObservatoryBadge) {
        Color(0x28D4DAE6)
    } else {
        lerp(Color(0x36D4DAE6), LunariumColors.ScrubGold.copy(alpha = 0.82f), rimPulse)
    }

    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(shape)
            .background(Color(0x0CFFFFFF))
            .border(0.75.dp, Color(0x1CD4DAE6), shape)
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CapsuleInstrumentButton(skyAtlasCd, circleBorderColor, { LunariumHaptics.tickLensDetent(view); onOpenSkyAtlas() }) { c ->
            BigDipperIcon(c, Modifier.size(17.dp))
        }
        CapsuleInstrumentButton(telescopeCd, circleBorderColor, { LunariumHaptics.tickLensDetent(view); onOpenTelescope() }) { c ->
            TelescopeIcon(c, Modifier.size(17.dp))
        }
        CapsuleInstrumentButton(moonDanceCd, circleBorderColor, { LunariumHaptics.tickLensDetent(view); onOpenMoonDance() }) { c ->
            MoonDanceOrbitalIcon(c, Modifier.size(17.dp))
        }
    }
}

@Composable
private fun CapsuleInstrumentButton(
    cd: String,
    borderColor: Color,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0x16FFFFFF))
            .border(0.9.dp, borderColor, CircleShape)
            .semantics { contentDescription = cd }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(LunariumColors.Text.copy(alpha = 0.90f))
    }
}

@Composable
fun ObservatoryDiscoveryPill(
    visible: Boolean,
    lang: AppLanguage,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = if (lang == AppLanguage.RU) "Небо · Телескоп · Лунариум" else "Sky · Telescope · Lunarium"
    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(340)) + slideInVertically(tween(340)) { -it / 3 },
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(300)) + slideOutVertically(tween(300)) { -it / 3 },
        modifier = modifier,
    ) {
        Surface(
            color = Color(0xDF0D1222),
            shape = CircleShape,
            border = BorderStroke(0.85.dp, LunariumColors.ScrubGold.copy(alpha = 0.38f)),
        ) {
            Text(
                text = label,
                color = LunariumColors.AccentGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
fun LunariumCloseCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(LunariumColors.SurfaceGlass)
            .border(1.dp, LunariumColors.Border, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("✕", color = LunariumColors.Text, fontSize = 14.sp)
    }
}

@Composable
fun LunariumBottomBar(selectedTab: LunariumTab, strings: LunariumStrings, onSelectTab: (LunariumTab) -> Unit) {
    val tabs = listOf(
        Triple(LunariumTab.MOON, strings.tabMoon, LunariumIcons.MoonTab),
        Triple(LunariumTab.CALENDAR, strings.tabCalendar, LunariumIcons.CalendarTab),
        Triple(LunariumTab.MY_MOON, strings.tabMyMoon, LunariumIcons.MyMoonTab),
        Triple(LunariumTab.MOON_WORLD, strings.tabWorld, LunariumIcons.MoonWorldTab),
    )
    Surface(
        color = LunariumColors.SurfaceElevated,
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
