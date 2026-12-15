package app.mooncover.domain.astronomy

/**
 * Primary lunar quarter phases matching JS quarter indices 0..3.
 */
enum class MoonQuarter(val index: Int) {
    NEW(0),
    FIRST_QUARTER(1),
    FULL(2),
    LAST_QUARTER(3);

    companion object {
        fun fromIndex(index: Int): MoonQuarter =
            entries.firstOrNull { it.index == index }
                ?: throw IllegalArgumentException("Invalid MoonQuarter index: $index")
    }
}

/**
 * Eight named lunar phase buckets matching `MoonCalc.info().nameIndex` (0..7).
 */
enum class MoonPhaseName(val index: Int) {
    NEW_MOON(0),
    WAXING_CRESCENT(1),
    FIRST_QUARTER(2),
    WAXING_GIBBOUS(3),
    FULL_MOON(4),
    WANING_GIBBOUS(5),
    LAST_QUARTER(6),
    WANING_CRESCENT(7);

    companion object {
        fun fromIndex(index: Int): MoonPhaseName =
            entries.firstOrNull { it.index == index }
                ?: throw IllegalArgumentException("Invalid MoonPhaseName index: $index")
    }
}

/**
 * Lunar phase snapshot computed for a given UTC epoch timestamp.
 */
data class MoonInfo(
    val phase: Double,
    val illum: Double,
    val age: Double,
    val nameIndex: Int,
    val phaseName: MoonPhaseName,
    val waxing: Boolean,
    val prevNewMillis: Long,
    val nextNewMillis: Long,
    val nextFullMillis: Long,
)

/**
 * Primary lunar quarter event mapped to a local calendar date.
 *
 * @property month 1-based calendar month (1..12).
 */
data class QuarterMark(
    val quarter: MoonQuarter,
    val epochMillis: Long,
    val year: Int,
    val month: Int,
    val day: Int,
)
