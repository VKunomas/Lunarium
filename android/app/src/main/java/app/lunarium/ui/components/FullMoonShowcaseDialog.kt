package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.formatCountdown
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.polishCopyFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.TimeZone

@Composable
fun FullMoonShowcaseDialog(
    nowMillis: Long,
    nextFullMillis: Long,
    strings: LunariumStrings,
    onOpenReminders: () -> Unit,
    onDismiss: () -> Unit,
) {
    val polish = remember(strings.lang) { polishCopyFor(strings.lang) }
    val monthIdx = remember(nextFullMillis) {
        Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = nextFullMillis
        }.get(Calendar.MONTH).coerceIn(0, 11)
    }
    val (moonTitle, moonDesc) = polish.monthlyFullMoons[monthIdx]

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.80f) { requestDismiss ->
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, LunariumColors.ScrubGold.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .systemBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = polish.showcaseEyebrow,
                        color = LunariumColors.ScrubGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 76.dp, vertical = 8.dp),
                    )
                Spacer(Modifier.height(10.dp))
                MoonDiskCanvas(
                    phase = 0.5,
                    illum = 1.0,
                    diskSize = 156.dp,
                    accessibilityLabel = moonTitle,
                    interactive = false,
                    animateIdle = false,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = moonTitle,
                    color = LunariumColors.Text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = moonDesc,
                    color = LunariumColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "${polish.peakLabel}: ${formatDateTime(nextFullMillis, strings.lang)}",
                    color = LunariumColors.AccentGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(LunariumColors.CountdownBg)
                        .border(1.dp, LunariumColors.CountdownBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = formatCountdown(nowMillis, nextFullMillis, strings),
                        color = LunariumColors.CountdownText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                requestDismiss()
                                onOpenReminders()
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f),
                                contentColor = LunariumColors.AccentGold,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Text(polish.remindersBtn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                LunariumModalActionPair(
                    topic = ModalHelpTopic.FULL_MOON_SHOWCASE,
                    lang = strings.lang,
                    onClose = requestDismiss,
                    modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                )
            }
        }
    }
}
