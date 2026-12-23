package com.example.model

import java.text.Normalizer
import java.util.Locale

enum class GeographyQuizType(
    val id: String,
    val label: String,
    val shortTitle: String,
    val sessionTitle: String,
    val legacySessionTitle: String,
    val subtitle: String
) {
    CAPITALS(
        id = "capitals",
        label = "Hoofdsteden",
        shortTitle = "Hoofdsteden",
        sessionTitle = "Aardrijkskunde: Hoofdsteden",
        legacySessionTitle = "Geography: Capitals",
        subtitle = "Noem de hoofdstad van elk land"
    ),
    FLAGS(
        id = "flags",
        label = "Vlaggen",
        shortTitle = "Vlaggen",
        sessionTitle = "Aardrijkskunde: Vlaggen",
        legacySessionTitle = "Geography: Flags",
        subtitle = "Herken landen aan hun vlag"
    ),
    LOCATIONS(
        id = "locations",
        label = "Kaartlocaties",
        shortTitle = "Op de kaart",
        sessionTitle = "Aardrijkskunde: Wereldkaart",
        legacySessionTitle = "Geography: Map Locations",
        subtitle = "Herken landen op de wereldkaart"
    ),
    COMBO(
        id = "combo",
        label = "Combi-uitdaging",
        shortTitle = "Combi",
        sessionTitle = "Aardrijkskunde: Combi",
        legacySessionTitle = "Geography: Combo",
        subtitle = "Mix van hoofdsteden, vlaggen & kaart"
    );

    companion object {
        fun fromSessionTitle(title: String): GeographyQuizType? =
            entries.firstOrNull {
                it.sessionTitle.equals(title, ignoreCase = true) ||
                    title.startsWith("${it.sessionTitle} (", ignoreCase = true) ||
                    title.startsWith("${it.sessionTitle} •", ignoreCase = true) ||
                    it.legacySessionTitle.equals(title, ignoreCase = true)
            }
    }
}

enum class AnswerInputMode(
    val label: String,
    val shortLabel: String
) {
    MULTIPLE_CHOICE(
        label = "Meerkeuze",
        shortLabel = "4 keuzes"
    ),
    SELF_CHECK(
        label = "Antwoordknop",
        shortLabel = "Zelf beoordelen"
    )
}

enum class GeoRegionOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val regionDisplayName: String
) {
    EUROPE(
        id = "europe",
        label = "Europa",
        subtitle = "Europese landen",
        regionDisplayName = "Europa"
    ),
    US_STATES(
        id = "us_states",
        label = "VS (alle 50 staten)",
        subtitle = "Alle Amerikaanse staten afzonderlijk",
        regionDisplayName = "VS (staten)"
    ),
    SOUTH_AMERICA(
        id = "south_america",
        label = "Zuid-Amerika",
        subtitle = "Zuid-Amerikaanse landen",
        regionDisplayName = "Zuid-Amerika"
    ),
    ASIA(
        id = "asia",
        label = "Azië",
        subtitle = "Aziatische landen & Midden-Oosten",
        regionDisplayName = "Azië"
    ),
    OCEANIA(
        id = "oceania",
        label = "Oceanië",
        subtitle = "Australië, Nieuw-Zeeland & optioneel eilanden",
        regionDisplayName = "Oceanië"
    ),
    CARIBBEAN(
        id = "caribbean",
        label = "Caraïben",
        subtitle = "Caribische eilandstaten",
        regionDisplayName = "Caraïben"
    ),
    AFRICA(
        id = "africa",
        label = "Afrika",
        subtitle = "Afrikaanse landen",
        regionDisplayName = "Afrika"
    ),
    NORTH_CENTRAL_AMERICA(
        id = "north_central_america",
        label = "Overig Noord- & Midden-Amerika",
        subtitle = "Canada, Mexico, VS (land) & Midden-Amerika",
        regionDisplayName = "Noord-Amerika"
    );

    companion object {
        val DEFAULT_WORLD_REGIONS: Set<GeoRegionOption> = setOf(
            EUROPE,
            SOUTH_AMERICA,
            ASIA,
            OCEANIA,
            CARIBBEAN,
            AFRICA,
            NORTH_CENTRAL_AMERICA
        )

        fun fromId(id: String): GeoRegionOption? = entries.firstOrNull { it.id == id }
    }
}

data class GeographyRegionSelection(
    val enabledRegions: Set<GeoRegionOption> = GeoRegionOption.DEFAULT_WORLD_REGIONS,
    val includeOceaniaIslands: Boolean = true
) {
    val isDefaultWorld: Boolean
        get() = enabledRegions == GeoRegionOption.DEFAULT_WORLD_REGIONS && includeOceaniaIslands

    val isAllSelected: Boolean
        get() = enabledRegions.size == GeoRegionOption.entries.size && includeOceaniaIslands

    val isValid: Boolean
        get() = enabledRegions.isNotEmpty()

    fun matches(country: GeoCountry): Boolean {
        val option = country.geoRegion ?: return isDefaultWorld || isAllSelected
        if (option !in enabledRegions) return false
        if (option == GeoRegionOption.OCEANIA && country.isOceaniaIsland && !includeOceaniaIslands) {
            return false
        }
        return true
    }

    fun summaryLabel(): String {
        if (enabledRegions.isEmpty()) return "Geen regio gekozen"
        if (isAllSelected) return "Hele wereld + VS-staten"
        if (isDefaultWorld) return "Alle werelddelen"
        val ordered = GeoRegionOption.entries.filter { it in enabledRegions }
        val names = ordered.map { region ->
            when {
                region == GeoRegionOption.OCEANIA && !includeOceaniaIslands -> "Oceanië (zonder eilanden)"
                region == GeoRegionOption.US_STATES -> "VS-staten"
                region == GeoRegionOption.NORTH_CENTRAL_AMERICA -> "Noord-Amerika"
                else -> region.label
            }
        }
        return when {
            names.size <= 2 -> names.joinToString(" + ")
            else -> "${names.take(2).joinToString(", ")} +${names.size - 2}"
        }
    }
}

sealed interface QuestionMedia {
    data class Flag(
        val flagImageUrl: String,
        val emojiFallback: String,
        val iso2: String
    ) : QuestionMedia

    data class MapLocation(
        val latitude: Double,
        val longitude: Double,
        val region: String,
        val revealedLabel: String
    ) : QuestionMedia

    data class CountryBadge(
        val flagImageUrl: String,
        val emojiFallback: String,
        val region: String
    ) : QuestionMedia

    data class Photo(
        val imageUrl: String,
        val caption: String = ""
    ) : QuestionMedia
}

private val VALID_FLAG_CODE_REGEX = Regex("^[a-z]{2}(-[a-z]{2})?$")

data class GeoCountry(
    val name: String,
    val capital: String,
    val iso2: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val popularity: ArticlePopularity,
    val fact: String,
    val countryAliases: List<String> = emptyList(),
    val capitalAliases: List<String> = emptyList(),
    val wikiCountryTitle: String = name,
    val wikiCapitalTitle: String = capital,
    val customFlagImageUrl: String? = null,
    val geoRegion: GeoRegionOption? = inferRegionOption(region),
    val isOceaniaIsland: Boolean = false,
    val isUsState: Boolean = false
) {
    val flagImageUrl: String
        get() = "https://flagcdn.com/w320/${iso2.lowercase(Locale.US)}.png"

    val resolvedFlagUrl: String
        get() = customFlagImageUrl?.takeIf { it.startsWith("https://") }
            ?: if (VALID_FLAG_CODE_REGEX.matches(iso2.lowercase(Locale.US))) flagImageUrl else ""

    val flagEmoji: String
        get() {
            if (isUsState) return "\uD83C\uDDFA\uD83C\uDDF8"
            val upper = iso2.uppercase(Locale.US)
            if (upper.length != 2) return ""
            val first = Character.codePointAt(upper, 0) - 0x41 + 0x1F1E6
            val second = Character.codePointAt(upper, 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }

    val allCountryAnswers: List<String>
        get() = (listOf(name) + countryAliases).distinct()

    val allCapitalAnswers: List<String>
        get() = (listOf(capital) + capitalAliases).distinct()

    companion object {
        fun inferRegionOption(region: String): GeoRegionOption? = when (region) {
            "Europa" -> GeoRegionOption.EUROPE
            "VS (staten)" -> GeoRegionOption.US_STATES
            "Zuid-Amerika" -> GeoRegionOption.SOUTH_AMERICA
            "Azië" -> GeoRegionOption.ASIA
            "Oceanië" -> GeoRegionOption.OCEANIA
            "Caraïben" -> GeoRegionOption.CARIBBEAN
            "Afrika" -> GeoRegionOption.AFRICA
            "Noord-Amerika" -> GeoRegionOption.NORTH_CENTRAL_AMERICA
            else -> null
        }
    }
}

object GeographyAnswerMatcher {
    private val nonAlphanumeric = Regex("[^a-z0-9 ]")
    private val multiSpace = Regex("\\s+")
    private val diacritics = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        val ascii = diacritics.replace(decomposed, "")
            .lowercase(Locale.US)
            .replace("'", "")
            .replace("’", "")
            .replace("-", " ")
            .replace(".", " ")
        val cleaned = nonAlphanumeric.replace(ascii, " ")
        val collapsed = multiSpace.replace(cleaned, " ").trim()
        return collapsed
            .removePrefix("de ")
            .removePrefix("het ")
            .removePrefix("the ")
            .trim()
    }

    fun isMatch(userInput: String, acceptedAnswers: List<String>): Boolean {
        val normalizedInput = normalize(userInput)
        if (normalizedInput.length < 2) return false

        for (candidate in acceptedAnswers) {
            val normalizedTarget = normalize(candidate)
            if (normalizedTarget.isEmpty()) continue
            if (normalizedInput == normalizedTarget) return true

            val maxAllowedDistance = when {
                normalizedTarget.length >= 9 -> 2
                normalizedTarget.length >= 5 -> 1
                else -> 0
            }
            if (maxAllowedDistance > 0 &&
                kotlin.math.abs(normalizedInput.length - normalizedTarget.length) <= maxAllowedDistance
            ) {
                if (levenshteinDistance(normalizedInput, normalizedTarget) <= maxAllowedDistance) {
                    return true
                }
            }
        }
        return false
    }

    fun buildLetterHint(target: String): String {
        val words = target.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""
        val pattern = words.joinToString("   ") { word ->
            val first = word.first()
            val restCount = (word.length - 1).coerceAtLeast(0)
            if (restCount == 0) "$first" else "$first" + " _".repeat(restCount)
        }
        val letterCount = target.count { it.isLetter() }
        return "Hint: $pattern ($letterCount letters)"
    }

    internal fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
