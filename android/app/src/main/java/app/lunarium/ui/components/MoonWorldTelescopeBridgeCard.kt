package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.exploreCopyFor
import app.lunarium.ui.theme.LunariumColors

@Composable
fun MoonWorldTelescopeBridgeCard(
    lang: AppLanguage,
    epochMillis: Long,
    onOpenTelescopeFeature: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val feature = remember(epochMillis / 86_400_000L) {
        LunarMythCatalog.featuredLandmark(epochMillis)
    }
    val exploreCopy = remember(lang) { exploreCopyFor(lang) }
    val fc = exploreCopy.featureCopy(feature.id)
    val headline = remember(feature.id, exploreCopy) {
        MyMoonK10gCopy.formatLandmarkHeadline(feature, exploreCopy, exploreCopy.isRu)
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = MyMoonK10gCopy.telescopeBridgeKicker(lang).uppercase(),
                color = LunariumColors.AccentGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
            )
            Text(
                text = headline,
                color = LunariumColors.Text,
                fontSize = 17.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (fc.hint.isNotBlank()) {
                Text(
                    text = fc.hint,
                    color = LunariumColors.AccentSilver.copy(alpha = 0.80f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
            LunariumCardActionButton(
                label = MyMoonK10gCopy.telescopeBridgeCta(lang),
                onClick = {
                    LunariumHaptics.tickSoftTap(view)
                    onOpenTelescopeFeature(feature.id)
                },
                leadingIcon = {
                    TelescopeIcon(
                        color = LunariumColors.AccentGold,
                        modifier = Modifier.size(17.dp),
                    )
                },
            )
        }
    }
}
