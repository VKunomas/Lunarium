package app.lunarium.ui.components

import app.lunarium.domain.astronomy.SkyDomeMath

internal const val COMPASS_ZOOM_RESET_LOOK_UP_DEG = 12.0
internal const val COMPASS_ZOOM_RESET_PITCH_DEG = 2.0
internal const val COMPASS_ZOOM_RESET_REARM_DEG = 6.0
internal const val COMPASS_ZOOM_RESET_DWELL_MS = 180L
internal const val COMPASS_ZOOM_RESET_ANIM_MS = 380
internal const val COMPASS_ZOOM_RESET_FOV_EPS = 2.0

internal data class CompassZoomResetState(
    val loweredSinceMs: Long? = null,
    val armed: Boolean = true,
    val hadLookedUp: Boolean = false,
)

internal fun shouldAutoResetCompassZoom(
    state: CompassZoomResetState,
    compassEnabled: Boolean,
    fovDeg: Double,
    pitchAltDeg: Double,
    nowMs: Long,
): Pair<CompassZoomResetState, Boolean> {
    if (!compassEnabled || fovDeg >= SkyDomeMath.DEFAULT_ATLAS_FOV_DEG - COMPASS_ZOOM_RESET_FOV_EPS) {
        return CompassZoomResetState(loweredSinceMs = null, armed = true, hadLookedUp = false) to false
    }
    if (!state.armed) {
        return if (pitchAltDeg > COMPASS_ZOOM_RESET_REARM_DEG) {
            CompassZoomResetState(
                loweredSinceMs = null,
                armed = true,
                hadLookedUp = pitchAltDeg >= COMPASS_ZOOM_RESET_LOOK_UP_DEG,
            ) to false
        } else {
            state to false
        }
    }
    val lookedUp = state.hadLookedUp || pitchAltDeg >= COMPASS_ZOOM_RESET_LOOK_UP_DEG
    if (!lookedUp) {
        return CompassZoomResetState(loweredSinceMs = null, armed = true, hadLookedUp = false) to false
    }
    if (pitchAltDeg > COMPASS_ZOOM_RESET_PITCH_DEG) {
        return CompassZoomResetState(loweredSinceMs = null, armed = true, hadLookedUp = true) to false
    }
    val since = state.loweredSinceMs ?: return CompassZoomResetState(nowMs, true, true) to false
    return if (nowMs - since >= COMPASS_ZOOM_RESET_DWELL_MS) {
        CompassZoomResetState(loweredSinceMs = null, armed = false, hadLookedUp = false) to true
    } else {
        CompassZoomResetState(loweredSinceMs = since, armed = true, hadLookedUp = true) to false
    }
}
