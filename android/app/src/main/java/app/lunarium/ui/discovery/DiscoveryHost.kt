package app.lunarium.ui.discovery

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import app.lunarium.data.UserProfilePrefs
import app.lunarium.notifications.formatLocalYmd
import app.lunarium.ui.components.NotificationPromptSessionState
import app.lunarium.ui.components.loadSecretsDiscoveryState
import app.lunarium.ui.i18n.AppLanguage
import kotlinx.coroutines.delay

private const val DISCOVERY_TICK_MS = 250L

internal object DiscoverySessionState {
    var timerState: DiscoveryTimerState = DiscoveryTimerState()
    var shownInCurrentSession: Boolean = false
    var countedMeaningfulVisitInSession: Boolean = false

    fun reset() {
        timerState = DiscoveryTimerState()
        shownInCurrentSession = false
        countedMeaningfulVisitInSession = false
    }
}

private fun isTouchExplorationActive(context: Context): Boolean = runCatching {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    am != null && am.isEnabled && am.isTouchExplorationEnabled
}.getOrDefault(false)

private fun areNotificationsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@Composable
internal fun DiscoveryHost(
    context: Context,
    lang: AppLanguage,
    birthYmd: String?,
    showWelcome: Boolean,
    suppressForModal: Boolean,
    isAppResumed: Boolean = true,
    isWelcomeGlideActive: Boolean = false,
    isScrubbing: Boolean = false,
    isOnMainTabs: Boolean = true,
    reducedMotion: Boolean = false,
    onAction: (DiscoveryTarget) -> Unit = {},
) {
    var activeTip by remember { mutableStateOf<DiscoveryTip?>(null) }
    val latestContext by rememberUpdatedState(context)
    val latestBirthYmd by rememberUpdatedState(birthYmd)
    val latestShowWelcome by rememberUpdatedState(showWelcome)
    val latestSuppressForModal by rememberUpdatedState(suppressForModal)
    val latestIsAppResumed by rememberUpdatedState(isAppResumed)
    val latestIsWelcomeGlideActive by rememberUpdatedState(isWelcomeGlideActive)
    val latestIsScrubbing by rememberUpdatedState(isScrubbing)
    val latestIsOnMainTabs by rememberUpdatedState(isOnMainTabs)

    LaunchedEffect(Unit) {
        while (true) {
            delay(DISCOVERY_TICK_MS)
            if (latestShowWelcome && activeTip != null) activeTip = null
            if (activeTip == null) {
                val nextTimer = stepDiscoveryTimer(
                    state = DiscoverySessionState.timerState,
                    elapsedMs = DISCOVERY_TICK_MS,
                    showWelcome = latestShowWelcome,
                    isWelcomeGlideActive = latestIsWelcomeGlideActive,
                    isScrubbing = latestIsScrubbing,
                    suppressForModal = latestSuppressForModal,
                    isAppResumed = latestIsAppResumed,
                    isOnMainTabs = latestIsOnMainTabs,
                )
                DiscoverySessionState.timerState = nextTimer

                if (!DiscoverySessionState.countedMeaningfulVisitInSession &&
                    nextTimer.activeDwellMs >= DISCOVERY_MEANINGFUL_VISIT_DWELL_MS
                ) {
                    DiscoveryStore.recordMeaningfulVisit(latestContext)
                    DiscoverySessionState.countedMeaningfulVisitInSession = true
                }

                if (nextTimer.activeDwellMs >= DISCOVERY_BIRTH_DEFER_DWELL_MS &&
                    !DiscoverySessionState.shownInCurrentSession &&
                    !NotificationPromptSessionState.shownInCurrentSession
                ) {
                    val snapshot = DiscoveryStore.loadState(latestContext)
                    val secrets = loadSecretsDiscoveryState(latestContext)
                    val profile = UserProfilePrefs.load(latestContext)
                    val mastered = computeMasteredDiscoveryIds(
                        secretsState = secrets,
                        profile = profile,
                        notificationsEnabled = areNotificationsGranted(latestContext),
                        widgetsInstalled = secrets.widgetsMastered,
                    )
                    val todayYmd = formatLocalYmd(System.currentTimeMillis())
                    val tip = decideDiscoveryTip(
                        todayYmd = todayYmd,
                        lastShownYmd = snapshot.lastShownYmd,
                        dismissStreak = snapshot.dismissStreak,
                        shownIds = snapshot.shownIds,
                        masteredIds = mastered,
                        shownInSession = DiscoverySessionState.shownInCurrentSession,
                        notificationPromptShownInSession = NotificationPromptSessionState.shownInCurrentSession,
                        showWelcome = latestShowWelcome,
                        isWelcomeGlideActive = latestIsWelcomeGlideActive,
                        isScrubbing = latestIsScrubbing,
                        suppressForModal = latestSuppressForModal,
                        isAppResumed = latestIsAppResumed,
                        isOnMainTabs = latestIsOnMainTabs,
                        activeDwellMs = nextTimer.activeDwellMs,
                        birthYmd = latestBirthYmd,
                        birthSkipAtMs = snapshot.birthSkipAtMs,
                        birthTipShown = snapshot.birthTipShown,
                        modalCooldownMs = nextTimer.modalCooldownMs,
                        entryGraceMs = nextTimer.entryGraceMs,
                        meaningfulVisitCount = snapshot.meaningfulVisitCount,
                        lastShownVisitCount = snapshot.lastShownVisitCount,
                    )
                    if (tip != null) {
                        DiscoverySessionState.shownInCurrentSession = true
                        NotificationPromptSessionState.shownInCurrentSession = true
                        DiscoveryStore.recordShown(latestContext, tip.id, todayYmd, snapshot.meaningfulVisitCount)
                        activeTip = tip
                    }
                }
            }
        }
    }

    val currentTip = activeTip ?: return
    val accessibilityActive = remember(context, currentTip.id) { isTouchExplorationActive(context) }

    DiscoveryCardOverlay(
        tip = currentTip,
        lang = lang,
        reducedMotion = reducedMotion,
        accessibilityActive = accessibilityActive,
        onTryIt = {
            val chosen = currentTip
            DiscoveryStore.recordAccepted(context, chosen.id)
            activeTip = null
            onAction(chosen.target)
        },
        onDismiss = {
            DiscoveryStore.recordDismissed(context)
            activeTip = null
        },
        onAutoDismiss = {
            activeTip = null
        },
    )
}
