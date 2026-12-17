package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.MyMoonK10cCopy
import app.lunarium.ui.theme.LunariumColors

private val FooterPillSurface = Color(0xFF141826).copy(alpha = 0.62f)
private val FooterPillBorder = LunariumColors.Border

/**
 * Calm Luxury footer card housing the personal My Moon tools below the daily flow,
 * plus an optional calm matte Tarot Sanctuary entry pill when `!pureAstronomy`.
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
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (lang == AppLanguage.RU) "Личные инструменты" else "Personal Tools",
                color = LunariumColors.Text,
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
                if (!pureAstronomy && onOpenTarotSanctuary != null) {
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
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, FooterPillBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = FooterPillSurface,
            contentColor = LunariumColors.Text.copy(alpha = 0.90f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = LunariumColors.Text.copy(alpha = 0.90f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val badgeText = badgeLabel ?: if (badgeCount > 0) "$badgeCount" else null
        if (badgeText != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .background(LunariumColors.AccentSilver.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text(badgeText, color = LunariumColors.AccentSilver, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}
