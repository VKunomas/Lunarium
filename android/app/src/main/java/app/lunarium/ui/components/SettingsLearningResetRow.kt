package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.widget.LunariumWidgetUpdater

/**
 * Calm 1-tap reset row for the offline text-learning profile inside Settings > Personal.
 * Leaves the journal, calibration history, and Tarot Mirror untouched.
 */
@Composable
internal fun SettingsLearningResetRow(
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val theme = LocalSettingsTheme.current
    val copyStore = remember(context) { CopyCoreStore(context) }
    var signalCount by remember(context) { mutableIntStateOf(copyStore.loadLearningProfile().totalSignals) }
    var justReset by remember { mutableStateOf(false) }

    val statusText = when {
        justReset -> MyMoonK10gCopy.learningResetConfirmed(lang)
        signalCount > 0 -> if (lang == AppLanguage.RU) "Накоплено сигналов: $signalCount" else "Signals collected: $signalCount"
        else -> if (lang == AppLanguage.RU) "Пока нет накопленных сигналов" else "No learning signals yet"
    }

    Surface(
        color = theme.trackBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, theme.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = MyMoonK10gCopy.learningResetTitle(lang),
                    color = LunariumColors.Text,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = MyMoonK10gCopy.learningResetSubtitle(lang),
                    color = LunariumColors.Muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusText,
                    color = if (justReset) theme.accent else LunariumColors.Muted,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (justReset) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                OutlinedButton(
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        copyStore.resetLearningProfile()
                        LunariumWidgetUpdater.updateAll(context)
                        signalCount = 0
                        justReset = true
                    },
                    enabled = signalCount > 0 || !justReset,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, if (signalCount > 0) theme.accent.copy(alpha = 0.6f) else theme.border),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = MyMoonK10gCopy.learningResetButton(lang),
                        color = if (signalCount > 0) theme.accent else LunariumColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
