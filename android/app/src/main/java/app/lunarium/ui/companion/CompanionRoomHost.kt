package app.lunarium.ui.companion

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CompanionStore
import app.lunarium.data.CopyContextLoader
import app.lunarium.data.UserProfilePrefs
import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionEngine
import app.lunarium.domain.companion.CompanionResonanceState
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.copy.CopyDay
import app.lunarium.ui.components.LunariumDimmerOverlay
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.screens.MyMoonSheetKind
import app.lunarium.ui.sky.SkyRewards
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonDarkLeather
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val KEY_REWARD_QUIZ_CORRECT = "reward_quiz_correct"
private const val KEY_INVITE_TOOLTIP_SEEN = "companion_invite_tooltip_seen_v1"
private const val KEY_MYMOON_CARD_DISMISSED = "companion_mymoon_card_dismissed_v1"

enum class CompanionDeepLink { BIORHYTHMS, TAROT, BREATHING, MY_MOON, SKY }

@Stable
class CompanionChromeController(
    val store: CompanionStore,
    state: CompanionState,
    val showCompanion: Boolean,
    val goldenHalo: Boolean,
    val contentDescription: String,
    val skyCatches: Int,
    val quizCorrect: Int,
    val hasBirthMoon: Boolean,
    val showHeaderInviteHint: Boolean = false,
    val showMyMoonInviteCard: Boolean = false,
    private val onStateChanged: (CompanionState) -> Unit,
    private val onMarkHeaderHintSeen: () -> Unit = {},
    private val onDismissMyMoonInviteCard: () -> Unit = {},
    private val onReloadFromDisk: () -> Unit = {},
) {
    val state: CompanionState = state
    val isAwakened: Boolean get() = state.awakened
    val isFlower: Boolean get() = state.archetype == CompanionArchetype.FLOWER
    fun updateState(next: CompanionState) = onStateChanged(next)
    fun markHeaderHintSeen() = onMarkHeaderHintSeen()
    fun dismissMyMoonInviteCard() = onDismissMyMoonInviteCard()
    fun reloadFromDisk() = onReloadFromDisk()
}

@Composable
fun rememberCompanionChromeController(
    context: Context,
    prefs: SharedPreferences,
    lang: AppLanguage,
    userProfile: UserProfileState,
    backupRestoreTick: Int,
    showRoom: Boolean,
    onAutoDismissRoom: () -> Unit,
): CompanionChromeController {
    val store = remember(context) { CompanionStore(context) }
    var state by remember(backupRestoreTick) { mutableStateOf(store.load()) }
    var quizCorrect by remember(backupRestoreTick, showRoom) { mutableIntStateOf(prefs.getInt(KEY_REWARD_QUIZ_CORRECT, 0)) }
    var headerHintSeen by remember(backupRestoreTick) { mutableStateOf(prefs.getBoolean(KEY_INVITE_TOOLTIP_SEEN, false)) }
    var myMoonCardDismissed by remember(backupRestoreTick) { mutableStateOf(prefs.getBoolean(KEY_MYMOON_CARD_DISMISSED, false)) }
    val showCompanion = userProfile.perceptionMode != PerceptionMode.SCIENCE
    val nowMillis = System.currentTimeMillis()
    val tz = TimeZone.getDefault()
    val todayEpochDay = CopyDay.localEpochDay(nowMillis, tz)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val isMidnight = CompanionDayWindow.forHour(cal.get(Calendar.HOUR_OF_DAY)) == CompanionDayWindow.MIDNIGHT
    val isFullMoon = remember(todayEpochDay) { MoonCalculator.info(nowMillis).nameIndex == 4 }

    LaunchedEffect(context, backupRestoreTick) {
        SkyRewards.ensureLoaded(context)
        quizCorrect = prefs.getInt(KEY_REWARD_QUIZ_CORRECT, 0)
    }
    LaunchedEffect(showCompanion, showRoom) {
        if (!showCompanion && showRoom) onAutoDismissRoom()
    }
    // Preserve Lunar Sleep so the golden halo invites waking rather than silently erasing sleep on launch.
    LaunchedEffect(showCompanion, todayEpochDay, isMidnight, isFullMoon, backupRestoreTick) {
        if (!showCompanion) return@LaunchedEffect
        val loaded = store.load()
        val sleeping = loaded.awakened && CompanionEngine.resonanceState(loaded, todayEpochDay) == CompanionResonanceState.LUNAR_SLEEP
        if (!sleeping) {
            val next = CompanionEngine.recordPassiveVisit(loaded, todayEpochDay, isMidnight, isFullMoon)
            if (next != loaded) { store.save(next); state = next } else if (state != loaded) state = loaded
        } else if (state != loaded) state = loaded
    }

    val skyCatches = SkyRewards.sputnikCatches + SkyRewards.cometCatches
    val hasBirthMoon = !userProfile.birthYmd.isNullOrBlank()
    val readyToAwaken = !state.awakened && CompanionEngine.isReadyToAwaken(state, skyCatches, quizCorrect, hasBirthMoon)
    val sleepingNow = state.awakened && CompanionEngine.resonanceState(state, todayEpochDay) == CompanionResonanceState.LUNAR_SLEEP
    val goldenHalo = showCompanion && (readyToAwaken || sleepingNow)
    val isRu = lang == AppLanguage.RU
    val cd = when {
        !state.awakened -> if (isRu) "Собеседник" else "Companion"
        state.archetype == CompanionArchetype.FLOWER -> if (isRu) "Лунный цветок" else "Moon flower"
        else -> if (isRu) "Лунный кристалл" else "Moon crystal"
    }
    val showHeaderInviteHint = showCompanion && !state.awakened && readyToAwaken && !headerHintSeen
    val showMyMoonInviteCard = showCompanion && !state.awakened && !myMoonCardDismissed
    return remember(store, state, showCompanion, goldenHalo, cd, skyCatches, quizCorrect, hasBirthMoon, showHeaderInviteHint, showMyMoonInviteCard) {
        CompanionChromeController(
            store = store, state = state, showCompanion = showCompanion, goldenHalo = goldenHalo,
            contentDescription = cd, skyCatches = skyCatches, quizCorrect = quizCorrect, hasBirthMoon = hasBirthMoon,
            showHeaderInviteHint = showHeaderInviteHint, showMyMoonInviteCard = showMyMoonInviteCard,
            onStateChanged = { next -> state = next },
            onMarkHeaderHintSeen = { if (!headerHintSeen) { headerHintSeen = true; prefs.edit().putBoolean(KEY_INVITE_TOOLTIP_SEEN, true).apply() } },
            onDismissMyMoonInviteCard = { if (!myMoonCardDismissed) { myMoonCardDismissed = true; prefs.edit().putBoolean(KEY_MYMOON_CARD_DISMISSED, true).apply() } },
            onReloadFromDisk = { state = store.load() },
        )
    }
}

@Composable
fun CompanionHeaderInvitePill(isRu: Boolean, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier.widthIn(max = 316.dp).clip(shape).background(MyMoonDarkLeather.surface)
            .border(0.9.dp, MyMoonDarkLeather.border, shape)
            .clickable(role = Role.Button, onClick = onOpen).padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFDDB878)))
        Text(
            text = if (isRu) "Собеседник готов к встрече" else "Companion ready to meet",
            color = Color(0xFFE6DCC9), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        val dismissCd = if (isRu) "Скрыть подсказку" else "Dismiss hint"
        Text(
            text = "×", color = Color(0xFFA99882), fontSize = 13.sp, lineHeight = 13.sp,
            modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onDismiss)
                .semantics { contentDescription = dismissCd }.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

@Composable
fun MyMoonCompanionInviteCard(
    isRu: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    perceptionMode: PerceptionMode = UserProfilePrefs.load(LocalContext.current).perceptionMode,
) {
    val subtitle = when (perceptionMode) {
        PerceptionMode.MYSTIC -> if (isRu) {
            "Чуткий собеседник, который слышит ваш резонанс с Луной, энергетику дня и знак карты Таро."
        } else {
            "An attuned companion listening to your lunar resonance, the day's energy, and your Tarot sign."
        }
        else -> if (isRu) {
            "Тихий собеседник, который сопоставляет биоритмы, фазу Луны и карту Таро, замечая ваши закономерности."
        } else {
            "A quiet companion pairing biorhythms, Moon phase, and Tarot to spot your personal patterns."
        }
    }
    MyMoonLeatherCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isRu) "Собеседник" else "Companion",
                color = LunariumColors.AccentGold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(text = subtitle, color = LocalMyMoonTextPalette.current.secondary, fontSize = 13.sp, lineHeight = 18.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color(0x8A33251C),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, Color(0x42D9B87A)),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onOpen),
                ) {
                    Text(
                        text = if (isRu) "Познакомиться" else "Meet companion",
                        color = Color(0xFFE6DCC9), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                Text(
                    text = if (isRu) "Позже" else "Later",
                    color = LocalMyMoonTextPalette.current.muted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onDismiss).padding(horizontal = 8.dp, vertical = 7.dp),
                )
            }
        }
    }
}

/** In-window D-14 host for [CompanionRoomSheet] over the live star sky. */
@Composable
fun CompanionRoomHost(
    visible: Boolean,
    controller: CompanionChromeController,
    context: Context,
    lang: AppLanguage,
    userProfile: UserProfileState,
    reducedMotion: Boolean,
    onDeepLink: (CompanionDeepLink) -> Unit,
    onDismiss: () -> Unit,
) {
    val active = visible && controller.showCompanion
    BackHandler(enabled = active) { onDismiss() }
    LunariumDimmerOverlay(targetState = if (active) Unit else null, scrimAlpha = 0.72f) {
        val nowMillis = remember(active) { System.currentTimeMillis() }
        val tz = remember { TimeZone.getDefault() }
        val dayYmd = remember(nowMillis) {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.format(Date(nowMillis))
        }
        val loadedCopy = remember(userProfile, dayYmd, lang, active) {
            CopyContextLoader.load(context = context, nowMillis = nowMillis, tz = tz, profile = userProfile)
        }
        val moon = remember(nowMillis) { MoonCalculator.info(nowMillis) }
        CompanionRoomSheet(
            state = controller.state, loadedCopy = loadedCopy, moon = moon, dayYmd = dayYmd,
            isRu = lang == AppLanguage.RU, reducedMotion = reducedMotion, skyCatches = controller.skyCatches,
            quizCorrect = controller.quizCorrect, hasBirthMoon = controller.hasBirthMoon,
            onStateChanged = controller::updateState,
            onOpenBiorhythms = { onDeepLink(CompanionDeepLink.BIORHYTHMS) },
            onOpenTarot = { onDeepLink(CompanionDeepLink.TAROT) },
            onOpenBreathing = { onDeepLink(CompanionDeepLink.BREATHING) },
            onDismiss = onDismiss,
            onOpenMyMoon = { onDeepLink(CompanionDeepLink.MY_MOON) },
            onOpenSky = { onDeepLink(CompanionDeepLink.SKY) },
        )
    }
}

fun handleCompanionDeepLink(
    link: CompanionDeepLink,
    userProfile: UserProfileState,
    closeRoom: () -> Unit,
    @Suppress("UNUSED_PARAMETER") markReturn: () -> Unit = {},
    setEval: (BirthDateEvaluation) -> Unit,
    resetTarotLaunch: () -> Unit,
    openSheet: (MyMoonSheetKind) -> Unit,
    openMyMoonTab: () -> Unit,
) {
    closeRoom()
    val eval = userProfile.birthYmd
        ?.let { LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false) }
        ?.let { LunarCalendarMath.evaluateBirthDate(it) }
    when {
        link == CompanionDeepLink.MY_MOON -> openMyMoonTab()
        link == CompanionDeepLink.SKY -> Unit
        link == CompanionDeepLink.BREATHING -> openSheet(MyMoonSheetKind.BREATHING)
        eval == null -> openMyMoonTab()
        link == CompanionDeepLink.BIORHYTHMS -> { setEval(eval); openSheet(MyMoonSheetKind.BIORHYTHM_DETAIL) }
        link == CompanionDeepLink.TAROT && userProfile.perceptionMode != PerceptionMode.SCIENCE -> {
            resetTarotLaunch(); setEval(eval); openSheet(MyMoonSheetKind.TAROT_DETAIL)
        }
    }
}
