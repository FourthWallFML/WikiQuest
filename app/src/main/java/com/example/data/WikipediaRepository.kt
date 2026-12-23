package com.example.data

import android.util.Log
import com.example.model.ArticlePopularity
import com.example.model.WikiArticle
import com.example.model.WikiCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "WikipediaRepository"
private const val TARGET_ARTICLE_COUNT = com.example.model.DEFAULT_QUESTION_COUNT
private const val MIN_EXTRACT_LENGTH = 130
private const val VITAL_LEVEL_3_PAGE = "Wikipedia:Lijst_van_1000_artikelen_die_iedere_Wikipedia_zou_moeten_hebben"
private const val DUTCH_ETALAGE_PAGE = "Wikipedia:Etalage"

private data class RankedTitle(
    val title: String,
    val weeklyViews: Long
)

class WikipediaRepository(
    private val api: WikipediaRestApi = WikipediaApiClient.api
) {
    // In-memory cache of Wikipedia's official Vital Articles lists so repeat rounds are instant
    private val vitalTitlesCache = ConcurrentHashMap<String, List<String>>()

    // Tracks recently asked article titles in this session so consecutive rounds stay varied
    private val recentArticleTitles = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    suspend fun fetchRandomArticles(
        popularity: ArticlePopularity = ArticlePopularity.COMMON,
        count: Int = TARGET_ARTICLE_COUNT
    ): List<WikiArticle> = when (popularity) {
        ArticlePopularity.COMMON -> fetchPopularCommonArticles(count)
        ArticlePopularity.WELL_KNOWN -> fetchBroadKnowledgeArticles(count)
        ArticlePopularity.DEEP_DIVE -> fetchTrueRandomArticles(count)
    }

    private suspend fun fetchPopularCommonArticles(count: Int): List<WikiArticle> {
        // Pool from Wikipedia's official Level 3 Vital Articles (the ~1,000 most universally known topics)
        val vitalTitles = loadVitalTitles(VITAL_LEVEL_3_PAGE)
        if (vitalTitles.size >= count) {
            val sampleSize = minOf(vitalTitles.size, maxOf(24, count * 2))
            val sample = vitalTitles.shuffled().take(sampleSize)
            val ranked = rankTitlesByPageviews(sample)
                .sortedByDescending { it.weeklyViews }
            // Keep the most-visited portion of the vital sample for unmistakable common knowledge
            val topPool = ranked.take(maxOf(count + 8, (sampleSize * 2) / 3)).shuffled()
            val articles = fetchSummariesForRanked(topPool, count)
            if (articles.size >= 3) return articles
        }

        // Fallback to today's most-read Wikipedia articles if vital list is momentarily unreachable
        val (_, dailyArticles) = fetchDailyFeaturedArticles(ArticlePopularity.COMMON, count)
        return dailyArticles
    }

    private suspend fun fetchBroadKnowledgeArticles(count: Int): List<WikiArticle> {
        // Combine Dutch Wikipedia's 1000 Essential Articles + Etalage + a Dutch Portal for broad general knowledge
        val dutchPortals = listOf(
            DUTCH_ETALAGE_PAGE,
            "Portaal:Geschiedenis",
            "Portaal:Landen_&_Volken",
            "Portaal:Kunst_&_Cultuur",
            "Portaal:Wetenschap_&_Technologie",
            "Portaal:Biologie"
        )
        val chosenPage = dutchPortals.random()
        val titles = (loadVitalTitles(chosenPage) + loadVitalTitles(VITAL_LEVEL_3_PAGE)).distinct()
        if (titles.size >= count) {
            val sampleSize = minOf(titles.size, maxOf(24, count * 2))
            val sample = titles.shuffled().take(sampleSize)
            val ranked = rankTitlesByPageviews(sample)
                .sortedByDescending { it.weeklyViews }
                .take(maxOf(count + 10, (sampleSize * 3) / 4))
                .shuffled()
            val articles = fetchSummariesForRanked(ranked, count)
            if (articles.size >= 3) return articles
        }
        return fetchTrueRandomArticles(count)
    }

    private suspend fun fetchTrueRandomArticles(count: Int): List<WikiArticle> = coroutineScope {
        val collected = LinkedHashMap<String, WikiArticle>()
        var attempts = 0
        val maxAttempts = maxOf(4, (count / 6) + 3)

        while (collected.size < count && attempts < maxAttempts) {
            attempts++
            val batchSize = minOf(12, (count - collected.size) + 4)
            val batch = (1..batchSize).map {
                async {
                    try {
                        api.getRandomSummary().toDomainOrNull(weeklyViews = null)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Skipping random summary failure: ${e.message}")
                        null
                    }
                }
            }.awaitAll().filterNotNull()

            for (article in batch) {
                if (collected.size >= count) break
                collected.putIfAbsent(article.title, article)
            }
        }

        if (collected.size < 3) {
            throw IllegalStateException("Kon momenteel niet genoeg Wikipedia-artikelen laden. Controleer je internetverbinding en probeer het opnieuw.")
        }
        enrichArticlesWithFullIntros(collected.values.toList())
    }

    suspend fun fetchDailyFeaturedArticles(
        popularity: ArticlePopularity = ArticlePopularity.COMMON,
        count: Int = TARGET_ARTICLE_COUNT
    ): Pair<String, List<WikiArticle>> = coroutineScope {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val year = String.format(Locale.US, "%04d", calendar.get(Calendar.YEAR))
        val month = String.format(Locale.US, "%02d", calendar.get(Calendar.MONTH) + 1)
        val day = String.format(Locale.US, "%02d", calendar.get(Calendar.DAY_OF_MONTH))
        val displayDate = SimpleDateFormat("d MMMM", Locale.forLanguageTag("nl-NL")).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(calendar.time)

        val feed = try {
            api.getFeaturedFeed(year, month, day)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Featured feed unavailable for $year/$month/$day, falling back", e)
            return@coroutineScope "Dagelijkse Editie • $displayDate" to fetchRandomArticles(popularity, count)
        }

        val candidates = LinkedHashMap<String, WikiArticle>()

        // For Common Knowledge, lead with the highest-traffic Most-Read articles + Today's Featured Article
        val mostReadSorted = feed.mostRead?.articles.orEmpty()
            .filter { !isBoilerplateWikiTitle(it.title.orEmpty()) }
            .sortedByDescending { it.views ?: 0L }
            .mapNotNull { dto ->
                val estWeekly = dto.views?.let { it * 7L }
                dto.toDomainOrNull(weeklyViews = estWeekly)
            }

        val tfaArticle = feed.tfa?.toDomainOrNull(weeklyViews = feed.tfa.views?.let { it * 7L })

        if (popularity == ArticlePopularity.COMMON) {
            tfaArticle?.let { candidates.putIfAbsent(it.title, it) }
            for (article in mostReadSorted.take(12).shuffled()) {
                if (candidates.size >= count) break
                candidates.putIfAbsent(article.title, article)
            }
        } else {
            tfaArticle?.let { candidates.putIfAbsent(it.title, it) }
            val onThisDayPages = feed.onThisDay.orEmpty()
                .shuffled()
                .flatMap { it.pages.orEmpty() }
                .mapNotNull { it.toDomainOrNull(weeklyViews = null) }
            for (article in onThisDayPages) {
                if (candidates.size >= count) break
                candidates.putIfAbsent(article.title, article)
            }
            for (article in mostReadSorted.shuffled()) {
                if (candidates.size >= count) break
                candidates.putIfAbsent(article.title, article)
            }
        }

        val finalArticles = if (candidates.size >= count) {
            candidates.values.take(count)
        } else if (candidates.size >= 3) {
            val missing = count - candidates.size
            val extra = try {
                fetchRandomArticles(popularity, missing)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            (candidates.values + extra).distinctBy { it.title }.take(count)
        } else {
            (candidates.values + fetchRandomArticles(popularity, count)).distinctBy { it.title }.take(count)
        }

        val enrichedDaily = enrichArticlesWithFullIntros(finalArticles)
        "Dagelijkse Editie • $displayDate" to enrichedDaily
    }

    suspend fun fetchCategoryArticles(
        category: WikiCategory,
        subTheme: com.example.model.WikiSubTheme? = null,
        popularity: ArticlePopularity = ArticlePopularity.COMMON,
        count: Int = TARGET_ARTICLE_COUNT
    ): List<WikiArticle> {
        val targetSeeds = subTheme?.searchSeeds ?: category.searchSeeds
        val targetWikiPage = subTheme?.wikiPage ?: category.vitalSubpage

        // For specific sub-themes, blend targeted Dutch Wikipedia search seeds (and multiple seeds for larger counts)
        if (subTheme != null) {
            val collected = LinkedHashMap<String, WikiArticle>()
            for (seed in targetSeeds.shuffled()) {
                if (collected.size >= count) break
                val searched = searchAndFetchRankedSummaries(
                    query = seed,
                    popularity = popularity,
                    count = count - collected.size
                )
                searched.forEach { collected.putIfAbsent(it.title, it) }
            }
            if (collected.size >= minOf(count, 6)) return collected.values.take(count)
        }

        // For Common & Broad modes, draw from Dutch Wikipedia's curated portal/overview links and rank by real 7-day pageviews
        if (popularity != ArticlePopularity.DEEP_DIVE) {
            val vitalTitles = loadVitalTitles(targetWikiPage)
            if (vitalTitles.size >= minOf(count, 6)) {
                val sampleSize = minOf(vitalTitles.size, maxOf(26, count * 2))
                val sample = vitalTitles.shuffled().take(sampleSize)
                val ranked = rankTitlesByPageviews(sample)
                    .sortedByDescending { it.weeklyViews }
                val poolSize = if (popularity == ArticlePopularity.COMMON) {
                    maxOf(count + 8, (sampleSize * 2) / 3)
                } else {
                    maxOf(count + 12, (sampleSize * 3) / 4)
                }
                val articles = fetchSummariesForRanked(ranked.take(poolSize).shuffled(), count)
                if (articles.size >= 3) return articles
            }
        }

        val collectedFallback = LinkedHashMap<String, WikiArticle>()
        for (seed in targetSeeds.shuffled()) {
            if (collectedFallback.size >= count) break
            val found = searchAndFetchRankedSummaries(
                query = seed,
                popularity = popularity,
                count = count - collectedFallback.size
            )
            found.forEach { collectedFallback.putIfAbsent(it.title, it) }
        }
        if (collectedFallback.size >= 3) return collectedFallback.values.take(count)
        return fetchRandomArticles(popularity, count)
    }

    suspend fun fetchTopicArticles(
        topicQuery: String,
        popularity: ArticlePopularity = ArticlePopularity.COMMON,
        count: Int = TARGET_ARTICLE_COUNT
    ): List<WikiArticle> {
        val cleanQuery = topicQuery.trim()
        require(cleanQuery.isNotEmpty()) { "Vul een onderwerp in om op Wikipedia te zoeken." }
        val found = searchAndFetchRankedSummaries(query = cleanQuery, popularity = popularity, count = count)
        if (found.isEmpty()) {
            throw IllegalStateException("Geen Nederlandstalige Wikipedia-artikelen gevonden voor \"$cleanQuery\". Probeer een breder of anders gespeld onderwerp.")
        }
        return found
    }

    private suspend fun loadVitalTitles(pageTitle: String): List<String> {
        vitalTitlesCache[pageTitle]?.let { return it }
        return try {
            val response = api.getPageLinks(pageTitle = pageTitle, limit = 500)
            val links = response.query?.pages?.values.orEmpty()
                .flatMap { it.links.orEmpty() }
                .mapNotNull { it.title?.trim() }
                .filter { it.isNotBlank() && !isBoilerplateWikiTitle(it) }
                .distinct()
            if (links.isNotEmpty()) {
                vitalTitlesCache[pageTitle] = links
            }
            links
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading vital titles from $pageTitle: ${e.message}")
            emptyList()
        }
    }

    private suspend fun rankTitlesByPageviews(titles: List<String>): List<RankedTitle> = coroutineScope {
        if (titles.isEmpty()) return@coroutineScope emptyList()
        val results = mutableListOf<RankedTitle>()
        for (chunk in titles.distinct().chunked(30).take(4)) {
            val chunkRanked = try {
                val pipeSeparated = chunk.joinToString("|")
                val response = api.getPageviewsBatch(pipeSeparatedTitles = pipeSeparated)
                val pages = response.query?.pages?.values.orEmpty()
                val mapped = pages.mapNotNull { node ->
                    val title = node.title?.trim() ?: return@mapNotNull null
                    if (isBoilerplateWikiTitle(title)) return@mapNotNull null
                    val views = node.pageviews?.values?.filterNotNull()?.sum() ?: 0L
                    RankedTitle(title = title, weeklyViews = views)
                }
                if (mapped.isNotEmpty()) mapped else chunk.map { RankedTitle(it, 0L) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pageviews batch lookup failed: ${e.message}")
                chunk.map { RankedTitle(it, 0L) }
            }
            results.addAll(chunkRanked)
        }
        results
    }

    private suspend fun searchAndFetchRankedSummaries(
        query: String,
        popularity: ArticlePopularity,
        count: Int
    ): List<WikiArticle> {
        val searchLimit = minOf(50, maxOf(25, count + 12))
        val searchResponse = api.searchArticlesWithPageviews(searchQuery = query, limit = searchLimit)
        val rawNodes = searchResponse.query?.pages?.values.orEmpty()
            .filter { node ->
                val title = node.title?.trim().orEmpty()
                title.isNotBlank() && !isBoilerplateWikiTitle(title)
            }

        val ranked = rawNodes.map { node ->
            val views = node.pageviews?.values?.filterNotNull()?.sum() ?: 0L
            Triple(node.title!!.trim(), views, node.searchIndex ?: Int.MAX_VALUE)
        }

        val selected = when (popularity) {
            ArticlePopularity.COMMON -> {
                // Prioritize the most-read Wikipedia articles matching the query
                ranked.sortedByDescending { it.second }
                    .take(count + 8)
                    .map { RankedTitle(it.first, it.second) }
            }
            ArticlePopularity.WELL_KNOWN -> {
                // Blend search relevance and strong readership
                ranked.sortedByDescending { it.second }
                    .take(maxOf(count + 12, 18))
                    .shuffled()
                    .take(count + 8)
                    .map { RankedTitle(it.first, it.second) }
            }
            ArticlePopularity.DEEP_DIVE -> {
                // Prefer deeper, less-trafficked matches for rabbit-hole trivia
                ranked.sortedBy { it.second }
                    .take(maxOf(count + 12, 18))
                    .shuffled()
                    .take(count + 8)
                    .map { RankedTitle(it.first, it.second) }
            }
        }

        return fetchSummariesForRanked(selected, count)
    }

    private suspend fun fetchSummariesForRanked(
        rankedTitles: List<RankedTitle>,
        count: Int
    ): List<WikiArticle> = coroutineScope {
        val recentSnapshot = synchronized(recentArticleTitles) { recentArticleTitles.toSet() }
        val prioritized = rankedTitles.sortedBy { if (it.title.lowercase() in recentSnapshot) 1 else 0 }

        val collected = LinkedHashMap<String, WikiArticle>()
        // Over-fetch slightly so we can favor articles rich in superlatives and unique hallmarks
        val candidateTarget = minOf(prioritized.size, count + minOf(4, maxOf(2, count / 3)))
        for (chunk in prioritized.take(count + 14).chunked(10)) {
            if (collected.size >= candidateTarget) break
            val fetched = chunk.map { item ->
                async {
                    try {
                        val slug = item.title.replace(' ', '_')
                        api.getPageSummary(slug).toDomainOrNull(
                            weeklyViews = item.weeklyViews.takeIf { it > 0L }
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed fetching summary for '${item.title}': ${e.message}")
                        null
                    }
                }
            }.awaitAll().filterNotNull()

            for (article in fetched) {
                if (collected.size >= candidateTarget) break
                collected.putIfAbsent(article.title, article)
            }
        }

        val enrichedCandidates = enrichArticlesWithFullIntros(collected.values.toList())
        // Keep unseen articles ahead of recent ones, and prefer articles with superlative/unique traits
        val selected = enrichedCandidates
            .shuffled()
            .sortedWith(
                compareBy<WikiArticle> { if (it.title.lowercase() in recentSnapshot) 1 else 0 }
                    .thenByDescending { scoreUniqueCharacteristicRichness(it.extract) }
            )
            .take(count)

        synchronized(recentArticleTitles) {
            selected.forEach { recentArticleTitles.add(it.title.lowercase()) }
            while (recentArticleTitles.size > 60) {
                recentArticleTitles.iterator().let { it.next(); it.remove() }
            }
        }
        selected
    }

    private suspend fun enrichArticlesWithFullIntros(articles: List<WikiArticle>): List<WikiArticle> {
        if (articles.isEmpty()) return articles
        val fullExtractsByLowerTitle = HashMap<String, String>()

        for (chunk in articles.chunked(15)) {
            try {
                val pipeTitles = chunk.joinToString("|") { it.title }
                val response = api.getIntroExtractsBatch(pipeSeparatedTitles = pipeTitles)
                response.query?.pages?.values.orEmpty().forEach { node ->
                    val title = node.title?.trim().orEmpty()
                    val clean = node.extract
                        ?.replace(Regex("\\s+"), " ")
                        ?.trim()
                        .orEmpty()
                    if (title.isNotBlank() && clean.length >= MIN_EXTRACT_LENGTH) {
                        fullExtractsByLowerTitle[title.lowercase()] = clean.take(1800)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Intro extract enrichment failed; keeping REST summaries: ${e.message}")
            }
        }

        return articles.map { article ->
            val enriched = fullExtractsByLowerTitle[article.title.lowercase()]
            if (enriched != null && enriched.length > article.extract.length) {
                article.copy(extract = enriched)
            } else {
                article
            }
        }
    }

    companion object {
        private val UNIQUE_SUPERLATIVE_PATTERNS = listOf(
            Regex("\\b(grootste|kleinste|langste|kortste|hoogste|laagste|diepste|ondiepste)\\b"),
            Regex("\\b(oudste|jongste|snelste|traagste|verste|dichtstbijzijnde|zwaarste|lichtste)\\b"),
            Regex("\\b(breedste|smalste|warmste|koudste|droogste|natste|rijkste|armste|drukste)\\b"),
            Regex("\\b(bekendste|beroemdste|belangrijkste|invloedrijkste|machtigste|succesvolste)\\b"),
            Regex("\\b(meest\\s+[a-zëïöüéèà-]+|meeste)\\b"),
            Regex("\\b(de\\s+enige|het\\s+enige|als\\s+enige|enige\\s+die|enige\\s+dat|enige\\s+land|enige\\s+stad|enige\\s+planeet|enige\\s+dier)\\b"),
            Regex("\\b(als\\s+eerste|de\\s+eerste|het\\s+eerste|allereerste|voor\\s+het\\s+eerst|eerste\\s+die|eerste\\s+ter\\s+wereld)\\b"),
            Regex("\\b(de\\s+laatste|het\\s+laatste|als\\s+laatste)\\b"),
            Regex("\\b(wereldrecord|recordhouder|record|uniek|unieke|enig\\s+in\\s+zijn\\s+soort|werelderfgoed)\\b"),
            Regex("\\b(uitvinder|grondlegger|ontdekker|onderscheidt\\s+zich|kenmerkt\\s+zich)\\b")
        )

        /**
         * Scores how rich a Dutch Wikipedia extract is in superlatives, records, firsts,
         * and unique distinguishing characteristics (e.g. "grootste", "langste", "verste", "enige die").
         */
        internal fun scoreUniqueCharacteristicRichness(extract: String): Int {
            if (extract.isBlank()) return 0
            val lower = extract.lowercase(Locale.forLanguageTag("nl-NL"))
            var score = 0
            for (pattern in UNIQUE_SUPERLATIVE_PATTERNS) {
                if (pattern.containsMatchIn(lower)) {
                    score += 1
                }
            }
            return score
        }
    }

    private fun isBoilerplateWikiTitle(title: String): Boolean {
        val lower = title.lowercase(Locale.forLanguageTag("nl-NL"))
        return lower == "hoofdpagina" ||
            lower == "main page" ||
            lower.startsWith("lijst van ") ||
            lower.startsWith("overzicht van ") ||
            lower.startsWith("overleden in ") ||
            lower.startsWith("tijdlijn van ") ||
            lower.startsWith("list of ") ||
            lower.startsWith("index of ") ||
            lower.contains("(doorverwijspagina)") ||
            lower.contains("(disambiguation)") ||
            lower.startsWith("speciaal:") ||
            lower.startsWith("special:") ||
            lower.startsWith("portaal:") ||
            lower.startsWith("portal:") ||
            lower.startsWith("wikipedia:") ||
            lower.startsWith("categorie:") ||
            lower.startsWith("category:") ||
            lower.startsWith("bestand:") ||
            lower.startsWith("file:") ||
            lower.startsWith("sjabloon:") ||
            lower.startsWith("template:") ||
            lower.startsWith("gebruiker:") ||
            lower.startsWith("help:") ||
            lower.matches(Regex("^\\d{4} in .*")) ||
            lower.matches(Regex("^\\d{1,2} (januari|februari|maart|april|mei|juni|juli|augustus|september|oktober|november|december)$"))
    }

    private fun WikiSummaryDto.toDomainOrNull(weeklyViews: Long?): WikiArticle? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanExtract = extract?.trim().orEmpty()
        val pageType = type?.lowercase(Locale.US).orEmpty()

        if (cleanTitle.isBlank() || isBoilerplateWikiTitle(cleanTitle)) return null
        if (pageType == "disambiguation" || pageType == "no-extract") return null
        if (cleanExtract.length < MIN_EXTRACT_LENGTH) return null

        val encodedFallback = URLEncoder.encode(cleanTitle.replace(' ', '_'), "UTF-8")
        val url = contentUrls?.mobile?.page
            ?: contentUrls?.desktop?.page
            ?: "https://nl.wikipedia.org/wiki/$encodedFallback"

        return WikiArticle(
            title = cleanTitle,
            description = description?.trim().orEmpty().ifBlank { "Wikipedia-artikel" },
            extract = cleanExtract.take(1400),
            wikiUrl = url,
            thumbnailUrl = thumbnail?.source?.takeIf { it.startsWith("https://") },
            weeklyViews = weeklyViews
        )
    }
}
