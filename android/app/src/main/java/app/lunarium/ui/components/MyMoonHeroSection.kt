package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.TagWindowCounts
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.util.Calendar
import java.util.Locale

/**
 * Unified Calm Luxury "My Moon Today" Hero with personal hook, diurnal window, resonance badge & lunar guidance.
 */
@Composable
fun MyMoonHeroSection(
    evaluation: BirthDateEvaluation,
    synthesis: PersonalDailySynthesis,
    profileName: String,
    lang: AppLanguage,
    gender: ProfileGender,
    strings: LunariumStrings,
    k10bCopy: MyMoonK10bCopy,
    modifier: Modifier = Modifier,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    pureAstronomy: Boolean = false,
    copy: MyMoonK10Copy? = null,
    dailyContext: DailyPersonalContext? = null,
    copyCoreStore: CopyCoreStore? = null,
    perceptionMode: PerceptionMode = if (pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM,
) {
    val nowMillis = remember(synthesis.todayPhaseIndex, synthesis.lunarDay) {
        System.currentTimeMillis()
    }
    val todayInfo = remember(nowMillis) { MoonCalculator.info(nowMillis) }
    val todayPhaseName = strings.phases[todayInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    val window = remember { IntradayLunarWindow.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val titlePrefix = MyMoonK10gCopy.heroTitle(lang)
    val headerLabel = if (profileName.isNotBlank()) "$titlePrefix · ${profileName.trim()}" else titlePrefix
    val hookSelection = remember(dailyContext, guidanceVoice, perceptionMode, lang, copyCoreStore) {
        dailyContext?.let { ctx ->
            val counts = copyCoreStore?.recent14dCounts(ctx.localEpochDay) ?: TagWindowCounts.EMPTY
            val excludeIds = copyCoreStore?.todayUsedIds(ctx.localEpochDay, excludeSurface = CopySurface.HERO_HOOK).orEmpty()
            val avoidForms = copyCoreStore?.let { store ->
                store.todayUsedForms(ctx.localEpochDay, excludeSurface = CopySurface.HERO_HOOK) +
                    store.avoidForms(CopySurface.HERO_HOOK, ctx.localEpochDay)
            }.orEmpty()
            val learning = copyCoreStore?.loadLearningProfile()
            val noteSem = copyCoreStore?.loadNoteSemanticSummary()
            val cal = Calendar.getInstance()
            val enriched = if (noteSem != null || learning != null) ctx.copy(
                softenVoice = ctx.softenVoice || (noteSem?.shouldSoftenVoice == true),
                dominantNoteStateKey = ctx.dominantNoteStateKey ?: noteSem?.dominantState?.name,
                daysSinceLastActive = maxOf(ctx.daysSinceLastActive, learning?.daysSinceLastActive(ctx.localEpochDay) ?: 0),
                consecutiveMisses = maxOf(ctx.consecutiveMisses, learning?.consecutiveMisses() ?: 0),
                isSundayEvening = ctx.isSundayEvening || (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY && cal.get(Calendar.HOUR_OF_DAY) >= 18),
            ) else ctx
            MyMoonK10gCopy.selectHeroHook(
                context = enriched, voice = guidanceVoice, perceptionMode = perceptionMode, lang = lang,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.HERO_HOOK, ctx.localEpochDay).orEmpty(),
                excludeIds = excludeIds, avoidForms = avoidForms, learning = learning,
                recentForms14d = counts.forms, recentAxes14d = counts.axes, total14d = counts.total,
                enableSalience = true,
            )
        }
    }
    LaunchedEffect(dailyContext?.localEpochDay, hookSelection?.id) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = hookSelection ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.HERO_HOOK, sel.id, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    val hookLine = hookSelection?.text ?: remember(window, guidanceVoice, gender, synthesis.todayPhaseIndex, lang) {
        MyMoonK10gCopy.heroHook(window, guidanceVoice, gender, synthesis.todayPhaseIndex, lang)
    }
    val alignmentPercent = remember(evaluation.ymdStorage, nowMillis, synthesis.resonanceScorePercent) {
        PersonalResonanceMath.computeSnapshot(evaluation.ymdStorage, nowMillis)?.alignmentPercent
            ?: synthesis.resonanceScorePercent
    }
    val resonanceBadge = if (pureAstronomy) {
        "${k10bCopy.pureAstroPhaseMatchLabel} · $alignmentPercent%"
    } else {
        "${k10bCopy.birthAlignmentLabel} · $alignmentPercent%"
    }
    val themeSelection = remember(dailyContext, synthesis.todayPhaseIndex, lang, pureAstronomy, copyCoreStore) {
        if (pureAstronomy || dailyContext == null) null else {
            val counts = copyCoreStore?.recent14dCounts(dailyContext.localEpochDay) ?: TagWindowCounts.EMPTY
            selectTheme(
                phaseIndex = synthesis.todayPhaseIndex, context = dailyContext, lang = lang,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.THEMES, dailyContext.localEpochDay).orEmpty(),
                avoidForms = copyCoreStore?.avoidForms(CopySurface.THEMES, dailyContext.localEpochDay).orEmpty(),
                learning = copyCoreStore?.loadLearningProfile(),
                recentForms14d = counts.forms, recentAxes14d = counts.axes, total14d = counts.total,
            )
        }
    }
    LaunchedEffect(dailyContext?.localEpochDay, themeSelection?.id) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = themeSelection ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.THEMES, sel.id, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    val guidanceLine = themeSelection?.text ?: remember(copy, synthesis.todayPhaseIndex, pureAstronomy) {
        if (pureAstronomy || copy == null || copy.horoscopeThemes.isEmpty()) ""
        else copy.horoscopeThemes[((synthesis.todayPhaseIndex % copy.horoscopeThemes.size) + copy.horoscopeThemes.size) % copy.horoscopeThemes.size]
    }
    val lunarDayCaption = remember(copy, synthesis.lunarDay) {
        copy?.let { String.format(Locale.US, it.passportLunarDayTemplate, synthesis.lunarDay) }.orEmpty()
    }
    val textPalette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 18.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = headerLabel,
                    color = textPalette.sectionHeaderGold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(LUNARIUM_BADGE_HEIGHT)
                        .background(textPalette.badgeBg, RoundedCornerShape(999.dp))
                        .border(0.75.dp, textPalette.sectionHeaderGold.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = resonanceBadge,
                        color = textPalette.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MoonDiskCanvas(
                    phase = todayInfo.phase,
                    illum = todayInfo.illum,
                    diskSize = 62.dp,
                    accessibilityLabel = todayPhaseName,
                    interactive = false,
                    animateIdle = false,
                    renderSizePx = 256,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = hookLine,
                        color = textPalette.primary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 21.sp,
                    )
                    Text(
                        text = MyMoonK10gCopy.windowTitle(window, lang),
                        color = textPalette.secondary,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val techLine = listOfNotNull(
                        "$todayPhaseName · ${formatPercent(todayInfo.illum)}",
                        lunarDayCaption.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Text(
                        text = techLine,
                        color = textPalette.muted,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (guidanceLine.isNotEmpty()) {
                Text(
                    text = guidanceLine,
                    color = textPalette.primary.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(textPalette.insetSurface, RoundedCornerShape(12.dp))
                        .border(0.7.dp, textPalette.innerBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun MyMoonBirthdayInputCard(
    inputField: TextFieldValue,
    showError: Boolean,
    isRu: Boolean,
    strings: LunariumStrings,
    onFieldChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onOpenPicker: () -> Unit,
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
) {
    val textPalette = DarkLeatherTextPalette
    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(strings.birthdayTitle, color = textPalette.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(strings.birthdayHint, color = textPalette.muted, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputField,
                    onValueChange = { next ->
                        val formatted = if (isRu) LunarCalendarMath.formatAutoHyphenRuInput(next.text, inputField.text) else next.text.take(10)
                        onFieldChange(
                            if (formatted == next.text) next else {
                                val cursor = if (isRu) LunarCalendarMath.mapFormattedCursor(next.text, next.selection.end, formatted) else next.selection.end.coerceIn(0, formatted.length)
                                TextFieldValue(text = formatted, selection = TextRange(cursor), composition = null)
                            },
                        )
                    },
                    placeholder = { Text(strings.birthdayPlaceholder, color = textPalette.muted, fontSize = 14.sp) },
                    singleLine = true, isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    trailingIcon = {
                        IconButton(onClick = onOpenPicker) {
                            Icon(LunariumIcons.CalendarTab, contentDescription = strings.pickDateCd, tint = textPalette.muted, modifier = Modifier.size(20.dp))
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPalette.primary.copy(alpha = 0.86f), unfocusedTextColor = textPalette.primary.copy(alpha = 0.68f),
                        focusedBorderColor = LunariumColors.AccentGold, unfocusedBorderColor = textPalette.innerBorder,
                        focusedContainerColor = textPalette.elevatedCardSurface, unfocusedContainerColor = textPalette.elevatedCardSurface,
                        cursorColor = LunariumColors.AccentGold,
                    ),
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onSubmit, shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) { Text(strings.birthdayShow, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
            if (showError) {
                Spacer(Modifier.height(6.dp))
                Text(strings.birthdayInvalid, color = Color(0xFFFF8A8A), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun MyMoonEmptyActionButton(label: String, badgeCount: Int = 0, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val textPalette = DarkLeatherTextPalette
    OutlinedButton(
        onClick = onClick, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, textPalette.outerCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = textPalette.cardSurface, contentColor = textPalette.primary),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp), modifier = modifier,
    ) {
        Text(label, fontSize = 12.5.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (badgeCount > 0) {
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
                Text("$badgeCount", color = textPalette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
