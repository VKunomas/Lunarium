package app.lunarium.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors

@Composable
fun LunariumTopBar(brand: String, settingsCd: String, updateAvailable: Boolean, onOpenSettings: () -> Unit) {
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
            Text(brand, color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Box {
            IconButton(
                onClick = onOpenSettings,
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
