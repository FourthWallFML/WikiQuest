package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.ArticlePopularity
import com.example.model.GeoCountry
import com.example.model.GeographyAnswerMatcher
import com.example.model.GeographyQuizType
import com.example.model.QuestionMedia
import com.example.model.TriviaDifficulty
import com.example.model.TriviaQuestion
import com.example.model.WikiArticle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.URLEncoder
import java.util.UUID

private const val TAG = "GeographyRepository"
private const val GEO_ROUND_SIZE = com.example.model.DEFAULT_QUESTION_COUNT
private const val GEO_COMBO_ROUND_SIZE = com.example.model.DEFAULT_QUESTION_COUNT
private const val WIKI_CAPITALS_LIST_PAGE = "Lijst_van_hoofdsteden"
private const val WIKI_FLAGS_LIST_PAGE = "Lijst_van_vlaggen_van_de_wereld"

class GeographyRepository(
    private val api: WikipediaRestApi = WikipediaApiClient.api,
    private val deckTracker: GeographyDeckTracker = GeographyDeckTracker()
) {
    constructor(context: Context) : this(
        api = WikipediaApiClient.api,
        deckTracker = GeographyDeckTracker(context)
    )

    @Volatile
    private var cachedWikiCapitals: List<GeoCountry>? = null

    @Volatile
    private var cachedWikiFlags: List<GeoCountry>? = null

    fun loadRegionSelection(): com.example.model.GeographyRegionSelection =
        deckTracker.loadRegionSelection()

    fun saveRegionSelection(selection: com.example.model.GeographyRegionSelection) {
        deckTracker.saveRegionSelection(selection)
    }

    fun loadQuestionCount(): Int = deckTracker.loadQuestionCount()

    fun saveQuestionCount(count: Int) {
        deckTracker.saveQuestionCount(count)
    }

    suspend fun generateGeographyRound(
        quizType: GeographyQuizType,
        popularity: ArticlePopularity,
        difficulty: TriviaDifficulty,
        regionSelection: com.example.model.GeographyRegionSelection = com.example.model.GeographyRegionSelection(),
        count: Int = if (quizType == GeographyQuizType.COMBO) GEO_COMBO_ROUND_SIZE else GEO_ROUND_SIZE
    ): List<TriviaQuestion> = coroutineScope {
        val effectiveSelection = if (regionSelection.isValid) {
            regionSelection
        } else {
            com.example.model.GeographyRegionSelection()
        }
        val includeUsStates = com.example.model.GeoRegionOption.US_STATES in effectiveSelection.enabledRegions
        val onlyUsStates = effectiveSelection.enabledRegions == setOf(com.example.model.GeoRegionOption.US_STATES)

        when (quizType) {
            GeographyQuizType.CAPITALS -> {
                val baseWorldPool = if (onlyUsStates) emptyList() else loadCapitalsPoolFromWikipedia()
                val fullSourcePool = buildCombinedSourcePool(baseWorldPool, includeUsStates)
                val regionPool = applyRegionFilter(fullSourcePool, effectiveSelection)
                val roundSize = minOf(count, regionPool.size)
                val filtered = filterByPopularity(regionPool, popularity, minSize = roundSize)
                val chosen = deckTracker.drawFreshCountries(
                    pool = filtered,
                    quizType = GeographyQuizType.CAPITALS,
                    popularity = popularity,
                    count = roundSize
                )
                buildQuestionsFromPool(
                    pairs = chosen.map { it to GeographyQuizType.CAPITALS },
                    primaryDistractorPool = regionPool,
                    fallbackDistractorPool = fullSourcePool,
                    difficulty = difficulty,
                    sourceListTag = if (onlyUsStates) {
                        "Amerikaanse staten (nl.wikipedia.org)"
                    } else {
                        "Lijst van hoofdsteden (nl.wikipedia.org)"
                    }
                )
            }

            GeographyQuizType.FLAGS -> {
                val baseWorldPool = if (onlyUsStates) emptyList() else loadFlagsPoolFromWikipedia()
                val fullSourcePool = buildCombinedSourcePool(baseWorldPool, includeUsStates)
                val regionPool = applyRegionFilter(fullSourcePool, effectiveSelection)
                val roundSize = minOf(count, regionPool.size)
                val filtered = filterByPopularity(regionPool, popularity, minSize = roundSize)
                val chosen = deckTracker.drawFreshCountries(
                    pool = filtered,
                    quizType = GeographyQuizType.FLAGS,
                    popularity = popularity,
                    count = roundSize
                )
                buildQuestionsFromPool(
                    pairs = chosen.map { it to GeographyQuizType.FLAGS },
                    primaryDistractorPool = regionPool,
                    fallbackDistractorPool = fullSourcePool,
                    difficulty = difficulty,
                    sourceListTag = if (onlyUsStates) {
                        "Vlaggen van de VS-staten (nl.wikipedia.org)"
                    } else {
                        "Lijst van vlaggen van de wereld (nl.wikipedia.org)"
                    }
                )
            }

            GeographyQuizType.LOCATIONS -> {
                val baseWorldPool = if (onlyUsStates) emptyList() else GeographyAtlas.countries
                val fullSourcePool = buildCombinedSourcePool(baseWorldPool, includeUsStates)
                val regionPool = applyRegionFilter(fullSourcePool, effectiveSelection)
                val roundSize = minOf(count, regionPool.size)
                val filtered = filterByPopularity(regionPool, popularity, minSize = roundSize)
                val chosen = deckTracker.drawFreshCountries(
                    pool = filtered,
                    quizType = GeographyQuizType.LOCATIONS,
                    popularity = popularity,
                    count = roundSize
                )
                buildQuestionsFromPool(
                    pairs = chosen.map { it to GeographyQuizType.LOCATIONS },
                    primaryDistractorPool = regionPool,
                    fallbackDistractorPool = fullSourcePool,
                    difficulty = difficulty,
                    sourceListTag = if (onlyUsStates) {
                        "Kaart van de Verenigde Staten"
                    } else {
                        "Wereldatlas (nl.wikipedia.org)"
                    }
                )
            }

            GeographyQuizType.COMBO -> {
                val capitalsWorld = if (onlyUsStates) emptyList() else async { loadCapitalsPoolFromWikipedia() }.await()
                val flagsWorld = if (onlyUsStates) emptyList() else async { loadFlagsPoolFromWikipedia() }.await()
                val locationsWorld = if (onlyUsStates) emptyList() else GeographyAtlas.countries

                val capitalsFull = buildCombinedSourcePool(capitalsWorld, includeUsStates)
                val flagsFull = buildCombinedSourcePool(flagsWorld, includeUsStates)
                val locationsFull = buildCombinedSourcePool(locationsWorld, includeUsStates)

                val capitalsPool = applyRegionFilter(capitalsFull, effectiveSelection)
                val flagsPool = applyRegionFilter(flagsFull, effectiveSelection)
                val locationsPool = applyRegionFilter(locationsFull, effectiveSelection)

                val totalPerTypeCapacity = capitalsPool.size + flagsPool.size + locationsPool.size
                val effectiveCount = minOf(count, totalPerTypeCapacity).coerceAtLeast(1)

                val usedKeys = mutableSetOf<String>()
                val pairs = mutableListOf<Pair<GeoCountry, GeographyQuizType>>()
                val perTypeCount = (effectiveCount / 3).coerceAtLeast(1)

                val capitalTarget = minOf(perTypeCount, capitalsPool.size, effectiveCount - pairs.size)
                val capitalChosen = deckTracker.drawFreshCountries(
                    pool = filterByPopularity(capitalsPool, popularity, minSize = minOf(capitalTarget + 2, capitalsPool.size)),
                    quizType = GeographyQuizType.CAPITALS,
                    popularity = popularity,
                    count = capitalTarget,
                    excludeKeys = usedKeys
                )
                capitalChosen.forEach { c ->
                    usedKeys.add(deckTracker.countryKey(c))
                    pairs.add(c to GeographyQuizType.CAPITALS)
                }

                if (pairs.size < effectiveCount && flagsPool.isNotEmpty()) {
                    val flagTarget = minOf(perTypeCount, flagsPool.size, effectiveCount - pairs.size)
                    // Prefer countries not yet used in capitals; if pool is smaller than round size, allow cross-type reuse
                    val flagDistinctAvailable = flagsPool.count { deckTracker.countryKey(it) !in usedKeys }
                    val flagExclude = if (flagDistinctAvailable >= flagTarget) usedKeys else emptySet()
                    val flagChosen = deckTracker.drawFreshCountries(
                        pool = filterByPopularity(flagsPool, popularity, minSize = minOf(flagTarget + 2, flagsPool.size)),
                        quizType = GeographyQuizType.FLAGS,
                        popularity = popularity,
                        count = flagTarget,
                        excludeKeys = flagExclude
                    )
                    flagChosen.forEach { c ->
                        usedKeys.add(deckTracker.countryKey(c))
                        pairs.add(c to GeographyQuizType.FLAGS)
                    }
                }

                if (pairs.size < effectiveCount && locationsPool.isNotEmpty()) {
                    val locTarget = minOf(effectiveCount - pairs.size, locationsPool.size)
                    val locDistinctAvailable = locationsPool.count { deckTracker.countryKey(it) !in usedKeys }
                    val locExclude = if (locDistinctAvailable >= locTarget) usedKeys else emptySet()
                    val locationChosen = deckTracker.drawFreshCountries(
                        pool = filterByPopularity(locationsPool, popularity, minSize = minOf(locTarget + 2, locationsPool.size)),
                        quizType = GeographyQuizType.LOCATIONS,
                        popularity = popularity,
                        count = locTarget,
                        excludeKeys = locExclude
                    )
                    locationChosen.forEach { c ->
                        usedKeys.add(deckTracker.countryKey(c))
                        pairs.add(c to GeographyQuizType.LOCATIONS)
                    }
                }

                // If a small selected region still has capacity in capitals/flags/locations, top up evenly
                if (pairs.size < effectiveCount) {
                    val existingPairKeys = pairs.mapTo(hashSetOf()) { (c, t) -> "${deckTracker.countryKey(c)}_${t.id}" }
                    val extraCandidates = buildList {
                        capitalsPool.forEach { add(it to GeographyQuizType.CAPITALS) }
                        flagsPool.forEach { add(it to GeographyQuizType.FLAGS) }
                        locationsPool.forEach { add(it to GeographyQuizType.LOCATIONS) }
                    }.filter { (c, t) -> "${deckTracker.countryKey(c)}_${t.id}" !in existingPairKeys }
                        .shuffled()
                    pairs.addAll(extraCandidates.take(effectiveCount - pairs.size))
                }

                val primaryDistractors = (capitalsPool + flagsPool + locationsPool)
                    .distinctBy { deckTracker.countryKey(it) }
                val fallbackDistractors = (capitalsFull + flagsFull + locationsFull + GeographyAtlas.countries)
                    .distinctBy { deckTracker.countryKey(it) }

                buildQuestionsFromPool(
                    pairs = pairs.shuffled().take(count),
                    primaryDistractorPool = primaryDistractors,
                    fallbackDistractorPool = fallbackDistractors,
                    difficulty = difficulty,
                    sourceListTag = "Wikipedia Aardrijkskunde-combi"
                )
            }
        }
    }

    private fun buildCombinedSourcePool(
        worldPool: List<GeoCountry>,
        includeUsStates: Boolean
    ): List<GeoCountry> = if (includeUsStates) {
        worldPool + UsStatesAtlas.states
    } else {
        worldPool
    }

    private fun applyRegionFilter(
        pool: List<GeoCountry>,
        selection: com.example.model.GeographyRegionSelection
    ): List<GeoCountry> {
        val matched = pool.filter { selection.matches(it) }
        return if (matched.isNotEmpty()) matched else GeographyAtlas.entriesForSelection(selection)
    }

    private suspend fun loadCapitalsPoolFromWikipedia(): List<GeoCountry> {
        cachedWikiCapitals?.let { if (it.size >= 20) return it }

        return try {
            val response = api.parsePageHtml(pageTitle = WIKI_CAPITALS_LIST_PAGE)
            val html = response.parse?.text.orEmpty()
            val parsedEntries = WikipediaGeographyListParser.parseCapitalsListHtml(html)
            if (parsedEntries.size >= 20) {
                val merged = mergeCapitalsWithAtlas(parsedEntries)
                cachedWikiCapitals = merged
                Log.d(TAG, "Loaded ${merged.size} capitals from Dutch Wikipedia $WIKI_CAPITALS_LIST_PAGE")
                merged
            } else {
                Log.w(TAG, "Parsed only ${parsedEntries.size} capitals from Wikipedia; falling back to GeographyAtlas")
                GeographyAtlas.countries
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch $WIKI_CAPITALS_LIST_PAGE: ${e.message}; using built-in atlas")
            GeographyAtlas.countries
        }
    }

    private suspend fun loadFlagsPoolFromWikipedia(): List<GeoCountry> {
        cachedWikiFlags?.let { if (it.size >= 20) return it }

        return try {
            val response = api.parsePageHtml(pageTitle = WIKI_FLAGS_LIST_PAGE)
            val html = response.parse?.text.orEmpty()
            val parsedEntries = WikipediaGeographyListParser.parseFlagsListHtml(html)
            if (parsedEntries.size >= 20) {
                val merged = mergeFlagsWithAtlas(parsedEntries)
                cachedWikiFlags = merged
                Log.d(TAG, "Loaded ${merged.size} flags from Dutch Wikipedia $WIKI_FLAGS_LIST_PAGE")
                merged
            } else {
                Log.w(TAG, "Parsed only ${parsedEntries.size} flags from Wikipedia; falling back to GeographyAtlas")
                GeographyAtlas.countries
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch $WIKI_FLAGS_LIST_PAGE: ${e.message}; using built-in atlas")
            GeographyAtlas.countries
        }
    }

    private fun mergeCapitalsWithAtlas(entries: List<WikiCapitalListEntry>): List<GeoCountry> {
        val atlasLookup = buildAtlasLookup()
        val result = LinkedHashMap<String, GeoCountry>()

        for (entry in entries) {
            val normalized = GeographyAnswerMatcher.normalize(entry.countryName)
            val atlasMatch = atlasLookup[normalized]
            if (atlasMatch != null) {
                result.putIfAbsent(
                    atlasMatch.iso2.lowercase(),
                    atlasMatch.copy(
                        name = entry.countryName.ifBlank { atlasMatch.name },
                        capital = entry.capitalName.ifBlank { atlasMatch.capital },
                        wikiCountryTitle = entry.countryWikiTitle.ifBlank { atlasMatch.wikiCountryTitle },
                        wikiCapitalTitle = entry.capitalWikiTitle.ifBlank { atlasMatch.wikiCapitalTitle },
                        customFlagImageUrl = entry.flagImageUrl ?: atlasMatch.customFlagImageUrl
                    )
                )
            } else {
                val syntheticKey = "wk_${normalized.replace(' ', '_')}"
                result.putIfAbsent(
                    syntheticKey,
                    GeoCountry(
                        name = entry.countryName,
                        capital = entry.capitalName,
                        iso2 = syntheticKey,
                        region = "Wereld",
                        latitude = 0.0,
                        longitude = 0.0,
                        popularity = ArticlePopularity.DEEP_DIVE,
                        fact = "${entry.capitalName} is de hoofdstad van ${entry.countryName} (bron: Nederlandse Wikipedia).",
                        wikiCountryTitle = entry.countryWikiTitle,
                        wikiCapitalTitle = entry.capitalWikiTitle,
                        customFlagImageUrl = entry.flagImageUrl
                    )
                )
            }
        }
        // Keep full union with GeographyAtlas so slight Wikipedia naming differences never shrink the pool
        for (atlasCountry in GeographyAtlas.countries) {
            result.putIfAbsent(atlasCountry.iso2.lowercase(), atlasCountry)
        }
        return result.values.toList()
    }

    private fun mergeFlagsWithAtlas(entries: List<WikiFlagListEntry>): List<GeoCountry> {
        val atlasLookup = buildAtlasLookup()
        val result = LinkedHashMap<String, GeoCountry>()

        for (entry in entries) {
            val normalized = GeographyAnswerMatcher.normalize(entry.countryName)
            val atlasMatch = atlasLookup[normalized]
            if (atlasMatch != null) {
                result.putIfAbsent(
                    atlasMatch.iso2.lowercase(),
                    atlasMatch.copy(
                        name = entry.countryName.ifBlank { atlasMatch.name },
                        wikiCountryTitle = entry.countryWikiTitle.ifBlank { atlasMatch.wikiCountryTitle },
                        customFlagImageUrl = entry.flagImageUrl
                    )
                )
            } else {
                val syntheticKey = "wf_${normalized.replace(' ', '_')}"
                result.putIfAbsent(
                    syntheticKey,
                    GeoCountry(
                        name = entry.countryName,
                        capital = "",
                        iso2 = syntheticKey,
                        region = "Wereld",
                        latitude = 0.0,
                        longitude = 0.0,
                        popularity = ArticlePopularity.DEEP_DIVE,
                        fact = "Nationale vlag van ${entry.countryName} uit de Nederlandstalige Wikipedia-vlaggenlijst.",
                        wikiCountryTitle = entry.countryWikiTitle,
                        wikiCapitalTitle = entry.countryWikiTitle,
                        customFlagImageUrl = entry.flagImageUrl
                    )
                )
            }
        }
        // Keep full union with GeographyAtlas so every known flag remains in rotation
        for (atlasCountry in GeographyAtlas.countries) {
            result.putIfAbsent(atlasCountry.iso2.lowercase(), atlasCountry)
        }
        return result.values.toList()
    }

    private fun buildAtlasLookup(): Map<String, GeoCountry> {
        val map = HashMap<String, GeoCountry>()
        for (country in GeographyAtlas.countries) {
            map[GeographyAnswerMatcher.normalize(country.name)] = country
            for (alias in country.countryAliases) {
                map.putIfAbsent(GeographyAnswerMatcher.normalize(alias), country)
            }
        }
        return map
    }

    private fun filterByPopularity(
        all: List<GeoCountry>,
        popularity: ArticlePopularity,
        minSize: Int
    ): List<GeoCountry> {
        val filtered = when (popularity) {
            ArticlePopularity.COMMON -> all.filter { it.popularity == ArticlePopularity.COMMON }
            ArticlePopularity.WELL_KNOWN -> all.filter {
                it.popularity == ArticlePopularity.COMMON || it.popularity == ArticlePopularity.WELL_KNOWN
            }
            ArticlePopularity.DEEP_DIVE -> {
                val deep = all.filter { it.popularity == ArticlePopularity.DEEP_DIVE }
                val broad = all.filter { it.popularity == ArticlePopularity.WELL_KNOWN }.shuffled().take(12)
                deep + broad
            }
        }
        return if (filtered.size >= minSize) filtered else all
    }

    private suspend fun buildQuestionsFromPool(
        pairs: List<Pair<GeoCountry, GeographyQuizType>>,
        primaryDistractorPool: List<GeoCountry>,
        fallbackDistractorPool: List<GeoCountry>,
        difficulty: TriviaDifficulty,
        sourceListTag: String
    ): List<TriviaQuestion> = coroutineScope {
        // For short rounds (<= 12), enrich with live nl.wikipedia.org summaries in bounded chunks of 6.
        // For larger rounds (18..60), use curated Dutch atlas facts + live nl.wikipedia.org links so start is instant.
        val enrichedSummaries: List<WikiSummaryDto?> = if (pairs.size <= 12) {
            pairs.chunked(6).flatMap { chunk ->
                chunk.map { (country, type) ->
                    async {
                        val lookupTitle = when (type) {
                            GeographyQuizType.CAPITALS -> country.wikiCapitalTitle.ifBlank { country.wikiCountryTitle }
                            GeographyQuizType.FLAGS, GeographyQuizType.LOCATIONS, GeographyQuizType.COMBO -> country.wikiCountryTitle
                        }
                        fetchSummaryOrNull(lookupTitle)
                    }
                }.awaitAll()
            }
        } else {
            List(pairs.size) { null }
        }

        pairs.mapIndexed { index, (country, type) ->
            buildQuestion(
                quizType = type,
                country = country,
                primaryPool = primaryDistractorPool,
                fallbackPool = fallbackDistractorPool,
                difficulty = difficulty,
                summary = enrichedSummaries[index],
                sourceListTag = sourceListTag
            )
        }
    }

    private fun buildQuestion(
        quizType: GeographyQuizType,
        country: GeoCountry,
        primaryPool: List<GeoCountry>,
        fallbackPool: List<GeoCountry>,
        difficulty: TriviaDifficulty,
        summary: WikiSummaryDto?,
        sourceListTag: String
    ): TriviaQuestion {
        val distractorPool = selectDistractors(country, primaryPool, fallbackPool, difficulty)

        val wikiTitle = when (quizType) {
            GeographyQuizType.CAPITALS -> country.wikiCapitalTitle.ifBlank { country.wikiCountryTitle }
            GeographyQuizType.FLAGS, GeographyQuizType.LOCATIONS, GeographyQuizType.COMBO -> country.wikiCountryTitle
        }
        val fallbackWikiUrl = "https://nl.wikipedia.org/wiki/${
            URLEncoder.encode(wikiTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
        }"
        val resolvedWikiUrl = summary?.contentUrls?.mobile?.page
            ?: summary?.contentUrls?.desktop?.page
            ?: fallbackWikiUrl
        val resolvedThumb = when (quizType) {
            GeographyQuizType.FLAGS -> country.resolvedFlagUrl
            else -> summary?.thumbnail?.source ?: country.resolvedFlagUrl
        }

        val regionDisplay = country.region.uppercase()
        val spoilerFreeEyebrow = when (quizType) {
            GeographyQuizType.CAPITALS -> "HOOFDSTEDEN • $regionDisplay"
            GeographyQuizType.FLAGS -> if (country.isUsState) "STAATSVLAGGEN • $regionDisplay" else "WERELDVLAGGEN • $regionDisplay"
            GeographyQuizType.LOCATIONS -> "KAARTUITDAGING • $regionDisplay"
            GeographyQuizType.COMBO -> "AARDRIJKSKUNDE • $regionDisplay"
        }

        val factText = summary?.extract?.take(320)?.takeIf { it.isNotBlank() } ?: country.fact

        val wikiArticle = WikiArticle(
            title = when (quizType) {
                GeographyQuizType.CAPITALS -> "${country.capital}, ${country.name}"
                else -> country.name
            },
            description = spoilerFreeEyebrow,
            extract = factText,
            wikiUrl = resolvedWikiUrl,
            thumbnailUrl = resolvedThumb,
            weeklyViews = summary?.views
        )

        return when (quizType) {
            GeographyQuizType.CAPITALS -> {
                val distractors = distractorPool.map { it.capital }
                    .filter { it.isNotBlank() && !it.equals(country.capital, ignoreCase = true) }
                    .distinct()
                    .take(3)
                val options = (distractors + country.capital).shuffled()
                val correctIndex = options.indexOf(country.capital)
                val prompt = if (country.isUsState) {
                    "Wat is de hoofdstad van de Amerikaanse staat ${country.name}?"
                } else {
                    "Wat is de hoofdstad van ${country.name}?"
                }
                TriviaQuestion(
                    id = UUID.randomUUID().toString(),
                    question = prompt,
                    options = options,
                    correctIndex = correctIndex,
                    explanation = "${country.capital} is de hoofdstad van ${country.name}. $factText",
                    funFact = "${country.capital} is de hoofdstad van ${country.name} • $sourceListTag",
                    article = wikiArticle,
                    media = QuestionMedia.CountryBadge(
                        flagImageUrl = country.resolvedFlagUrl,
                        emojiFallback = country.flagEmoji,
                        region = country.region
                    ),
                    acceptedAnswers = country.allCapitalAnswers
                )
            }

            GeographyQuizType.FLAGS -> {
                val distractors = distractorPool.map { it.name }
                    .filter { it.isNotBlank() && !it.equals(country.name, ignoreCase = true) }
                    .distinct()
                    .take(3)
                val options = (distractors + country.name).shuffled()
                val correctIndex = options.indexOf(country.name)
                val capitalNote = if (country.capital.isNotBlank()) " (hoofdstad: ${country.capital})" else ""
                val prompt = if (country.isUsState) {
                    "Bij welke Amerikaanse staat hoort deze vlag?"
                } else {
                    "Bij welk land hoort deze vlag?"
                }
                TriviaQuestion(
                    id = UUID.randomUUID().toString(),
                    question = prompt,
                    options = options,
                    correctIndex = correctIndex,
                    explanation = "Dit is de vlag van ${country.name}$capitalNote. $factText",
                    funFact = "Vlag van ${country.name}$capitalNote • $sourceListTag",
                    article = wikiArticle,
                    media = QuestionMedia.Flag(
                        flagImageUrl = country.resolvedFlagUrl,
                        emojiFallback = country.flagEmoji,
                        iso2 = country.iso2
                    ),
                    acceptedAnswers = country.allCountryAnswers
                )
            }

            GeographyQuizType.LOCATIONS, GeographyQuizType.COMBO -> {
                val distractors = distractorPool.map { it.name }
                    .filter { it.isNotBlank() && !it.equals(country.name, ignoreCase = true) }
                    .distinct()
                    .take(3)
                val options = (distractors + country.name).shuffled()
                val correctIndex = options.indexOf(country.name)
                val prompt = if (country.isUsState) {
                    "Welke Amerikaanse staat is hier op de kaart aangewezen?"
                } else {
                    "Welk land is hier op de kaart aangewezen?"
                }
                TriviaQuestion(
                    id = UUID.randomUUID().toString(),
                    question = prompt,
                    options = options,
                    correctIndex = correctIndex,
                    explanation = "De pin wijst ${country.name} aan in ${country.region} (hoofdstad: ${country.capital}). $factText",
                    funFact = "${country.name} ligt in ${country.region} (hoofdstad: ${country.capital}).",
                    article = wikiArticle,
                    media = QuestionMedia.MapLocation(
                        latitude = country.latitude,
                        longitude = country.longitude,
                        region = country.region,
                        revealedLabel = "${country.flagEmoji} ${country.name}".trim()
                    ),
                    acceptedAnswers = country.allCountryAnswers
                )
            }
        }
    }

    private fun selectDistractors(
        target: GeoCountry,
        primaryPool: List<GeoCountry>,
        fallbackPool: List<GeoCountry>,
        difficulty: TriviaDifficulty
    ): List<GeoCountry> {
        val primaryOthers = primaryPool.filter { !it.name.equals(target.name, ignoreCase = true) }
        val sameTypePrimary = primaryOthers.filter { it.isUsState == target.isUsState }
        val preferredPrimary = if (sameTypePrimary.size >= 3) sameTypePrimary else primaryOthers

        val sameRegion = preferredPrimary.filter { it.region == target.region && target.region != "Wereld" }.shuffled()
        val otherRegions = preferredPrimary.filter { it.region != target.region || target.region == "Wereld" }.shuffled()

        val chosenPrimary = when (difficulty) {
            TriviaDifficulty.EXPLORER -> (sameRegion.take(1) + otherRegions.take(5) + sameRegion.drop(1)).distinctBy { it.name }
            TriviaDifficulty.SCHOLAR -> (sameRegion.take(2) + otherRegions.take(4) + sameRegion.drop(2)).distinctBy { it.name }
            TriviaDifficulty.ARCHIVIST -> (sameRegion + otherRegions).distinctBy { it.name }
        }

        if (chosenPrimary.size >= 4) return chosenPrimary.take(6)

        // Small single-region pools (e.g. Oceanië without islands = 2 countries) supplement distractors
        // from the broader pool while keeping actual quiz questions strictly within the selected regions.
        val usedNames = chosenPrimary.mapTo(hashSetOf()) { it.name.lowercase() }
        usedNames.add(target.name.lowercase())
        val extra = fallbackPool
            .filter { it.name.lowercase() !in usedNames && it.isUsState == target.isUsState }
            .shuffled()
            .take(6 - chosenPrimary.size)
        return chosenPrimary + extra
    }

    private suspend fun fetchSummaryOrNull(title: String): WikiSummaryDto? {
        if (title.isBlank()) return null
        return try {
            val encoded = URLEncoder.encode(title.replace(' ', '_'), "UTF-8").replace("+", "%20")
            api.getPageSummary(encoded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Optional Wikipedia summary skipped for $title: ${e.message}")
            null
        }
    }
}
