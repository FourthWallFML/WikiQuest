package com.example.data

import com.example.model.CustomQuestion
import com.example.model.QuestionMedia
import com.example.model.TriviaDifficulty
import com.example.model.TriviaQuestion
import com.example.model.WikiArticle
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

data class CustomQuestionDraft(
    val question: String,
    val correctAnswer: String,
    val alternativeAnswers: List<String>,
    val theme: String,
    val subTheme: String,
    val curated: Boolean,
    val verified: Boolean = false,
    val difficulty: String = "",
    val imageUrl: String = ""
)

data class JsonImportParseResult(
    val validDrafts: List<CustomQuestionDraft>,
    val skippedCount: Int,
    val warnings: List<String> = emptyList()
)

object CustomQuestionJsonParser {

    val SAMPLE_IMPORT_JSON: String = """
        [
          {
            "vraag": "Wie is de oppergod in de Griekse mythologie?",
            "juisteAntwoord": "Zeus",
            "alternatieveAntwoorden": ["Poseidon", "Hades", "Apollo"],
            "thema": "Mythologie",
            "subThema": "Griekse mythologie",
            "moeilijkheidsgraad": "Verkenner",
            "afbeeldingslink": "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/Jupiter_Smyrna_Louvre_Ma13.jpg/320px-Jupiter_Smyrna_Louvre_Ma13.jpg",
            "curated": true,
            "verified": true
          },
          {
            "vraag": "Welke Egyptische god met jakhalskop begeleidt zielen naar het dodenrijk?",
            "juisteAntwoord": "Anubis",
            "alternatieveAntwoorden": ["Osiris", "Horus", "Thoth"],
            "thema": "Mythologie",
            "subThema": "Egyptische mythologie",
            "moeilijkheidsgraad": "Kenner",
            "afbeeldingslink": "https://upload.wikimedia.org/wikipedia/commons/thumb/6/6d/Anubis_standing.svg/320px-Anubis_standing.svg.png",
            "curated": true,
            "verified": false
          },
          {
            "vraag": "Welke planeet in ons zonnestelsel heeft de grootste bekende vulkaan, Olympus Mons?",
            "juisteAntwoord": "Mars",
            "alternatieveAntwoorden": ["Venus", "Jupiter", "Mercurius"],
            "thema": "Ruimte & Astronomie",
            "subThema": "Zonnestelsel",
            "moeilijkheidsgraad": "Meester",
            "afbeeldingslink": "https://upload.wikimedia.org/wikipedia/commons/thumb/0/02/OSIRIS_Mars_true_color.jpg/320px-OSIRIS_Mars_true_color.jpg",
            "curated": false,
            "verified": false
          }
        ]
    """.trimIndent()

    fun parseJson(rawJson: String): JsonImportParseResult {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Plak eerst geldige JSON of kies een JSON-bestand." }

        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("vragen")
                    ?: root.optJSONArray("questions")
                    ?: root.optJSONArray("items")
                    ?: JSONArray().put(root)
            }
            else -> throw IllegalArgumentException("JSON moet beginnen met '[' (lijst) of '{' (object).")
        }

        val drafts = mutableListOf<CustomQuestionDraft>()
        val warnings = mutableListOf<String>()
        var skipped = 0

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj == null) {
                skipped++
                warnings.add("Item ${i + 1} is geen geldig JSON-object.")
                continue
            }

            val questionText = firstNonBlank(obj, "vraag", "question", "tekst").take(500)
            val correctAnswer = firstNonBlank(
                obj,
                "juisteAntwoord",
                "juistAntwoord",
                "juiste_antwoord",
                "antwoord",
                "correctAnswer",
                "correct_answer",
                "answer"
            ).take(200)

            if (questionText.isBlank() || correctAnswer.isBlank()) {
                skipped++
                warnings.add("Item ${i + 1} mist 'vraag' of 'juisteAntwoord'.")
                continue
            }

            val rawAlternatives = extractStringList(
                obj,
                "alternatieveAntwoorden",
                "alternatieve_antwoorden",
                "alternatieven",
                "fouteAntwoorden",
                "opties",
                "alternativeAnswers",
                "alternative_answers",
                "alternatives",
                "distractors",
                "options"
            )
            val cleanedAlternatives = rawAlternatives
                .map { it.trim().take(200) }
                .filter { it.isNotBlank() && !it.equals(correctAnswer, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .take(8)

            val theme = firstNonBlank(obj, "thema", "theme", "categorie", "category")
                .ifBlank { "Algemeen" }
                .take(80)
            val subTheme = firstNonBlank(
                obj,
                "subThema",
                "subthema",
                "sub_thema",
                "subTheme",
                "sub_theme",
                "subcategorie"
            ).take(80)

            val curated = extractBoolean(
                obj,
                "curated",
                "gecontroleerd",
                "goedeVraag",
                "goede_vraag"
            )
            val verified = extractBoolean(
                obj,
                "verified",
                "geverifieerd",
                "juist",
                "factChecked",
                "fact_checked",
                "checked"
            )

            val difficultyRaw = firstNonBlank(
                obj,
                "moeilijkheidsgraad",
                "moeilijkheid",
                "niveau",
                "difficulty",
                "level"
            )
            val normalizedDifficulty = normalizeDifficulty(difficultyRaw)

            val imageUrlRaw = firstNonBlank(
                obj,
                "afbeeldingslink",
                "afbeeldingLink",
                "afbeelding_link",
                "afbeeldingUrl",
                "afbeelding_url",
                "afbeelding",
                "imageUrl",
                "image_url",
                "imageLink",
                "image_link",
                "image",
                "img",
                "foto",
                "photo",
                "thumbnailUrl",
                "thumbnail"
            )
            val safeImageUrl = sanitizeImageUrl(imageUrlRaw)

            drafts.add(
                CustomQuestionDraft(
                    question = questionText,
                    correctAnswer = correctAnswer,
                    alternativeAnswers = cleanedAlternatives,
                    theme = theme,
                    subTheme = subTheme,
                    curated = curated,
                    verified = verified,
                    difficulty = normalizedDifficulty,
                    imageUrl = safeImageUrl
                )
            )
        }

        if (drafts.isEmpty()) {
            val detail = warnings.firstOrNull()?.let { " ($it)" }.orEmpty()
            throw IllegalArgumentException("Geen geldige vragen gevonden in de JSON$detail.")
        }

        return JsonImportParseResult(
            validDrafts = drafts,
            skippedCount = skipped,
            warnings = warnings
        )
    }

    fun exportToJson(questions: List<CustomQuestion>): String {
        val array = JSONArray()
        for (q in questions) {
            val alts = JSONArray()
            q.alternativeAnswers.forEach { alts.put(it) }
            val obj = JSONObject()
                .put("vraag", q.question)
                .put("juisteAntwoord", q.correctAnswer)
                .put("alternatieveAntwoorden", alts)
                .put("thema", q.theme)
                .put("subThema", q.subTheme)
                .put("moeilijkheidsgraad", q.difficultyDisplayLabel)
                .put("afbeeldingslink", q.imageUrl)
                .put("curated", q.curated)
                .put("verified", q.verified)
            array.put(obj)
        }
        return array.toString(2)
    }

    fun toPlayableTriviaQuestions(
        selectedQuestions: List<CustomQuestion>,
        allBankQuestions: List<CustomQuestion>,
        maxCount: Int = 10
    ): List<TriviaQuestion> {
        val chosen = selectedQuestions.shuffled().take(maxCount)

        return chosen.map { cq ->
            val distractors = LinkedHashSet<String>()
            cq.alternativeAnswers
                .filter { it.isNotBlank() && !it.equals(cq.correctAnswer, ignoreCase = true) }
                .shuffled()
                .forEach { if (distractors.size < 3) distractors.add(it) }

            // Fill remaining multiple-choice distractors from other questions in the same theme/bank if < 3 supplied
            if (distractors.size < 3) {
                val fallbackPool = allBankQuestions
                    .filter { it.id != cq.id }
                    .sortedByDescending { it.theme.equals(cq.theme, ignoreCase = true) }
                    .flatMap { listOf(it.correctAnswer) + it.alternativeAnswers }
                    .filter { it.isNotBlank() && !it.equals(cq.correctAnswer, ignoreCase = true) }
                    .distinct()
                    .shuffled()
                for (cand in fallbackPool) {
                    if (distractors.size >= 3) break
                    distractors.add(cand)
                }
            }

            val options = (distractors.toList().take(3) + cq.correctAnswer).shuffled()
            val correctIndex = options.indexOf(cq.correctAnswer).coerceAtLeast(0)

            val themeLine = buildString {
                append(cq.theme.ifBlank { "Vragenbank" })
                if (cq.subTheme.isNotBlank()) {
                    append(" • ")
                    append(cq.subTheme)
                }
            }
            val statusNote = when {
                cq.curated && cq.verified -> "Curated & Verified"
                cq.curated -> "Curated (goede vraag)"
                cq.verified -> "Verified (juist)"
                else -> "Uit je vragenbank"
            }
            val wikiSearchUrl = "https://nl.wikipedia.org/w/index.php?search=${
                URLEncoder.encode(cq.correctAnswer, "UTF-8")
            }"

            val validImageUrl = sanitizeImageUrl(cq.imageUrl).takeIf { it.isNotBlank() }
            val difficultyDisplay = cq.difficultyDisplayLabel.takeIf { it.isNotBlank() }

            TriviaQuestion(
                id = UUID.randomUUID().toString(),
                question = cq.question,
                options = options,
                correctIndex = correctIndex,
                explanation = "Juiste antwoord: ${cq.correctAnswer}. ($themeLine • $statusNote)",
                funFact = "${cq.question} — ${cq.correctAnswer}",
                article = WikiArticle(
                    title = themeLine,
                    description = themeLine.uppercase(),
                    extract = "$statusNote uit je eigen vragenbank.",
                    wikiUrl = wikiSearchUrl,
                    thumbnailUrl = validImageUrl
                ),
                media = validImageUrl?.let { QuestionMedia.Photo(imageUrl = it, caption = themeLine) },
                acceptedAnswers = listOf(cq.correctAnswer),
                customQuestionId = cq.id,
                curated = cq.curated,
                verified = cq.verified,
                difficultyLabel = difficultyDisplay
            )
        }
    }

    internal fun normalizeDifficulty(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return when (trimmed.lowercase()) {
            "explorer", "verkenner", "makkelijk", "eenvoudig", "easy", "licht", "1" -> TriviaDifficulty.EXPLORER.name
            "scholar", "kenner", "gemiddeld", "normaal", "medium", "middel", "2" -> TriviaDifficulty.SCHOLAR.name
            "archivist", "meester", "moeilijk", "zwaar", "hard", "expert", "3" -> TriviaDifficulty.ARCHIVIST.name
            else -> trimmed.take(40)
        }
    }

    internal fun sanitizeImageUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
        val lower = withScheme.lowercase()
        return if (lower.startsWith("https://") || lower.startsWith("http://")) {
            withScheme.take(1000)
        } else {
            ""
        }
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val value = obj.optString(key, "").trim()
                if (value.isNotEmpty()) return value
            }
        }
        return ""
    }

    private fun extractStringList(obj: JSONObject, vararg keys: String): List<String> {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val arr = obj.optJSONArray(key)
            if (arr != null) {
                return (0 until arr.length()).mapNotNull { idx ->
                    arr.optString(idx, "").trim().takeIf { it.isNotEmpty() }
                }
            }
            val rawString = obj.optString(key, "").trim()
            if (rawString.isNotEmpty()) {
                return rawString.split(",", ";", "|").map { it.trim() }.filter { it.isNotEmpty() }
            }
        }
        return emptyList()
    }

    private fun extractBoolean(obj: JSONObject, vararg keys: String): Boolean {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key)
            when (raw) {
                is Boolean -> return raw
                is Number -> return raw.toInt() != 0
                is String -> {
                    val lower = raw.trim().lowercase()
                    if (lower in setOf("true", "ja", "yes", "1", "gecontroleerd", "curated")) return true
                    if (lower in setOf("false", "nee", "no", "0")) return false
                }
            }
        }
        return false
    }
}
