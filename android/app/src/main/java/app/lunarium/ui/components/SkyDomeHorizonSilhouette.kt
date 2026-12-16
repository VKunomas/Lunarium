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
import kotlin.math.*
import kotlin.random.Random

/**
 * Unlockable horizon silhouette themes (extensible for future K-10 / K-08a progression).
 */
enum class HorizonTheme {
    HILLS_AND_PINES,
}

internal data class ProjectedPineTree(
    val baseSx: Double, val baseSy: Double, val tipSx: Double, val tipSy: Double,
    val widthRatio: Float, val tiers: Int, val seed: Int,
)

internal data class ProjectedHorizonSilhouette(
    val theme: HorizonTheme,
    val distantRidgeRuns: List<List<Pair<Double, Double>>>,
    val distantTrees: List<ProjectedPineTree>,
    val ridgeRuns: List<List<Pair<Double, Double>>>,
    val trees: List<ProjectedPineTree>,
)

private data class PineTreeSpec(
    val azDeg: Double, val heightDeg: Double, val widthRatio: Float, val tiers: Int, val seed: Int,
)

private val SILHOUETTE_MASK_COLOR = Color(0xFF02040A)
private val DISTANT_RIDGE_MASK_COLOR = Color(0xFF0A1120)
private val HORIZON_ATMOS_GLOW = Color(0xFF1C2742).copy(alpha = 0.20f)
private val DISTANT_RIDGE_RIM = Color(0xFF28375C).copy(alpha = 0.24f)
private val HORIZON_RIDGE_RIM = Color(0xFF202C49).copy(alpha = 0.26f)

private const val RIDGE_STEP_DEG = 1.5
private const val RIDGE_STEPS_360 = 240

private val FOREGROUND_PINES_360: List<PineTreeSpec> = buildForegroundPines()
private val DISTANT_PINES_360: List<PineTreeSpec> = buildDistantPines()

private fun buildForegroundPines(): List<PineTreeSpec> {
    val rng = Random(4207)
    // Varied stand centers leaving scenic open clearings so individual silhouettes stand out cleanly.
    val centers = doubleArrayOf(10.0, 32.0, 58.0, 82.0, 108.0, 134.0, 159.0, 184.0, 211.0, 237.0, 263.0, 289.0, 316.0, 342.0)
    val specs = ArrayList<PineTreeSpec>(96)
    var seed = 101
    for ((idx, center) in centers.withIndex()) {
        val count = 4 + rng.nextInt(4)
        val halfSpan = 3.8 + rng.nextDouble() * 2.4
        val heroIdx = (idx + rng.nextInt(count)) % count
        for (i in 0 until count) {
            val t = if (count == 1) 0.5 else i.toDouble() / (count - 1)
            val az = ((center + (t - 0.5) * 2.0 * halfSpan + (rng.nextDouble() - 0.5) * 0.75) % 360.0 + 360.0) % 360.0
            val (hDeg, wRatio, tiers) = when {
                i == heroIdx -> Triple(4.25 + rng.nextDouble() * 1.35, 0.23f + rng.nextFloat() * 0.05f, 5)
                rng.nextFloat() < 0.34f -> Triple(2.00 + rng.nextDouble() * 0.75, 0.29f + rng.nextFloat() * 0.06f, 4)
                else -> Triple(2.90 + rng.nextDouble() * 1.25, 0.25f + rng.nextFloat() * 0.06f, 5)
            }
            specs.add(PineTreeSpec(az, hDeg.coerceIn(2.0, 5.6), wRatio, tiers, seed++))
        }
    }
    return specs
}

private fun buildDistantPines(): List<PineTreeSpec> {
    val rng = Random(8419)
    val centers = doubleArrayOf(21.0, 46.0, 70.0, 96.0, 122.0, 148.0, 172.0, 198.0, 224.0, 250.0, 276.0, 303.0, 329.0, 353.0)
    val specs = ArrayList<PineTreeSpec>(64)
    var seed = 901
    for (center in centers) {
        val count = 3 + rng.nextInt(3)
        val halfSpan = 4.2 + rng.nextDouble() * 2.6
        for (i in 0 until count) {
            val t = if (count == 1) 0.5 else i.toDouble() / (count - 1)
            val az = ((center + (t - 0.5) * 2.0 * halfSpan + (rng.nextDouble() - 0.5) * 0.9) % 360.0 + 360.0) % 360.0
            specs.add(PineTreeSpec(az, (1.50 + rng.nextDouble() * 1.50).coerceIn(1.5, 3.0), 0.26f + rng.nextFloat() * 0.06f, 4, seed++))
        }
    }
    return specs
}

internal fun hillAltitudeDeg(azDeg: Double, theme: HorizonTheme = HorizonTheme.HILLS_AND_PINES): Double {
    if (theme != HorizonTheme.HILLS_AND_PINES) return 0.0
    val a = azDeg * PI / 180.0
    val raw = 0.68 + 0.24 * sin(2.0 * a + 0.45) + 0.16 * cos(5.0 * a - 1.05) + 0.10 * sin(8.0 * a + 2.10) + 0.06 * cos(13.0 * a + 0.65)
    return raw.coerceIn(0.25, 1.25)
}

private fun distantHillAltitudeDeg(azDeg: Double): Double {
    val a = azDeg * PI / 180.0
    val raw = 1.08 + 0.30 * cos(2.0 * a - 0.70) + 0.20 * sin(4.0 * a + 1.15) + 0.12 * cos(7.0 * a - 0.40) + 0.06 * sin(11.0 * a + 1.90)
    return raw.coerceIn(0.55, 1.78)
}

private fun sampleRidgeRuns(
    viewAzDeg: Double, projector: (Double, Double) -> Pair<Double, Double>?, altitudeAt: (Double) -> Double,
): List<List<Pair<Double, Double>>> {
    val runs = ArrayList<List<Pair<Double, Double>>>(2)
    var current = ArrayList<Pair<Double, Double>>(160)
    val centerIdx = floor(viewAzDeg / RIDGE_STEP_DEG).toInt()
    for (k in -72..72) {
        val wrappedIdx = ((centerIdx + k) % RIDGE_STEPS_360 + RIDGE_STEPS_360) % RIDGE_STEPS_360
        val az = wrappedIdx * RIDGE_STEP_DEG
        val p = projector(altitudeAt(az), az)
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
    return runs
}

private fun projectTrees(
    specs: List<PineTreeSpec>, viewAzDeg: Double, projector: (Double, Double) -> Pair<Double, Double>?, baseAltitudeAt: (Double) -> Double,
): List<ProjectedPineTree> {
    val out = ArrayList<ProjectedPineTree>(48)
    for (spec in specs) {
        val dAz = ((spec.azDeg - viewAzDeg + 540.0) % 360.0) - 180.0
        if (abs(dAz) > 96.0) continue
        val hillAlt = baseAltitudeAt(spec.azDeg)
        val base = projector(hillAlt - 0.18, spec.azDeg) ?: continue
        val tip = projector(hillAlt + spec.heightDeg, spec.azDeg) ?: continue
        out.add(ProjectedPineTree(base.first, base.second, tip.first, tip.second, spec.widthRatio, spec.tiers, spec.seed))
    }
    return out
}

internal fun projectHorizonSilhouette(
    viewAzDeg: Double, viewAltDeg: Double, fovDeg: Double, theme: HorizonTheme = HorizonTheme.HILLS_AND_PINES,
): ProjectedHorizonSilhouette {
    val projector = SkyDomeMath.atlasProjector(viewAzDeg, viewAltDeg, fovDeg, maxAbsSx = 2.8, maxAbsSy = 3.8, minForwardDot = -0.05)
    val fgRuns = sampleRidgeRuns(viewAzDeg, projector) { az -> hillAltitudeDeg(az, theme) }
    if (theme != HorizonTheme.HILLS_AND_PINES) return ProjectedHorizonSilhouette(theme, emptyList(), emptyList(), fgRuns, emptyList())
    val distRuns = sampleRidgeRuns(viewAzDeg, projector, ::distantHillAltitudeDeg)
    val distTrees = projectTrees(DISTANT_PINES_360, viewAzDeg, projector, ::distantHillAltitudeDeg)
    val fgTrees = projectTrees(FOREGROUND_PINES_360, viewAzDeg, projector) { az -> hillAltitudeDeg(az, theme) }
    return ProjectedHorizonSilhouette(theme, distRuns, distTrees, fgRuns, fgTrees)
}

internal fun DrawScope.drawHorizonSilhouette(silhouette: ProjectedHorizonSilhouette, toPx: (Double, Double) -> Offset) {
    drawRidgeLayer(silhouette.distantRidgeRuns, DISTANT_RIDGE_MASK_COLOR, HORIZON_ATMOS_GLOW, DISTANT_RIDGE_RIM, toPx)
    drawTreesLayer(silhouette.distantTrees, DISTANT_RIDGE_MASK_COLOR, toPx)
    drawRidgeLayer(silhouette.ridgeRuns, SILHOUETTE_MASK_COLOR, null, HORIZON_RIDGE_RIM, toPx)
    drawTreesLayer(silhouette.trees, SILHOUETTE_MASK_COLOR, toPx)
}

private fun DrawScope.drawRidgeLayer(
    runs: List<List<Pair<Double, Double>>>, fillColor: Color, glowColor: Color?, rimColor: Color, toPx: (Double, Double) -> Offset,
) {
    val padX = 48f
    val padBot = size.height + 64f
    for (run in runs) {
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

        if (glowColor != null) {
            drawPath(ridgePath, glowColor, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        drawPath(ridgePath, rimColor, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(groundPath, fillColor)
    }
}

private fun DrawScope.drawTreesLayer(trees: List<ProjectedPineTree>, fillColor: Color, toPx: (Double, Double) -> Offset) {
    if (trees.isEmpty()) return
    val treesPath = Path()
    for (tree in trees) {
        val base = toPx(tree.baseSx, tree.baseSy)
        if (base.x < -48f || base.x > size.width + 48f || base.y > size.height + 48f) continue
        val tip = toPx(tree.tipSx, tree.tipSy)
        val dx = tip.x - base.x; val dy = tip.y - base.y
        val h = hypot(dx, dy)
        if (h < 2.2f) continue
        appendConiferToPath(treesPath, base, tip, dx / h, dy / h, h, tree.widthRatio, tree.tiers, tree.seed)
    }
    drawPath(treesPath, fillColor)
}

private fun asym(seed: Int, tag: Int, scale: Float): Float {
    var x = seed * 747796405 + tag * 289133645 + 277803737
    x = ((x ushr 16) xor x) * 73244475
    x = (x ushr 16) xor x
    return ((x and 0xFF) / 127.5f - 1f) * scale
}

private fun appendConiferToPath(
    path: Path, base: Offset, tip: Offset, ux: Float, uy: Float, h: Float, widthRatio: Float, tiers: Int, seed: Int,
) {
    val rx = -uy; val ry = ux
    val halfW = h * widthRatio
    fun pt(up: Float, right: Float): Offset =
        Offset(base.x + ux * (h * up) + rx * (halfW * right), base.y + uy * (h * up) + ry * (halfW * right))

    val stages = tiers.coerceIn(4, 5)
    val tipsR = ArrayList<Offset>(stages); val notchesR = ArrayList<Offset>(stages)
    val tipsL = ArrayList<Offset>(stages); val notchesL = ArrayList<Offset>(stages)
    for (t in 0 until stages) {
        val frac = t.toFloat() / (stages - 1)
        val outUp = 0.78f - frac * 0.71f; val outW = 0.24f + frac * 0.76f
        val inUp = outUp + 0.038f; val inW = 0.11f + frac * 0.26f
        val trunkW = if (t == stages - 1) 0.15f else inW
        tipsR.add(pt(outUp + asym(seed, t * 4 + 1, 0.018f), (outW + asym(seed, t * 4 + 2, 0.08f)).coerceIn(0.18f, 1.12f)))
        notchesR.add(pt(inUp + asym(seed, t * 4 + 3, 0.012f), if (t == stages - 1) trunkW else (inW + asym(seed, t * 4 + 4, 0.03f)).coerceIn(0.08f, 0.45f)))
        tipsL.add(pt(outUp + asym(seed, t * 4 + 21, 0.018f), -(outW + asym(seed, t * 4 + 22, 0.08f)).coerceIn(0.18f, 1.12f)))
        notchesL.add(pt(inUp + asym(seed, t * 4 + 23, 0.012f), if (t == stages - 1) -trunkW else -(inW + asym(seed, t * 4 + 24, 0.03f)).coerceIn(0.08f, 0.45f)))
    }
    val bR = pt(0f, 0.14f); val bL = pt(0f, -0.14f)
    path.moveTo(tip.x, tip.y)
    for (t in 0 until stages) { path.lineTo(tipsR[t].x, tipsR[t].y); path.lineTo(notchesR[t].x, notchesR[t].y) }
    path.lineTo(bR.x, bR.y); path.lineTo(bL.x, bL.y)
    for (t in stages - 1 downTo 0) { path.lineTo(notchesL[t].x, notchesL[t].y); path.lineTo(tipsL[t].x, tipsL[t].y) }
    path.close()
}
