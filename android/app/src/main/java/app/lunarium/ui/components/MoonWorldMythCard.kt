package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LunariumColors

private val MythCardPillBg = Color(0x1FFFFFFF)
private val MythReflectionBg = Color(0x12D9C89A)

@Composable
fun MoonWorldMythCard(
    lang: AppLanguage,
    epochMillis: Long,
    phaseIndex: Int,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val todayMyth = remember(epochMillis / 86_400_000L, phaseIndex) {
        LunarMythCatalog.forDay(epochMillis, phaseIndex)
    }
    var showReader by remember { mutableStateOf(false) }

    val openReader = {
        LunariumHaptics.tickSoftTap(view)
        showReader = true
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.34f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = openReader),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MyMoonK10gCopy.mythSectionKicker(lang).uppercase(),
                    color = LunariumColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                LunariumExpandCircleButton(
                    contentDescription = MyMoonK10gCopy.mythBrowseAllTitle(lang),
                    onClick = openReader,
                )
            }
            Text(
                text = MyMoonK10gCopy.mythTitle(todayMyth.id, lang),
                color = LunariumColors.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
            )
            Surface(
                shape = CircleShape,
                color = MythCardPillBg,
                border = BorderStroke(1.dp, LunariumColors.Border),
            ) {
                Text(
                    text = MyMoonK10gCopy.mythCulture(todayMyth.id, lang),
                    color = LunariumColors.AccentSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            Text(
                text = MyMoonK10gCopy.mythTeaser(todayMyth.id, lang),
                color = LunariumColors.AccentSilver.copy(alpha = 0.88f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
            Surface(
                color = MythReflectionBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = MyMoonK10gCopy.mythReflectionPrompt(todayMyth.id, lang),
                    color = LunariumColors.Text.copy(alpha = 0.92f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
            Surface(
                onClick = openReader,
                shape = CircleShape,
                color = MythCardPillBg,
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = MyMoonK10gCopy.mythBrowseAllTitle(lang),
                    color = LunariumColors.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                )
            }
        }
    }

    if (showReader) {
        MythReaderDialog(
            initialMyth = todayMyth,
            lang = lang,
            onDismiss = { showReader = false },
        )
    }
}
