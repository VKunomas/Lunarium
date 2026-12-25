package app.lunarium.ui.companion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.companion.*
import app.lunarium.domain.companion.memory.*
import app.lunarium.ui.haptics.*
import app.lunarium.ui.theme.DarkLeatherTextPalette

internal val MemoryCardFill = DarkLeatherTextPalette.cardSurface
internal val MemoryInsetFill = DarkLeatherTextPalette.insetSurface
internal val MemoryControlFill = Color(0x1AE8C98A)
internal val MemoryControlFillActive = Color(0x30E8C98A)
internal val MemoryBorder = DarkLeatherTextPalette.innerBorder
internal val MemoryControlBorder = Color(0x5AE6C282)
internal val MemoryTextPrimary = DarkLeatherTextPalette.primary
internal val MemoryTextSecondary = DarkLeatherTextPalette.secondary
internal val MemoryTextMuted = DarkLeatherTextPalette.muted
internal val MemoryGoldAccent = DarkLeatherTextPalette.sectionHeaderGold
internal val MemoryGoldFill = DarkLeatherTextPalette.badgeBg
internal val MemoryGoldBorder = DarkLeatherTextPalette.outerCardBorder
internal val MemoryRimHighlight = DarkLeatherTextPalette.topRimGlow
internal val MemoryBadgeNeutralBg = DarkLeatherTextPalette.badgeBg
internal val MemoryBadgeMutedBg = Color(0x286A5A4B)

internal fun playMemoryHaptic(view: android.view.View, archetype: CompanionArchetype, moment: TactileMoment = TactileMoment.MATCH_NEUTRAL) {
    val style = if (archetype == CompanionArchetype.FLOWER) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS
    CompanionHaptics.playMoment(view.context, style, moment)
}

/** Matte warm-espresso leather accordion row with optional badge, title, count pill, and chevron. */
@Composable
internal fun MemorySpoilerCard(
    title: String, count: Int, expanded: Boolean, archetype: CompanionArchetype = CompanionArchetype.FLOWER,
    leadingBadge: (@Composable () -> Unit)? = null, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val view = LocalView.current
    Surface(
        color = if (expanded) MemoryCardFill else MemoryInsetFill, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.85.dp, if (expanded) MemoryControlBorder else MemoryBorder), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { playMemoryHaptic(view, archetype); onToggle() }.padding(horizontal = 13.dp, vertical = 10.dp),
            ) {
                leadingBadge?.invoke()
                Text(title, color = MemoryTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.background(MemoryControlFill, RoundedCornerShape(999.dp)).border(0.9.dp, MemoryControlBorder, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                ) { Text(count.toString(), color = MemoryTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                Text(if (expanded) "▴" else "▾", color = MemoryTextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MemoryBorder)
                    content()
                }
            }
        }
    }
}

/** Calm warm-leather memory spoilers for learned traits and saved Quiet Finds. */
@Composable
fun CompanionTraitsMemorySection(
    snapshot: Wave8RoomSnapshot?, isRu: Boolean,
    onConfirmTrait: (LearnedTraitKey) -> Unit, onHideTrait: (LearnedTraitKey) -> Unit,
    onResetTrait: (LearnedTraitKey) -> Unit, onResetAllTraits: () -> Unit,
    onAcknowledgeQuietFind: (String) -> Unit, modifier: Modifier = Modifier,
    archetype: CompanionArchetype = CompanionArchetype.FLOWER,
    onChangeTraitValue: (LearnedTraitKey, String) -> Unit = { _, _ -> },
) {
    val traits = snapshot?.allTraits.orEmpty()
    val activeKeys = remember(snapshot) { snapshot?.activeTraits?.mapTo(HashSet()) { it.traitKey }.orEmpty() }
    val sortedFinds = remember(snapshot) { snapshot?.quietFinds.orEmpty().sortedWith(compareBy<SharedMilestone> { it.acknowledged }.thenByDescending { it.epochDay }) }
    var traitsExpanded by remember { mutableStateOf(false) }
    var findsExpanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MemorySpoilerCard(
            CompanionTraitsCopy.learnedTraitsHeader(isRu), traits.size, traitsExpanded, archetype,
            leadingBadge = { CompanionMemoryGlyphBadge(archetype, MemoryGoldAccent, 26.dp, 17.dp) },
            onToggle = { traitsExpanded = !traitsExpanded },
        ) { CompanionLearnedTraitsList(traits, activeKeys, isRu, onConfirmTrait, onHideTrait, onResetAllTraits, onChangeTraitValue, archetype) }
        MemorySpoilerCard(CompanionTraitsCopy.quietFindsHeader(isRu), sortedFinds.size, findsExpanded, archetype, onToggle = { findsExpanded = !findsExpanded }) { CompanionQuietFindsList(sortedFinds, isRu, onAcknowledgeQuietFind, archetype) }
    }
}

@Composable
internal fun CompanionLearnedTraitsList(
    traits: List<LearnedTrait>, activeKeys: Set<LearnedTraitKey>, isRu: Boolean,
    onConfirmTrait: (LearnedTraitKey) -> Unit, onHideTrait: (LearnedTraitKey) -> Unit,
    onResetAllTraits: () -> Unit, onChangeTraitValue: (LearnedTraitKey, String) -> Unit,
    archetype: CompanionArchetype = CompanionArchetype.FLOWER,
) {
    val view = LocalView.current
    var confirmResetAll by remember(traits.isEmpty()) { mutableStateOf(false) }
    if (traits.isEmpty()) { MemorySectionEmptyCard(CompanionTraitsCopy.memoryEmptyState(isRu)); return }
    traits.forEach { trait ->
        LearnedTraitCard(trait, trait.traitKey in activeKeys, isRu, archetype, { onConfirmTrait(trait.traitKey) }, { onHideTrait(trait.traitKey) }) { onChangeTraitValue(trait.traitKey, it) }
    }
    if (confirmResetAll) {
        ResetAllConfirmCard(isRu, archetype, onCancel = { confirmResetAll = false }) { confirmResetAll = false; onResetAllTraits() }
    } else {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                CompanionTraitsCopy.actionResetAll(isRu), color = MemoryTextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) { playMemoryHaptic(view, archetype); confirmResetAll = true }.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun CompanionQuietFindsList(sortedFinds: List<SharedMilestone>, isRu: Boolean, onAcknowledgeQuietFind: (String) -> Unit, archetype: CompanionArchetype = CompanionArchetype.FLOWER) {
    if (sortedFinds.isEmpty()) MemorySectionEmptyCard(CompanionTraitsCopy.quietFindsEmpty(isRu))
    else sortedFinds.forEach { find -> QuietFindCard(find, isRu, archetype) { onAcknowledgeQuietFind(find.milestoneId) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnedTraitCard(
    trait: LearnedTrait, isActive: Boolean, isRu: Boolean, archetype: CompanionArchetype,
    onConfirm: () -> Unit, onHide: () -> Unit, onChangeValue: (String) -> Unit,
) {
    val view = LocalView.current
    val isMuted = trait.userStatus == TraitUserStatus.MUTED
    val isPinned = trait.userStatus == TraitUserStatus.PINNED
    var editExpanded by remember(trait.traitKey) { mutableStateOf(false) }
    val badgeBg = when { isPinned -> MemoryGoldFill; isMuted -> MemoryBadgeMutedBg; else -> MemoryBadgeNeutralBg }
    val badgeColor = when { isPinned -> MemoryGoldAccent; isActive && !isMuted -> MemoryTextSecondary; else -> MemoryTextMuted }
    val options = remember(trait.traitKey, isRu) { CompanionTraitsCopy.traitOptions(trait.traitKey, isRu) }

    Surface(
        color = if (isMuted) MemoryInsetFill else MemoryCardFill, shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (isPinned) MemoryGoldBorder else MemoryBorder),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { playMemoryHaptic(view, archetype); editExpanded = !editExpanded },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(CompanionTraitsCopy.traitTitle(trait.traitKey, isRu), color = MemoryTextMuted, fontSize = 11.5.sp, lineHeight = 15.sp, modifier = Modifier.align(Alignment.CenterVertically))
                Text(
                    CompanionTraitsCopy.traitStatusLabel(trait.userStatus, isActive, isRu), color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterVertically).background(badgeBg, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Text(CompanionTraitsCopy.traitValueLabel(trait.traitKey, trait.traitValue, isRu), color = if (isMuted) MemoryTextSecondary else MemoryTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemoryActionChip(CompanionTraitsCopy.actionConfirmTrue(isRu), !isPinned, Modifier.weight(1f), !isPinned, archetype, TactileMoment.MATCH_HIT) { editExpanded = false; onConfirm() }
                MemoryActionChip(CompanionTraitsCopy.actionChange(isRu), editExpanded, Modifier.weight(1f), true, archetype) { editExpanded = !editExpanded }
            }
            AnimatedVisibility(visible = editExpanded) {
                Column(Modifier.fillMaxWidth().padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = MemoryBorder)
                    options.forEach { (value, label) -> TraitChoiceRow(label, !isMuted && trait.traitValue == value, false, archetype) { editExpanded = false; onChangeValue(value) } }
                    TraitChoiceRow(CompanionTraitsCopy.actionIgnoreForNow(isRu), isMuted, true, archetype) { editExpanded = false; onHide() }
                }
            }
        }
    }
}

@Composable
private fun TraitChoiceRow(label: String, selected: Boolean, quiet: Boolean, archetype: CompanionArchetype, onClick: () -> Unit) {
    val view = LocalView.current
    val bg = if (selected && !quiet) MemoryControlFillActive else MemoryControlFill
    val br = if (selected && !quiet) MemoryGoldBorder else MemoryControlBorder.copy(alpha = if (quiet) 0.55f else 0.85f)
    val fg = when { selected && !quiet -> MemoryGoldAccent; quiet -> MemoryTextMuted; else -> MemoryTextPrimary }
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp).clip(RoundedCornerShape(10.dp)).background(bg)
            .border(0.85.dp, br, RoundedCornerShape(10.dp)).clickable(role = Role.Button) { playMemoryHaptic(view, archetype); onClick() }.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        if (!quiet) Box(Modifier.size(7.dp).clip(CircleShape).background(if (selected) MemoryGoldAccent else Color.Transparent).border(0.9.dp, if (selected) MemoryGoldAccent else MemoryBorder, CircleShape))
        Text(label, color = fg, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (selected && !quiet) FontWeight.Medium else FontWeight.Normal)
    }
}

@Composable
private fun ResetAllConfirmCard(isRu: Boolean, archetype: CompanionArchetype, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Surface(color = MemoryCardFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.85.dp, MemoryGoldBorder), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(CompanionTraitsCopy.resetAllConfirmTitle(isRu), color = MemoryTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(CompanionTraitsCopy.resetAllConfirmBody(isRu), color = MemoryTextSecondary, fontSize = 12.sp, lineHeight = 16.5.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemoryActionChip(CompanionTraitsCopy.actionReset(isRu), true, Modifier.weight(1f), archetype = archetype, onClick = onConfirm)
                MemoryActionChip(CompanionTraitsCopy.actionCancel(isRu), false, Modifier.weight(1f), archetype = archetype, onClick = onCancel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuietFindCard(find: SharedMilestone, isRu: Boolean, archetype: CompanionArchetype, onAcknowledge: () -> Unit) {
    val view = LocalView.current
    val unread = !find.acknowledged
    val note = find.topicKey?.takeIf { it in CompanionQuietFindsEngine.ALL_TRIGGERS }
        ?.let { CompanionQuietFindsEngine.noteForTrigger(it, if (isRu) "ru" else "en") } ?: find.summaryNote
    Surface(
        color = if (unread) MemoryCardFill else MemoryInsetFill, shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (unread) MemoryGoldBorder else MemoryBorder),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = unread, role = Role.Button) { playMemoryHaptic(view, archetype, TactileMoment.MATCH_HIT); onAcknowledge() },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(CompanionTraitsCopy.quietFindTitle(find.topicKey, isRu), color = if (unread) MemoryGoldAccent else MemoryTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.CenterVertically))
                Text(formatMemoryYmd(find.ymd, isRu), color = MemoryTextMuted, fontSize = 11.5.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }
            note?.takeIf { it.isNotBlank() }?.let { Text(it, color = MemoryTextSecondary, fontSize = 12.sp, lineHeight = 16.5.sp) }
            if (unread) MemoryActionChip(CompanionTraitsCopy.actionResonates(isRu), true, archetype = archetype, hapticMoment = TactileMoment.MATCH_HIT, onClick = onAcknowledge)
        }
    }
}

@Composable
private fun MemoryActionChip(
    label: String, emphasized: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true,
    archetype: CompanionArchetype = CompanionArchetype.FLOWER, hapticMoment: TactileMoment = TactileMoment.MATCH_NEUTRAL, onClick: () -> Unit,
) {
    val view = LocalView.current
    val bg = when { !enabled -> MemoryControlFill.copy(alpha = 0.45f); emphasized -> MemoryControlFillActive; else -> MemoryControlFill }
    val br = when { !enabled -> MemoryBorder.copy(alpha = 0.65f); emphasized -> MemoryGoldBorder; else -> MemoryControlBorder }
    val fg = when { !enabled -> MemoryTextMuted; emphasized -> MemoryGoldAccent; else -> MemoryTextPrimary }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(10.dp)).background(bg)
            .border(0.9.dp, br, RoundedCornerShape(10.dp)).clickable(enabled = enabled, role = Role.Button) { playMemoryHaptic(view, archetype, hapticMoment); onClick() }.padding(horizontal = 12.dp, vertical = 6.dp),
    ) { Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** Refined circular warm-leather + gold badge holding the smooth Flower/Crystal emblem. */
@Composable
fun CompanionMemoryGlyphBadge(archetype: CompanionArchetype, glyphColor: Color = MemoryGoldAccent, badgeSize: Dp = 36.dp, glyphSize: Dp = 22.dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(badgeSize).clip(CircleShape).background(MemoryControlFill).border(0.9.dp, MemoryControlBorder, CircleShape),
    ) { CompanionCalmGlyph(archetype, glyphColor, glyphSize) }
}

/** Smooth 5-petal moon blossom / diamond Crystal emblem with proportional stroke and zero motion. */
@Composable
fun CompanionCalmGlyph(archetype: CompanionArchetype, color: Color, size: Dp = 17.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val cx = w * 0.5f; val cy = h * 0.5f; val r = this.size.minDimension * 0.5f
        val strokeW = (this.size.minDimension * 0.068f).coerceAtLeast(1.0.dp.toPx())
        if (archetype == CompanionArchetype.FLOWER) {
            val stroke = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val petal = Path().apply {
                moveTo(cx, cy - r * 0.21f)
                cubicTo(cx - r * 0.18f, cy - r * 0.44f, cx - r * 0.28f, cy - r * 0.74f, cx, cy - r * 0.88f)
                cubicTo(cx + r * 0.28f, cy - r * 0.74f, cx + r * 0.18f, cy - r * 0.44f, cx, cy - r * 0.21f); close()
            }
            val pivot = Offset(cx, cy)
            for (i in 0 until 5) rotate(i * 72f, pivot) { drawPath(petal, color.copy(alpha = 0.19f)); drawPath(petal, color.copy(alpha = 0.94f), style = stroke) }
            drawCircle(color.copy(alpha = 0.28f), r * 0.20f, pivot); drawCircle(color, r * 0.105f, pivot)
        } else {
            val dw = w * 0.31f; val dh = h * 0.41f
            val top = Offset(cx, cy - dh); val right = Offset(cx + dw, cy); val bottom = Offset(cx, cy + dh); val left = Offset(cx - dw, cy)
            val diamond = Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close() }
            drawPath(diamond, color.copy(alpha = 0.16f)); drawPath(diamond, color, style = Stroke(strokeW, join = StrokeJoin.Miter))
            drawLine(color.copy(alpha = 0.88f), top, bottom, strokeWidth = strokeW * 0.78f); drawLine(color.copy(alpha = 0.72f), left, right, strokeWidth = strokeW * 0.78f)
        }
    }
}

@Composable
internal fun MemorySectionEmptyCard(text: String) = Surface(
    color = MemoryInsetFill, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.85.dp, MemoryBorder), modifier = Modifier.fillMaxWidth(),
) { Text(text, color = MemoryTextMuted, fontSize = 12.sp, lineHeight = 16.5.sp, modifier = Modifier.padding(11.dp)) }

private val MEMORY_RU_MONTHS = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
private val MEMORY_EN_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun formatMemoryYmd(ymd: String, isRu: Boolean): String {
    val parts = ymd.split('-'); if (parts.size != 3) return ymd
    val day = parts[2].toIntOrNull() ?: return ymd; val monthIdx = (parts[1].toIntOrNull() ?: return ymd) - 1
    return "$day ${(if (isRu) MEMORY_RU_MONTHS else MEMORY_EN_MONTHS).getOrNull(monthIdx) ?: return ymd} ${parts[0]}"
}
