package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.SkyDomeMath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Unlockable horizon silhouette themes (extensible for future K-10 / K-08a progression).
 */
enum class HorizonTheme {
    HILLS_AND_PINES,
}

internal data class ProjectedPineTree(
    val baseSx: Double,
    val baseSy: Double,
    val tipSx: Double,
    val tipSy: Double,
    val widthRatio: Float,
)

internal data class ProjectedHorizonSilhouette(
    val theme: HorizonTheme,
    val ridgeRuns: List<List<Pair<Double, Double>>>,
    val trees: List<ProjectedPineTree>,
)

private data class PineTreeSpec(
    val azDeg: Double,
    val heightDeg: Double,
    val widthRatio: Float,
)

private val SILHOUETTE_MASK_COLOR = Color(0xFF02040A)
private val HORIZON_ATMOS_GLOW = Color(0xFF1C2742).copy(alpha = 0.18f)
private val HORIZON_RIDGE_RIM = Color(0xFF2B3A61).copy(alpha = 0.24f)

private const val RIDGE_STEP_DEG = 1.5
private const val RIDGE_STEPS_360 = 240

private val PINE_CLUSTERS_360: List<PineTreeSpec> = buildPineClusters()

private fun buildPineClusters(): List<PineTreeSpec> {
    val rng = Random(4207)
    val clusterCenters = doubleArrayOf(
        11.0, 29.0, 52.0, 74.0, 98.0, 121.0, 143.0, 166.0, 189.0,
        214.0, 238.0, 261.0, 286.0, 309.0, 332.0, 351.0,
    )
    val specs = ArrayList<PineTreeSpec>(112)
    for (center in clusterCenters) {
        val count = 5 + rng.nextInt(5)
        val halfSpan = 3.6 + rng.nextDouble() * 2.4
        for (i in 0 until count) {
            val t = if (count == 1) 0.5 else i.toDouble() / (count - 1)
            val edgeBell = sin(t * PI).coerceAtLeast(0.25)
            val jitterAz = (t - 0.5) * 2.0 * halfSpan + (rng.nextDouble() - 0.5) * 0.55
            val az = ((center + jitterAz) % 360.0 + 360.0) % 360.0
            val heightDeg = (0.68 + edgeBell * 0.62 + rng.nextDouble() * 0.36).coerceIn(0.62, 1.62)
            val widthRatio = (0.31f + rng.nextFloat() * 0.13f)
            specs.add(PineTreeSpec(az, heightDeg, widthRatio))
        }
    }
    return specs
}

internal fun hillAltitudeDeg(azDeg: Double, theme: HorizonTheme = HorizonTheme.HILLS_AND_PINES): Double {
    if (theme != HorizonTheme.HILLS_AND_PINES) return 0.0
    val a = azDeg * PI / 180.0
    val raw = 0.40 +
        0.22 * sin(2.0 * a + 0.45) +
        0.15 * cos(5.0 * a - 1.05) +
        0.10 * sin(8.0 * a + 2.10) +
        0.06 * cos(13.0 * a + 0.65)
    return raw.coerceIn(0.06, 0.96)
}

internal fun projectHorizonSilhouette(
    viewAzDeg: Double,
    viewAltDeg: Double,
    fovDeg: Double,
    theme: HorizonTheme = HorizonTheme.HILLS_AND_PINES,
): ProjectedHorizonSilhouette {
    val projector = SkyDomeMath.atlasProjector(
        viewAzDeg = viewAzDeg,
        viewAltDeg = viewAltDeg,
        fovDeg = fovDeg,
        maxAbsSx = 2.8,
        maxAbsSy = 3.8,
        minForwardDot = -0.05,
    )
    val runs = ArrayList<List<Pair<Double, Double>>>(2)
    var current = ArrayList<Pair<Double, Double>>(160)
    val centerIdx = floor(viewAzDeg / RIDGE_STEP_DEG).toInt()
    for (k in -72..72) {
        val wrappedIdx = ((centerIdx + k) % RIDGE_STEPS_360 + RIDGE_STEPS_360) % RIDGE_STEPS_360
        val az = wrappedIdx * RIDGE_STEP_DEG
        val alt = hillAltitudeDeg(az, theme)
        val p = projector(alt, az)
        if (p != null) {
            val prev = current.lastOrNull()
            if (prev != null && hypot(p.first - prev.first, p.second - prev.second) > 1.4) {
                if (current.size >= 2) runs.add(current)
                current = ArrayList()
            }
            current.add(p)
        } else {
            if (current.size >= 2) runs.add(current)
            current = ArrayList()
        }
    }
    if (current.size >= 2) runs.add(current)

    val trees = ArrayList<ProjectedPineTree>(48)
    if (theme == HorizonTheme.HILLS_AND_PINES) {
        for (spec in PINE_CLUSTERS_360) {
            val dAz = ((spec.azDeg - viewAzDeg + 540.0) % 360.0) - 180.0
            if (abs(dAz) > 96.0) continue
            val hillAlt = hillAltitudeDeg(spec.azDeg, theme)
            val base = projector(hillAlt - 0.14, spec.azDeg) ?: continue
            val tip = projector(hillAlt + spec.heightDeg, spec.azDeg) ?: continue
            trees.add(ProjectedPineTree(base.first, base.second, tip.first, tip.second, spec.widthRatio))
        }
    }
    return ProjectedHorizonSilhouette(theme, runs, trees)
}

internal fun DrawScope.drawHorizonSilhouette(
    silhouette: ProjectedHorizonSilhouette,
    toPx: (Double, Double) -> Offset,
) {
    val padX = 48f
    val padBot = size.height + 64f
    for (run in silhouette.ridgeRuns) {
        if (run.size < 2) continue
        val groundPath = Path()
        val ridgePath = Path()
        val first = toPx(run.first().first, run.first().second)
        val last = toPx(run.last().first, run.last().second)
        ridgePath.moveTo(first.x, first.y)
        groundPath.moveTo(min(first.x, -padX), first.y)
        if (first.x > -padX) groundPath.lineTo(first.x, first.y)
        for (i in 1 until run.size) {
            val pt = toPx(run[i].first, run[i].second)
            ridgePath.lineTo(pt.x, pt.y)
            groundPath.lineTo(pt.x, pt.y)
        }
        if (last.x < size.width + padX) groundPath.lineTo(size.width + padX, last.y)
        groundPath.lineTo(max(last.x, size.width + padX), padBot)
        groundPath.lineTo(min(first.x, -padX), padBot)
        groundPath.close()

        drawPath(ridgePath, HORIZON_ATMOS_GLOW, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(ridgePath, HORIZON_RIDGE_RIM, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(groundPath, SILHOUETTE_MASK_COLOR)
    }

    if (silhouette.trees.isNotEmpty()) {
        val treesPath = Path()
        for (tree in silhouette.trees) {
            val base = toPx(tree.baseSx, tree.baseSy)
            if (base.x < -36f || base.x > size.width + 36f || base.y > size.height + 36f) continue
            val tip = toPx(tree.tipSx, tree.tipSy)
            val dx = tip.x - base.x
            val dy = tip.y - base.y
            val h = hypot(dx, dy)
            if (h < 2.2f) continue
            val ux = dx / h; val uy = dy / h
            val rx = -uy; val ry = ux
            val halfW = h * tree.widthRatio
            fun pt(upFrac: Float, rightFrac: Float): Offset =
                Offset(base.x + ux * (h * upFrac) + rx * (halfW * rightFrac), base.y + uy * (h * upFrac) + ry * (halfW * rightFrac))

            val pTip = tip
            val p1R = pt(0.64f, 0.38f); val n1R = pt(0.68f, 0.18f)
            val p2R = pt(0.35f, 0.72f); val n2R = pt(0.41f, 0.40f)
            val p3R = pt(0.06f, 1.00f); val bR = pt(0.0f, 0.24f)
            val bL = pt(0.0f, -0.24f); val p3L = pt(0.06f, -1.00f)
            val n2L = pt(0.41f, -0.40f); val p2L = pt(0.35f, -0.72f)
            val n1L = pt(0.68f, -0.18f); val p1L = pt(0.64f, -0.38f)

            treesPath.moveTo(pTip.x, pTip.y)
            treesPath.lineTo(p1R.x, p1R.y); treesPath.lineTo(n1R.x, n1R.y)
            treesPath.lineTo(p2R.x, p2R.y); treesPath.lineTo(n2R.x, n2R.y)
            treesPath.lineTo(p3R.x, p3R.y); treesPath.lineTo(bR.x, bR.y)
            treesPath.lineTo(bL.x, bL.y); treesPath.lineTo(p3L.x, p3L.y)
            treesPath.lineTo(n2L.x, n2L.y); treesPath.lineTo(p2L.x, p2L.y)
            treesPath.lineTo(n1L.x, n1L.y); treesPath.lineTo(p1L.x, p1L.y)
            treesPath.close()
        }
        drawPath(treesPath, SILHOUETTE_MASK_COLOR)
    }
}
