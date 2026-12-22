package app.lunarium.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.lunarium.notifications.LunarReminderPrefs
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

internal const val NOTIFICATION_PROMPT_ACTIVE_USE_MS = 55_000L
internal const val NOTIFICATION_PROMPT_POST_GLIDE_MIN_MS = 12_500L
internal const val NOTIFICATION_PROMPT_MODAL_SETTLE_MS = 3_500L
internal const val NOTIFICATION_PROMPT_ENTRY_GRACE_MS = 7_000L
private const val NOTIFICATION_PROMPT_TICK_MS = 250L

internal enum class InvitationCardKind { WIDGETS, NOTIFICATIONS }

internal fun offlinePrivacyCaption(lang: AppLanguage): String = if (lang == AppLanguage.RU) {
    "Полностью офлайн · без сети, подписок и передачи данных — всё остаётся на вашем телефоне."
} else {
    "Fully offline · no internet, subscriptions, or data sharing — everything stays on your phone."
}

internal data class NotificationPromptTimerState(
    val accumulatedActiveMs: Long = 0L,
    val postGlideMs: Long = 0L,
    val modalCooldownMs: Long = 0L,
    val entryGraceMs: Long = 0L,
    val wasAppResumed: Boolean = false,
    val ready: Boolean = false,
)

internal object NotificationPromptSessionState {
    var timerState: NotificationPromptTimerState = NotificationPromptTimerState()
    var shownInCurrentSession: Boolean = false
    var forceWidgetPreviewAfterReplay: Boolean = false
    fun reset() {
        timerState = NotificationPromptTimerState()
        shownInCurrentSession = false
        forceWidgetPreviewAfterReplay = false
    }
}

internal fun stepNotificationPromptTimer(
    state: NotificationPromptTimerState,
    elapsedMs: Long,
    showWelcome: Boolean,
    isWelcomeGlideActive: Boolean,
    birthYmd: String?,
    permissionGranted: Boolean,
    alreadyPrompted: Boolean,
    isAppResumed: Boolean,
    suppressForModal: Boolean,
    isScrubbing: Boolean,
): NotificationPromptTimerState {
    if (showWelcome || birthYmd.isNullOrBlank() || permissionGranted || alreadyPrompted) {
        return NotificationPromptTimerState()
    }
    if (!isAppResumed) return state.copy(entryGraceMs = 0L, wasAppResumed = false, ready = false)
    if (state.ready) return state
    val safeElapsed = elapsedMs.coerceAtLeast(0L)
    val nextActive = (state.accumulatedActiveMs + safeElapsed).coerceAtMost(NOTIFICATION_PROMPT_ACTIVE_USE_MS)
    val baseEntryGrace = if (!state.wasAppResumed) 0L else state.entryGraceMs
    val nextEntryGrace = (baseEntryGrace + safeElapsed).coerceAtMost(NOTIFICATION_PROMPT_ENTRY_GRACE_MS)
    if (isWelcomeGlideActive) {
        return NotificationPromptTimerState(nextActive, 0L, 0L, nextEntryGrace, wasAppResumed = true)
    }
    val nextPostGlide = (state.postGlideMs + safeElapsed).coerceAtMost(NOTIFICATION_PROMPT_POST_GLIDE_MIN_MS)
    if (suppressForModal || isScrubbing) {
        return NotificationPromptTimerState(nextActive, nextPostGlide, NOTIFICATION_PROMPT_MODAL_SETTLE_MS, nextEntryGrace, true, false)
    }
    val drainedCooldown = (state.modalCooldownMs - safeElapsed).coerceAtLeast(0L)
    return NotificationPromptTimerState(
        accumulatedActiveMs = nextActive,
        postGlideMs = nextPostGlide,
        modalCooldownMs = drainedCooldown,
        entryGraceMs = nextEntryGrace,
        wasAppResumed = true,
        ready = nextActive >= NOTIFICATION_PROMPT_ACTIVE_USE_MS &&
            nextPostGlide >= NOTIFICATION_PROMPT_POST_GLIDE_MIN_MS &&
            nextEntryGrace >= NOTIFICATION_PROMPT_ENTRY_GRACE_MS &&
            drainedCooldown == 0L,
    )
}

internal fun shouldShowNotificationPermissionPrompt(
    sdkInt: Int,
    birthYmd: String?,
    showWelcome: Boolean,
    permissionGranted: Boolean,
    alreadyPrompted: Boolean,
): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU &&
        !birthYmd.isNullOrBlank() &&
        !showWelcome &&
        !permissionGranted &&
        !alreadyPrompted

internal fun selectInvitationCardKind(
    visitCount: Int,
    firstVisitYmd: String?,
    todayYmd: String,
    widgetPromptShown: Boolean,
    anyWidgetInstalled: Boolean,
    notificationPromptShown: Boolean,
    sdkInt: Int,
    permissionGranted: Boolean,
    birthYmd: String?,
    showWelcome: Boolean,
    shownThisSession: Boolean,
    forceWidgetPreviewAfterReplay: Boolean = false,
): InvitationCardKind? {
    if (showWelcome || birthYmd.isNullOrBlank() || shownThisSession) return null
    val blockedByInstalled = anyWidgetInstalled && !forceWidgetPreviewAfterReplay
    if ((visitCount >= 1 || forceWidgetPreviewAfterReplay) && !widgetPromptShown && !blockedByInstalled) {
        return InvitationCardKind.WIDGETS
    }
    val nextCalendarDay = !firstVisitYmd.isNullOrBlank() && todayYmd > firstVisitYmd
    val canShowNotifications = visitCount >= 3 && nextCalendarDay &&
        shouldShowNotificationPermissionPrompt(sdkInt, birthYmd, showWelcome, permissionGranted, notificationPromptShown)
    return if (canShowNotifications) InvitationCardKind.NOTIFICATIONS else null
}

@Composable
internal fun PostBirthNotificationPermissionGate(
    context: Context,
    lang: AppLanguage,
    birthYmd: String?,
    showWelcome: Boolean,
    suppressForModal: Boolean,
    isAppResumed: Boolean = true,
    isWelcomeGlideActive: Boolean = false,
    isScrubbing: Boolean = false,
    reducedMotion: Boolean = false,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenWidgetSettings: () -> Unit = {},
) {
    var activeCard by remember { mutableStateOf<InvitationCardKind?>(null) }
    val latestContext by rememberUpdatedState(context)
    val latestBirthYmd by rememberUpdatedState(birthYmd)
    val latestShowWelcome by rememberUpdatedState(showWelcome)
    val latestSuppressForModal by rememberUpdatedState(suppressForModal)
    val latestIsAppResumed by rememberUpdatedState(isAppResumed)
    val latestIsWelcomeGlideActive by rememberUpdatedState(isWelcomeGlideActive)
    val latestIsScrubbing by rememberUpdatedState(isScrubbing)
    LaunchedEffect(Unit) {
        while (true) {
            delay(NOTIFICATION_PROMPT_TICK_MS)
            if (latestShowWelcome && activeCard != null) activeCard = null
            if (activeCard == null) {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(latestContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                val candidate = selectInvitationCardKind(
                    visitCount = LunarReminderPrefs.getAppVisitCount(latestContext),
                    firstVisitYmd = LunarReminderPrefs.getFirstVisitYmd(latestContext),
                    todayYmd = app.lunarium.notifications.formatLocalYmd(System.currentTimeMillis()),
                    widgetPromptShown = LunarReminderPrefs.wasWidgetPromptShown(latestContext),
                    anyWidgetInstalled = LunarReminderPrefs.isAnyLunariumWidgetInstalled(latestContext),
                    notificationPromptShown = LunarReminderPrefs.wasNotificationPermissionPrompted(latestContext),
                    sdkInt = Build.VERSION.SDK_INT,
                    permissionGranted = granted,
                    birthYmd = latestBirthYmd,
                    showWelcome = latestShowWelcome,
                    shownThisSession = NotificationPromptSessionState.shownInCurrentSession,
                    forceWidgetPreviewAfterReplay = NotificationPromptSessionState.forceWidgetPreviewAfterReplay,
                )
                val next = stepNotificationPromptTimer(
                    state = NotificationPromptSessionState.timerState, elapsedMs = NOTIFICATION_PROMPT_TICK_MS,
                    showWelcome = latestShowWelcome, isWelcomeGlideActive = latestIsWelcomeGlideActive,
                    birthYmd = latestBirthYmd, permissionGranted = false, alreadyPrompted = (candidate == null),
                    isAppResumed = latestIsAppResumed, suppressForModal = latestSuppressForModal,
                    isScrubbing = latestIsScrubbing,
                )
                NotificationPromptSessionState.timerState = next
                if (next.ready && !latestSuppressForModal && !latestIsScrubbing && candidate != null) {
                    NotificationPromptSessionState.shownInCurrentSession = true
                    if (candidate == InvitationCardKind.WIDGETS) {
                        NotificationPromptSessionState.forceWidgetPreviewAfterReplay = false
                    }
                    activeCard = candidate
                }
            }
        }
    }

    var displayedCard by remember { mutableStateOf(InvitationCardKind.WIDGETS) }
    if (activeCard != null) displayedCard = activeCard!!

    val calmEnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    AnimatedVisibility(
        visible = activeCard != null,
        enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(950, easing = calmEnterEasing)),
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(340, easing = FastOutSlowInEasing)),
    ) {
        val cardEnter = if (reducedMotion) EnterTransition.None else {
            fadeIn(tween(950, easing = calmEnterEasing)) +
                slideInVertically(tween(1000, easing = calmEnterEasing)) { it / 10 } +
                scaleIn(tween(1000, easing = calmEnterEasing), initialScale = 0.985f)
        }
        val cardExit = if (reducedMotion) ExitTransition.None else {
            fadeOut(tween(340, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(340, easing = FastOutSlowInEasing)) { it / 4 } +
                scaleOut(tween(340, easing = FastOutSlowInEasing), targetScale = 0.97f)
        }
        NotificationPermissionPromptCardOverlay(
            lang = lang,
            kind = displayedCard,
            cardModifier = Modifier.animateEnterExit(enter = cardEnter, exit = cardExit),
            onConfirm = {
                val chosen = displayedCard
                NotificationPromptSessionState.forceWidgetPreviewAfterReplay = false
                if (chosen == InvitationCardKind.WIDGETS) LunarReminderPrefs.markWidgetPromptShown(context)
                else LunarReminderPrefs.markNotificationPermissionPrompted(context)
                activeCard = null
                if (chosen == InvitationCardKind.WIDGETS) onOpenWidgetSettings() else onOpenNotificationSettings()
            },
            onDecline = {
                NotificationPromptSessionState.forceWidgetPreviewAfterReplay = false
                if (displayedCard == InvitationCardKind.WIDGETS) LunarReminderPrefs.markWidgetPromptShown(context)
                else LunarReminderPrefs.markNotificationPermissionPrompted(context)
                activeCard = null
            },
        )
    }
}

@Composable
internal fun NotificationPermissionPromptCardOverlay(
    lang: AppLanguage,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
    cardModifier: Modifier = Modifier,
    kind: InvitationCardKind = InvitationCardKind.NOTIFICATIONS,
) {
    val isRu = lang == AppLanguage.RU
    val isWidgets = kind == InvitationCardKind.WIDGETS
    val title = when {
        isWidgets && isRu -> "Луна на главном экране"
        isWidgets -> "The Moon on your home screen"
        isRu -> "Тихие лунные напоминания"
        else -> "Quiet lunar reminders"
    }
    val body = when {
        isWidgets && isRu -> "Виджеты с текущей фазой и неделей вперёд — спокойно и без лишнего на вашем рабочем столе."
        isWidgets -> "Widgets for today's phase and the week ahead — calm and uncluttered on your home screen."
        isRu -> "Полнолуние, редкие события неба и личный лунный ритм — только по делу и без лишнего шума."
        else -> "Full moons, rare sky events, and your personal lunar rhythm — gentle and never noisy."
    }
    val confirmLabel = if (isWidgets) (if (isRu) "Посмотреть" else "Explore") else (if (isRu) "Настроить" else "Set up")
    val declineLabel = if (isRu) "Не сейчас" else "Not now"
    val cardShape = RoundedCornerShape(22.dp)
    val rimBrush = Brush.verticalGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.42f), Color(0x24E6E2DA)))
    val glassBrush = Brush.verticalGradient(listOf(Color(0x9C111318), Color(0xB80A0C10)))
    val veilBrush = Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color(0x2405070D), 1f to Color(0x5C05070D))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(veilBrush)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDecline),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = cardModifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                .clip(cardShape)
                .background(glassBrush)
                .border(0.9.dp, rimBrush, cardShape)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Box(
                Modifier.fillMaxWidth().height(18.dp)
                    .background(Brush.verticalGradient(listOf(Color(0x1AF0DCAA), Color.Transparent))),
            )
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isWidgets) MiniWidgetsEmblem() else CrescentBellEmblem()
                    Text(title, color = LunariumColors.Text, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(body, color = LunariumColors.AccentSilver, fontSize = 13.5.sp, lineHeight = 19.sp)
                Text(offlinePrivacyCaption(lang), color = LunariumColors.Muted.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = 14.5.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDecline, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(declineLabel, color = LunariumColors.Muted, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.72f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.16f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                    ) {
                        Text(confirmLabel, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWidgetsEmblem() {
    val gold = LunariumColors.AccentGold
    Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0x16D9C89A)).border(0.75.dp, gold.copy(alpha = 0.36f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width; val h = size.height
            val stroke = Stroke(width = w * 0.09f)
            val r = CornerRadius(w * 0.12f, w * 0.12f)
            drawRoundRect(gold, Offset(w * 0.08f, h * 0.10f), Size(w * 0.84f, h * 0.36f), r, style = stroke)
            drawRoundRect(gold.copy(alpha = 0.75f), Offset(w * 0.08f, h * 0.56f), Size(w * 0.38f, h * 0.34f), r, style = stroke)
            drawRoundRect(gold.copy(alpha = 0.75f), Offset(w * 0.54f, h * 0.56f), Size(w * 0.38f, h * 0.34f), r, style = stroke)
            drawCircle(gold, radius = w * 0.075f, center = Offset(w * 0.28f, h * 0.28f))
        }
    }
}

@Composable
private fun CrescentBellEmblem() {
    val gold = LunariumColors.AccentGold
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(0x16D9C89A))
            .border(0.75.dp, gold.copy(alpha = 0.36f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width; val h = size.height
            val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bell = Path().apply {
                moveTo(w * 0.24f, h * 0.70f)
                cubicTo(w * 0.30f, h * 0.64f, w * 0.29f, h * 0.38f, w * 0.44f, h * 0.26f)
                moveTo(w * 0.24f, h * 0.70f)
                lineTo(w * 0.76f, h * 0.70f)
                cubicTo(w * 0.70f, h * 0.64f, w * 0.71f, h * 0.45f, w * 0.62f, h * 0.34f)
            }
            drawPath(bell, color = gold, style = stroke)
            drawCircle(color = gold, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.81f))
            drawArc(
                color = gold, startAngle = 35f, sweepAngle = 220f, useCenter = false,
                topLeft = Offset(w * 0.51f, h * 0.14f), size = Size(w * 0.26f, h * 0.26f), style = stroke,
            )
            drawCircle(color = gold.copy(alpha = 0.85f), radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.19f))
        }
    }
}
