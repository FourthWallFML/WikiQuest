package com.example.data

import java.net.URLDecoder

data class WikiCapitalListEntry(
    val countryName: String,
    val countryWikiTitle: String,
    val capitalName: String,
    val capitalWikiTitle: String,
    val flagImageUrl: String? = null
)

data class WikiFlagListEntry(
    val countryName: String,
    val countryWikiTitle: String,
    val flagImageUrl: String
)

/**
 * Parses rendered MediaWiki HTML from Dutch Wikipedia list pages:
 * - https://nl.wikipedia.org/wiki/Lijst_van_hoofdsteden
 * - https://nl.wikipedia.org/wiki/Lijst_van_vlaggen_van_de_wereld
 */
object WikipediaGeographyListParser {

    private val tableRegex = Regex("<table\\b[^>]*>(.*?)</table>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val rowRegex = Regex("<tr\\b[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val headerCellRegex = Regex("<th\\b[^>]*>(.*?)</th>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val dataCellRegex = Regex("<td\\b[^>]*>(.*?)</td>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val anchorRegex = Regex(
        "<a\\b[^>]*href=\"/wiki/([^\"#:]+)\"[^>]*>(.*?)</a>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val imgSrcRegex = Regex(
        "<img\\b[^>]*src=\"([^\"]+)\"[^>]*>",
        RegexOption.IGNORE_CASE
    )
    private val galleryBoxRegex = Regex(
        "<li\\b[^>]*class=\"[^\"]*gallerybox[^\"]*\"[^>]*>(.*?)</li>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val htmlTagRegex = Regex("<[^>]+>")
    private val footnoteRegex = Regex("\\[[^\\]]*\\]")
    private val thumbWidthRegex = Regex("/(\\d+)px-")

    fun parseCapitalsListHtml(html: String): List<WikiCapitalListEntry> {
        val entries = LinkedHashMap<String, WikiCapitalListEntry>()

        for (tableMatch in tableRegex.findAll(html)) {
            val tableHtml = tableMatch.groupValues[1]
            var countryCol = -1
            var capitalCol = -1

            for (rowMatch in rowRegex.findAll(tableHtml)) {
                val rowHtml = rowMatch.groupValues[1]
                val headers = headerCellRegex.findAll(rowHtml).map { stripHtml(it.groupValues[1]).lowercase() }.toList()
                if (headers.isNotEmpty()) {
                    val detectedCountry = headers.indexOfFirst { it.contains("land") || it.contains("staat") }
                    val detectedCapital = headers.indexOfFirst { it.contains("hoofdstad") }
                    if (detectedCountry >= 0 && detectedCapital >= 0) {
                        countryCol = detectedCountry
                        capitalCol = detectedCapital
                    }
                    continue
                }

                if (countryCol < 0 || capitalCol < 0) continue

                val cells = dataCellRegex.findAll(rowHtml).map { it.groupValues[1] }.toList()
                if (cells.size <= maxOf(countryCol, capitalCol)) continue

                val countryCell = cells[countryCol]
                val capitalCell = cells[capitalCol]

                val countryLink = extractPrimaryWikiLink(countryCell) ?: continue
                val capitalLink = extractPrimaryWikiLink(capitalCell) ?: continue

                val countryName = cleanEntityName(countryLink.second)
                val capitalName = cleanEntityName(capitalLink.second)

                if (!isValidPlaceName(countryName) || !isValidPlaceName(capitalName)) continue
                if (countryName.equals(capitalName, ignoreCase = true) && countryName.length < 4) continue

                val flagUrl = extractFlagImageUrl(countryCell) ?: extractFlagImageUrl(rowHtml)
                val key = countryName.lowercase()
                entries.putIfAbsent(
                    key,
                    WikiCapitalListEntry(
                        countryName = countryName,
                        countryWikiTitle = decodeWikiSlug(countryLink.first),
                        capitalName = capitalName,
                        capitalWikiTitle = decodeWikiSlug(capitalLink.first),
                        flagImageUrl = flagUrl
                    )
                )
            }
        }

        return entries.values.toList()
    }

    fun parseFlagsListHtml(html: String): List<WikiFlagListEntry> {
        val entries = LinkedHashMap<String, WikiFlagListEntry>()

        // Strategy 1: MediaWiki gallery boxes (<li class="gallerybox">...</li>) commonly used on Dutch Wikipedia flag lists
        for (boxMatch in galleryBoxRegex.findAll(html)) {
            val boxHtml = boxMatch.groupValues[1]
            val flagUrl = extractFlagImageUrl(boxHtml) ?: continue
            val countryInfo = extractCountryFromFlagChunk(boxHtml) ?: continue
            entries.putIfAbsent(
                countryInfo.first.lowercase(),
                WikiFlagListEntry(
                    countryName = countryInfo.first,
                    countryWikiTitle = countryInfo.second,
                    flagImageUrl = flagUrl
                )
            )
        }

        // Strategy 2: Table rows or cells pairing flag image with "Vlag van <Land>" or country link
        for (rowMatch in rowRegex.findAll(html)) {
            val rowHtml = rowMatch.groupValues[1]
            val cells = dataCellRegex.findAll(rowHtml).map { it.groupValues[1] }.toList()
            if (cells.isEmpty()) continue

            // Some flag lists place multiple countries across columns in one row; check each cell first
            var matchedCell = false
            for (cellHtml in cells) {
                val cellFlag = extractFlagImageUrl(cellHtml) ?: continue
                val countryInfo = extractCountryFromFlagChunk(cellHtml) ?: continue
                entries.putIfAbsent(
                    countryInfo.first.lowercase(),
                    WikiFlagListEntry(
                        countryName = countryInfo.first,
                        countryWikiTitle = countryInfo.second,
                        flagImageUrl = cellFlag
                    )
                )
                matchedCell = true
            }

            if (!matchedCell) {
                val rowFlag = extractFlagImageUrl(rowHtml) ?: continue
                val countryInfo = extractCountryFromFlagChunk(rowHtml) ?: continue
                entries.putIfAbsent(
                    countryInfo.first.lowercase(),
                    WikiFlagListEntry(
                        countryName = countryInfo.first,
                        countryWikiTitle = countryInfo.second,
                        flagImageUrl = rowFlag
                    )
                )
            }
        }

        return entries.values.toList()
    }

    private fun extractCountryFromFlagChunk(chunkHtml: String): Pair<String, String>? {
        val links = anchorRegex.findAll(chunkHtml).toList()
        // Prefer direct country link over "Vlag van ..." link if both exist
        for (match in links) {
            val slug = decodeWikiSlug(match.groupValues[1])
            val text = cleanEntityName(stripHtml(match.groupValues[2]))
            if (text.isBlank()) continue
            if (slug.startsWith("Vlag van ", ignoreCase = true)) {
                val stripped = cleanEntityName(slug.removePrefix("Vlag van ").removePrefix("vlag van "))
                if (isValidPlaceName(stripped)) {
                    return stripped to stripped
                }
            } else if (isValidPlaceName(text) && !text.startsWith("Vlag van", ignoreCase = true)) {
                return text to slug
            }
        }
        return null
    }

    private fun extractPrimaryWikiLink(cellHtml: String): Pair<String, String>? {
        for (match in anchorRegex.findAll(cellHtml)) {
            val slug = match.groupValues[1]
            val text = stripHtml(match.groupValues[2]).trim()
            if (text.isBlank()) continue
            if (slug.startsWith("Bestand:", ignoreCase = true) || slug.startsWith("File:", ignoreCase = true)) continue
            return slug to text
        }
        return null
    }

    internal fun extractFlagImageUrl(htmlChunk: String): String? {
        for (match in imgSrcRegex.findAll(htmlChunk)) {
            val rawSrc = match.groupValues[1].trim()
            if (rawSrc.isBlank()) continue
            val normalized = when {
                rawSrc.startsWith("//") -> "https:$rawSrc"
                rawSrc.startsWith("https://") -> rawSrc
                rawSrc.startsWith("http://") -> rawSrc.replaceFirst("http://", "https://")
                else -> continue
            }
            if (!normalized.contains("upload.wikimedia.org")) continue
            val lower = normalized.lowercase()
            if (lower.contains("flag_of_") || lower.contains("vlag_") || lower.contains("ensign") || lower.contains("bandera") || lower.contains(".svg")) {
                return upgradeThumbResolution(normalized)
            }
        }
        return null
    }

    private fun upgradeThumbResolution(url: String): String {
        return thumbWidthRegex.replace(url, "/320px-")
    }

    private fun decodeWikiSlug(slug: String): String {
        return try {
            URLDecoder.decode(slug, "UTF-8").replace('_', ' ').trim()
        } catch (_: Exception) {
            slug.replace('_', ' ').trim()
        }
    }

    private fun stripHtml(raw: String): String {
        return htmlTagRegex.replace(raw, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun cleanEntityName(raw: String): String {
        return footnoteRegex.replace(raw, "")
            .replace(Regex("\\s*\\([^)]*\\)$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isValidPlaceName(name: String): Boolean {
        if (name.length < 2 || name.length > 60) return false
        val lower = name.lowercase()
        if (lower.startsWith("lijst van") || lower.startsWith("zie ook") || lower == "geen" || lower == "n.v.t.") {
            return false
        }
        return name.any { it.isLetter() }
    }
}
