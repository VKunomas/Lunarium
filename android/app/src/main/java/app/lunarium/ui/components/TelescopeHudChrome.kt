package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarFeature
import app.lunarium.domain.astronomy.ProjectedLunarFeature
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumExploreCopy
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.theme.LunariumColors

/** Unified dark graphite glass (~55%) and muted lunar silver tokens shared across Telescope controls. */
internal val TELESCOPE_GLASS_BG = Color(0x8C0E1220)
internal val TELESCOPE_HAIRLINE_BORDER = Color(0x28C4CFE2)
internal val TELESCOPE_SILVER_TEXT = Color(0xCCB8C4D8)
internal val TELESCOPE_SILVER_SUBTLE = Color(0x9EAEBACF)
internal val TELESCOPE_SILVER_ICON = Color(0xCCC0CCE0)
internal val TELESCOPE_ACTIVE_WASH = LunariumColors.AccentGold.copy(alpha = 0.16f)
internal val TELESCOPE_ACTIVE_BG = TELESCOPE_ACTIVE_WASH.compositeOver(TELESCOPE_GLASS_BG)
internal val TELESCOPE_ACTIVE_BORDER = LunariumColors.AccentGold.copy(alpha = 0.72f)
internal val TELESCOPE_CONTROL_HEIGHT = 36.dp
internal val TELESCOPE_STATUS_SLOT_HEIGHT = 34.dp
internal val TELESCOPE_CONTROL_BORDER_WIDTH = 1.dp
internal val TELESCOPE_STABILIZER_ICON_SIZE = 16.dp
internal const val TELESCOPE_STABILIZER_ARC_RADIUS_RATIO = 0.38f

internal val ATMOS_STABILIZER_LIVE_BG = TELESCOPE_GLASS_BG
internal val ATMOS_STABILIZER_STABILIZED_WASH = LunariumColors.AccentGold.copy(alpha = 0.16f)
internal val ATMOS_STABILIZER_STABILIZED_BG = ATMOS_STABILIZER_STABILIZED_WASH.compositeOver(TELESCOPE_GLASS_BG)
internal val ATMOS_STABILIZER_BORDER_LIVE = TELESCOPE_HAIRLINE_BORDER
internal val ATMOS_STABILIZER_BORDER_STABILIZED = LunariumColors.AccentGold.copy(alpha = 0.52f)
internal val ATMOS_ICON_STABILIZED = LunariumColors.AccentGold
private val ATMOS_ICON_LIVE = TELESCOPE_SILVER_ICON

internal data class ExploreListItem(val feature: LunarFeature, val isTerminator: Boolean)

@Composable
internal fun TelescopeTopHeader(
    title: String,
    resetLabel: String,
    lang: AppLanguage,
    showReset: Boolean,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f).padding(start = 4.dp), contentAlignment = Alignment.CenterStart) {
            Text(
                text = title,
                style = TextStyle(
                    color = TELESCOPE_SILVER_TEXT,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(color = Color(0xD904060C), offset = Offset(0f, 1.5f), blurRadius = 8f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showReset) {
                Text(
                    text = resetLabel, color = TELESCOPE_SILVER_TEXT, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    modifier = Modifier.height(TELESCOPE_CONTROL_HEIGHT).clip(CircleShape).background(TELESCOPE_GLASS_BG)
                        .border(TELESCOPE_CONTROL_BORDER_WIDTH, TELESCOPE_HAIRLINE_BORDER, CircleShape)
                        .clickable(role = Role.Button, onClick = onReset).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 12.dp),
                )
            }
            LunariumModalActionPair(
                topic = ModalHelpTopic.TELESCOPE,
                lang = lang,
                onClose = onDismiss,
                circleFillColor = TELESCOPE_GLASS_BG,
                circleBorderColor = TELESCOPE_HAIRLINE_BORDER,
            )
        }
    }
}

@Composable
internal fun TelescopeCratersButton(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        color = if (expanded) LunariumColors.AccentGold else TELESCOPE_SILVER_TEXT,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = modifier
            .height(TELESCOPE_CONTROL_HEIGHT)
            .clip(CircleShape)
            .background(if (expanded) TELESCOPE_ACTIVE_BG else TELESCOPE_GLASS_BG)
            .border(TELESCOPE_CONTROL_BORDER_WIDTH, if (expanded) TELESCOPE_ACTIVE_BORDER else TELESCOPE_HAIRLINE_BORDER, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = 13.dp),
    )
}

@Composable
internal fun TelescopeZoomScaleHud(
    zoom: Float,
    baseMag: Float,
    scaleText: String,
    barDp: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(TELESCOPE_CONTROL_HEIGHT)
            .clip(CircleShape)
            .background(TELESCOPE_GLASS_BG)
            .border(TELESCOPE_CONTROL_BORDER_WIDTH, TELESCOPE_HAIRLINE_BORDER, CircleShape)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = formatOpticalMagnification(zoom, baseMag),
            color = LunariumColors.AccentGold,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(38.dp),
        )
        Box(Modifier.width(1.dp).height(13.dp).background(TELESCOPE_HAIRLINE_BORDER))
        Text(
            text = scaleText,
            color = TELESCOPE_SILVER_TEXT,
            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(52.dp),
        )
        Box(modifier = Modifier.width(50.dp).height(10.dp), contentAlignment = Alignment.CenterStart) {
            Canvas(Modifier.width(barDp.coerceIn(18f, 50f).dp).height(7.dp)) {
                val stroke = 1.4.dp.toPx()
                val y = size.height - stroke * 0.5f
                val tick = size.height
                drawLine(TELESCOPE_SILVER_SUBTLE, Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
                drawLine(TELESCOPE_SILVER_SUBTLE, Offset(0f, y - tick * 0.8f), Offset(0f, y), stroke, StrokeCap.Round)
                drawLine(TELESCOPE_SILVER_SUBTLE, Offset(size.width * 0.5f, y - tick * 0.45f), Offset(size.width * 0.5f, y), stroke * 0.8f, StrokeCap.Round)
                drawLine(TELESCOPE_SILVER_SUBTLE, Offset(size.width, y - tick * 0.8f), Offset(size.width, y), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
internal fun TelescopeStabilizerIcon(
    stabilized: Boolean = false,
    sizeDp: Dp = 30.dp,
    iconSizeDp: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (stabilized) ATMOS_STABILIZER_STABILIZED_BG else ATMOS_STABILIZER_LIVE_BG
    val borderColor = if (stabilized) ATMOS_STABILIZER_BORDER_STABILIZED else ATMOS_STABILIZER_BORDER_LIVE
    val iconColor = if (stabilized) ATMOS_ICON_STABILIZED else ATMOS_ICON_LIVE
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(bgColor)
            .border(TELESCOPE_CONTROL_BORDER_WIDTH, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(iconSizeDp)) { drawCameraOisIcon(stabilized = stabilized, color = iconColor) }
    }
}

@Composable
internal fun TelescopeStabilizerButton(
    stabilized: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = telescopeAtmosphereModeLabel(stabilized, lang)
    val stateText = telescopeStabilizerStateLabel(stabilized, lang)
    TelescopeStabilizerIcon(
        stabilized = stabilized,
        sizeDp = TELESCOPE_CONTROL_HEIGHT,
        iconSizeDp = TELESCOPE_STABILIZER_ICON_SIZE,
        modifier = modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; stateDescription = stateText },
    )
}

private fun DrawScope.drawCameraOisIcon(stabilized: Boolean, color: Color) {
    val side = size.minDimension
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val lensRadius = side * 0.25f

    drawCircle(color = color, radius = lensRadius, center = center, style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(color = color.copy(alpha = if (stabilized) 0.95f else 0.86f), radius = side * 0.068f, center = center)

    if (stabilized) {
        val inner = side * 0.33f
        val outer = side * 0.45f
        val tickStroke = 1.35.dp.toPx()
        drawLine(color, Offset(center.x, center.y - outer), Offset(center.x, center.y - inner), tickStroke, StrokeCap.Round)
        drawLine(color, Offset(center.x, center.y + inner), Offset(center.x, center.y + outer), tickStroke, StrokeCap.Round)
        drawLine(color, Offset(center.x - outer, center.y), Offset(center.x - inner, center.y), tickStroke, StrokeCap.Round)
        drawLine(color, Offset(center.x + inner, center.y), Offset(center.x + outer, center.y), tickStroke, StrokeCap.Round)
    } else {
        val arcRadius = side * TELESCOPE_STABILIZER_ARC_RADIUS_RATIO
        val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
        val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
        val arcStroke = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
        drawArc(color.copy(alpha = 0.95f), 146f, 68f, useCenter = false, topLeft = topLeft, size = arcSize, style = arcStroke)
        drawArc(color.copy(alpha = 0.95f), -34f, 68f, useCenter = false, topLeft = topLeft, size = arcSize, style = arcStroke)
    }
}

@Composable
internal fun TelescopeAtmosphereToast(
    visible: Boolean,
    stabilized: Boolean,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val label = telescopeAtmosphereModeLabel(stabilized, lang)
    val accent = if (stabilized) LunariumColors.AccentGold else ATMOS_ICON_LIVE.copy(alpha = 0.86f)
    val borderColor = if (stabilized) ATMOS_STABILIZER_BORDER_STABILIZED else TELESCOPE_HAIRLINE_BORDER
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(150)), exit = fadeOut(tween(240)), modifier = modifier) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(TELESCOPE_GLASS_BG)
                    .border(TELESCOPE_CONTROL_BORDER_WIDTH, borderColor, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Text(
                    text = label,
                    color = if (stabilized) Color(0xFFEEDEB6) else TELESCOPE_SILVER_TEXT,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both,
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
internal fun CraterDetailCard(
    proj: ProjectedLunarFeature,
    copy: LunariumExploreCopy,
    closeDescription: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fc = copy.featureCopy(proj.feature.id)
    val isTerm = proj.solarAltDeg in 1.0..18.0
    val condText = if (isTerm) copy.terminatorShadows else copy.sunlitBasin
    val badgeColor = if (isTerm) LunariumColors.AccentGold else TELESCOPE_SILVER_SUBTLE
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(TELESCOPE_GLASS_BG)
            .border(TELESCOPE_CONTROL_BORDER_WIDTH, TELESCOPE_HAIRLINE_BORDER, RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(fc.name, color = TELESCOPE_SILVER_TEXT, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${copy.diameterText(proj.feature.diameterKm)} · $condText", color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(TELESCOPE_GLASS_BG)
                    .border(TELESCOPE_CONTROL_BORDER_WIDTH, TELESCOPE_HAIRLINE_BORDER, CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = closeDescription },
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = TELESCOPE_SILVER_SUBTLE, fontSize = 10.sp, fontWeight = FontWeight.Medium) }
        }
        Text(fc.hint, color = TELESCOPE_SILVER_TEXT.copy(alpha = 0.90f), fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
internal fun CraterChipStrip(
    listItems: List<ExploreListItem>,
    listState: LazyListState,
    selectedId: String?,
    copy: LunariumExploreCopy,
    onSelect: (String) -> Unit,
) {
    if (listItems.isEmpty()) {
        Text(
            text = copy.newMoonEmpty,
            color = TELESCOPE_SILVER_SUBTLE,
            fontSize = 12.sp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(TELESCOPE_GLASS_BG)
                .border(TELESCOPE_CONTROL_BORDER_WIDTH, TELESCOPE_HAIRLINE_BORDER, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        return
    }
    LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listItems, key = { it.feature.id }) { item ->
            val selected = item.feature.id == selectedId
            val fc = copy.featureCopy(item.feature.id)
            val badgeColor = if (item.isTerminator) LunariumColors.AccentGold else TELESCOPE_SILVER_SUBTLE
            Column(
                modifier = Modifier
                    .widthIn(min = 116.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) TELESCOPE_ACTIVE_BG else TELESCOPE_GLASS_BG)
                    .border(TELESCOPE_CONTROL_BORDER_WIDTH, if (selected) TELESCOPE_ACTIVE_BORDER else TELESCOPE_HAIRLINE_BORDER, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onSelect(item.feature.id) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(fc.name, color = TELESCOPE_SILVER_TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text("${if (item.isTerminator) copy.terminatorShadows else copy.sunlitBasin} · ${copy.diameterText(item.feature.diameterKm)}", color = badgeColor, fontSize = 10.sp)
            }
        }
    }
}
