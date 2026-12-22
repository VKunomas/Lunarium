package app.lunarium.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import app.lunarium.ui.discovery.DiscoveryTarget

internal const val WELCOME_SKIP_REVEAL_MS = 600

/** Routes a Discovery card CTA to the matching Settings section, Secrets, Observatory or tab. */
internal fun routeDiscoveryTarget(
    target: DiscoveryTarget,
    openSettings: (SettingsInitialSection) -> Unit,
    openSecrets: () -> Unit,
    openObservatory: () -> Unit,
    goToTab: (LunariumTab) -> Unit,
) = when (target) {
    DiscoveryTarget.SETTINGS_PERSONAL -> openSettings(SettingsInitialSection.PERSONAL)
    DiscoveryTarget.SETTINGS_WIDGETS -> openSettings(SettingsInitialSection.WIDGETS)
    DiscoveryTarget.SETTINGS_NOTIFICATIONS -> openSettings(SettingsInitialSection.NOTIFICATIONS)
    DiscoveryTarget.SECRETS -> openSecrets()
    DiscoveryTarget.OBSERVATORY -> openObservatory()
    DiscoveryTarget.MY_MOON -> goToTab(LunariumTab.MY_MOON)
    DiscoveryTarget.CALENDAR -> goToTab(LunariumTab.CALENDAR)
    DiscoveryTarget.SKY_SCRUB -> goToTab(LunariumTab.MOON)
}

/** Duration of the reveal after the welcome overlay closes: smooth only for "skip", instant otherwise. */
internal fun welcomeRevealDurationMs(
    showWelcomeOverlay: Boolean,
    welcomeCompletedViaSkip: Boolean,
    reducedMotion: Boolean,
): Int = if (showWelcomeOverlay || !welcomeCompletedViaSkip || reducedMotion) 0 else WELCOME_SKIP_REVEAL_MS

/**
 * Reveal alpha (0..1) of the Sky pager and chrome behind the welcome overlay.
 * - Welcome visible -> 0 immediately.
 * - Welcome skipped -> animates to 1 over ~600ms (FastOutSlowInEasing, 0ms with reduced motion).
 * - Welcome completed with birth date -> 1 immediately (the Moon glide controls chrome alpha).
 */
@Composable
internal fun rememberWelcomeRevealAlpha(
    showWelcomeOverlay: Boolean,
    welcomeCompletedViaSkip: Boolean,
    reducedMotion: Boolean,
): Float {
    val durationMs = welcomeRevealDurationMs(showWelcomeOverlay, welcomeCompletedViaSkip, reducedMotion)
    val alpha by animateFloatAsState(
        targetValue = if (showWelcomeOverlay) 0f else 1f,
        animationSpec = tween(durationMs, easing = FastOutSlowInEasing),
        label = "welcome_reveal_alpha",
    )
    return alpha
}
