package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import app.lunarium.domain.astronomy.SkyDomeMath
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

private const val NGP_RA_RAD = 192.85948 * PI / 180.0
private const val NGP_DEC_RAD = 27.12825 * PI / 180.0
private const val L_NCP_RAD = 122.93192 * PI / 180.0

internal const val MW_LON_SEGMENTS = 72
internal const val MW_LAT_SEGMENTS = 16
internal const val MW_MIN_LAT_DEG = -40f
internal const val MW_MAX_LAT_DEG = 40f
internal const val MW_MIN_FORWARD_DOT = 0.08f

private const val GRID_COLS = MW_LON_SEGMENTS + 1
private const val GRID_ROWS = MW_LAT_SEGMENTS + 1
private const val GRID_VERTEX_COUNT = GRID_COLS * GRID_ROWS

internal fun galacticToUv(lDeg: Float, bDeg: Float): Pair<Float, Float> {
    val lSigned = if (lDeg in -180f..180f) {
        lDeg
    } else {
        (((lDeg + 180f) % 360f) + 360f) % 360f - 180f
    }
    val u = ((180f - lSigned) / 360f).coerceIn(0f, 1f)
    val bClamped = bDeg.coerceIn(MW_MIN_LAT_DEG, MW_MAX_LAT_DEG)
    val v = ((MW_MAX_LAT_DEG - bClamped) / (MW_MAX_LAT_DEG - MW_MIN_LAT_DEG)).coerceIn(0f, 1f)
    return u to v
}

internal fun galacticToEquatorialVec(lDeg: Double, bDeg: Double): Triple<Float, Float, Float> {
    val lRad = lDeg * PI / 180.0
    val bRad = bDeg * PI / 180.0
    val dl = L_NCP_RAD - lRad
    val sinDec = (sin(NGP_DEC_RAD) * sin(bRad) + cos(NGP_DEC_RAD) * cos(bRad) * cos(dl)).coerceIn(-1.0, 1.0)
    val decRad = asin(sinDec)
    val raRad = NGP_RA_RAD + atan2(
        cos(bRad) * sin(dl),
        cos(NGP_DEC_RAD) * sin(bRad) - sin(NGP_DEC_RAD) * cos(bRad) * cos(dl),
    )
    val cosDec = cos(decRad)
    return Triple((cosDec * cos(raRad)).toFloat(), (cosDec * sin(raRad)).toFloat(), sinDec.toFloat())
}

internal fun shouldCullMilkyWayTriangle(
    fDot0: Float,
    fDot1: Float,
    fDot2: Float,
    sinA0: Float,
    sinA1: Float,
    sinA2: Float,
): Boolean {
    if (fDot0 < MW_MIN_FORWARD_DOT || fDot1 < MW_MIN_FORWARD_DOT || fDot2 < MW_MIN_FORWARD_DOT) {
        return true
    }
    if (sinA0 <= -0.14f && sinA1 <= -0.14f && sinA2 <= -0.14f) {
        return true
    }
    return false
}

private object MilkyWayMeshCache {
    val ex = FloatArray(GRID_VERTEX_COUNT)
    val ey = FloatArray(GRID_VERTEX_COUNT)
    val ez = FloatArray(GRID_VERTEX_COUNT)
    val uNorm = FloatArray(GRID_VERTEX_COUNT)
    val vNorm = FloatArray(GRID_VERTEX_COUNT)

    init {
        var idx = 0
        for (i in 0..MW_LAT_SEGMENTS) {
            val bDeg = MW_MAX_LAT_DEG - ((MW_MAX_LAT_DEG - MW_MIN_LAT_DEG) * i / MW_LAT_SEGMENTS)
            for (j in 0..MW_LON_SEGMENTS) {
                val lDeg = 180f - (360f * j / MW_LON_SEGMENTS)
                val (vx, vy, vz) = galacticToEquatorialVec(lDeg.toDouble(), bDeg.toDouble())
                val (u, v) = galacticToUv(lDeg, bDeg)
                ex[idx] = vx
                ey[idx] = vy
                ez[idx] = vz
                uNorm[idx] = u
                vNorm[idx] = v
                idx++
            }
        }
    }
}

internal fun DrawScope.drawStarryMilkyWay(
    milkyWayTexture: MilkyWayTexture?,
    epochMillis: Long,
    latDeg: Double,
    lonDeg: Double,
    viewAzDeg: Double,
    viewAltDeg: Double,
    fovDeg: Double,
    emphasis: Float,
    blueSpaceBackdrop: Boolean,
) {
    if (milkyWayTexture == null) return

    val lstRad = SkyDomeMath.localSiderealDeg(epochMillis, lonDeg) * PI / 180.0
    val latRad = latDeg * PI / 180.0
    val cosLst = cos(lstRad); val sinLst = sin(lstRad)
    val cosLat = cos(latRad); val sinLat = sin(latRad)
    val azRad = viewAzDeg * PI / 180.0
    val altRad = SkyDomeMath.clampRenderAlt(viewAltDeg) * PI / 180.0
    val cosAlt = cos(altRad); val sinAlt = sin(altRad)
    val cosAz = cos(azRad); val sinAz = sin(azRad)

    val fx = cosAlt * cosAz; val fy = cosAlt * sinAz; val fz = sinAlt
    val rx = -sinAz; val ry = cosAz
    val ux = -sinAlt * cosAz; val uy = -sinAlt * sinAz; val uz = cosAlt
    val rHalf = (2.0 * tan((fovDeg.coerceIn(SkyDomeMath.COMPASS_MIN_FOV_DEG, SkyDomeMath.MAX_ATLAS_FOV_DEG) * 0.5) * PI / 180.0 * 0.5)).toFloat()

    val h00 = (-sinLat * cosLst).toFloat(); val h01 = (-sinLat * sinLst).toFloat(); val h02 = cosLat.toFloat()
    val h10 = (-sinLst).toFloat(); val h11 = cosLst.toFloat()
    val h20 = (cosLat * cosLst).toFloat(); val h21 = (cosLat * sinLst).toFloat(); val h22 = sinLat.toFloat()

    val fEx = (fx * h00 + fy * h10 + fz * h20).toFloat()
    val fEy = (fx * h01 + fy * h11 + fz * h21).toFloat()
    val fEz = (fx * h02 + fz * h22).toFloat()
    val rEx = (rx * h00 + ry * h10).toFloat()
    val rEy = (rx * h01 + ry * h11).toFloat()
    val rEz = (rx * h02).toFloat()
    val uEx = (ux * h00 + uy * h10 + uz * h20).toFloat()
    val uEy = (ux * h01 + uy * h11 + uz * h21).toFloat()
    val uEz = (ux * h02 + uz * h22).toFloat()

    val cx = size.width * 0.5f; val cy = size.height * 0.5f
    val halfSpan = min(size.width, size.height) * 0.5f
    val dim = (1f - 0.22f * emphasis) * (if (blueSpaceBackdrop) 0.90f else 0.96f)

    val vPx = FloatArray(GRID_VERTEX_COUNT)
    val vPy = FloatArray(GRID_VERTEX_COUNT)
    val vFDot = FloatArray(GRID_VERTEX_COUNT)
    val vSinA = FloatArray(GRID_VERTEX_COUNT)
    val vFade = FloatArray(GRID_VERTEX_COUNT)
    val vRemap = IntArray(GRID_VERTEX_COUNT) { -1 }

    for (v in 0 until GRID_VERTEX_COUNT) {
        val ex = MilkyWayMeshCache.ex[v]
        val ey = MilkyWayMeshCache.ey[v]
        val ez = MilkyWayMeshCache.ez[v]
        val fDot = fEx * ex + fEy * ey + fEz * ez
        vFDot[v] = fDot
        val sinA = h20 * ex + h21 * ey + h22 * ez
        vSinA[v] = sinA
        if (fDot >= MW_MIN_FORWARD_DOT) {
            val k = 2f / (1f + fDot)
            vPx[v] = cx + ((rEx * ex + rEy * ey + rEz * ez) * k / rHalf) * halfSpan
            vPy[v] = cy - ((uEx * ex + uEy * ey + uEz * ez) * k / rHalf) * halfSpan
            val fade = smoothStep(-0.08f, 0.14f, sinA) * smoothStep(MW_MIN_FORWARD_DOT, 0.24f, fDot) * dim
            vFade[v] = fade.coerceIn(0f, 1f)
        }
    }

    val positions = ArrayList<Offset>(GRID_VERTEX_COUNT)
    val texCoords = ArrayList<Offset>(GRID_VERTEX_COUNT)
    val colors = ArrayList<Color>(GRID_VERTEX_COUNT)
    val indices = ArrayList<Int>(MW_LON_SEGMENTS * MW_LAT_SEGMENTS * 6)

    val pad = 32f
    val maxW = size.width + pad
    val maxH = size.height + pad
    val texW = milkyWayTexture.widthPx
    val texH = milkyWayTexture.heightPx

    fun emitVertex(v: Int): Int {
        val existing = vRemap[v]
        if (existing >= 0) return existing
        val mapped = positions.size
        vRemap[v] = mapped
        positions.add(Offset(vPx[v], vPy[v]))
        texCoords.add(Offset(MilkyWayMeshCache.uNorm[v] * texW, MilkyWayMeshCache.vNorm[v] * texH))
        colors.add(Color.White.copy(alpha = vFade[v]))
        return mapped
    }

    fun emitTriangle(a: Int, b: Int, c: Int) {
        if (shouldCullMilkyWayTriangle(vFDot[a], vFDot[b], vFDot[c], vSinA[a], vSinA[b], vSinA[c])) return
        if (vFade[a] <= 0.002f && vFade[b] <= 0.002f && vFade[c] <= 0.002f) return
        val minX = min(vPx[a], min(vPx[b], vPx[c]))
        val maxX = max(vPx[a], max(vPx[b], vPx[c]))
        if (maxX < -pad || minX > maxW) return
        val minY = min(vPy[a], min(vPy[b], vPy[c]))
        val maxY = max(vPy[a], max(vPy[b], vPy[c]))
        if (maxY < -pad || minY > maxH) return
        indices.add(emitVertex(a))
        indices.add(emitVertex(b))
        indices.add(emitVertex(c))
    }

    for (i in 0 until MW_LAT_SEGMENTS) {
        val row0 = i * GRID_COLS
        val row1 = (i + 1) * GRID_COLS
        for (j in 0 until MW_LON_SEGMENTS) {
            val v00 = row0 + j
            val v10 = v00 + 1
            val v01 = row1 + j
            val v11 = v01 + 1
            emitTriangle(v00, v01, v10)
            emitTriangle(v10, v01, v11)
        }
    }

    if (indices.isEmpty()) return

    val vertices = Vertices(
        vertexMode = VertexMode.Triangles,
        positions = positions,
        textureCoordinates = texCoords,
        colors = colors,
        indices = indices,
    )
    val paint = Paint().apply {
        shader = milkyWayTexture.shader
        blendMode = BlendMode.Screen
        filterQuality = FilterQuality.High
        isAntiAlias = true
    }
    drawIntoCanvas { canvas ->
        canvas.drawVertices(vertices, BlendMode.Modulate, paint)
    }
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
