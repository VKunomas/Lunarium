package app.lunarium.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors

@Composable
fun MoonWorldPlaceholderTab(strings: LunariumStrings, modifier: Modifier = Modifier) {
    var factIdx by remember { mutableIntStateOf(0) }
    val facts = strings.facts
    val safeIdx = ((factIdx % facts.size) + facts.size) % facts.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(strings.worldTitle, color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(strings.worldSub, color = LunariumColors.Muted, fontSize = 13.sp)
        GlassCard {
            Text(strings.factTitle, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(facts[safeIdx], color = LunariumColors.Text, fontSize = 14.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = { factIdx-- },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LunariumColors.SurfaceElevated)
                        .border(1.dp, LunariumColors.Border, CircleShape),
                ) {
                    Icon(LunariumIcons.ChevronLeft, contentDescription = strings.prevDayCd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp))
                }
                Text("${safeIdx + 1} / ${facts.size}", color = LunariumColors.Muted, fontSize = 13.sp)
                IconButton(
                    onClick = { factIdx++ },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LunariumColors.SurfaceElevated)
                        .border(1.dp, LunariumColors.Border, CircleShape),
                ) {
                    Icon(LunariumIcons.ChevronRight, contentDescription = strings.nextDayCd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp))
                }
            }
        }
        strings.worldCards.forEach { (title, body) ->
            GlassCard {
                Text(title, color = LunariumColors.AccentBlue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(body, color = LunariumColors.Text, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
internal fun GlassCard(content: @Composable () -> Unit) {
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}
