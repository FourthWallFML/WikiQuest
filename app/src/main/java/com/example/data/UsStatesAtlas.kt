package com.example.data

import com.example.model.ArticlePopularity
import com.example.model.GeoCountry
import com.example.model.GeoRegionOption

/**
 * Complete Dutch dataset of all 50 individual US states with capitals, FlagCDN state flags (`us-xx`),
 * geographic coordinates, Dutch Wikipedia titles, and concise facts.
 */
object UsStatesAtlas {

    private fun usState(
        name: String,
        capital: String,
        code: String,
        lat: Double,
        lon: Double,
        popularity: ArticlePopularity,
        fact: String,
        aliases: List<String> = emptyList(),
        wikiStateTitle: String = name,
        wikiCapitalTitle: String = capital
    ): GeoCountry = GeoCountry(
        name = name,
        capital = capital,
        iso2 = "us-${code.lowercase()}",
        region = GeoRegionOption.US_STATES.regionDisplayName,
        latitude = lat,
        longitude = lon,
        popularity = popularity,
        fact = fact,
        countryAliases = aliases,
        wikiCountryTitle = wikiStateTitle,
        wikiCapitalTitle = wikiCapitalTitle,
        geoRegion = GeoRegionOption.US_STATES,
        isUsState = true
    )

    val states: List<GeoCountry> = listOf(
        // === COMMON (Meest bekende Amerikaanse staten) ===
        usState(
            name = "Californië", capital = "Sacramento", code = "ca",
            lat = 36.8, lon = -119.4, popularity = ArticlePopularity.COMMON,
            fact = "Californië is de meest bevolkte staat van de VS, beroemd om Silicon Valley, Hollywood en Yosemite.",
            aliases = listOf("Californie", "California")
        ),
        usState(
            name = "Texas", capital = "Austin", code = "tx",
            lat = 31.5, lon = -99.3, popularity = ArticlePopularity.COMMON,
            fact = "Texas is de op één na grootste staat van de VS en draagt de bijnaam The Lone Star State."
        ),
        usState(
            name = "New York", capital = "Albany", code = "ny",
            lat = 42.9, lon = -75.5, popularity = ArticlePopularity.COMMON,
            fact = "Hoewel New York City de grootste stad van de VS is, ligt de staatshoofdstad Albany noordelijker aan de Hudson.",
            wikiStateTitle = "New York (staat)",
            wikiCapitalTitle = "Albany (New York)"
        ),
        usState(
            name = "Florida", capital = "Tallahassee", code = "fl",
            lat = 27.8, lon = -81.7, popularity = ArticlePopularity.COMMON,
            fact = "Florida vormt een schiereiland tussen de Atlantische Oceaan en de Golf van Mexico en herbergt de Everglades."
        ),
        usState(
            name = "Alaska", capital = "Juneau", code = "ak",
            lat = 64.2, lon = -152.5, popularity = ArticlePopularity.COMMON,
            fact = "Alaska is veruit de grootste Amerikaanse staat en werd in 1867 door de VS gekocht van Rusland."
        ),
        usState(
            name = "Hawaï", capital = "Honolulu", code = "hi",
            lat = 20.8, lon = -156.3, popularity = ArticlePopularity.COMMON,
            fact = "Hawaï is de enige Amerikaanse staat die volledig uit eilanden in de Stille Oceaan bestaat en trad in 1959 toe.",
            aliases = listOf("Hawai", "Hawaii")
        ),
        usState(
            name = "Illinois", capital = "Springfield", code = "il",
            lat = 40.0, lon = -89.2, popularity = ArticlePopularity.COMMON,
            fact = "Illinois staat bekend als The Land of Lincoln; Springfield was de woonplaats van Abraham Lincoln.",
            wikiCapitalTitle = "Springfield (Illinois)"
        ),
        usState(
            name = "Pennsylvania", capital = "Harrisburg", code = "pa",
            lat = 40.9, lon = -77.8, popularity = ArticlePopularity.COMMON,
            fact = "In Philadelphia, Pennsylvania, werden in 1776 de Amerikaanse Onafhankelijkheidsverklaring en in 1787 de Grondwet getekend.",
            aliases = listOf("Pennsylvanië")
        ),
        usState(
            name = "Ohio", capital = "Columbus", code = "oh",
            lat = 40.4, lon = -82.8, popularity = ArticlePopularity.COMMON,
            fact = "Ohio wordt de geboorteplaats van de luchtvaart genoemd en bracht zeven Amerikaanse presidenten voort.",
            wikiCapitalTitle = "Columbus (Ohio)"
        ),
        usState(
            name = "Georgia", capital = "Atlanta", code = "ga",
            lat = 32.7, lon = -83.4, popularity = ArticlePopularity.COMMON,
            fact = "Georgia draagt de bijnaam The Peach State en hoofdstad Atlanta was gastheer van de Olympische Spelen van 1996.",
            wikiStateTitle = "Georgia (staat)"
        ),
        usState(
            name = "Michigan", capital = "Lansing", code = "mi",
            lat = 44.3, lon = -85.6, popularity = ArticlePopularity.COMMON,
            fact = "Michigan bestaat uit twee schiereilanden en grenst aan vier van de vijf Grote Meren."
        ),
        usState(
            name = "Massachusetts", capital = "Boston", code = "ma",
            lat = 42.3, lon = -71.8, popularity = ArticlePopularity.COMMON,
            fact = "Massachusetts speelde een hoofdrol in de Amerikaanse Revolutie en herbergt topuniversiteiten zoals Harvard en MIT."
        ),
        usState(
            name = "Washington", capital = "Olympia", code = "wa",
            lat = 47.4, lon = -120.5, popularity = ArticlePopularity.COMMON,
            fact = "De staat Washington ligt in het noordwesten aan de Stille Oceaan en is vernoemd naar George Washington.",
            wikiStateTitle = "Washington (staat)",
            wikiCapitalTitle = "Olympia (Washington)"
        ),
        usState(
            name = "Arizona", capital = "Phoenix", code = "az",
            lat = 34.3, lon = -111.7, popularity = ArticlePopularity.COMMON,
            fact = "Arizona staat wereldwijd bekend om de Grand Canyon en de zonovergoten Sonorawoestijn."
        ),
        usState(
            name = "Colorado", capital = "Denver", code = "co",
            lat = 39.0, lon = -105.5, popularity = ArticlePopularity.COMMON,
            fact = "Colorado ligt hoog in de Rocky Mountains; hoofdstad Denver wordt vanwege de hoogte The Mile High City genoemd."
        ),
        usState(
            name = "Nevada", capital = "Carson City", code = "nv",
            lat = 39.3, lon = -116.6, popularity = ArticlePopularity.COMMON,
            fact = "Nevada is de droogste staat van de VS, beroemd om woestijnstad Las Vegas en de Hooverdam."
        ),
        usState(
            name = "Virginia", capital = "Richmond", code = "va",
            lat = 37.5, lon = -78.8, popularity = ArticlePopularity.COMMON,
            fact = "Virginia herbergde met Jamestown (1607) de eerste permanente Engelse nederzetting in Noord-Amerika.",
            wikiCapitalTitle = "Richmond (Virginia)"
        ),
        usState(
            name = "New Jersey", capital = "Trenton", code = "nj",
            lat = 40.1, lon = -74.7, popularity = ArticlePopularity.COMMON,
            fact = "New Jersey is de dichtstbevolkte staat van de VS en ligt direct aan de overzijde van de Hudson bij New York City."
        ),
        usState(
            name = "Louisiana", capital = "Baton Rouge", code = "la",
            lat = 31.0, lon = -92.0, popularity = ArticlePopularity.COMMON,
            fact = "Louisiana combineert Franse, Spaanse en Creoolse invloeden in de Mississippidelta en is de bakermat van de jazz."
        ),
        usState(
            name = "Tennessee", capital = "Nashville", code = "tn",
            lat = 35.8, lon = -86.3, popularity = ArticlePopularity.COMMON,
            fact = "Tennessee staat bekend om de Great Smoky Mountains en muzieksteden Nashville en Memphis."
        ),

        // === WELL_KNOWN (Goed bekende staten) ===
        usState(
            name = "North Carolina", capital = "Raleigh", code = "nc",
            lat = 35.5, lon = -79.4, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Bij Kitty Hawk in North Carolina maakten de gebroeders Wright in 1903 de eerste gemotoriseerde vlucht.",
            aliases = listOf("Noord-Carolina", "Noord Carolina")
        ),
        usState(
            name = "South Carolina", capital = "Columbia", code = "sc",
            lat = 33.9, lon = -80.9, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "South Carolina was een van de oorspronkelijke dertien koloniën en telt subtropische kusteilanden.",
            aliases = listOf("Zuid-Carolina", "Zuid Carolina"),
            wikiCapitalTitle = "Columbia (South Carolina)"
        ),
        usState(
            name = "Oregon", capital = "Salem", code = "or",
            lat = 44.0, lon = -120.5, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Oregon ligt tussen Californië en Washington en staat bekend om Crater Lake en dichte naaldwouden.",
            wikiCapitalTitle = "Salem (Oregon)"
        ),
        usState(
            name = "Utah", capital = "Salt Lake City", code = "ut",
            lat = 39.3, lon = -111.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Utah telt vijf beroemde nationale parken zoals Zion en Bryce Canyon en het Grote Zoutmeer."
        ),
        usState(
            name = "Minnesota", capital = "Saint Paul", code = "mn",
            lat = 46.3, lon = -94.3, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Minnesota draagt de bijnaam Land of 10,000 Lakes; Saint Paul en Minneapolis vormen samen de Twin Cities.",
            aliases = listOf("St. Paul"),
            wikiCapitalTitle = "Saint Paul (Minnesota)"
        ),
        usState(
            name = "Wisconsin", capital = "Madison", code = "wi",
            lat = 44.6, lon = -89.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Wisconsin ligt aan het Bovenmeer en het Michiganmeer en staat bekend als America's Dairyland.",
            wikiCapitalTitle = "Madison (Wisconsin)"
        ),
        usState(
            name = "Maryland", capital = "Annapolis", code = "md",
            lat = 39.0, lon = -76.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Maryland omsluit een groot deel van de Chesapeake Bay en huisvest de Amerikaanse marineacademie in Annapolis."
        ),
        usState(
            name = "Indiana", capital = "Indianapolis", code = "in",
            lat = 39.9, lon = -86.3, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Hoofdstad Indianapolis is wereldberoemd om de jaarlijkse autorace Indianapolis 500."
        ),
        usState(
            name = "Missouri", capital = "Jefferson City", code = "mo",
            lat = 38.4, lon = -92.5, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Missouri grenst aan acht andere staten en staat bekend om de Gateway Arch in St. Louis."
        ),
        usState(
            name = "Kentucky", capital = "Frankfort", code = "ky",
            lat = 37.5, lon = -85.3, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Kentucky is beroemd om de Kentucky Derby, bluegrassmuziek en het uitgestrekte Mammoth Cave-grottenstelsel.",
            wikiCapitalTitle = "Frankfort (Kentucky)"
        ),
        usState(
            name = "Alabama", capital = "Montgomery", code = "al",
            lat = 32.8, lon = -86.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Montgomery in Alabama speelde een sleutelrol in de Amerikaanse burgerrechtenbeweging.",
            wikiCapitalTitle = "Montgomery (Alabama)"
        ),
        usState(
            name = "Mississippi", capital = "Jackson", code = "ms",
            lat = 32.7, lon = -89.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Mississippi ontleent zijn naam aan de machtige rivier langs de westgrens en geldt als de wieg van de blues.",
            wikiStateTitle = "Mississippi (staat)",
            wikiCapitalTitle = "Jackson (Mississippi)"
        ),
        usState(
            name = "New Mexico", capital = "Santa Fe", code = "nm",
            lat = 34.4, lon = -106.1, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Santa Fe (op 2.134 meter hoogte) is de hoogstgelegen en oudste staatshoofdstad van de Verenigde Staten.",
            aliases = listOf("Nieuw-Mexico"),
            wikiCapitalTitle = "Santa Fe (New Mexico)"
        ),
        usState(
            name = "Oklahoma", capital = "Oklahoma City", code = "ok",
            lat = 35.6, lon = -97.5, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Oklahoma ligt op de Great Plains en herbergt de hoofdzetels van tientallen inheemse naties."
        ),
        usState(
            name = "Connecticut", capital = "Hartford", code = "ct",
            lat = 41.6, lon = -72.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Connecticut ligt in New England en is de thuisbasis van Yale University in New Haven."
        ),
        usState(
            name = "Maine", capital = "Augusta", code = "me",
            lat = 45.3, lon = -69.2, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Maine is de meest noordoostelijke staat van de VS en grenst als enige staat aan slechts één andere Amerikaanse staat.",
            wikiStateTitle = "Maine (staat)",
            wikiCapitalTitle = "Augusta (Maine)"
        ),

        // === DEEP_DIVE (Minder vaak geteste Amerikaanse staten) ===
        usState(
            name = "Kansas", capital = "Topeka", code = "ks",
            lat = 38.5, lon = -98.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Kansas ligt precies in het geografische hart van de aaneengesloten Verenigde Staten en draagt de bijnaam The Sunflower State."
        ),
        usState(
            name = "Iowa", capital = "Des Moines", code = "ia",
            lat = 42.0, lon = -93.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Iowa wordt begrensd door de rivieren de Mississippi in het oosten en de Missouri in het westen."
        ),
        usState(
            name = "Arkansas", capital = "Little Rock", code = "ar",
            lat = 34.9, lon = -92.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Arkansas staat bekend als The Natural State dankzij het Ozarkgebergte, warmwaterbronnen en bossen."
        ),
        usState(
            name = "Nebraska", capital = "Lincoln", code = "ne",
            lat = 41.5, lon = -99.8, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Nebraska is de enige Amerikaanse staat met een eenkamerparlement.",
            wikiCapitalTitle = "Lincoln (Nebraska)"
        ),
        usState(
            name = "Montana", capital = "Helena", code = "mt",
            lat = 46.9, lon = -110.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Montana wordt Big Sky Country genoemd en deelt Glacier National Park met buurland Canada.",
            wikiCapitalTitle = "Helena (Montana)"
        ),
        usState(
            name = "Idaho", capital = "Boise", code = "id",
            lat = 44.4, lon = -114.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Idaho is de grootste aardappelproducent van de VS en herbergt de diepe Hells Canyon."
        ),
        usState(
            name = "Wyoming", capital = "Cheyenne", code = "wy",
            lat = 43.0, lon = -107.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Wyoming is de dunstbevolkte staat van de VS, verleende vrouwen als eerste kiesrecht en omvat het grootste deel van Yellowstone."
        ),
        usState(
            name = "North Dakota", capital = "Bismarck", code = "nd",
            lat = 47.4, lon = -100.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "North Dakota ligt op de noordelijke prairies; hoofdstad Bismarck werd vernoemd naar de Duitse rijkskanselier Otto von Bismarck.",
            aliases = listOf("Noord-Dakota", "Noord Dakota")
        ),
        usState(
            name = "South Dakota", capital = "Pierre", code = "sd",
            lat = 44.4, lon = -100.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "In de Black Hills van South Dakota zijn vier presidenten uitgehouwen in Mount Rushmore.",
            aliases = listOf("Zuid-Dakota", "Zuid Dakota"),
            wikiCapitalTitle = "Pierre (South Dakota)"
        ),
        usState(
            name = "West Virginia", capital = "Charleston", code = "wv",
            lat = 38.6, lon = -80.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "West Virginia scheidde zich in 1863 tijdens de Amerikaanse Burgeroorlog af van Virginia en ligt geheel in de Appalachen.",
            wikiCapitalTitle = "Charleston (West Virginia)"
        ),
        usState(
            name = "Delaware", capital = "Dover", code = "de",
            lat = 39.0, lon = -75.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Delaware was op 7 december 1787 de allereerste staat die de Amerikaanse Grondwet ratificeerde (The First State).",
            wikiCapitalTitle = "Dover (Delaware)"
        ),
        usState(
            name = "Rhode Island", capital = "Providence", code = "ri",
            lat = 41.7, lon = -71.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Rhode Island is qua oppervlakte de kleinste staat van de VS, maar telt meer dan 600 kilometer kustlijn."
        ),
        usState(
            name = "New Hampshire", capital = "Concord", code = "nh",
            lat = 43.7, lon = -71.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "New Hampshire in New England draagt het staatsmotto Live Free or Die en telt de ruige White Mountains.",
            wikiCapitalTitle = "Concord (New Hampshire)"
        ),
        usState(
            name = "Vermont", capital = "Montpelier", code = "vt",
            lat = 44.0, lon = -72.7, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Montpelier is met zo'n 8.000 inwoners de kleinste staatshoofdstad van de VS; Vermont staat bekend om ahornsiroop.",
            wikiCapitalTitle = "Montpelier (Vermont)"
        )
    )
}
