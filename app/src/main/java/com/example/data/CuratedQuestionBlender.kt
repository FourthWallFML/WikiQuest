package com.example.data

import com.example.model.CustomQuestion
import com.example.model.GeographyQuizType
import com.example.model.TriviaQuestion
import com.example.model.WikiCategory
import com.example.model.WikiSubTheme
import java.text.Normalizer
import java.util.Locale

sealed interface CuratedBlendScope {
    /** Random / Daily / General Knowledge quizzes can blend any curated question. */
    data object AnyTheme : CuratedBlendScope

    /** Category or specific sub-theme quiz. */
    data class Category(
        val category: WikiCategory,
        val subTheme: WikiSubTheme? = null
    ) : CuratedBlendScope

    /** Free-form topic search quiz. */
    data class Topic(val query: String) : CuratedBlendScope

    /** Geography quizzes (Capitals & Combo can blend curated Aardrijkskunde/Geografie questions). */
    data class Geography(val quizType: GeographyQuizType) : CuratedBlendScope
}

object CuratedQuestionBlender {

    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    private val STOP_WORDS = setOf(
        "en", "de", "het", "van", "voor", "met", "uit", "over", "een", "the", "and", "of"
    )

    /**
     * Selects up to [maxBlendCount] matching questions from [allBankQuestions] for [scope],
     * using [seenIds] as a shuffle-bag so questions rotate cleanly before repeating.
     *
     * All database questions are eligible regardless of whether `verified` is false;
     * questions flagged `curated = true` are prioritized first.
     */
    fun selectCuratedPlayableQuestions(
        allBankQuestions: List<CustomQuestion>,
        scope: CuratedBlendScope,
        targetRoundCount: Int,
        seenIds: MutableSet<String>,
        maxBlendCount: Int = (targetRoundCount / 2).coerceAtLeast(1)
    ): List<TriviaQuestion> {
        if (allBankQuestions.isEmpty() || targetRoundCount <= 0 || maxBlendCount <= 0) {
            return emptyList()
        }

        val matchingPool = filterMatchingCurated(allBankQuestions, scope)
        if (matchingPool.isEmpty()) return emptyList()

        val desiredCount = minOf(maxBlendCount, matchingPool.size, targetRoundCount)
        val unseen = matchingPool.filter { it.id !in seenIds }

        // Prioritize curated = true first (without excluding verified = false or non-curated questions)
        fun prioritizeCurated(items: List<CustomQuestion>): List<CustomQuestion> {
            val (curated, others) = items.partition { it.curated }
            return curated.shuffled() + others.shuffled()
        }

        val chosenCustom: List<CustomQuestion> = if (unseen.size >= desiredCount) {
            prioritizeCurated(unseen).take(desiredCount)
        } else {
            val matchingIdSet = matchingPool.mapTo(hashSetOf()) { it.id }
            val unseenIdSet = unseen.mapTo(hashSetOf()) { it.id }
            seenIds.removeAll(matchingIdSet)
            val refill = prioritizeCurated(matchingPool.filter { it.id !in unseenIdSet })
                .take(desiredCount - unseen.size)
            prioritizeCurated(unseen) + refill
        }

        chosenCustom.forEach { if (it.id.isNotBlank()) seenIds.add(it.id) }

        return CustomQuestionJsonParser.toPlayableTriviaQuestions(
            selectedQuestions = chosenCustom,
            allBankQuestions = allBankQuestions,
            maxCount = chosenCustom.size
        )
    }

    internal fun filterMatchingCurated(
        allBankQuestions: List<CustomQuestion>,
        scope: CuratedBlendScope
    ): List<CustomQuestion> {
        // All questions in the database are eligible (verified == false never excludes a question)
        val eligible = allBankQuestions.filter { it.question.isNotBlank() && it.correctAnswer.isNotBlank() }
        if (eligible.isEmpty()) return emptyList()

        return when (scope) {
            CuratedBlendScope.AnyTheme -> eligible

            is CuratedBlendScope.Category -> {
                eligible.filter { q -> matchesCategory(q, scope.category, scope.subTheme) }
            }

            is CuratedBlendScope.Topic -> {
                val cleanQuery = normalize(scope.query)
                if (cleanQuery.isBlank()) return emptyList()
                val queryTerms = tokenize(scope.query).filter { it.length >= 3 }
                eligible.filter { q ->
                    val haystack = normalize("${q.theme} ${q.subTheme} ${q.question} ${q.correctAnswer}")
                    if (cleanQuery in haystack) {
                        true
                    } else if (queryTerms.isNotEmpty()) {
                        queryTerms.all { term -> term in haystack }
                    } else {
                        false
                    }
                }
            }

            is CuratedBlendScope.Geography -> {
                // Keep visual-only Flag and Map Pin rounds 100% visual; blend database geography questions into Capitals & Combo
                if (scope.quizType == GeographyQuizType.FLAGS || scope.quizType == GeographyQuizType.LOCATIONS) {
                    return emptyList()
                }
                eligible.filter { q ->
                    val themeNorm = normalize(q.theme)
                    val isGeoTheme = themeNorm.contains("aardrijkskunde") ||
                        themeNorm.contains("geografie") ||
                        themeNorm.contains("geography")
                    if (!isGeoTheme) return@filter false
                    when (scope.quizType) {
                        GeographyQuizType.CAPITALS -> {
                            val subNorm = normalize(q.subTheme)
                            subNorm.isBlank() ||
                                subNorm.contains("hoofdstad") ||
                                subNorm.contains("hoofdsteden") ||
                                subNorm.contains("capital")
                        }
                        GeographyQuizType.COMBO -> true
                        else -> false
                    }
                }
            }
        }
    }

    private fun matchesCategory(
        question: CustomQuestion,
        category: WikiCategory,
        subTheme: WikiSubTheme?
    ): Boolean {
        val qTheme = normalize(question.theme)
        val qSub = normalize(question.subTheme)
        val catTitle = normalize(category.title)
        val catTokens = tokenize(category.title)

        val themeMatches = qTheme == catTitle ||
            (qTheme.isNotBlank() && (catTitle.contains(qTheme) || qTheme.contains(catTitle))) ||
            tokensOverlap(tokenize(question.theme), catTokens)

        if (subTheme == null) {
            // Broad category selected: match theme OR any of the category's sub-themes
            if (themeMatches) return true
            return category.subThemes.any { sub ->
                val subTitle = normalize(sub.title)
                qSub.isNotBlank() && (qSub == subTitle || tokensOverlap(tokenize(question.subTheme), tokenize(sub.title)))
            }
        }

        // Specific sub-theme selected: avoid pulling unrelated sub-themes from the same parent category
        val subTitle = normalize(subTheme.title)
        val subTokens = tokenize(subTheme.title).filter { it !in catTokens }.toSet().ifEmpty { tokenize(subTheme.title) }

        if (qSub.isNotBlank()) {
            val subMatches = qSub == subTitle ||
                subTitle.contains(qSub) ||
                qSub.contains(subTitle) ||
                tokensOverlap(tokenize(question.subTheme), subTokens)
            return subMatches && (themeMatches || qTheme.isBlank())
        }

        // Question has matching parent theme but blank subTheme: match only if question text references the sub-theme
        if (!themeMatches) return false
        val questionTextNorm = normalize("${question.question} ${question.correctAnswer}")
        return subTokens.any { token -> token.length >= 4 && token in questionTextNorm }
    }

    private fun tokensOverlap(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return a.any { ta ->
            b.any { tb ->
                ta == tb || (ta.length >= 5 && tb.length >= 5 && (ta.startsWith(tb.take(5)) || tb.startsWith(ta.take(5))))
            }
        }
    }

    private fun tokenize(raw: String): Set<String> {
        return normalize(raw)
            .split(NON_ALNUM_REGEX)
            .map { it.trim() }
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toSet()
    }

    private fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(Locale.forLanguageTag("nl-NL")), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "").trim()
    }
}
