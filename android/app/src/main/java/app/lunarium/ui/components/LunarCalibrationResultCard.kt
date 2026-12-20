package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

/**
 * Live Calibration Result block showing Resonance, Attention Trap, If-Then protocol, and 1-tap actions.
 */
@Composable
fun LunarCalibrationResultCard(
    model: CalibrationGuidanceModel,
    lang: AppLanguage,
    pureAstronomy: Boolean,
    onLaunchBreathing: (BreathingModeId) -> Unit,
    onOpenTarotWithCalibration: (LunarCalibrationSnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GuidanceBlock(
                title = MyMoonK10gCopy.resonanceSectionTitle(lang),
                body = MyMoonK10gCopy.guidanceResonance(model, lang),
                titleColor = LunariumColors.AccentGold,
                containerColor = LunariumColors.AccentGold.copy(alpha = 0.08f),
                borderColor = LunariumColors.AccentGold.copy(alpha = 0.30f),
            )
            GuidanceBlock(
                title = MyMoonK10gCopy.trapSectionTitle(lang),
                body = MyMoonK10gCopy.guidanceTrap(model, lang),
                titleColor = palette.secondary,
                containerColor = palette.insetSurface,
                borderColor = palette.innerBorder,
            )
            GuidanceBlock(
                title = MyMoonK10gCopy.ifThenSectionTitle(lang),
                body = MyMoonK10gCopy.guidanceIfThen(model, lang),
                titleColor = palette.primary,
                containerColor = palette.insetSurface,
                borderColor = palette.innerBorder,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        onLaunchBreathing(model.matchedBreathing)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LunariumColors.AccentGold.copy(alpha = 0.12f),
                        contentColor = LunariumColors.AccentGold,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = MyMoonK10gCopy.launchBreathingCta(model.matchedBreathing, lang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!pureAstronomy) {
                    OutlinedButton(
                        onClick = {
                            LunariumHaptics.tickSoftTap(view)
                            onOpenTarotWithCalibration(model.snapshot)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, palette.innerBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.insetSurface,
                            contentColor = palette.primary,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = MyMoonK10gCopy.launchTarotCta(lang),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidanceBlock(
    title: String,
    body: String,
    titleColor: Color,
    containerColor: Color,
    borderColor: Color,
) {
    val palette = LocalMyMoonTextPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(0.7.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(title, color = titleColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = palette.primary.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 18.5.sp)
    }
}
