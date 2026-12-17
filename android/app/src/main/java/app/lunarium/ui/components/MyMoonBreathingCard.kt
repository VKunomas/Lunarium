package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.LunariumColors

/**
 * Calm Luxury entry card for Lunar Breathing Studio with unified circular expand button.
 */
@Composable
fun MyMoonBreathingCard(
    suggestedMode: BreathingModeId,
    lang: AppLanguage,
    onOpenBreathing: (BreathingModeId) -> Unit,
    modifier: Modifier = Modifier,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
) {
    val view = LocalView.current
    val copy = remember(lang) { myMoonK10cCopyFor(lang) }
    val modeCopy = copy.breathingModes[suggestedMode]
    val invitation = remember(guidanceVoice, gender, lang) {
        MyMoonK10gCopy.breathingCardInvitation(guidanceVoice, gender, lang)
    }
    val openAction: () -> Unit = {
        LunariumHaptics.tickSoftTap(view)
        onOpenBreathing(suggestedMode)
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, LunariumColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = openAction),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = copy.breathingStudioTitle,
                    color = LunariumColors.Text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                LunariumExpandCircleButton(
                    contentDescription = copy.breathingOpenButton,
                    onClick = openAction,
                )
            }

            Text(
                text = invitation,
                color = LunariumColors.Text.copy(alpha = 0.90f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val quietDetail = if (modeCopy != null) {
                "${modeCopy.title} · ${modeCopy.timingBadge}"
            } else {
                copy.breathingStudioSubtitle
            }
            Text(
                text = quietDetail,
                color = LunariumColors.Muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
