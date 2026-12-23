package com.example

import com.example.data.CuratedBlendScope
import com.example.data.CuratedQuestionBlender
import com.example.data.CustomQuestionJsonParser
import com.example.data.TriviaAiEngine
import com.example.data.WikipediaGeographyListParser
import com.example.data.WikipediaRepository
import com.example.model.ArticlePopularity
import com.example.model.CustomQuestion
import com.example.model.GeographyQuizType
import com.example.model.QuestionMedia
import com.example.model.TriviaDifficulty
import com.example.model.WIKI_CATEGORIES
import com.example.model.WikiArticle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesUnitTest {

    @Test
    fun `json parser imports Dutch schema, English aliases, and round-trips export`() {
        val sample = CustomQuestionJsonParser.SAMPLE_IMPORT_JSON
        val parsed = CustomQuestionJsonParser.parseJson(sample)

        assertEquals(3, parsed.validDrafts.size)
        assertEquals(0, parsed.skippedCount)

        val first = parsed.validDrafts[0]
        assertEquals("Zeus", first.correctAnswer)
        assertEquals("Mythologie", first.theme)
        assertEquals("Griekse mythologie", first.subTheme)
        assertEquals(3, first.alternativeAnswers.size)
        assertTrue(first.curated)
        assertTrue(first.verified)
        assertEquals(TriviaDifficulty.EXPLORER.name, first.difficulty)
        assertTrue(first.imageUrl.startsWith("https://"))

        val second = parsed.validDrafts[1]
        assertTrue(second.curated)
        assertFalse(second.verified)
        assertEquals(TriviaDifficulty.SCHOLAR.name, second.difficulty)

        val third = parsed.validDrafts[2]
        assertEquals("Ruimte & Astronomie", third.theme)
        assertFalse(third.curated)
        assertFalse(third.verified)
        assertEquals(TriviaDifficulty.ARCHIVIST.name, third.difficulty)

        // Test wrapper object with English field names + duplicate/correct-answer deduplication + difficulty & imageUrl
        val mixedJson = """
            {
              "vragen": [
                {
                  "question": "Wie was de Egyptische god van de zon?",
                  "correctAnswer": "Ra",
                  "alternativeAnswers": ["Ra", "Osiris", "Anubis", "osiris", "Horus"],
                  "theme": "Mythologie",
                  "subTheme": "Egyptische mythologie",
                  "difficulty": "moeilijk",
                  "imageUrl": "https://upload.wikimedia.org/wikipedia/commons/thumb/ra.jpg",
                  "curated": true,
                  "verified": false
                },
                {
                  "vraag": "",
                  "juisteAntwoord": "Ongeldig"
                }
              ]
            }
        """.trimIndent()
        val mixed = CustomQuestionJsonParser.parseJson(mixedJson)
        assertEquals(1, mixed.validDrafts.size)
        assertEquals(1, mixed.skippedCount)
        assertEquals(listOf("Osiris", "Anubis", "Horus"), mixed.validDrafts[0].alternativeAnswers)
        assertTrue(mixed.validDrafts[0].curated)
        assertFalse(mixed.validDrafts[0].verified)
        assertEquals(TriviaDifficulty.ARCHIVIST.name, mixed.validDrafts[0].difficulty)
        assertEquals("https://upload.wikimedia.org/wikipedia/commons/thumb/ra.jpg", mixed.validDrafts[0].imageUrl)

        // Playable TriviaQuestion conversion creates 4-option MC with correct answer, photo media, and difficulty label
        val bank = parsed.validDrafts.mapIndexed { idx, d ->
            CustomQuestion(
                id = "q_$idx",
                userId = "u1",
                question = d.question,
                correctAnswer = d.correctAnswer,
                alternativeAnswers = d.alternativeAnswers,
                theme = d.theme,
                subTheme = d.subTheme,
                curated = d.curated,
                verified = d.verified,
                difficulty = d.difficulty,
                imageUrl = d.imageUrl
            )
        }
        val playable = CustomQuestionJsonParser.toPlayableTriviaQuestions(bank, bank, maxCount = 5)
        assertEquals(3, playable.size)
        playable.forEach { q ->
            assertEquals(4, q.options.size)
            assertEquals(q.primaryAnswer, q.options[q.correctIndex])
            assertTrue("Expected QuestionMedia.Photo when imageUrl is set", q.media is QuestionMedia.Photo)
            assertTrue("Expected non-blank difficultyLabel", !q.difficultyLabel.isNullOrBlank())
        }

        // Export & re-parse round-trip preserves curated, verified, difficulty, and imageUrl
        val exported = CustomQuestionJsonParser.exportToJson(bank)
        val reparsed = CustomQuestionJsonParser.parseJson(exported)
        assertEquals(bank.size, reparsed.validDrafts.size)
        assertEquals(bank.map { it.curated }, reparsed.validDrafts.map { it.curated })
        assertEquals(bank.map { it.verified }, reparsed.validDrafts.map { it.verified })
        assertEquals(bank.map { it.difficulty }, reparsed.validDrafts.map { it.difficulty })
        assertEquals(bank.map { it.imageUrl }, reparsed.validDrafts.map { it.imageUrl })
    }

    @Test
    fun `wikipedia geography list parser extracts capitals and flags from Dutch Wikipedia HTML`() {
        val capitalsHtml = """
            <table class="wikitable sortable">
              <tr><th>Land</th><th>Hoofdstad</th><th>Werelddeel</th></tr>
              <tr>
                <td><img src="//upload.wikimedia.org/wikipedia/commons/thumb/c/c3/Flag_of_France.svg/20px-Flag_of_France.svg.png" /> <a href="/wiki/Frankrijk">Frankrijk</a></td>
                <td><a href="/wiki/Parijs">Parijs</a></td>
                <td>Europa</td>
              </tr>
              <tr>
                <td><img src="//upload.wikimedia.org/wikipedia/commons/thumb/2/20/Flag_of_the_Netherlands.svg/20px-Flag_of_the_Netherlands.svg.png" /> <a href="/wiki/Nederland">Nederland</a></td>
                <td><a href="/wiki/Amsterdam">Amsterdam</a></td>
                <td>Europa</td>
              </tr>
            </table>
        """.trimIndent()

        val capitals = WikipediaGeographyListParser.parseCapitalsListHtml(capitalsHtml)
        assertEquals(2, capitals.size)
        assertEquals("Frankrijk", capitals[0].countryName)
        assertEquals("Parijs", capitals[0].capitalName)
        assertTrue(capitals[0].flagImageUrl!!.contains("/320px-"))
        assertEquals("Amsterdam", capitals[1].capitalName)

        val flagsHtml = """
            <ul class="gallery">
              <li class="gallerybox">
                <div class="thumb"><img src="//upload.wikimedia.org/wikipedia/commons/thumb/6/65/Flag_of_Belgium.svg/120px-Flag_of_Belgium.svg.png" /></div>
                <div class="gallerytext"><a href="/wiki/Vlag_van_Belgi%C3%AB">Vlag van België</a></div>
              </li>
              <li class="gallerybox">
                <div class="thumb"><img src="//upload.wikimedia.org/wikipedia/commons/thumb/9/9e/Flag_of_Japan.svg/120px-Flag_of_Japan.svg.png" /></div>
                <div class="gallerytext"><a href="/wiki/Japan">Japan</a></div>
              </li>
            </ul>
        """.trimIndent()

        val flags = WikipediaGeographyListParser.parseFlagsListHtml(flagsHtml)
        assertEquals(2, flags.size)
        assertEquals("België", flags[0].countryName)
        assertTrue(flags[0].flagImageUrl.contains("/320px-Flag_of_Belgium.svg.png"))
        assertEquals("Japan", flags[1].countryName)
    }

    @Test
    fun `taxonomy includes Mythologie sub-themes, dedicated Ruimte theme, and Geography Combo`() {
        val myth = WIKI_CATEGORIES.first { it.id == "myth" }
        assertTrue(myth.subThemes.any { it.title.contains("Griekse", ignoreCase = true) })
        assertTrue(myth.subThemes.any { it.title.contains("Egyptische", ignoreCase = true) })

        val space = WIKI_CATEGORIES.firstOrNull { it.id == "space" }
        assertTrue("Expected separate Ruimte & Astronomie theme", space != null)
        assertTrue(space!!.subThemes.size >= 3)

        assertEquals(
            GeographyQuizType.COMBO,
            GeographyQuizType.fromSessionTitle("Aardrijkskunde: Combi")
        )
    }

    @Test
    fun `wikipedia unique characteristic scoring and AI prompt streamline around superlatives`() {
        val superlativeExtract =
            "Jupiter is de grootste planeet van het zonnestelsel en heeft de bekendste storm, de Grote Rode Vlek. " +
                "Het was ook de eerste gasreus die door Pioneer 10 werd bezocht."
        val blandExtract =
            "Dit is een algemene beschrijving van een onderwerp met verschillende toepassingen in het dagelijks leven."

        val richScore = WikipediaRepository.scoreUniqueCharacteristicRichness(superlativeExtract)
        val blandScore = WikipediaRepository.scoreUniqueCharacteristicRichness(blandExtract)
        assertTrue("Expected rich superlative extract to score >= 3, got $richScore", richScore >= 3)
        assertEquals(0, blandScore)

        val engine = TriviaAiEngine()
        val sampleArticle = WikiArticle(
            title = "Neptunus",
            description = "Planeet",
            extract = "Neptunus is de verste planeet van de zon in ons zonnestelsel en de enige planeet die door wiskundige voorspelling werd ontdekt.",
            wikiUrl = "https://nl.wikipedia.org/wiki/Neptunus",
            thumbnailUrl = null
        )
        val prompt = engine.buildPrompt(
            articles = listOf(sampleArticle),
            difficulty = TriviaDifficulty.SCHOLAR,
            popularity = ArticlePopularity.COMMON,
            topicLabel = "Ruimte & Astronomie",
            targetCount = 6
        )
        assertTrue(prompt.contains("UNIEKE KENMERKEN"))
        assertTrue(prompt.contains("grootste"))
        assertTrue(prompt.contains("langste"))
        assertTrue(prompt.contains("verste"))
        assertTrue(prompt.contains("de enige die"))

        val aiJson = """
            {
              "questions": [
                {
                  "articleIndex": 0,
                  "uniqueAngle": "verste planeet",
                  "question": "Welke planeet staat het verst van de zon in ons zonnestelsel?",
                  "options": ["Neptunus", "Uranus", "Saturnus", "Jupiter"],
                  "correctIndex": 0,
                  "explanation": "Neptunus is de achtste en verste planeet vanaf de zon.",
                  "funFact": "Neptunus is de enige planeet die via wiskundige berekeningen werd ontdekt."
                }
              ]
            }
        """.trimIndent()
        val parsed = engine.parseTriviaQuestions(aiJson, listOf(sampleArticle))
        assertEquals(1, parsed.size)
        assertEquals("Neptunus", parsed[0].primaryAnswer)
    }

    @Test
    fun `curated question blender allows unverified and all matching items, prioritizes curated, caps blend, and rotates without repeats`() {
        val bank = listOf(
            CustomQuestion(
                id = "c_greek_1",
                question = "Wie is de oppergod in de Griekse mythologie?",
                correctAnswer = "Zeus",
                alternativeAnswers = listOf("Poseidon", "Hades", "Apollo"),
                theme = "Mythologie",
                subTheme = "Griekse mythologie",
                curated = true,
                verified = true
            ),
            CustomQuestion(
                id = "c_greek_2",
                question = "Wie is de Griekse godin van de wijsheid?",
                correctAnswer = "Athena",
                alternativeAnswers = listOf("Hera", "Artemis", "Aphrodite"),
                theme = "Mythologie",
                subTheme = "Griekse mythologie",
                curated = true,
                verified = false
            ),
            CustomQuestion(
                id = "c_greek_uncurated",
                question = "Ongecontroleerde Griekse vraag?",
                correctAnswer = "Hermes",
                alternativeAnswers = listOf("Ares", "Hephaistos", "Dionysos"),
                theme = "Mythologie",
                subTheme = "Griekse mythologie",
                curated = false,
                verified = false
            ),
            CustomQuestion(
                id = "c_norse_1",
                question = "Wie is de Noorse god van de donder?",
                correctAnswer = "Thor",
                alternativeAnswers = listOf("Odin", "Loki", "Freyr"),
                theme = "Mythologie",
                subTheme = "Noorse mythologie",
                curated = true,
                verified = false
            ),
            CustomQuestion(
                id = "c_space_1",
                question = "Welke planeet heeft de grootste bekende vulkaan?",
                correctAnswer = "Mars",
                alternativeAnswers = listOf("Venus", "Jupiter", "Mercurius"),
                theme = "Ruimte & Astronomie",
                subTheme = "Zonnestelsel",
                curated = true,
                verified = true
            ),
            CustomQuestion(
                id = "c_geo_cap_1",
                question = "Wat is de hoogstgelegen hoofdstad ter wereld?",
                correctAnswer = "La Paz",
                alternativeAnswers = listOf("Quito", "Bogota", "Kathmandu"),
                theme = "Aardrijkskunde",
                subTheme = "Hoofdsteden",
                curated = true,
                verified = false
            )
        )

        val mythCat = WIKI_CATEGORIES.first { it.id == "myth" }
        val greekSub = mythCat.subThemes.first { it.id == "myth_greek" }

        // 1. Sub-theme match picks all matching Greek questions (including verified=false and curated=false), excluding Norse
        val seen = linkedSetOf<String>()
        val greekPick = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.Category(mythCat, greekSub),
            targetRoundCount = 6,
            seenIds = seen
        )
        assertEquals(3, greekPick.size)
        assertEquals(
            setOf("c_greek_1", "c_greek_2", "c_greek_uncurated"),
            greekPick.mapNotNull { it.customQuestionId }.toSet()
        )
        // Verified=false items are included and carry their verified flag
        assertTrue(greekPick.any { it.customQuestionId == "c_greek_2" && it.verified == false })

        // 2. AnyTheme caps at 50% of a 6-question round (3 questions), prioritizes curated first, and rotates across rounds
        val anySeen = linkedSetOf<String>()
        val round1 = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.AnyTheme,
            targetRoundCount = 6,
            seenIds = anySeen
        )
        assertEquals(3, round1.size)
        val round1Ids = round1.mapNotNull { it.customQuestionId }.toSet()
        // Curated questions are prioritized before uncurated when enough curated ones are unseen
        assertTrue(round1.all { it.curated == true })

        val round2 = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.AnyTheme,
            targetRoundCount = 6,
            seenIds = anySeen
        )
        assertEquals(3, round2.size)
        // Across round 1 + round 2 all 6 bank questions (5 curated + 1 uncurated, mix of verified true/false) are covered
        val combinedIds = round1Ids + round2.mapNotNull { it.customQuestionId }.toSet()
        assertEquals(6, combinedIds.size)
        assertTrue("All questions including uncurated/unverified can be used", "c_greek_uncurated" in combinedIds)

        // 3. Geography Capitals blends curated geography capitals; visual Flags stays pure visual
        val capPick = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.Geography(GeographyQuizType.CAPITALS),
            targetRoundCount = 6,
            seenIds = linkedSetOf()
        )
        assertEquals(1, capPick.size)
        assertEquals("La Paz", capPick[0].primaryAnswer)

        val flagPick = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.Geography(GeographyQuizType.FLAGS),
            targetRoundCount = 6,
            seenIds = linkedSetOf()
        )
        assertTrue(flagPick.isEmpty())

        // 4. Topic search matches curated question on "vulkaan"
        val topicPick = CuratedQuestionBlender.selectCuratedPlayableQuestions(
            allBankQuestions = bank,
            scope = CuratedBlendScope.Topic("vulkaan"),
            targetRoundCount = 6,
            seenIds = linkedSetOf()
        )
        assertEquals(1, topicPick.size)
        assertEquals("Mars", topicPick[0].primaryAnswer)
    }
}
