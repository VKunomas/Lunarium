package app.lunarium.ui.sky

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random

internal data class StarPt(val x: Float, val y: Float, val r: Float, val color: Color)
internal data class StarLayer(val tileDp: Float, val parallaxDp: Float, val alpha: Float, val hero: Boolean, val pts: List<StarPt>)

/** Template layers: sizes, colors and parallax. Positions are re-rolled per calendar day by [DailyHeroStarfield]. */
internal val STAR_LAYERS = listOf(
    StarLayer(400f, 42f, 0.58f, false, listOf(StarPt(20f, 30f, 1f, Color.White), StarPt(140f, 80f, 1f, Color(0xFFCFD8FF)), StarPt(230f, 160f, 1.5f, Color.White), StarPt(310f, 40f, 1f, Color(0xFFDFE6FF)), StarPt(90f, 220f, 1f, Color.White), StarPt(360f, 260f, 1.5f, Color.White), StarPt(40f, 330f, 1f, Color(0xFFCFD8FF)), StarPt(270f, 350f, 1f, Color.White))),
    StarLayer(290f, 62f, 0.44f, false, listOf(StarPt(60f, 120f, 1f, Color.White), StarPt(180f, 260f, 1f, Color(0xFFE8ECFF)), StarPt(250f, 60f, 1.8f, Color(0xF0FFFFFF)), StarPt(120f, 40f, 1f, Color.White))),
    StarLayer(340f, 86f, 0.72f, true, listOf(StarPt(52f, 64f, 1.6f, Color.White), StarPt(196f, 44f, 1.2f, Color(0xFFD8E4FF)), StarPt(118f, 178f, 1.38f, Color(0xFFFFF3DC)), StarPt(284f, 142f, 1.52f, Color(0xFFE6EEFF)), StarPt(236f, 278f, 1.28f, Color.White))),
)

internal const val HERO_STARFIELD_SEED_BASE = 6143

/**
 * Deterministic per-[dayKey] star placement for one tile: stars (sizes/colors from [template]) are scattered
 * over a jittered grid so the whole bright pattern around the Moon changes every day, never just slides.
 */
internal fun dailyHeroStarPts(layerIdx: Int, dayKey: Long, template: List<StarPt>, tileDp: Float): List<StarPt> {
    val n = template.size
    if (n == 0) return template
    val rng = Random(dailyStarfieldSeed(HERO_STARFIELD_SEED_BASE + layerIdx * 131, dayKey).toLong())
    val cols = ceil(sqrt(n.toFloat())).toInt().coerceAtLeast(1)
    val rows = ceil(n / cols.toFloat()).toInt().coerceAtLeast(1)
    val cells = (0 until cols * rows).shuffled(rng).take(n)
    val order = template.indices.shuffled(rng)
    return cells.mapIndexed { i, cell ->
        val x = (cell % cols + 0.15f + rng.nextFloat() * 0.70f) * (tileDp / cols)
        val y = (cell / cols + 0.15f + rng.nextFloat() * 0.70f) * (tileDp / rows)
        template[order[i]].copy(x = x, y = y)
    }
}

internal object DailyHeroStarfield {
    private class DayCache(val dayKey: Long, val layers: List<List<StarPt>>)

    @Volatile
    private var cache = DayCache(Long.MIN_VALUE, STAR_LAYERS.map { it.pts })

    fun pointsFor(layerIdx: Int, dayKey: Long): List<StarPt> {
        var c = cache
        if (c.dayKey != dayKey) {
            c = DayCache(dayKey, STAR_LAYERS.mapIndexed { i, l -> dailyHeroStarPts(i, dayKey, l.pts, l.tileDp) })
            cache = c
        }
        return c.layers[layerIdx]
    }
}

/** Persisted Sputnik cooldown: repeat passes keep a >= 9 min gap across app switches; the first-launch premiere bypasses it. */
internal object SputnikCooldownStore {
    const val MIN_GAP_MS = 540_000L
    private const val PREFS = "lunarium_prefs"
    private const val KEY_LAST_PASS_MS = "sputnik_last_pass_ms"

    /** Session-seconds floor applied to the repeat-launch Sputnik start (ignored for the first-launch premiere). */
    @Volatile
    var floorSec: Float = 0f

    fun remainingSec(lastPassMs: Long, nowMs: Long, minGapMs: Long = MIN_GAP_MS): Float {
        if (lastPassMs <= 0L) return 0f
        return (lastPassMs + minGapMs - nowMs).coerceIn(0L, minGapMs) / 1000f
    }

    fun arm(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_PASS_MS, 0L)
        floorSec = remainingSec(last, nowMs)
    }

    fun markPass(context: Context, nowMs: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_LAST_PASS_MS, nowMs).apply()
    }
}
