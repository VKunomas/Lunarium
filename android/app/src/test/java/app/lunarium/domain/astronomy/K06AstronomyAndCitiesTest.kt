package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

class K06AstronomyAndCitiesTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMs(year: Int, month1: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month1 - 1, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun distanceRangeSupermoonMicromoonAndCalendarBlueMoonsHold() {
        val aug2023Blue = LunarDistanceAndEvents.blueMoonInMonth(2023, 8, utc)
        assertNotNull(aug2023Blue)
        assertEquals(31, aug2023Blue!!.day)
        assertTrue(LunarDistanceAndEvents.isCalendarBlueMoon(aug2023Blue.epochMillis, utc))

        val may2026Blue = LunarDistanceAndEvents.blueMoonInMonth(2026, 5, utc)
        assertNotNull(may2026Blue)
        assertEquals(31, may2026Blue!!.day)
        assertTrue(LunarDistanceAndEvents.isCalendarBlueMoon(may2026Blue.epochMillis, utc))
        assertNull(LunarDistanceAndEvents.blueMoonInMonth(2026, 6, utc))

        // Aug 31 2023 Blue Moon was a Supermoon (~357,344 km); May 31 2026 Full Moon is near apogee (~406,135 km Micromoon)
        val superSnap = LunarDistanceAndEvents.snapshot(aug2023Blue.epochMillis)
        assertTrue(superSnap.distanceKm in 356_000.0..360_000.0)
        assertTrue(superSnap.angularDiameterArcmin in 33.0..34.0)
        assertEquals(MoonDistanceClass.SUPERMOON, superSnap.distanceClass)

        val microSnap = LunarDistanceAndEvents.snapshot(may2026Blue.epochMillis)
        assertTrue(microSnap.distanceKm in 405_000.0..407_500.0)
        assertTrue(microSnap.angularDiameterArcmin in 29.0..30.0)
        assertEquals(MoonDistanceClass.MICROMOON, microSnap.distanceClass)

        assertEquals(Calendar.MAY, LunarDistanceAndEvents.fullMoonNameIndex(may2026Blue.epochMillis, utc))
    }

    @Test
    fun eclipseCalculatorFindsKnownLunarAndSolarEclipses() {
        val e2025 = EclipseCalculator.eclipsesInYear(2025, utc)
        val marLunar = e2025.firstOrNull { it.body == EclipseBody.LUNAR && isUtcDate(it.epochMillis, 2025, 3, 14) }
        val sepLunar = e2025.firstOrNull { it.body == EclipseBody.LUNAR && isUtcDate(it.epochMillis, 2025, 9, 7) }
        assertNotNull(marLunar)
        assertNotNull(sepLunar)
        assertEquals(EclipseKind.TOTAL, marLunar!!.kind)
        assertEquals(EclipseKind.TOTAL, sepLunar!!.kind)

        val aug2026 = EclipseCalculator.eclipsesInMonth(2026, 8, utc)
        val augSolar = aug2026.firstOrNull { it.body == EclipseBody.SOLAR && isUtcDate(it.epochMillis, 2026, 8, 12) }
        assertNotNull(augSolar)
        assertEquals(EclipseKind.TOTAL, augSolar!!.kind)

        val upcoming = EclipseCalculator.upcomingEclipses(utcMs(2025, 1, 1), horizonDays = 600)
        assertTrue(upcoming.size >= 4)
        assertTrue(upcoming.zipWithNext().all { (a, b) -> a.epochMillis <= b.epochMillis })
    }

    @Test
    fun meteorShowerCatalogCoversMajorShowersAndMoonlightQuality() {
        assertEquals(9, MeteorShowerCatalog.SHOWERS.size)
        val activeAug13 = MeteorShowerCatalog.activeOnDate(utcMs(2026, 8, 13, 2), utc)
        assertTrue(activeAug13.any { it.shower.id == "perseids" })

        val activeDec14 = MeteorShowerCatalog.activeOnDate(utcMs(2026, 12, 14, 2), utc)
        assertTrue(activeDec14.any { it.shower.id == "geminids" })

        val upcoming = MeteorShowerCatalog.upcomingShowers(utcMs(2026, 12, 28), horizonDays = 30, utc)
        assertTrue(upcoming.any { it.shower.id == "quadrantids" })

        // Aug 12 2026 is New Moon -> Perseids 2026 have EXCELLENT moonlight conditions
        val perseids2026 = MeteorShowerCatalog.showersForYear(2026, timeZone = utc).first { it.shower.id == "perseids" }
        assertEquals(MoonlightQuality.EXCELLENT, perseids2026.moonlightQuality)
    }

    @Test
    fun planetaryConjunctionMathDetectsCloseMoonPlanetConjunctions() {
        val conjunctions = PlanetaryConjunctionMath.upcomingConjunctions(utcMs(2026, 1, 1), horizonDays = 90)
        assertTrue(conjunctions.isNotEmpty())
        assertTrue(conjunctions.all { it.separationDeg <= PlanetaryConjunctionMath.DEFAULT_MAX_SEPARATION_DEG })
        assertTrue(conjunctions.zipWithNext().all { (a, b) -> a.epochMillis <= b.epochMillis })
        assertTrue(conjunctions.any { it.planet == SkyPlanet.JUPITER || it.planet == SkyPlanet.SATURN || it.planet == SkyPlanet.VENUS })
        assertTrue(conjunctions.all { it.directionHint in SkyDirectionHint.entries })
    }

    @Test
    fun riseSetAndGoldenBlueHourWorkAcrossCitiesAndPolarMidnightSun() {
        val moscowTz = TimeZone.getTimeZone("Europe/Moscow")
        val moscow = RiseSetSunMoonMath.computeDaySchedule(55.7558, 37.6173, utcMs(2026, 4, 15, 12), moscowTz)
        assertNotNull(moscow.sunriseMillis)
        assertNotNull(moscow.sunsetMillis)
        assertTrue(moscow.sunriseMillis!! < moscow.sunsetMillis!!)
        assertNotNull(moscow.morningBlueHour)
        assertNotNull(moscow.morningGoldenHour)
        assertNotNull(moscow.eveningGoldenHour)
        assertNotNull(moscow.eveningBlueHour)
        assertTrue(moscow.morningBlueHour!!.endMillis <= moscow.morningGoldenHour!!.startMillis + 60_000L)
        assertTrue(moscow.morningGoldenHour!!.endMillis < moscow.eveningGoldenHour!!.startMillis)
        assertTrue(moscow.eveningGoldenHour!!.endMillis <= moscow.eveningBlueHour!!.startMillis + 60_000L)
        assertTrue(moscow.moonriseMillis != null || moscow.moonsetMillis != null)

        val london = RiseSetSunMoonMath.computeDaySchedule(51.5074, -0.1278, utcMs(2026, 6, 21, 12), TimeZone.getTimeZone("Europe/London"))
        assertNotNull(london.sunriseMillis)
        assertNotNull(london.sunsetMillis)

        val ny = RiseSetSunMoonMath.computeDaySchedule(40.7128, -74.0060, utcMs(2026, 9, 22, 12), TimeZone.getTimeZone("America/New_York"))
        assertNotNull(ny.sunriseMillis)
        assertNotNull(ny.sunsetMillis)

        // Murmansk (68.98N) experiences midnight sun around June 21
        val murmanskSolstice = RiseSetSunMoonMath.computeDaySchedule(68.9792, 33.0925, utcMs(2026, 6, 21, 12), moscowTz)
        assertNull(murmanskSolstice.sunriseMillis)
        assertNull(murmanskSolstice.sunsetMillis)
    }

    @Test
    fun offlineCitiesFileParsesCleanlyAndSupportsBilingualSearch() {
        val candidates = listOf(
            File("src/main/res/raw/cities_v1.txt"),
            File("android/app/src/main/res/raw/cities_v1.txt"),
        )
        val rawFile = candidates.firstOrNull { it.isFile }
        assertNotNull("cities_v1.txt not found from ${File(".").absolutePath}", rawFile)

        val rawLines = rawFile!!.readLines()
        val dataLines = rawLines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val cities = OfflineCityMath.parseCitiesText(rawFile.readText())
        assertTrue("Expected >= 200 cities, got ${cities.size}", cities.size >= 200)
        assertEquals("Malformed city lines detected", dataLines.size, cities.size)
        assertEquals(cities.size, cities.map { it.id }.toSet().size)

        assertNotNull(OfflineCityMath.findById(cities, "moscow"))
        assertNotNull(OfflineCityMath.findById(cities, "new_york"))
        assertNotNull(OfflineCityMath.findById(cities, "tokyo"))
        assertEquals("moscow", OfflineCityMath.search(cities, "моск", isRussian = true).first().id)
        assertEquals("saint_petersburg", OfflineCityMath.search(cities, "Saint Pet", isRussian = false).first().id)
        assertFalse(OfflineCityMath.search(cities, "sochi").isEmpty())
    }

    @Test
    fun skyRadarOrdersEventsAndSelectsTopHighlight() {
        val now = utcMs(2026, 5, 1, 12)
        val events = SkyRadarMath.upcomingEvents(now, horizonDays = 120, timeZone = utc)
        assertTrue(events.isNotEmpty())
        assertTrue(events.zipWithNext().all { (a, b) -> a.epochMillis <= b.epochMillis })
        assertTrue(events.any { it.kind == SkyEventKind.BLUE_MOON })
        assertTrue(events.any { it.kind == SkyEventKind.SOLAR_ECLIPSE })
        assertTrue(events.any { it.kind == SkyEventKind.METEOR_SHOWER })

        val top = SkyRadarMath.topHighlight(now, horizonDays = 120, timeZone = utc)
        assertNotNull(top)
        assertTrue(top!!.priority >= 70)
    }

    private fun isUtcDate(epochMillis: Long, year: Int, month1: Int, day: Int): Boolean {
        val cal = Calendar.getInstance(utc).apply { timeInMillis = epochMillis }
        return cal.get(Calendar.YEAR) == year &&
            cal.get(Calendar.MONTH) + 1 == month1 &&
            cal.get(Calendar.DAY_OF_MONTH) == day
    }
}
