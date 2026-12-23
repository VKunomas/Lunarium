package app.lunarium.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import app.lunarium.data.CopyCoreStore
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.util.Calendar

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
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
    dailyContext: DailyPersonalContext? = null,
    copyCoreStore: CopyCoreStore? = null,
    window: IntradayLunarWindow = remember { IntradayLunarWindow.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) },
) {
    val view = LocalView.current
    val copy = remember(lang) { myMoonK10cCopyFor(lang) }
    val modeCopy = copy.breathingModes[suggestedMode]
    val selection = remember(suggestedMode, window, dailyContext, guidanceVoice, lang, copyCoreStore) {
        dailyContext?.let { ctx ->
            MyMoonK10gCopy.selectBreathingInvitation(
                mode = suggestedMode,
                window = window,
                context = ctx,
                voice = guidanceVoice,
                lang = lang,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.BREATHING, ctx.localEpochDay).orEmpty(),
                avoidForms = copyCoreStore?.avoidForms(CopySurface.BREATHING, ctx.localEpochDay).orEmpty(),
                learning = copyCoreStore?.loadLearningProfile(),
            )
        }
    }
    LaunchedEffect(dailyContext?.localEpochDay, selection?.id) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = selection ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.BREATHING, sel.id, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    val invitation = selection?.text ?: remember(guidanceVoice, gender, lang) {
        MyMoonK10gCopy.breathingCardInvitation(guidanceVoice, gender, lang)
    }
    val openAction: () -> Unit = {
        LunariumHaptics.tickSoftTap(view)
        onOpenBreathing(suggestedMode)
    }

    val textPalette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 16.dp,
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
                    color = textPalette.sectionHeaderGold,
                    fontSize = 15.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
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
                color = textPalette.primary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            val quietDetail = if (modeCopy != null) {
                "${modeCopy.title} · ${modeCopy.timingBadge}"
            } else {
                copy.breathingStudioSubtitle
            }
            Text(
                text = quietDetail,
                color = textPalette.muted,
                fontSize = 12.sp,
                lineHeight = 15.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
