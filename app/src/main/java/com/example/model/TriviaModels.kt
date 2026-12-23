package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val QUESTION_COUNT_OPTIONS: List<Int> = listOf(6, 12, 18, 24, 30, 36, 42, 48, 54, 60)
const val DEFAULT_QUESTION_COUNT: Int = 6

enum class ArticlePopularity(
    val label: String,
    val subtitle: String,
    val badgeText: String,
    val promptGuidance: String
) {
    COMMON(
        label = "Bekend",
        subtitle = "Algemene kennis",
        badgeText = "BEKENDE ONDERWERPEN",
        promptGuidance = "richt je strikt op breed bekende algemene kennis, grote mijlpalen, beroemde bezienswaardigheden en bekende culturele of wetenschappelijke begrippen, zonder obscure details"
    ),
    WELL_KNOWN(
        label = "Breed",
        subtitle = "Brede kennis",
        badgeText = "BREDE KENNIS",
        promptGuidance = "stel leuke, eerlijke algemene-kennisvragen die een goed geïnformeerde speler kan oplossen"
    ),
    DEEP_DIVE(
        label = "Diepgaand",
        subtitle = "Verrassend & zeldzaam",
        badgeText = "KONIJNENHOL",
        promptGuidance = "verken verrassende, eigenzinnige en minder bekende weetjes uit deze bijzondere Wikipedia-artikelen"
    )
}

enum class TriviaDifficulty(
    val label: String,
    val subtitle: String,
    val basePoints: Int,
    val promptGuidance: String
) {
    EXPLORER(
        label = "Verkenner",
        subtitle = "Toegankelijk & leuk",
        basePoints = 100,
        promptGuidance = "heldere, bekende superlatieven, records en direct herkenbare unieke kenmerken uit het artikel"
    ),
    SCHOLAR(
        label = "Kenner",
        subtitle = "Pittige uitdaging",
        basePoints = 150,
        promptGuidance = "scherpe vragen over opvallende records, primeurs ('als eerste', 'als enige') en specifieke onderscheidende kenmerken uit het fragment"
    ),
    ARCHIVIST(
        label = "Meester",
        subtitle = "Diepe quizkennis",
        basePoints = 200,
        promptGuidance = "uitdagende vragen over subtiele unieke eigenschappen, bijzondere uitzonderingen en scherpe records uit het fragment met zeer geloofwaardige afleiders"
    );

    companion object {
        fun fromRaw(raw: String?): TriviaDifficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SCHOLAR
    }
}

enum class QuizMode(val label: String) {
    RANDOM("Willekeurige expeditie"),
    CATEGORY("Thema-quiz"),
    TOPIC("Eigen onderwerp"),
    DAILY("Dagelijkse Wikipedia"),
    DATABASE("Eigen vragenbank");

    companion object {
        fun fromRaw(raw: String?): QuizMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RANDOM
    }
}

data class WikiSubTheme(
    val id: String,
    val title: String,
    val searchSeeds: List<String>,
    val wikiPage: String? = null
)

data class WikiCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val searchSeeds: List<String>,
    val vitalSubpage: String,
    val subThemes: List<WikiSubTheme> = emptyList()
)

val WIKI_CATEGORIES = listOf(
    WikiCategory(
        id = "myth",
        title = "Mythologie",
        subtitle = "Goden, helden & oude verhalen",
        searchSeeds = listOf("Griekse mythologie", "Egyptische mythologie", "Noordse mythologie", "Romeinse mythologie"),
        vitalSubpage = "Portaal:Religie",
        subThemes = listOf(
            WikiSubTheme(
                id = "myth_greek",
                title = "Griekse mythologie",
                searchSeeds = listOf("Griekse mythologie god", "Olympische goden", "Trojaanse Oorlog Odyssee"),
                wikiPage = "Griekse_mythologie"
            ),
            WikiSubTheme(
                id = "myth_egypt",
                title = "Egyptische mythologie",
                searchSeeds = listOf("Egyptische mythologie god", "Osiris Isis Anubis Ra", "Oude Egypte tempel goden"),
                wikiPage = "Egyptische_mythologie"
            ),
            WikiSubTheme(
                id = "myth_norse",
                title = "Noorse mythologie",
                searchSeeds = listOf("Noordse mythologie", "Odin Thor Loki Asgard", "Edda Ragnarok"),
                wikiPage = "Noordse_mythologie"
            ),
            WikiSubTheme(
                id = "myth_roman",
                title = "Romeinse mythologie",
                searchSeeds = listOf("Romeinse mythologie", "Jupiter Mars Venus Aeneas", "Romulus en Remus"),
                wikiPage = "Romeinse_mythologie"
            ),
            WikiSubTheme(
                id = "myth_world",
                title = "Keltisch & Wereld",
                searchSeeds = listOf("Keltische mythologie", "Koning Arthur legende", "Japanse mythologie", "Hindoeïstische mythologie"),
                wikiPage = "Mythologie"
            )
        )
    ),
    WikiCategory(
        id = "space",
        title = "Ruimte & Astronomie",
        subtitle = "Planeten, ruimtevaart & kosmos",
        searchSeeds = listOf("zonnestelsel planeet", "ruimtevaart missie NASA ESA", "sterrenstelsel zwart gat"),
        vitalSubpage = "Portaal:Astronomie",
        subThemes = listOf(
            WikiSubTheme(
                id = "space_solar",
                title = "Zonnestelsel",
                searchSeeds = listOf("planeet zonnestelsel", "Mars Jupiter Saturnus maan", "komeet asteroïde zon"),
                wikiPage = "Zonnestelsel"
            ),
            WikiSubTheme(
                id = "space_missions",
                title = "Ruimtevaart",
                searchSeeds = listOf("Apollo maanlanding", "ruimtesonde Voyager ISS", "astronaut raket ESA NASA"),
                wikiPage = "Ruimtevaart"
            ),
            WikiSubTheme(
                id = "space_stars",
                title = "Sterren & Melkwegen",
                searchSeeds = listOf("sterrenbeeld supernova", "Melkweg Andromedanevel", "nevel pulsar rode reus"),
                wikiPage = "Sterrenkunde"
            ),
            WikiSubTheme(
                id = "space_cosmo",
                title = "Kosmologie",
                searchSeeds = listOf("zwart gat oerknal", "donkere materie heelal", "ruimtetelescoop James Webb Hubble"),
                wikiPage = "Kosmologie"
            )
        )
    ),
    WikiCategory(
        id = "science",
        title = "Wetenschap",
        subtitle = "Natuurkunde, chemie, biologie & tech",
        searchSeeds = listOf("natuurkunde wetenschapper", "scheikunde element", "biologie genetica", "uitvinding technologie"),
        vitalSubpage = "Portaal:Wetenschap_&_Technologie",
        subThemes = listOf(
            WikiSubTheme(
                id = "sci_physics",
                title = "Natuurkunde",
                searchSeeds = listOf("natuurkunde relativiteit zwaartekracht", "kwantummechanica elektriciteit", "Nobelprijs natuurkunde"),
                wikiPage = "Natuurkunde"
            ),
            WikiSubTheme(
                id = "sci_chemistry",
                title = "Scheikunde",
                searchSeeds = listOf("periodiek systeem chemisch element", "molecuul atoom scheikunde", "Nobelprijs scheikunde"),
                wikiPage = "Scheikunde"
            ),
            WikiSubTheme(
                id = "sci_biology",
                title = "Biologie & Evolutie",
                searchSeeds = listOf("evolutietheorie DNA genetica", "celbiologie fotosynthese", "microbiologie virus bacterie"),
                wikiPage = "Biologie"
            ),
            WikiSubTheme(
                id = "sci_tech",
                title = "Uitvindingen & Tech",
                searchSeeds = listOf("beroemde uitvinding geschiedenis", "computer internet microprocessor", "stoommachine elektriciteit"),
                wikiPage = "Technologie"
            ),
            WikiSubTheme(
                id = "sci_medicine",
                title = "Geneeskunde",
                searchSeeds = listOf("vaccin penicilline geneeskunde", "menselijk lichaam anatomie hart", "Nobelprijs geneeskunde"),
                wikiPage = "Geneeskunde"
            )
        )
    ),
    WikiCategory(
        id = "history",
        title = "Geschiedenis",
        subtitle = "Tijdperken, rijken & keerpunten",
        searchSeeds = listOf("oudheid rijk", "middeleeuwen geschiedenis", "gouden eeuw", "wereldoorlog"),
        vitalSubpage = "Portaal:Geschiedenis",
        subThemes = listOf(
            WikiSubTheme(
                id = "hist_ancient",
                title = "Oudheid",
                searchSeeds = listOf("Romeinse Rijk", "Oude Griekenland Athene Sparta", "Oude Egypte farao Mesopotamië"),
                wikiPage = "Oudheid"
            ),
            WikiSubTheme(
                id = "hist_medieval",
                title = "Middeleeuwen",
                searchSeeds = listOf("Middeleeuwen ridder kruistocht", "Karel de Grote feodalisme", "Hanze pest middeleeuwen"),
                wikiPage = "Middeleeuwen"
            ),
            WikiSubTheme(
                id = "hist_lowcountries",
                title = "Lage Landen & Gouden Eeuw",
                searchSeeds = listOf("Gouden Eeuw VOC Nederland", "Tachtigjarige Oorlog Willem van Oranje", "geschiedenis van België Nederland"),
                wikiPage = "Gouden_Eeuw_(Nederland)"
            ),
            WikiSubTheme(
                id = "hist_wars",
                title = "Wereldoorlogen",
                searchSeeds = listOf("Tweede Wereldoorlog", "Eerste Wereldoorlog", "Koude Oorlog Berlijnse Muur"),
                wikiPage = "Tweede_Wereldoorlog"
            ),
            WikiSubTheme(
                id = "hist_modern",
                title = "Moderne tijd",
                searchSeeds = listOf("Franse Revolutie Napoleon", "Industriële revolutie", "Europese Unie geschiedenis"),
                wikiPage = "Moderne_tijd"
            )
        )
    ),
    WikiCategory(
        id = "arts",
        title = "Kunst & Cultuur",
        subtitle = "Schilderkunst, boeken, film & bouw",
        searchSeeds = listOf("beroemd schilderij kunstenaar", "klassieke roman literatuur", "architectuur monument", "filmgeschiedenis"),
        vitalSubpage = "Portaal:Kunst_&_Cultuur",
        subThemes = listOf(
            WikiSubTheme(
                id = "arts_painting",
                title = "Schilderkunst",
                searchSeeds = listOf("schilderij Van Gogh Rembrandt Vermeer", "impressionisme renaissance schilder", "Picasso Da Vinci museum"),
                wikiPage = "Schilderkunst"
            ),
            WikiSubTheme(
                id = "arts_literature",
                title = "Literatuur",
                searchSeeds = listOf("wereldliteratuur roman schrijver", "Nederlandse literatuur", "Shakespeare Nobelprijs literatuur"),
                wikiPage = "Literatuur"
            ),
            WikiSubTheme(
                id = "arts_architecture",
                title = "Architectuur",
                searchSeeds = listOf("beroemd gebouw kathedraal monument", "gotiek barok art nouveau architectuur", "werelderfgoed bouwwerk"),
                wikiPage = "Architectuur"
            ),
            WikiSubTheme(
                id = "arts_film",
                title = "Film & Theater",
                searchSeeds = listOf("Oscar beste film regisseur", "filmklassieker cinema", "theater toneelstuk musical"),
                wikiPage = "Filmgeschiedenis"
            )
        )
    ),
    WikiCategory(
        id = "nature",
        title = "Aarde & Natuur",
        subtitle = "Dieren, oceanen, vulkanen & klimaat",
        searchSeeds = listOf("zoogdier vogel natuur", "oceaan rivier gebergte", "vulkaan aardbeving klimaat"),
        vitalSubpage = "Portaal:Biologie",
        subThemes = listOf(
            WikiSubTheme(
                id = "nat_animals",
                title = "Dierenrijk",
                searchSeeds = listOf("zoogdier roofdier savanne", "walvis haai dolfijn", "vogel reptiel insect"),
                wikiPage = "Dieren"
            ),
            WikiSubTheme(
                id = "nat_oceans",
                title = "Oceanen & Rivieren",
                searchSeeds = listOf("Grote Oceaan Atlantische Oceaan", "Amazone Nijl Rijn rivier", "koraalrif diepzee eiland"),
                wikiPage = "Oceaan"
            ),
            WikiSubTheme(
                id = "nat_geology",
                title = "Vulkanen & Klimaat",
                searchSeeds = listOf("vulkaan Vesuvius Etna aardbeving", "gletsjer tropisch regenwoud", "klimaat atmosfeer weer"),
                wikiPage = "Vulkanisme"
            ),
            WikiSubTheme(
                id = "nat_dinos",
                title = "Prehistorie & Dinosauriërs",
                searchSeeds = listOf("dinosauriër Tyrannosaurus fossiel", "ijstijd mammoet prehistorie", "uitsterven Krijt Jura"),
                wikiPage = "Dinosauriërs"
            )
        )
    ),
    WikiCategory(
        id = "music",
        title = "Muziek",
        subtitle = "Pop, rock, klassiek & instrumenten",
        searchSeeds = listOf("muziekgenre band artiest", "klassieke componist symfonie", "muziekinstrument orkest"),
        vitalSubpage = "Portaal:Muziek",
        subThemes = listOf(
            WikiSubTheme(
                id = "mus_poprock",
                title = "Pop & Rock",
                searchSeeds = listOf("rockband Beatles Queen Rolling Stones", "popmuziek album hitlijst", "jazz blues hiphop muziek"),
                wikiPage = "Popmuziek"
            ),
            WikiSubTheme(
                id = "mus_classical",
                title = "Klassieke muziek",
                searchSeeds = listOf("Mozart Beethoven Bach componist", "opera symfonie vioolconcert", "barok romantiek muziek"),
                wikiPage = "Klassieke_muziek"
            ),
            WikiSubTheme(
                id = "mus_instruments",
                title = "Instrumenten",
                searchSeeds = listOf("muziekinstrument piano viool gitaar", "blaasinstrument slagwerk orkest", "orgel cello saxofoon"),
                wikiPage = "Muziekinstrument"
            ),
            WikiSubTheme(
                id = "mus_dutch",
                title = "Nederlands & Belgisch",
                searchSeeds = listOf("Nederlandse band zanger popmuziek", "Belgische muziek artiest", "Eurovisiesongfestival Nederland België"),
                wikiPage = "Nederpop"
            )
        )
    ),
    WikiCategory(
        id = "sport",
        title = "Sport",
        subtitle = "Voetbal, wielrennen & Olympisch",
        searchSeeds = listOf("Olympische Spelen sport", "wereldkampioenschap voetbal", "Tour de France wielrennen"),
        vitalSubpage = "Portaal:Sport",
        subThemes = listOf(
            WikiSubTheme(
                id = "sport_football",
                title = "Voetbal",
                searchSeeds = listOf("wereldkampioenschap voetbal EK", "Champions League voetbalclub", "voetballer Eredivisie Rode Duivels"),
                wikiPage = "Voetbal"
            ),
            WikiSubTheme(
                id = "sport_cycling",
                title = "Wielrennen",
                searchSeeds = listOf("Ronde van Frankrijk wielrennen", "Ronde van Vlaanderen Parijs-Roubaix", "wielrenner Giro Vuelta"),
                wikiPage = "Wielersport"
            ),
            WikiSubTheme(
                id = "sport_olympics",
                title = "Olympische Spelen",
                searchSeeds = listOf("Olympische Zomerspelen", "Olympische Winterspelen schaatsen", "atletiek zwemmen turnen olympisch"),
                wikiPage = "Olympische_Spelen"
            ),
            WikiSubTheme(
                id = "sport_other",
                title = "Tennis & Autosport",
                searchSeeds = listOf("Formule 1 wereldkampioen circuit", "Wimbledon Roland Garros tennis", "schaatsen volleybal basketbal"),
                wikiPage = "Formule_1"
            )
        )
    )
)

data class WikiArticle(
    val title: String,
    val description: String,
    val extract: String,
    val wikiUrl: String,
    val thumbnailUrl: String?,
    val weeklyViews: Long? = null
)

data class TriviaQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val funFact: String,
    val article: WikiArticle,
    val media: QuestionMedia? = null,
    val acceptedAnswers: List<String> = emptyList(),
    val customQuestionId: String? = null,
    val curated: Boolean? = null,
    val verified: Boolean? = null,
    val difficultyLabel: String? = null
) {
    val primaryAnswer: String
        get() = options.getOrElse(correctIndex) { acceptedAnswers.firstOrNull().orEmpty() }

    val allAcceptedAnswers: List<String>
        get() = (listOf(primaryAnswer) + acceptedAnswers).filter { it.isNotBlank() }.distinct()
}

data class AnsweredQuestion(
    val question: TriviaQuestion,
    val selectedIndex: Int,
    val pointsAwarded: Int,
    val speedBonus: Int,
    val streakAfter: Int,
    val typedAnswer: String? = null,
    val isCorrectOverride: Boolean? = null
) {
    val answeredCorrectly: Boolean
        get() = isCorrectOverride ?: (selectedIndex == question.correctIndex)
}

@Keep
@IgnoreExtraProperties
data class UserStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val totalGames: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalQuestions: Long = 0L,
    val highScore: Long = 0L,
    val bestStreak: Long = 0L,
    val totalScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalQuestions > 0L) ((totalCorrect * 100L) / totalQuestions).toInt() else 0

    val scholarRank: String
        get() = when {
            totalScore >= 10000L -> "Grootmeester"
            totalScore >= 5000L -> "Hoofdarchivaris"
            totalScore >= 2000L -> "Encyclopedist"
            totalScore >= 750L -> "Kennisjager"
            totalGames >= 1L -> "Nieuwsgierige Kenner"
            else -> "Beginnend Verkenner"
        }
}

@Keep
@IgnoreExtraProperties
data class QuizSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicTitle: String = "",
    val mode: String = QuizMode.RANDOM.name,
    val difficulty: String = TriviaDifficulty.SCHOLAR.name,
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 0L,
    val maxStreak: Long = 0L,
    val articleTitles: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkedFact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val articleTitle: String = "",
    val question: String = "",
    val answer: String = "",
    val explanation: String = "",
    val wikiUrl: String = "",
    val thumbnailUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val question: String = "",
    val correctAnswer: String = "",
    val alternativeAnswers: List<String> = emptyList(),
    val theme: String = "",
    val subTheme: String = "",
    val curated: Boolean = false,
    val verified: Boolean = false,
    val difficulty: String = "",
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedDifficulty(): TriviaDifficulty? {
        val clean = difficulty.trim().lowercase()
        if (clean.isEmpty()) return null
        return when (clean) {
            "explorer", "verkenner", "makkelijk", "eenvoudig", "easy", "licht", "1" -> TriviaDifficulty.EXPLORER
            "scholar", "kenner", "gemiddeld", "normaal", "medium", "middel", "2" -> TriviaDifficulty.SCHOLAR
            "archivist", "meester", "moeilijk", "zwaar", "hard", "expert", "3" -> TriviaDifficulty.ARCHIVIST
            else -> null
        }
    }

    val difficultyDisplayLabel: String
        get() = resolvedDifficulty()?.label ?: difficulty.trim()
}
