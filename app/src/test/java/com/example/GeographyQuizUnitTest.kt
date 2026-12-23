package com.example

import com.example.data.GeographyAtlas
import com.example.data.GeographyDeckTracker
import com.example.data.UsStatesAtlas
import com.example.model.ArticlePopularity
import com.example.model.GeoRegionOption
import com.example.model.GeographyAnswerMatcher
import com.example.model.GeographyQuizType
import com.example.model.GeographyRegionSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeographyQuizUnitTest {

    @Test
    fun `answer matcher accepts exact, accented, Dutch article, alias, and minor-typo answers`() {
        assertTrue(GeographyAnswerMatcher.isMatch("Parijs", listOf("Parijs", "Paris")))
        assertTrue(GeographyAnswerMatcher.isMatch("  parijs  ", listOf("Parijs")))
        assertTrue(GeographyAnswerMatcher.isMatch("Cairo", listOf("Caïro")))
        assertTrue(GeographyAnswerMatcher.isMatch("Bogota", listOf("Bogotá")))
        assertTrue(GeographyAnswerMatcher.isMatch("Reykjavik", listOf("Reykjavík")))
        assertTrue(GeographyAnswerMatcher.isMatch("Washington DC", listOf("Washington D.C.", "Washington DC")))
        assertTrue(GeographyAnswerMatcher.isMatch("VK", listOf("Verenigd Koninkrijk", "VK", "Engeland")))
        assertTrue(GeographyAnswerMatcher.isMatch("de Filipijnen", listOf("Filipijnen")))
        assertTrue(GeographyAnswerMatcher.isMatch("het Verenigd Koninkrijk", listOf("Verenigd Koninkrijk")))
        assertTrue(GeographyAnswerMatcher.isMatch("the netherlands", listOf("Nederland", "Netherlands")))
        // Minor typo on longer Dutch names
        assertTrue(GeographyAnswerMatcher.isMatch("Zwitserlnd", listOf("Zwitserland")))
        assertTrue(GeographyAnswerMatcher.isMatch("Kopenhagn", listOf("Kopenhagen")))
    }

    @Test
    fun `answer matcher rejects unrelated or too-short inputs`() {
        assertFalse(GeographyAnswerMatcher.isMatch("", listOf("Parijs")))
        assertFalse(GeographyAnswerMatcher.isMatch("P", listOf("Parijs")))
        assertFalse(GeographyAnswerMatcher.isMatch("Oslo", listOf("Lima")))
        assertFalse(GeographyAnswerMatcher.isMatch("Peru", listOf("Cuba")))
        assertFalse(GeographyAnswerMatcher.isMatch("Berlijn", listOf("Parijs")))
    }

    @Test
    fun `letter hint formats single and multi word Dutch answers`() {
        assertEquals("Hint: P _ _ _ _ _ (6 letters)", GeographyAnswerMatcher.buildLetterHint("Parijs"))
        assertEquals(
            "Hint: B _ _ _ _ _   A _ _ _ _ (11 letters)",
            GeographyAnswerMatcher.buildLetterHint("Buenos Aires")
        )
    }

    @Test
    fun `session titles resolve both Dutch and legacy English titles`() {
        assertEquals(
            GeographyQuizType.CAPITALS,
            GeographyQuizType.fromSessionTitle("Aardrijkskunde: Hoofdsteden")
        )
        assertEquals(
            GeographyQuizType.CAPITALS,
            GeographyQuizType.fromSessionTitle("Geography: Capitals")
        )
        assertEquals(
            GeographyQuizType.FLAGS,
            GeographyQuizType.fromSessionTitle("Aardrijkskunde: Vlaggen")
        )
        assertEquals(
            GeographyQuizType.LOCATIONS,
            GeographyQuizType.fromSessionTitle("Aardrijkskunde: Wereldkaart")
        )
    }

    @Test
    fun `geography atlas has unique valid Dutch countries across all popularity tiers`() {
        val countries = GeographyAtlas.countries
        assertTrue("Expected at least 80 countries", countries.size >= 80)

        val isoCodes = countries.map { it.iso2.lowercase() }
        assertEquals("ISO codes must be unique", isoCodes.size, isoCodes.distinct().size)

        for (tier in ArticlePopularity.entries) {
            val tierCount = countries.count { it.popularity == tier }
            assertTrue("Expected at least 15 countries in $tier tier", tierCount >= 15)
        }

        val dutchRegions = setOf("Europa", "Azië", "Afrika", "Noord-Amerika", "Zuid-Amerika", "Oceanië", "Caraïben")
        countries.forEach { country ->
            assertTrue("Expected Dutch region for ${country.name}: ${country.region}", country.region in dutchRegions)
            assertTrue("Valid latitude for ${country.name}", country.latitude in -90.0..90.0)
            assertTrue("Valid longitude for ${country.name}", country.longitude in -180.0..180.0)
            assertTrue("Non-blank capital for ${country.name}", country.capital.isNotBlank())
            assertTrue("Valid flag URL for ${country.name}", country.flagImageUrl.startsWith("https://flagcdn.com/"))
            assertTrue("Non-blank emoji for ${country.name}", country.flagEmoji.isNotBlank())
        }

        val france = countries.first { it.iso2 == "fr" }
        assertEquals("Frankrijk", france.name)
        assertEquals("Parijs", france.capital)
    }

    @Test
    fun `deck tracker draws 10 consecutive COMMON rounds with zero repeats and balanced regions`() {
        val commonPool = GeographyAtlas.countries.filter { it.popularity == ArticlePopularity.COMMON }
        assertTrue("COMMON pool should support at least 10 full rounds", commonPool.size >= 50)

        val tracker = GeographyDeckTracker(context = null)
        val allDrawnKeys = mutableListOf<String>()

        repeat(10) { roundIndex ->
            val round = tracker.drawFreshCountries(
                pool = commonPool,
                quizType = GeographyQuizType.CAPITALS,
                popularity = ArticlePopularity.COMMON,
                count = 5
            )
            assertEquals("Round ${roundIndex + 1} should contain 5 countries", 5, round.size)
            if (roundIndex < 4) {
                val distinctRegions = round.map { it.region }.distinct().size
                assertTrue(
                    "Early round ${roundIndex + 1} should span at least 4 distinct regions, got $distinctRegions",
                    distinctRegions >= 4
                )
            }
            allDrawnKeys += round.map { it.iso2.lowercase() }
        }

        assertEquals("Expected 50 unique countries across 10 consecutive rounds", 50, allDrawnKeys.distinct().size)
    }

    @Test
    fun `deck tracker reshuffles with cooldown so round after cycle boundary avoids back to back repeats`() {
        val smallPool = GeographyAtlas.countries.take(10)
        val tracker = GeographyDeckTracker(context = null)

        val round1 = tracker.drawFreshCountries(smallPool, GeographyQuizType.FLAGS, ArticlePopularity.COMMON, 5)
        val round2 = tracker.drawFreshCountries(smallPool, GeographyQuizType.FLAGS, ArticlePopularity.COMMON, 5)
        val round3 = tracker.drawFreshCountries(smallPool, GeographyQuizType.FLAGS, ArticlePopularity.COMMON, 5)

        val r1Keys = round1.map { it.iso2.lowercase() }.toSet()
        val r2Keys = round2.map { it.iso2.lowercase() }.toSet()
        val r3Keys = round3.map { it.iso2.lowercase() }.toSet()

        assertEquals("Round 1 and 2 must cover all 10 unique countries", 10, (r1Keys + r2Keys).size)
        assertTrue(
            "Round 3 after reshuffle must not immediately repeat Round 2 countries",
            (r2Keys intersect r3Keys).isEmpty()
        )
    }

    @Test
    fun `us states atlas contains all 50 unique states with valid capitals, coordinates, and FlagCDN URLs`() {
        val states = UsStatesAtlas.states
        assertEquals("Expected all 50 US states", 50, states.size)

        val codes = states.map { it.iso2.lowercase() }
        assertEquals("US state ISO codes must be unique", 50, codes.distinct().size)

        states.forEach { state ->
            assertTrue("Expected isUsState=true for ${state.name}", state.isUsState)
            assertEquals(GeoRegionOption.US_STATES, state.geoRegion)
            assertTrue("Expected us-xx code for ${state.name}", state.iso2.startsWith("us-"))
            assertTrue("Expected valid flag URL for ${state.name}", state.resolvedFlagUrl.startsWith("https://flagcdn.com/w320/us-"))
            assertTrue("Non-blank capital for ${state.name}", state.capital.isNotBlank())
            assertTrue("Valid lat for ${state.name}", state.latitude in 18.0..72.0)
            assertTrue("Valid lon for ${state.name}", state.longitude in -170.0..-65.0)
        }
    }

    @Test
    fun `region selection supports multi-region combos and Oceania with or without islands`() {
        val oceaniaWithoutIslands = GeographyAtlas.entriesForSelection(
            GeographyRegionSelection(
                enabledRegions = setOf(GeoRegionOption.OCEANIA),
                includeOceaniaIslands = false
            )
        )
        assertEquals(setOf("Australië", "Nieuw-Zeeland"), oceaniaWithoutIslands.map { it.name }.toSet())

        val oceaniaWithIslands = GeographyAtlas.entriesForSelection(
            GeographyRegionSelection(
                enabledRegions = setOf(GeoRegionOption.OCEANIA),
                includeOceaniaIslands = true
            )
        )
        assertTrue("Expected at least 12 countries in Oceania with islands", oceaniaWithIslands.size >= 12)
        assertTrue(oceaniaWithIslands.any { it.name == "Fiji" })

        val caribbeanOnly = GeographyAtlas.entriesForSelection(
            GeographyRegionSelection(enabledRegions = setOf(GeoRegionOption.CARIBBEAN))
        )
        assertTrue("Expected at least 10 Caribbean countries", caribbeanOnly.size >= 10)
        assertTrue(caribbeanOnly.all { it.geoRegion == GeoRegionOption.CARIBBEAN })

        val comboSelection = GeographyRegionSelection(
            enabledRegions = setOf(GeoRegionOption.EUROPE, GeoRegionOption.US_STATES, GeoRegionOption.CARIBBEAN),
            includeOceaniaIslands = false
        )
        val comboEntries = GeographyAtlas.entriesForSelection(comboSelection)
        assertTrue(comboEntries.any { it.geoRegion == GeoRegionOption.EUROPE })
        assertTrue(comboEntries.any { it.geoRegion == GeoRegionOption.US_STATES })
        assertTrue(comboEntries.any { it.geoRegion == GeoRegionOption.CARIBBEAN })
        assertFalse(comboEntries.any { it.geoRegion == GeoRegionOption.AFRICA })
        assertFalse(comboEntries.any { it.geoRegion == GeoRegionOption.ASIA })

        assertEquals(
            GeographyQuizType.CAPITALS,
            GeographyQuizType.fromSessionTitle("Aardrijkskunde: Hoofdsteden (Europa + VS-staten)")
        )
    }
}
