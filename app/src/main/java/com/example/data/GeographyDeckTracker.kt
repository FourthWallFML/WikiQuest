package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ArticlePopularity
import com.example.model.DEFAULT_QUESTION_COUNT
import com.example.model.GeoCountry
import com.example.model.GeoRegionOption
import com.example.model.GeographyAnswerMatcher
import com.example.model.GeographyQuizType
import com.example.model.GeographyRegionSelection
import com.example.model.QUESTION_COUNT_OPTIONS

private const val PREFS_NAME = "wikiquest_geo_deck_prefs"
private const val KEY_RECENT_GLOBAL = "recent_global_countries"
private const val KEY_ENABLED_REGIONS = "geo_enabled_regions"
private const val KEY_OCEANIA_ISLANDS = "geo_oceania_islands"
private const val KEY_QUESTION_COUNT = "quiz_question_count"
private const val MAX_RECENT_GLOBAL = 60
private const val DELIMITER = "||"

/**
 * Shuffle-bag deck tracker that prevents repeating Geography questions across consecutive rounds
 * and persists seen-state and region filter preferences across app restarts when a Context is supplied.
 */
class GeographyDeckTracker(context: Context? = null) {

    private val prefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()
    private val seenByBucket = HashMap<String, MutableSet<String>>()
    private val recentGlobal = ArrayDeque<String>()

    init {
        loadFromPrefs()
    }

    fun loadRegionSelection(): GeographyRegionSelection {
        val sp = prefs ?: return GeographyRegionSelection()
        val rawRegions = sp.getString(KEY_ENABLED_REGIONS, null)
        val includeIslands = sp.getBoolean(KEY_OCEANIA_ISLANDS, true)
        if (rawRegions.isNullOrBlank()) {
            return GeographyRegionSelection(includeOceaniaIslands = includeIslands)
        }
        val parsed = rawRegions.split(DELIMITER)
            .mapNotNull { GeoRegionOption.fromId(it) }
            .toSet()
        return GeographyRegionSelection(
            enabledRegions = parsed.ifEmpty { GeoRegionOption.DEFAULT_WORLD_REGIONS },
            includeOceaniaIslands = includeIslands
        )
    }

    fun saveRegionSelection(selection: GeographyRegionSelection) {
        val sp = prefs ?: return
        val safeRegions = selection.enabledRegions.ifEmpty { GeoRegionOption.DEFAULT_WORLD_REGIONS }
        sp.edit()
            .putString(KEY_ENABLED_REGIONS, safeRegions.joinToString(DELIMITER) { it.id })
            .putBoolean(KEY_OCEANIA_ISLANDS, selection.includeOceaniaIslands)
            .apply()
    }

    fun loadQuestionCount(): Int {
        val sp = prefs ?: return DEFAULT_QUESTION_COUNT
        val saved = sp.getInt(KEY_QUESTION_COUNT, DEFAULT_QUESTION_COUNT)
        return if (saved in QUESTION_COUNT_OPTIONS) saved else DEFAULT_QUESTION_COUNT
    }

    fun saveQuestionCount(count: Int) {
        val sp = prefs ?: return
        val safeCount = if (count in QUESTION_COUNT_OPTIONS) count else DEFAULT_QUESTION_COUNT
        sp.edit().putInt(KEY_QUESTION_COUNT, safeCount).apply()
    }

    /**
     * Draws [count] distinct countries from [pool] without repeating any country in the current
     * `(quizType, popularity)` cycle until the entire pool is exhausted. Also avoids countries
     * asked recently in other geography modes and balances world regions within each round.
     */
    fun drawFreshCountries(
        pool: List<GeoCountry>,
        quizType: GeographyQuizType,
        popularity: ArticlePopularity,
        count: Int,
        excludeKeys: Set<String> = emptySet()
    ): List<GeoCountry> = synchronized(lock) {
        if (pool.isEmpty() || count <= 0) return emptyList()

        val eligiblePool = pool
            .distinctBy { countryKey(it) }
            .filter { countryKey(it) !in excludeKeys }
        if (eligiblePool.isEmpty()) return emptyList()

        val targetCount = minOf(count, eligiblePool.size)
        val bucketKey = bucketKey(quizType, popularity)
        val seenInBucket = seenByBucket.getOrPut(bucketKey) { linkedSetOf() }
        val recentSet = recentGlobal.toSet()

        // Tier 1: Never seen in this mode's cycle AND not asked recently in any geo mode
        val tier1Fresh = eligiblePool.filter {
            val k = countryKey(it)
            k !in seenInBucket && k !in recentSet
        }
        // Tier 2: Never seen in this mode's cycle, even if asked recently in another mode
        val tier2Fresh = eligiblePool.filter {
            val k = countryKey(it)
            k !in seenInBucket && k in recentSet
        }

        val selected = mutableListOf<GeoCountry>()

        // Pick from Tier 1 first with region variety
        selected += pickRegionBalanced(tier1Fresh, targetCount)

        // Top up from Tier 2 if needed
        if (selected.size < targetCount) {
            val alreadyPicked = selected.mapTo(hashSetOf()) { countryKey(it) }
            val remainingTier2 = tier2Fresh.filter { countryKey(it) !in alreadyPicked }
            selected += pickRegionBalanced(
                candidates = remainingTier2,
                count = targetCount - selected.size,
                usedRegions = selected.mapTo(hashSetOf()) { it.region }
            )
        }

        // If the eligible cycle has been exhausted, reset ONLY this eligible pool's keys so
        // progress in other filtered regions is preserved, while keeping a cooldown window
        if (selected.size < targetCount) {
            val eligibleKeys = eligiblePool.mapTo(hashSetOf()) { countryKey(it) }
            seenInBucket.removeAll(eligibleKeys)

            val alreadyPicked = selected.mapTo(hashSetOf()) { countryKey(it) }
            val remainingAll = eligiblePool.filter { countryKey(it) !in alreadyPicked }

            // Cooldown: avoid the most recent half of the pool first
            val cooldownSize = minOf(12, remainingAll.size / 2)
            val cooldownKeys = recentGlobal.takeLast(cooldownSize).toSet()
            val cooledOff = remainingAll.filter { countryKey(it) !in cooldownKeys }
            val stillWarm = remainingAll.filter { countryKey(it) in cooldownKeys }

            val usedRegions = selected.mapTo(hashSetOf()) { it.region }
            selected += pickRegionBalanced(cooledOff, targetCount - selected.size, usedRegions)
            if (selected.size < targetCount) {
                selected += pickRegionBalanced(stillWarm, targetCount - selected.size, usedRegions)
            }
        }

        // Record all drawn countries into bucket cycle + global recent history
        for (country in selected) {
            val key = countryKey(country)
            seenInBucket.add(key)
            recentGlobal.remove(key)
            recentGlobal.addLast(key)
            while (recentGlobal.size > MAX_RECENT_GLOBAL) {
                recentGlobal.removeFirst()
            }
        }
        persistToPrefs(bucketKey, seenInBucket)

        selected.take(targetCount)
    }

    internal fun countryKey(country: GeoCountry): String {
        val iso = country.iso2.lowercase()
        return if (iso.length == 2 || iso.startsWith("us-")) {
            iso
        } else {
            GeographyAnswerMatcher.normalize(country.name)
        }
    }

    private fun bucketKey(quizType: GeographyQuizType, popularity: ArticlePopularity): String =
        "seen_${quizType.id}_${popularity.name.lowercase()}"

    private fun pickRegionBalanced(
        candidates: List<GeoCountry>,
        count: Int,
        usedRegions: MutableSet<String> = hashSetOf()
    ): List<GeoCountry> {
        if (candidates.isEmpty() || count <= 0) return emptyList()
        val shuffled = candidates.shuffled()
        val result = mutableListOf<GeoCountry>()
        val deferred = mutableListOf<GeoCountry>()

        // Pass 1: Prefer distinct continents/regions for varied rounds
        for (country in shuffled) {
            if (result.size >= count) break
            if (country.region !in usedRegions) {
                result.add(country)
                usedRegions.add(country.region)
            } else {
                deferred.add(country)
            }
        }

        // Pass 2: Fill remaining slots from deferred candidates
        for (country in deferred) {
            if (result.size >= count) break
            result.add(country)
        }
        return result
    }

    private fun loadFromPrefs() {
        val sp = prefs ?: return
        val recentRaw = sp.getString(KEY_RECENT_GLOBAL, "").orEmpty()
        if (recentRaw.isNotBlank()) {
            recentRaw.split(DELIMITER)
                .filter { it.isNotBlank() }
                .takeLast(MAX_RECENT_GLOBAL)
                .forEach { recentGlobal.addLast(it) }
        }
        for (type in GeographyQuizType.entries) {
            for (pop in ArticlePopularity.entries) {
                val key = bucketKey(type, pop)
                val raw = sp.getString(key, "").orEmpty()
                if (raw.isNotBlank()) {
                    seenByBucket[key] = raw.split(DELIMITER)
                        .filter { it.isNotBlank() }
                        .toMutableSet()
                }
            }
        }
    }

    private fun persistToPrefs(bucketKey: String, seenInBucket: Set<String>) {
        val sp = prefs ?: return
        sp.edit()
            .putString(bucketKey, seenInBucket.joinToString(DELIMITER))
            .putString(KEY_RECENT_GLOBAL, recentGlobal.joinToString(DELIMITER))
            .apply()
    }
}
