package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.JournalMood
import app.lunarium.data.LunarJournalEntry
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.moon.MiniMoonCanvas
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Full-screen offline Lunar Journal CRUD sheet backed by [LunarJournalStore].
 */
@Composable
fun LunarJournalSheet(
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    onEntriesChanged: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    lang: AppLanguage = strings.lang,
    activeLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    verdictQuote: String? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val locale = remember(lang) { localeFor(lang) }

    var entries by remember { mutableStateOf(LunarJournalStore.load(context)) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var draftMood by remember { mutableStateOf(JournalMood.CALM) }
    var draftNote by remember { mutableStateOf("") }

    fun closeEditor() { editingId = null; isEditorOpen = false; draftNote = ""; draftMood = JournalMood.CALM }

    fun saveEntry() {
        LunariumHaptics.tickSoftTap(view)
        val now = System.currentTimeMillis()
        val existing = editingId?.let { id -> entries.firstOrNull { it.id == id } }
        val entry = if (existing != null) {
            existing.copy(mood = draftMood, note = draftNote.trim(), updatedAtMillis = now)
        } else {
            val info = MoonCalculator.info(now)
            LunarJournalEntry(
                id = UUID.randomUUID().toString(),
                ymd = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now)),
                epochMillis = now,
                phaseNameIndex = info.nameIndex,
                illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
                lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1,
                mood = draftMood,
                note = draftNote.trim(),
                updatedAtMillis = now,
            )
        }
        val next = LunarJournalStore.upsert(context, entry)
        entries = next; onEntriesChanged(next.size); closeEditor()
    }

    fun deleteCurrent() {
        val targetId = editingId ?: return
        LunariumHaptics.tickSoftTap(view)
        val next = LunarJournalStore.delete(context, targetId)
        entries = next; onEntriesChanged(next.size); closeEditor()
    }

    BackHandler { if (isEditorOpen) closeEditor() else onDismiss() }
    val palette = LocalMyMoonTextPalette.current
    val backdrop = remember(palette) {
        val base = palette.elevatedCardSurface.copy(alpha = 1f)
        Brush.verticalGradient(
            listOf(
                lerp(Color(0xFF050608), base, 0.45f).copy(alpha = 0.96f),
                lerp(Color(0xFF050608), base, 0.68f).copy(alpha = 0.97f),
                lerp(Color(0xFF050608), base, 0.35f).copy(alpha = 0.96f),
            ),
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(backdrop)) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = copy.journalTitle,
                    color = LunariumColors.AccentGold,
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = LunariumColors.AccentGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) {
                            LunariumHaptics.tickSoftTap(view); editingId = null; draftMood = JournalMood.CALM; draftNote = ""; isEditorOpen = true
                        },
                    ) {
                        Text("+ ${copy.journalAddButton}", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                    }
                    LunariumModalActionPair(topic = ModalHelpTopic.JOURNAL, lang = lang, onClose = onDismiss)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (isEditorOpen) {
                val liveMoon = remember(isEditorOpen) { MoonCalculator.info(System.currentTimeMillis()) }
                JournalEditorCard(
                    copy = copy,
                    locale = locale,
                    liveMoon = liveMoon,
                    isEditingExisting = editingId != null,
                    selectedMood = draftMood,
                    note = draftNote,
                    onMoodChange = { LunariumHaptics.tickSoftTap(view); draftMood = it },
                    onNoteChange = { draftNote = it },
                    onSave = ::saveEntry,
                    onDelete = ::deleteCurrent,
                    onCancel = { LunariumHaptics.tickSoftTap(view); closeEditor() },
                    lang = lang,
                    activeLens = activeLens,
                    gender = gender,
                    verdictQuote = verdictQuote,
                )
                Spacer(Modifier.height(12.dp))
            }

            if (entries.isEmpty() && !isEditorOpen) {
                Surface(color = palette.cardSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, palette.outerCardBorder), modifier = Modifier.fillMaxWidth()) {
                    Text(copy.journalEmptyHint, color = palette.muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(16.dp))
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        JournalEntryRow(entry, strings, copy, locale) {
                            LunariumHaptics.tickSoftTap(view); editingId = entry.id; draftMood = entry.mood; draftNote = entry.note; isEditorOpen = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEntryRow(entry: LunarJournalEntry, strings: LunariumStrings, copy: MyMoonK10Copy, locale: Locale, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    val moonInfo = remember(entry.epochMillis) { MoonCalculator.info(entry.epochMillis) }
    val dateText = remember(entry.epochMillis, strings.lang) { formatShortDate(entry.epochMillis, strings.lang) }
    val dayText = remember(copy.passportLunarDayTemplate, entry.lunarDay, locale) { String.format(locale, copy.passportLunarDayTemplate, entry.lunarDay) }
    val moodText = copy.moodLabels[entry.mood.name] ?: entry.mood.name

    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.outerCardBorder),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(13.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniMoonCanvas(phase = moonInfo.phase, illum = entry.illumPercent / 100.0, size = 34.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("$dateText · $dayText", color = palette.secondary, fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                    Surface(color = palette.badgeBg, shape = RoundedCornerShape(999.dp), border = BorderStroke(0.5.dp, LunariumColors.AccentGold.copy(alpha = 0.35f))) {
                        Text(moodText, color = LunariumColors.AccentGold, fontSize = 10.5.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                if (entry.note.isNotBlank()) Text(entry.note, color = palette.primary, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}
