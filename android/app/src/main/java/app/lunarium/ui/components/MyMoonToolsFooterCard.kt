package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.MyMoonK10cCopy
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.MyMoonLeatherCard

/**
 * Calm Luxury footer card housing the personal My Moon tools below the daily flow,
 * plus a quiet matte Tarot Sanctuary entry pill whenever [onOpenTarotSanctuary] is provided
 * (including in `SCIENCE` mode for opt-in access from the tools footer).
 */
@Composable
fun MyMoonToolsFooterCard(
    journalCount: Int,
    lang: AppLanguage,
    k10cCopy: MyMoonK10cCopy,
    onOpenPassport: () -> Unit,
    onOpenFriendForecast: () -> Unit,
    onOpenCompatibility: () -> Unit,
    onOpenJournal: () -> Unit,
    modifier: Modifier = Modifier,
    pureAstronomy: Boolean = false,
    onOpenTarotSanctuary: (() -> Unit)? = null,
) {
    val tarotUi = remember(lang) { LunarTarotCopy.ui(lang) }
    val textPalette = DarkLeatherTextPalette
    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (lang == AppLanguage.RU) "Личные инструменты" else "Personal Tools",
                color = textPalette.sectionHeaderGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FooterToolPill(k10cCopy.heroCardButton, modifier = Modifier.weight(1f), onClick = onOpenPassport)
                    FooterToolPill(k10cCopy.heroFriendButton, modifier = Modifier.weight(1f), onClick = onOpenFriendForecast)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FooterToolPill(k10cCopy.heroCompatButton, modifier = Modifier.weight(1f), onClick = onOpenCompatibility)
                    FooterToolPill(k10cCopy.heroJournalButton, badgeCount = journalCount, modifier = Modifier.weight(1f), onClick = onOpenJournal)
                }
                if (onOpenTarotSanctuary != null) {
                    FooterToolPill(
                        label = tarotUi.footerToolTitle,
                        badgeLabel = tarotUi.footerToolBadge,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenTarotSanctuary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterToolPill(
    label: String,
    badgeCount: Int = 0,
    badgeLabel: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val textPalette = LocalMyMoonTextPalette.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, textPalette.innerBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = textPalette.insetSurface,
            contentColor = textPalette.primary,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Text(
            text = label,
            color = textPalette.primary,
            fontSize = 12.5.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        val badgeText = badgeLabel ?: if (badgeCount > 0) "$badgeCount" else null
        if (badgeText != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(LUNARIUM_BADGE_HEIGHT)
                    .widthIn(min = LUNARIUM_BADGE_HEIGHT)
                    .background(textPalette.badgeBg, CircleShape)
                    .border(0.65.dp, textPalette.sectionHeaderGold.copy(alpha = 0.34f), CircleShape)
                    .padding(horizontal = 8.dp),
            ) {
                Text(badgeText, color = textPalette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }
        }
    }
}
