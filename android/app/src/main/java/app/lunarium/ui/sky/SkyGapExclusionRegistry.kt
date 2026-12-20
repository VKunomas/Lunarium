package app.lunarium.ui.sky

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

internal const val SKY_CARD_EDGE_FORGIVENESS_DP = 14f

internal data class SkyExclusionRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * Returns true if the tap coordinate (x, y) is deep inside any excluded card rect
 * (further than [edgeForgivenessPx] from the nearest outer edge).
 *
 * Points outside all cards or inside the forgiving outer edge strip return false
 * so sky gap taps (and near-edge misses when no card control consumed the tap) pass through.
 */
internal fun isPointBlockedByCards(
    x: Float,
    y: Float,
    rects: Collection<SkyExclusionRect>,
    edgeForgivenessPx: Float,
): Boolean {
    val margin = edgeForgivenessPx.coerceAtLeast(0f)
    for (r in rects) {
        if (x >= r.left && x <= r.right && y >= r.top && y <= r.bottom) {
            val distToEdge = minOf(x - r.left, r.right - x, y - r.top, r.bottom - y)
            if (distToEdge > margin) return true
        }
    }
    return false
}

internal val LocalSkyExclusionTabIndex = compositionLocalOf { -1 }

internal object SkyGapExclusionRegistry {
    private val boundsByTab = HashMap<Int, HashMap<Any, SkyExclusionRect>>()

    fun update(tabIndex: Int, id: Any, rect: SkyExclusionRect) {
        synchronized(boundsByTab) {
            boundsByTab.getOrPut(tabIndex) { HashMap() }[id] = rect
        }
    }

    fun remove(tabIndex: Int, id: Any) {
        synchronized(boundsByTab) {
            val map = boundsByTab[tabIndex] ?: return
            map.remove(id)
            if (map.isEmpty()) boundsByTab.remove(tabIndex)
        }
    }

    fun rectsForTab(tabIndex: Int): List<SkyExclusionRect> = synchronized(boundsByTab) {
        boundsByTab[tabIndex]?.values?.toList().orEmpty()
    }

    fun clearAll() {
        synchronized(boundsByTab) {
            boundsByTab.clear()
        }
    }
}

internal fun Modifier.excludeFromSkyTaps(id: Any): Modifier = composed {
    val tabIndex = LocalSkyExclusionTabIndex.current
    if (tabIndex < 0) return@composed this
    DisposableEffect(tabIndex, id) {
        onDispose { SkyGapExclusionRegistry.remove(tabIndex, id) }
    }
    this.onGloballyPositioned { coords ->
        if (!coords.isAttached) {
            SkyGapExclusionRegistry.remove(tabIndex, id)
            return@onGloballyPositioned
        }
        val b = coords.boundsInRoot()
        if (b.width > 1f && b.height > 1f) {
            SkyGapExclusionRegistry.update(tabIndex, id, SkyExclusionRect(b.left, b.top, b.right, b.bottom))
        } else {
            SkyGapExclusionRegistry.remove(tabIndex, id)
        }
    }
}
