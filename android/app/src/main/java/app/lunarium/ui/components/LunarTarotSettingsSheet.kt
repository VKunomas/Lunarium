package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

/**
 * Compact Sanctuary settings sheet built on [LunariumDimmerDialog] so it inherits
 * systemic bottom-bar and IME insets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LunarTarotSettingsSheet(
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    readingStyle: TarotReadingStyle,
    turnedEnabled: Boolean,
    onChangeStyle: (TarotReadingStyle) -> Unit,
    onToggleTurned: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.68f) { requestDismiss ->
        Surface(
            color = palette.elevatedCardSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.36f)),
            modifier = Modifier
                .fillMaxWidth().widthIn(max = 420.dp)
                .systemBarsPadding().imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = LunarTarotPractitionerCopy.settingsTitle(lang), color = LunariumColors.AccentGold,
                        fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold,
                        softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                    )
                    LunariumGoldCloseButton(
                        onClick = requestDismiss,
                        contentDescription = ui.closeContentDesc,
                        fillColor = palette.insetSurface,
                        borderColor = LunariumNavTokens.GoldBorder,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = LunarTarotPractitionerCopy.readingStyleSectionTitle(lang),
                        color = palette.secondary, fontSize = 12.5.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold, softWrap = true, maxLines = 2,
                        overflow = TextOverflow.Clip,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TarotReadingStyle.entries.forEach { style ->
                            val label = when (style) {
                                TarotReadingStyle.ARCHETYPAL -> ui.styleArchetypal
                                TarotReadingStyle.CLASSICAL -> ui.styleClassical
                                TarotReadingStyle.MYSTIC -> ui.styleMystic
                            }
                            TarotMattePill(label = label, selected = readingStyle == style) {
                                LunariumHaptics.tickSoftTap(view)
                                onChangeStyle(style)
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.outerCardBorder, thickness = 0.8.dp)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = LunarTarotPractitionerCopy.turnedAspectSectionTitle(lang),
                        color = palette.secondary, fontSize = 12.5.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold, softWrap = true, maxLines = 2,
                        overflow = TextOverflow.Clip,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(0.8.dp, palette.outerCardBorder, RoundedCornerShape(14.dp))
                            .clickable(role = Role.Switch) {
                                LunariumHaptics.tickSoftTap(view)
                                onToggleTurned(!turnedEnabled)
                            }
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ui.turnedToggleTitle, color = palette.primary,
                                fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                                softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
                            )
                            Text(
                                text = ui.turnedToggleSubtitle, color = palette.muted,
                                fontSize = 11.5.sp, lineHeight = 15.sp,
                                softWrap = true, maxLines = 3, overflow = TextOverflow.Clip,
                            )
                        }
                        val toggleLabel = if (lang == AppLanguage.RU) (if (turnedEnabled) "ВКЛ" else "ВЫКЛ") else (if (turnedEnabled) "ON" else "OFF")
                        TarotInfoBadge(label = toggleLabel, accent = turnedEnabled)
                    }
                }

                Spacer(Modifier.height(2.dp))
                Surface(
                    color = palette.badgeBg, shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.95.dp, LunariumColors.AccentGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); requestDismiss() },
                ) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = LunarTarotPractitionerCopy.settingsDoneAction(lang),
                            color = LunariumColors.AccentGold, fontSize = 14.sp, lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                            softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}
