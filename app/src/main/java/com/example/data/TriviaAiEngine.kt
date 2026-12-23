package com.example.data

import android.util.Log
import com.example.model.TriviaDifficulty
import com.example.model.TriviaQuestion
import com.example.model.WikiArticle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "TriviaAiEngine"
private const val PRIMARY_STREAM_TIMEOUT_MS = 22_000L
private const val PRIMARY_UNARY_TIMEOUT_MS = 16_000L
private const val FALLBACK_TIMEOUT_MS = 22_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class TriviaAiEngine {

    private val triviaSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                description = "List of multiple-choice trivia questions grounded in unique characteristics and superlatives from the supplied Wikipedia articles",
                items = Schema.obj(
                    properties = mapOf(
                        "articleIndex" to Schema.integer(
                            description = "Zero-based index of the Wikipedia article this question is based on"
                        ),
                        "uniqueAngle" to Schema.string(
                            description = "Short Dutch label of the unique trait, superlative, record, or first from the extract that anchors this question (e.g., 'grootste', 'langste', 'verste', 'enige die', 'als eerste', 'uniek kenmerk')"
                        ),
                        "question" to Schema.string(
                            description = "Crisp, unambiguous Dutch quiz question streamlined around that unique characteristic or superlative, answerable even without seeing the options"
                        ),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct, plausible answer choices of similar length"
                        ),
                        "correctIndex" to Schema.integer(
                            description = "Zero-based index (0 to 3) of the single correct option in options"
                        ),
                        "explanation" to Schema.string(
                            description = "1 to 2 sentence Dutch explanation confirming the unique fact or record using the Wikipedia extract"
                        ),
                        "funFact" to Schema.string(
                            description = "Concise one-sentence memorable Dutch Wikipedia fact suitable for saving to a study vault"
                        )
                    )
                )
            )
        )
    )

    private val sharedSystemInstruction = content {
        text(
            """
            Je bent een ervaren Nederlandstalige quizredacteur voor WikiQuest (stijl: De Slimste Mens / Twee voor Twaalf / sterke pubquiz).
            Je specialiteit is het stroomlijnen van Wikipedia-artikelen tot scherpe, ondubbelzinnige quizvragen rond UNIEKE KENMERKEN en SUPERLATIEVEN:
            de grootste, kleinste, langste, hoogste, diepste, oudste, snelste, verste, bekendste, eerste ooit, of de enige die iets heeft of deed.
            Je verzint nooit records of superlatieven die niet in de gegeven brontekst staan, en schrijft uitsluitend foutloos Nederlands.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = triviaSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    suspend fun generateQuestions(
        articles: List<WikiArticle>,
        difficulty: TriviaDifficulty,
        popularity: com.example.model.ArticlePopularity = com.example.model.ArticlePopularity.COMMON,
        topicLabel: String,
        targetCount: Int = com.example.model.DEFAULT_QUESTION_COUNT,
        onBatchProgress: (generatedSoFar: Int, totalTarget: Int) -> Unit = { _, _ -> }
    ): List<TriviaQuestion> {
        require(articles.isNotEmpty()) { "Er is minstens één Wikipedia-artikel vereist." }

        val safeTarget = targetCount.coerceIn(1, 60)
        val batchSize = 6
        if (safeTarget <= batchSize) {
            val prompt = buildPrompt(articles.take(maxOf(safeTarget, 6)), difficulty, popularity, topicLabel, safeTarget)
            val rawJson = runWithFallback(prompt)
            if (rawJson.isBlank()) {
                throw IllegalStateException("De AI gaf een leeg antwoord terug bij het maken van de quizvragen.")
            }
            val parsed = parseTriviaQuestions(rawJson, articles.take(maxOf(safeTarget, 6)))
            onBatchProgress(parsed.size, safeTarget)
            return parsed.take(safeTarget)
        }

        // Generate in clean batches of 6 so 12..60 question rounds stay fast, diverse, and within token limits
        val allGenerated = mutableListOf<TriviaQuestion>()
        val seenQuestionStems = hashSetOf<String>()
        var batchIndex = 0
        val totalBatches = (safeTarget + batchSize - 1) / batchSize

        while (allGenerated.size < safeTarget && batchIndex < totalBatches) {
            val remaining = safeTarget - allGenerated.size
            val thisBatchCount = minOf(batchSize, remaining)
            val startIdx = (batchIndex * batchSize) % articles.size
            val batchArticles = (0 until minOf(batchSize, articles.size)).map { offset ->
                articles[(startIdx + offset) % articles.size]
            }

            try {
                val prompt = buildPrompt(
                    articles = batchArticles,
                    difficulty = difficulty,
                    popularity = popularity,
                    topicLabel = topicLabel,
                    targetCount = thisBatchCount
                )
                val rawJson = runWithFallback(prompt)
                if (rawJson.isNotBlank()) {
                    val parsed = parseTriviaQuestions(rawJson, batchArticles)
                    for (q in parsed) {
                        val key = q.question.trim().lowercase()
                        if (seenQuestionStems.add(key)) {
                            allGenerated.add(q)
                        }
                    }
                    onBatchProgress(minOf(allGenerated.size, safeTarget), safeTarget)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (allGenerated.size >= 6) {
                    Log.w(TAG, "Batch ${batchIndex + 1}/$totalBatches failed (${e.message}); continuing with ${allGenerated.size} generated questions")
                    break
                } else {
                    throw e
                }
            }
            batchIndex++
        }

        if (allGenerated.isEmpty()) {
            throw IllegalStateException("De AI gaf een leeg antwoord terug bij het maken van de quizvragen.")
        }
        return allGenerated.take(safeTarget)
    }

    internal fun buildPrompt(
        articles: List<WikiArticle>,
        difficulty: TriviaDifficulty,
        popularity: com.example.model.ArticlePopularity,
        topicLabel: String,
        targetCount: Int
    ): String {
        val articlesBlock = articles.mapIndexed { idx, article ->
            """
            [Artikel $idx]
            Titel: ${article.title}
            Omschrijving: ${article.description}
            Tekst: ${article.extract}
            """.trimIndent()
        }.joinToString("\n\n")

        return """
            Schrijf precies $targetCount slimme, feitelijk juiste en zelfstandige quizvragen in vloeiend Nederlands voor de ronde "$topicLabel", strikt gebaseerd op de meegeleverde Nederlandstalige Wikipedia-fragmenten.

            Stroomlijning op UNIEKE KENMERKEN (allerbelangrijkste regel):
            Kies voor elk artikel eerst het sterkste unieke aanknopingspunt (uniqueAngle) in deze strikte voorkeursvolgorde:
            1. Superlatieven & uitersten: de grootste, kleinste, langste, kortste, hoogste, diepste, oudste, jongste, snelste, verste, zwaarste, drukste, rijkste of bekendste (bijv. "Welke rivier is de langste van Zuid-Amerika?" of "Welke planeet staat het verst van de zon?").
            2. Uniciteit & primeurs: de enige die…, het enige … dat…, als eerste ooit…, de laatste die…, de uitvinder/ontdekker/grondlegger van… (bijv. "Welk dier is het enige vliegende zoogdier?" of "Welke ruimtesonde bereikte als eerste de interstellaire ruimte?").
            3. Onmiskenbaar onderscheidend kenmerk (alleen als het fragment geen superlatief, record of primeur noemt): het ene specifieke handelsmerk, record, meesterwerk of unieke verschijnsel waaraan het onderwerp direct herkenbaar is.

            Kwaliteits- en waarheidsregels:
            - Gebruik een superlatief of "eerste/enige"-claim UITSLUITEND wanneer dit expliciet door het meegeleverde fragment wordt ondersteund; verzin nooit een record.
            - Maak het bereik altijd precies (zoals "van Europa", "in het zonnestelsel", "ter wereld" als de tekst dat aangeeft) zodat de vraag ook ZONDER meerkeuzeopties maar één duidelijk, ondubbelzinnig antwoord heeft (ideaal voor de Antwoordknop).
            - Vermijd vage, saaie of generieke vragen zoals "Wat is X?", "Welke uitspraak klopt?" of bijkomstige details die op veel andere onderwerpen van toepassing kunnen zijn.
            - Wissel de invalshoek af binnen de ronde (niet zes keer achter elkaar "de grootste").
            - Schrijf ALLES (uniqueAngle, question, options, explanation en funFact) volledig in natuurlijk, correct Nederlands.
            - Schrijf nooit "Volgens het artikel" of "In het fragment" — formuleer elke vraag natuurlijk zoals in een sterke tv-quiz.
            - Moeilijkheidsgraad: ${difficulty.label} — ${difficulty.promptGuidance}.
            - Bekendheid onderwerp: ${popularity.label} — ${popularity.promptGuidance}.
            - Gebruik de meegeleverde Wikipedia-artikelen zo gelijkmatig mogelijk (zet articleIndex op het exacte [Artikel N]-nummer).
            - Geef precies 4 verschillende, geloofwaardige antwoordopties van vergelijkbare lengte (1-6 woorden) met slechts 1 ondubbelzinnig juist antwoord en afwisselende correctIndex-posities.
            - Herhaal het juiste antwoord niet letterlijk in de vraagstelling.

            Wikipedia-bronfragmenten:
            $articlesBlock
        """.trimIndent()
    }

    internal fun parseTriviaQuestions(
        rawJson: String,
        articles: List<WikiArticle>
    ): List<TriviaQuestion> {
        val root = JSONObject(rawJson.trim())
        val items = root.getJSONArray("questions")
        val parsed = mutableListOf<TriviaQuestion>()

        for (i in 0 until items.length()) {
            val obj = items.getJSONObject(i)
            val articleIdx = obj.optInt("articleIndex", i).coerceIn(0, articles.lastIndex)
            val questionText = obj.optString("question").trim()
            val optionsArray = obj.optJSONArray("options") ?: continue
            val rawOptions = (0 until optionsArray.length())
                .map { optionsArray.optString(it).trim() }
                .filter { it.isNotEmpty() }

            if (questionText.isBlank() || rawOptions.size != 4) continue
            val rawCorrectIdx = obj.optInt("correctIndex", 0)
            if (rawCorrectIdx !in 0..3) continue

            // Shuffle answer order client-side so option distribution is always genuinely unpredictable
            val indexed = rawOptions.mapIndexed { idx, text -> idx to text }.shuffled()
            val shuffledOptions = indexed.map { it.second }
            val newCorrectIndex = indexed.indexOfFirst { it.first == rawCorrectIdx }.coerceIn(0, 3)

            val explanation = obj.optString("explanation").trim()
                .ifBlank { articles[articleIdx].extract.take(180) }
            val funFact = obj.optString("funFact").trim()
                .ifBlank { explanation }

            parsed.add(
                TriviaQuestion(
                    id = UUID.randomUUID().toString(),
                    question = questionText,
                    options = shuffledOptions,
                    correctIndex = newCorrectIndex,
                    explanation = explanation,
                    funFact = funFact,
                    article = articles[articleIdx]
                )
            )
        }

        if (parsed.isEmpty()) {
            throw IllegalStateException("Kon geen geldige quizvragen verwerken uit het gegenereerde antwoord.")
        }
        return parsed
    }

    private fun describeCauseChain(e: Throwable): String {
        return generateSequence(e) { it.cause }
            .joinToString(" -> ") { "${it.javaClass.simpleName}: ${it.message.orEmpty()}" }
    }

    private fun isNonTransientConfigError(e: Throwable): Boolean {
        val chainText = describeCauseChain(e).lowercase()
        return "app check" in chainText ||
            "attestation" in chainText ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainText)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientConfigError(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        if (e is UnknownException) {
            // SSE transport/chunking errors frequently surface as UnknownException; retry via unary/fallback
            return true
        }
        return false
    }

    private suspend fun collectStream(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }

    private suspend fun runWithFallback(prompt: String): String {
        // Attempt 1: Primary model via streaming
        try {
            return withTimeout(PRIMARY_STREAM_TIMEOUT_MS) {
                collectStream(primaryModel, prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model stream timed out after ${PRIMARY_STREAM_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Primary model stream failed (${describeCauseChain(e)})", e)
            if (!isTransientAiFailure(e)) {
                throw e
            }
            // If SSE streaming specifically threw UnknownException, try unary generateContent on primary first
            if (e is UnknownException) {
                try {
                    return withTimeout(PRIMARY_UNARY_TIMEOUT_MS) {
                        primaryModel.generateContent(prompt).text.orEmpty()
                    }
                } catch (unaryTimeout: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Primary unary request timed out; falling back to flash-lite", unaryTimeout)
                } catch (unaryCancel: CancellationException) {
                    throw unaryCancel
                } catch (unaryErr: Exception) {
                    Log.w(TAG, "Primary unary request failed (${describeCauseChain(unaryErr)}); falling back", unaryErr)
                    if (!isTransientAiFailure(unaryErr)) {
                        throw unaryErr
                    }
                }
            }
        }

        // Attempt 2: Fallback model (gemini-3.5-flash-lite) via streaming, with unary fallback on UnknownException
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStream(fallbackModel, prompt)
            }
        } catch (e: UnknownException) {
            Log.w(TAG, "Fallback stream hit UnknownException (${describeCauseChain(e)}); trying unary fallback", e)
            if (isNonTransientConfigError(e)) {
                throw e
            }
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackModel.generateContent(prompt).text.orEmpty()
            }
        }
    }
}
