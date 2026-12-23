package app.lunarium.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsAccordionCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentDot: Boolean = false,
    badgeText: String? = null,
    autoBringIntoView: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalSettingsTheme.current
    val view = LocalView.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var prevExpanded by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        val justExpanded = expanded && !prevExpanded
        prevExpanded = expanded
        if (justExpanded && autoBringIntoView) {
            delay(230L)
            bringIntoViewRequester.bringIntoView()
        }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220),
        label = "settingsAccordionChevron",
    )

    Surface(
        color = theme.cardGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) theme.accent.copy(alpha = 0.45f) else theme.border,
        ),
        modifier = modifier.fillMaxWidth().bringIntoViewRequester(bringIntoViewRequester),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                        LunariumHaptics.tickSoftTap(view)
                        onToggle()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            color = LunariumColors.Text,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                color = theme.accent.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.height(LUNARIUM_BADGE_HEIGHT),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = theme.accent,
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else if (accentDot) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(theme.accent),
                            )
                        }
                    }
                    if (!expanded && summary.isNotBlank()) {
                        Text(
                            text = summary,
                            color = LunariumColors.Muted,
                            fontSize = 12.sp,
                            lineHeight = 15.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = LunariumIcons.ChevronRight,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = theme.border)
                    content()
                }
            }
        }
    }
}

@Composable
internal fun goldSwitchColors(): androidx.compose.material3.SwitchColors {
    val theme = LocalSettingsTheme.current
    return SwitchDefaults.colors(
        checkedThumbColor = theme.accent,
        checkedTrackColor = theme.accent.copy(alpha = 0.28f),
        uncheckedThumbColor = LunariumColors.Muted,
        uncheckedTrackColor = theme.uncheckedTrack,
    )
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = if (enabled) LunariumColors.Text else LunariumColors.Muted, fontSize = 14.sp, lineHeight = 18.sp)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = LunariumColors.Muted, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, colors = goldSwitchColors())
    }
}

@Composable
internal fun SettingsGridChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = LocalSettingsTheme.current
    Surface(
        onClick = onClick, shape = RoundedCornerShape(12.dp),
        color = if (selected) theme.accent.copy(alpha = 0.16f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) theme.accent.copy(alpha = 0.55f) else theme.border),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) LunariumColors.Text else LunariumColors.Muted, fontSize = 12.sp, lineHeight = 14.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun SettingsPillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalSettingsTheme.current
    Surface(
        onClick = onClick, shape = CircleShape,
        color = if (selected) theme.accent.copy(alpha = 0.16f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) theme.accent.copy(alpha = 0.55f) else theme.border),
    ) {
        Text(label, color = if (selected) LunariumColors.Text else LunariumColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
    }
}

private const val GITHUB_REPO_URL = "https://github.com/VKunomas/Lunarium"
private const val GITHUB_ISSUES_URL = "https://github.com/VKunomas/Lunarium/issues"

/** About section displaying privacy/offline note, version, author, NASA credit, and repo links. */
@Composable
internal fun AboutAppSection(strings: LunariumStrings, version: String, isRu: Boolean) {
    val tagline = if (isRu) {
        "Без рекламы, подписок и сбора данных. ${strings.offlineNote}"
    } else {
        "No ads, subscriptions, or tracking. ${strings.offlineNote}"
    }
    Text(tagline, color = LunariumColors.Text, fontSize = 12.sp, lineHeight = 17.sp)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(if (isRu) "Версия: $version" else "Version: $version", color = LunariumColors.AccentSilver, fontSize = 12.sp)
        Text(if (isRu) "Автор: Владимир Козлов" else "Author: Vladimir Kozloff", color = LunariumColors.AccentSilver, fontSize = 12.sp)
        Text(strings.credit, color = LunariumColors.Muted, fontSize = 11.sp, lineHeight = 15.sp)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AboutLinkButton("GitHub", GITHUB_REPO_URL, Modifier.weight(1f))
        AboutLinkButton(if (isRu) "Идеи и отзывы" else "Feedback", GITHUB_ISSUES_URL, Modifier.weight(1f))
    }
}

@Composable
private fun AboutLinkButton(label: String, url: String, modifier: Modifier = Modifier) {
    val theme = LocalSettingsTheme.current
    val context = LocalContext.current
    val view = LocalView.current
    OutlinedButton(
        onClick = {
            LunariumHaptics.tickSoftTap(view)
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        },
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.65f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, color = theme.accent, fontSize = 12.sp, lineHeight = 14.5.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
