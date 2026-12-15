package app.mooncover.domain.astronomy

import kotlin.math.PI

/**
 * Jean Meeus, Astronomical Algorithms, ch. 48 & 49 periodic tables and constants.
 * Mirrors `mooncalc.js` verbatim (TT-UTC offset ~69s ignored for 1:1 parity).
 */
internal object MoonEphemerisTables {
    const val D2R = PI / 180.0
    const val CK = 1.0 / 1236.85
    const val SYN = 29.530588861
    const val MS_PER_DAY = 86_400_000.0
    const val MS_PER_DAY_LONG = 86_400_000L
    const val UNIX_EPOCH_JDE = 2440587.5

    val JDE_COEFFS = doubleArrayOf(
        2451550.09766, SYN / CK, 0.00015437, -0.00000015, 0.00000000073,
    )
    val E_COEFFS = doubleArrayOf(1.0, -0.002516, -0.0000074)
    val M_COEFFS = doubleArrayOf(
        2.5534 * D2R, 29.1053567 * D2R / CK, -0.0000014 * D2R, -0.00000011 * D2R,
    )
    val MP_COEFFS = doubleArrayOf(
        201.5643 * D2R, 385.81693528 * D2R / CK, 0.0107582 * D2R, 0.00001238 * D2R, -0.000000058 * D2R,
    )
    val F_COEFFS = doubleArrayOf(
        160.7108 * D2R, 390.67050284 * D2R / CK, -0.0016118 * D2R, -0.00000227 * D2R, 0.000000011 * D2R,
    )
    val O_COEFFS = doubleArrayOf(
        124.7746 * D2R, -1.56375588 * D2R / CK, 0.0020672 * D2R, 0.00000215 * D2R,
    )

    val NC = doubleArrayOf(
        -0.4072, 0.17241, 0.01608, 0.01039, 0.00739, -0.00514, 0.00208, -0.00111,
        -0.00057, 0.00056, -0.00042, 0.00042, 0.00038, -0.00024, -0.00017, -0.00007,
        0.00004, 0.00004, 0.00003, 0.00003, -0.00003, 0.00003, -0.00002, -0.00002, 0.00002,
    )

    val FC = doubleArrayOf(
        -0.40614, 0.17302, 0.01614, 0.01043, 0.00734, -0.00515, 0.00209, -0.00111,
        -0.00057, 0.00056, -0.00042, 0.00042, 0.00038, -0.00024, -0.00017, -0.00007,
        0.00004, 0.00004, 0.00003, 0.00003, -0.00003, 0.00003, -0.00002, -0.00002, 0.00002,
    )

    val AC = doubleArrayOf(
        0.000325, 0.000165, 0.000164, 0.000126, 0.00011, 0.000062, 0.00006, 0.000056,
        0.000047, 0.000042, 0.00004, 0.000037, 0.000035, 0.000023,
    )

    val ILLUM_D_COEFFS = doubleArrayOf(
        297.8501921, 445267.1114034, -0.0018819, 1.0 / 545868.0, -1.0 / 113065000.0,
    )
    val ILLUM_M_COEFFS = doubleArrayOf(
        357.5291092, 35999.0502909, -0.0001536, 1.0 / 24490000.0,
    )
    val ILLUM_MP_COEFFS = doubleArrayOf(
        134.9633964, 477198.8675055, 0.0087414, 1.0 / 69699.0, -1.0 / 14712000.0,
    )
}
