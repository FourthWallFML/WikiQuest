package com.example.data

import com.example.model.ArticlePopularity
import com.example.model.GeoCountry
import com.example.model.GeoRegionOption
import com.example.model.GeographyRegionSelection

object GeographyAtlas {
    val countries: List<GeoCountry> = listOf(
        // === COMMON (Bekende landen wereldwijd) ===
        GeoCountry(
            name = "Frankrijk", capital = "Parijs", iso2 = "fr", region = "Europa",
            latitude = 46.6, longitude = 2.2, popularity = ArticlePopularity.COMMON,
            fact = "Frankrijk is het grootste land van de Europese Unie qua oppervlakte en beslaat inclusief overzeese gebieden 12 tijdzones.",
            countryAliases = listOf("France"),
            capitalAliases = listOf("Paris")
        ),
        GeoCountry(
            name = "Japan", capital = "Tokio", iso2 = "jp", region = "Azië",
            latitude = 36.2, longitude = 138.3, popularity = ArticlePopularity.COMMON,
            fact = "Japan is een eilandengroep van meer dan 14.000 eilanden, met Tokio als de dichtstbevolkte metropoolregio ter wereld.",
            capitalAliases = listOf("Tokyo")
        ),
        GeoCountry(
            name = "Verenigde Staten", capital = "Washington D.C.", iso2 = "us", region = "Noord-Amerika",
            latitude = 39.8, longitude = -98.6, popularity = ArticlePopularity.COMMON,
            fact = "Washington D.C. werd in 1790 langs de rivier de Potomac gesticht als speciaal aangelegde federale hoofdstad buiten elke Amerikaanse staat.",
            countryAliases = listOf("VS", "USA", "Verenigde Staten van Amerika", "Amerika", "United States"),
            capitalAliases = listOf("Washington", "Washington DC", "DC"),
            wikiCountryTitle = "Verenigde Staten",
            wikiCapitalTitle = "Washington D.C."
        ),
        GeoCountry(
            name = "Verenigd Koninkrijk", capital = "Londen", iso2 = "gb", region = "Europa",
            latitude = 54.4, longitude = -2.4, popularity = ArticlePopularity.COMMON,
            fact = "Het Verenigd Koninkrijk bestaat uit Engeland, Schotland, Wales en Noord-Ierland, met Londen aan de rivier de Theems.",
            countryAliases = listOf("VK", "UK", "Groot-Brittannië", "Groot Brittannie", "Engeland", "United Kingdom"),
            capitalAliases = listOf("London")
        ),
        GeoCountry(
            name = "Italië", capital = "Rome", iso2 = "it", region = "Europa",
            latitude = 42.8, longitude = 12.6, popularity = ArticlePopularity.COMMON,
            fact = "Het laarsvormige schiereiland Italië omsluit twee onafhankelijke dwergstaten: Vaticaanstad midden in Rome en San Marino.",
            countryAliases = listOf("Italie", "Italy"),
            capitalAliases = listOf("Roma")
        ),
        GeoCountry(
            name = "Duitsland", capital = "Berlijn", iso2 = "de", region = "Europa",
            latitude = 51.2, longitude = 10.4, popularity = ArticlePopularity.COMMON,
            fact = "Duitsland grenst aan negen Europese buurlanden en herenigde zijn hoofdstad Berlijn in 1990.",
            countryAliases = listOf("Deutschland", "Germany"),
            capitalAliases = listOf("Berlin")
        ),
        GeoCountry(
            name = "Spanje", capital = "Madrid", iso2 = "es", region = "Europa",
            latitude = 40.4, longitude = -3.7, popularity = ArticlePopularity.COMMON,
            fact = "Madrid ligt op de Spaanse Hoogvlakte op ongeveer 650 meter hoogte en is daarmee de hoogstgelegen grote hoofdstad van Europa.",
            countryAliases = listOf("Spain")
        ),
        GeoCountry(
            name = "Brazilië", capital = "Brasilia", iso2 = "br", region = "Zuid-Amerika",
            latitude = -14.2, longitude = -51.9, popularity = ArticlePopularity.COMMON,
            fact = "Brasilia verving in 1960 Rio de Janeiro als hoofdstad van Brazilië en werd ontworpen in de vorm van een vliegtuig.",
            countryAliases = listOf("Brazilie", "Brazil"),
            capitalAliases = listOf("Brasília")
        ),
        GeoCountry(
            name = "Canada", capital = "Ottawa", iso2 = "ca", region = "Noord-Amerika",
            latitude = 56.1, longitude = -106.3, popularity = ArticlePopularity.COMMON,
            fact = "Canada heeft de langste kustlijn ter wereld en hoofdstad Ottawa ligt aan het Rideaukanaal op de grens van Ontario en Quebec."
        ),
        GeoCountry(
            name = "Australië", capital = "Canberra", iso2 = "au", region = "Oceanië",
            latitude = -25.3, longitude = 133.8, popularity = ArticlePopularity.COMMON,
            fact = "Canberra werd in 1908 gekozen als geplande compromishoofdstad in het binnenland tussen rivalen Sydney en Melbourne.",
            countryAliases = listOf("Australie", "Australia")
        ),
        GeoCountry(
            name = "China", capital = "Peking", iso2 = "cn", region = "Azië",
            latitude = 35.9, longitude = 104.2, popularity = ArticlePopularity.COMMON,
            fact = "Hoewel China geografisch vijf tijdzones beslaat, hanteert het hele land één officiële tijdzone gericht op Peking.",
            countryAliases = listOf("Volksrepubliek China"),
            capitalAliases = listOf("Beijing")
        ),
        GeoCountry(
            name = "India", capital = "New Delhi", iso2 = "in", region = "Azië",
            latitude = 20.6, longitude = 79.0, popularity = ArticlePopularity.COMMON,
            fact = "New Delhi werd in 1931 ingewijd als hoofdstad van India en maakt deel uit van de historische metropool Delhi.",
            capitalAliases = listOf("Nieuw-Delhi", "Nieuw Delhi", "Delhi")
        ),
        GeoCountry(
            name = "Egypte", capital = "Caïro", iso2 = "eg", region = "Afrika",
            latitude = 26.8, longitude = 30.8, popularity = ArticlePopularity.COMMON,
            fact = "Caïro ligt net ten zuiden van het punt waar de Nijl zich vertakt in de vruchtbare Nijldelta, vlak bij de piramides van Gizeh.",
            countryAliases = listOf("Egypt"),
            capitalAliases = listOf("Cairo", "Kairo")
        ),
        GeoCountry(
            name = "Mexico", capital = "Mexico-Stad", iso2 = "mx", region = "Noord-Amerika",
            latitude = 23.6, longitude = -102.5, popularity = ArticlePopularity.COMMON,
            fact = "Mexico-Stad werd gebouwd op de resten van de Azteekse eilandhoofdstad Tenochtitlan in een hooggelegen vallei boven 2.200 meter.",
            capitalAliases = listOf("Mexico Stad", "Mexico City", "Ciudad de Mexico")
        ),
        GeoCountry(
            name = "Rusland", capital = "Moskou", iso2 = "ru", region = "Europa",
            latitude = 61.5, longitude = 95.3, popularity = ArticlePopularity.COMMON,
            fact = "Rusland is het grootste land op aarde en strekt zich uit over elf tijdzones van Oost-Europa tot de Stille Oceaan.",
            countryAliases = listOf("Russische Federatie", "Russia"),
            capitalAliases = listOf("Moscow")
        ),
        GeoCountry(
            name = "Zuid-Korea", capital = "Seoel", iso2 = "kr", region = "Azië",
            latitude = 35.9, longitude = 127.8, popularity = ArticlePopularity.COMMON,
            fact = "Seoel is al sinds de stichting door de Joseondynastie in 1394 het historische centrum langs de rivier de Han.",
            countryAliases = listOf("Zuid Korea", "Korea", "South Korea"),
            capitalAliases = listOf("Seoul")
        ),
        GeoCountry(
            name = "Griekenland", capital = "Athene", iso2 = "gr", region = "Europa",
            latitude = 39.1, longitude = 21.8, popularity = ArticlePopularity.COMMON,
            fact = "Athene is een van de oudste continu bewoonde steden ter wereld, bekroond door de Akropolis uit de 5e eeuw v.Chr.",
            countryAliases = listOf("Greece"),
            capitalAliases = listOf("Athens", "Athina")
        ),
        GeoCountry(
            name = "Zwitserland", capital = "Bern", iso2 = "ch", region = "Europa",
            latitude = 46.8, longitude = 8.2, popularity = ArticlePopularity.COMMON,
            fact = "De vierkante vlag van Zwitserland is naast die van Vaticaanstad de enige vierkante nationale vlag ter wereld.",
            countryAliases = listOf("Switzerland"),
            capitalAliases = listOf("Berne")
        ),
        GeoCountry(
            name = "Nederland", capital = "Amsterdam", iso2 = "nl", region = "Europa",
            latitude = 52.1, longitude = 5.3, popularity = ArticlePopularity.COMMON,
            fact = "Hoewel Amsterdam de grondwettelijke hoofdstad van Nederland is, zetelen de regering en het parlement in Den Haag.",
            countryAliases = listOf("Holland", "Netherlands")
        ),
        GeoCountry(
            name = "Zweden", capital = "Stockholm", iso2 = "se", region = "Europa",
            latitude = 60.1, longitude = 18.6, popularity = ArticlePopularity.COMMON,
            fact = "Stockholm is gebouwd op 14 eilanden die door ruim 50 bruggen met elkaar verbonden zijn waar het Mälarmeer de Oostzee ontmoet.",
            countryAliases = listOf("Sweden")
        ),
        GeoCountry(
            name = "Noorwegen", capital = "Oslo", iso2 = "no", region = "Europa",
            latitude = 60.5, longitude = 8.5, popularity = ArticlePopularity.COMMON,
            fact = "De grillige kustlijn van Noorwegen telt duizenden fjorden en strekt zich ver ten noorden van de poolcirkel uit.",
            countryAliases = listOf("Norway")
        ),
        GeoCountry(
            name = "Ierland", capital = "Dublin", iso2 = "ie", region = "Europa",
            latitude = 53.4, longitude = -8.2, popularity = ArticlePopularity.COMMON,
            fact = "Dublin ligt aan de monding van de rivier de Liffey aan de oostkust van Ierland en ontstond in de 9e eeuw als Vikingnederzetting.",
            countryAliases = listOf("Republiek Ierland", "Ireland")
        ),
        GeoCountry(
            name = "Portugal", capital = "Lissabon", iso2 = "pt", region = "Europa",
            latitude = 39.4, longitude = -8.2, popularity = ArticlePopularity.COMMON,
            fact = "Lissabon is de meest westelijke hoofdstad op het Europese vasteland, gelegen aan de brede monding van de Taag.",
            capitalAliases = listOf("Lisbon", "Lisboa")
        ),
        GeoCountry(
            name = "Polen", capital = "Warschau", iso2 = "pl", region = "Europa",
            latitude = 52.0, longitude = 19.1, popularity = ArticlePopularity.COMMON,
            fact = "Het historische centrum van Warschau werd na de Tweede Wereldoorlog steen voor steen herbouwd en staat op de Werelderfgoedlijst.",
            countryAliases = listOf("Poland"),
            capitalAliases = listOf("Warsaw", "Warszawa")
        ),
        GeoCountry(
            name = "Turkije", capital = "Ankara", iso2 = "tr", region = "Azië",
            latitude = 39.0, longitude = 35.2, popularity = ArticlePopularity.COMMON,
            fact = "Hoewel Istanboel de grootste stad van Turkije is, werd Ankara in 1923 de hoofdstad bij de oprichting van de Turkse Republiek.",
            countryAliases = listOf("Turkey", "Turkiye", "Türkiye")
        ),
        GeoCountry(
            name = "Argentinië", capital = "Buenos Aires", iso2 = "ar", region = "Zuid-Amerika",
            latitude = -38.4, longitude = -63.6, popularity = ArticlePopularity.COMMON,
            fact = "Argentinië reikt van subtropische regenwouden in het noorden tot Vuurland aan de zuidpunt van Zuid-Amerika.",
            countryAliases = listOf("Argentinie", "Argentina")
        ),
        GeoCountry(
            name = "Zuid-Afrika", capital = "Pretoria", iso2 = "za", region = "Afrika",
            latitude = -30.6, longitude = 22.9, popularity = ArticlePopularity.COMMON,
            fact = "Zuid-Afrika heeft drie hoofdsteden: Pretoria (uitvoerend), Kaapstad (wetgevend) en Bloemfontein (rechterlijk).",
            countryAliases = listOf("Zuid Afrika", "South Africa"),
            capitalAliases = listOf("Kaapstad", "Cape Town", "Bloemfontein")
        ),
        GeoCountry(
            name = "Thailand", capital = "Bangkok", iso2 = "th", region = "Azië",
            latitude = 15.9, longitude = 100.9, popularity = ArticlePopularity.COMMON,
            fact = "De ceremoniële Thaise naam van Bangkok, Krung Thep Maha Nakhon, is de langste officiële plaatsnaam ter wereld.",
            capitalAliases = listOf("Krung Thep")
        ),
        GeoCountry(
            name = "Vietnam", capital = "Hanoi", iso2 = "vn", region = "Azië",
            latitude = 14.1, longitude = 108.3, popularity = ArticlePopularity.COMMON,
            fact = "Hanoi ligt in de delta van de Rode Rivier in Noord-Vietnam en is al meer dan duizend jaar een politiek centrum.",
            countryAliases = listOf("Viet Nam")
        ),
        GeoCountry(
            name = "Nieuw-Zeeland", capital = "Wellington", iso2 = "nz", region = "Oceanië",
            latitude = -40.9, longitude = 174.9, popularity = ArticlePopularity.COMMON,
            fact = "Wellington, op de zuidpunt van het Noordereiland, is de meest zuidelijk gelegen hoofdstad van een soevereine staat.",
            countryAliases = listOf("Nieuw Zeeland", "New Zealand")
        ),
        GeoCountry(
            name = "IJsland", capital = "Reykjavik", iso2 = "is", region = "Europa",
            latitude = 64.9, longitude = -19.0, popularity = ArticlePopularity.COMMON,
            fact = "Reykjavik is de meest noordelijke hoofdstad ter wereld en draait vrijwel volledig op aardwarmte en waterkracht.",
            countryAliases = listOf("Ijsland", "Iceland"),
            capitalAliases = listOf("Reykjavík")
        ),
        GeoCountry(
            name = "Oostenrijk", capital = "Wenen", iso2 = "at", region = "Europa",
            latitude = 47.5, longitude = 14.6, popularity = ArticlePopularity.COMMON,
            fact = "Wenen ligt aan de Donau aan de oostrand van de Alpen en was het muzikale thuis van Mozart, Beethoven en Brahms.",
            countryAliases = listOf("Austria"),
            capitalAliases = listOf("Vienna", "Wien")
        ),
        GeoCountry(
            name = "België", capital = "Brussel", iso2 = "be", region = "Europa",
            latitude = 50.5, longitude = 4.5, popularity = ArticlePopularity.COMMON,
            fact = "Brussel is zowel de hoofdstad van België als het belangrijkste bestuurscentrum van de Europese Unie.",
            countryAliases = listOf("Belgie", "Belgium"),
            capitalAliases = listOf("Brussels", "Bruxelles")
        ),
        GeoCountry(
            name = "Denemarken", capital = "Kopenhagen", iso2 = "dk", region = "Europa",
            latitude = 56.3, longitude = 9.5, popularity = ArticlePopularity.COMMON,
            fact = "De rood-witte Dannebrog van Denemarken is de oudste onafgebroken gebruikte nationale vlag ter wereld.",
            countryAliases = listOf("Denmark"),
            capitalAliases = listOf("Copenhagen", "Kobenhavn", "København")
        ),
        GeoCountry(
            name = "Finland", capital = "Helsinki", iso2 = "fi", region = "Europa",
            latitude = 61.9, longitude = 25.7, popularity = ArticlePopularity.COMMON,
            fact = "Finland staat bekend als het Land van de Duizend Meren, maar telt in werkelijkheid ongeveer 188.000 meren."
        ),
        GeoCountry(
            name = "Kenia", capital = "Nairobi", iso2 = "ke", region = "Afrika",
            latitude = -0.02, longitude = 37.9, popularity = ArticlePopularity.COMMON,
            fact = "Kenia ligt op de evenaar en Nairobi is de enige hoofdstad ter wereld met een nationaal wildpark binnen de stadsgrenzen.",
            countryAliases = listOf("Kenya")
        ),
        GeoCountry(
            name = "Marokko", capital = "Rabat", iso2 = "ma", region = "Afrika",
            latitude = 31.8, longitude = -7.1, popularity = ArticlePopularity.COMMON,
            fact = "Hoewel Casablanca en Marrakesh bekender zijn, is kuststad Rabat sinds 1912 de hoofdstad van Marokko.",
            countryAliases = listOf("Morocco")
        ),
        GeoCountry(
            name = "Peru", capital = "Lima", iso2 = "pe", region = "Zuid-Amerika",
            latitude = -9.2, longitude = -75.0, popularity = ArticlePopularity.COMMON,
            fact = "Peru omvat woestijnkust aan de Stille Oceaan, hoge Andestoppen met Machu Picchu en een groot deel van het Amazonegebied."
        ),

        // === WELL_KNOWN (Brede algemene kennis) ===
        GeoCountry(
            name = "Colombia", capital = "Bogota", iso2 = "co", region = "Zuid-Amerika",
            latitude = 4.6, longitude = -74.3, popularity = ArticlePopularity.COMMON,
            fact = "Colombia is het enige Zuid-Amerikaanse land met kustlijnen aan zowel de Stille Oceaan als de Caribische Zee.",
            capitalAliases = listOf("Bogotá")
        ),
        GeoCountry(
            name = "Chili", capital = "Santiago", iso2 = "cl", region = "Zuid-Amerika",
            latitude = -35.7, longitude = -71.5, popularity = ArticlePopularity.COMMON,
            fact = "Chili is het langste noord-zuidland ter wereld en strekt zich ruim 4.300 kilometer uit tussen de Andes en de Stille Oceaan.",
            countryAliases = listOf("Chile")
        ),
        GeoCountry(
            name = "Oekraïne", capital = "Kiev", iso2 = "ua", region = "Europa",
            latitude = 48.4, longitude = 31.2, popularity = ArticlePopularity.COMMON,
            fact = "De blauw-gele vlag van Oekraïne staat symbool voor een strakblauwe lucht boven uitgestrekte gouden graanvelden.",
            countryAliases = listOf("Oekraine", "Ukraine"),
            capitalAliases = listOf("Kyiv")
        ),
        GeoCountry(
            name = "Tsjechië", capital = "Praag", iso2 = "cz", region = "Europa",
            latitude = 49.8, longitude = 15.5, popularity = ArticlePopularity.COMMON,
            fact = "Praag ligt aan de Moldau en draagt de bijnaam Stad van de Honderd Torens dankzij de gotische en barokke binnenstad.",
            countryAliases = listOf("Tsjechie", "Tsjechische Republiek", "Czech Republic", "Czechia"),
            capitalAliases = listOf("Prague", "Praha")
        ),
        GeoCountry(
            name = "Hongarije", capital = "Boedapest", iso2 = "hu", region = "Europa",
            latitude = 47.2, longitude = 19.5, popularity = ArticlePopularity.COMMON,
            fact = "Boedapest ontstond in 1873 door het samenvoegen van het heuvelachtige Boeda op de westoever en het vlakke Pest op de oostoever van de Donau.",
            countryAliases = listOf("Hungary"),
            capitalAliases = listOf("Budapest")
        ),
        GeoCountry(
            name = "Kroatië", capital = "Zagreb", iso2 = "hr", region = "Europa",
            latitude = 45.1, longitude = 15.2, popularity = ArticlePopularity.COMMON,
            fact = "De Adriatische kust van Kroatië telt ruim 1.200 eilanden en historische vestingsteden zoals Dubrovnik.",
            countryAliases = listOf("Kroatie", "Croatia")
        ),
        GeoCountry(
            name = "Roemenië", capital = "Boekarest", iso2 = "ro", region = "Europa",
            latitude = 45.9, longitude = 25.0, popularity = ArticlePopularity.COMMON,
            fact = "Roemenië herbergt de Karpaten, de Donaudelta en de historische landstreek Transsylvanië.",
            countryAliases = listOf("Roemenie", "Romania"),
            capitalAliases = listOf("Bucharest", "Bucuresti")
        ),
        GeoCountry(
            name = "Indonesië", capital = "Jakarta", iso2 = "id", region = "Azië",
            latitude = -0.8, longitude = 113.9, popularity = ArticlePopularity.COMMON,
            fact = "Indonesië is de grootste archipelstaat ter wereld en bestaat uit meer dan 17.000 eilanden langs de Ring van Vuur.",
            countryAliases = listOf("Indonesie", "Indonesia"),
            capitalAliases = listOf("Djakarta")
        ),
        GeoCountry(
            name = "Filipijnen", capital = "Manilla", iso2 = "ph", region = "Azië",
            latitude = 12.9, longitude = 121.8, popularity = ArticlePopularity.COMMON,
            fact = "In oorlogstijd wordt de vlag van de Filipijnen als enige nationale vlag omgekeerd gehesen met de rode baan boven.",
            countryAliases = listOf("De Filipijnen", "Philippines"),
            capitalAliases = listOf("Manila")
        ),
        GeoCountry(
            name = "Maleisië", capital = "Kuala Lumpur", iso2 = "my", region = "Azië",
            latitude = 4.2, longitude = 102.0, popularity = ArticlePopularity.COMMON,
            fact = "Maleisië bestaat uit twee delen aan weerszijden van de Zuid-Chinese Zee: het Maleisisch schiereiland en een deel van Borneo.",
            countryAliases = listOf("Maleisie", "Malaysia"),
            capitalAliases = listOf("KL")
        ),
        GeoCountry(
            name = "Singapore", capital = "Singapore", iso2 = "sg", region = "Azië",
            latitude = 1.35, longitude = 103.8, popularity = ArticlePopularity.COMMON,
            fact = "Singapore is een van de weinige soevereine eilandstadstaten ter wereld en ligt slechts één graad ten noorden van de evenaar.",
            capitalAliases = listOf("Singapore-Stad")
        ),
        GeoCountry(
            name = "Saoedi-Arabië", capital = "Riyad", iso2 = "sa", region = "Azië",
            latitude = 23.9, longitude = 45.1, popularity = ArticlePopularity.COMMON,
            fact = "Saoedi-Arabië beslaat het grootste deel van het Arabisch Schiereiland en herbergt de Rub al-Khali, de grootste aaneengesloten zandwoestijn ter wereld.",
            countryAliases = listOf("Saoedi Arabie", "Saudi-Arabië", "Saudi Arabie", "Saudi Arabia"),
            capitalAliases = listOf("Riyadh", "Riad")
        ),
        GeoCountry(
            name = "Verenigde Arabische Emiraten", capital = "Abu Dhabi", iso2 = "ae", region = "Azië",
            latitude = 23.4, longitude = 53.8, popularity = ArticlePopularity.COMMON,
            fact = "De VAE vormen een federatie van zeven emiraten; hoewel Dubai het bekendst is, is Abu Dhabi zowel de hoofdstad als het grootste emiraat.",
            countryAliases = listOf("VAE", "Emiraten", "UAE", "United Arab Emirates")
        ),
        GeoCountry(
            name = "Israël", capital = "Jeruzalem", iso2 = "il", region = "Azië",
            latitude = 31.0, longitude = 34.8, popularity = ArticlePopularity.COMMON,
            fact = "Israël grenst aan de Middellandse Zee, de Rode Zee en de Dode Zee—het laagste punt op het aardoppervlak.",
            countryAliases = listOf("Israel"),
            capitalAliases = listOf("Jerusalem")
        ),
        GeoCountry(
            name = "Iran", capital = "Teheran", iso2 = "ir", region = "Azië",
            latitude = 32.4, longitude = 53.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Teheran ligt aan de voet van het besneeuwde Elboersgebergte in Noord-Iran, net ten zuiden van de Kaspische Zee.",
            capitalAliases = listOf("Tehran")
        ),
        GeoCountry(
            name = "Pakistan", capital = "Islamabad", iso2 = "pk", region = "Azië",
            latitude = 30.4, longitude = 69.3, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Islamabad werd in de jaren zestig als geplande hoofdstad aangelegd nabij de uitlopers van de Himalaya en de Karakoram met bergreus K2."
        ),
        GeoCountry(
            name = "Nigeria", capital = "Abuja", iso2 = "ng", region = "Afrika",
            latitude = 9.1, longitude = 8.7, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Nigeria is het dichtstbevolkte land van Afrika; in 1991 verving het centraal gelegen Abuja kuststad Lagos als hoofdstad."
        ),
        GeoCountry(
            name = "Ethiopië", capital = "Addis Abeba", iso2 = "et", region = "Afrika",
            latitude = 9.1, longitude = 40.5, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Addis Abeba ligt op ruim 2.350 meter hoogte, is de hoogstgelegen hoofdstad van Afrika en huisvest de Afrikaanse Unie.",
            countryAliases = listOf("Ethiopie", "Ethiopia"),
            capitalAliases = listOf("Addis Ababa")
        ),
        GeoCountry(
            name = "Ghana", capital = "Accra", iso2 = "gh", region = "Afrika",
            latitude = 7.9, longitude = -1.0, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "De nulmeridiaan (0° lengtegraad) loopt dwars door Oost-Ghana, vlak bij havenstad Tema ten oosten van Accra."
        ),
        GeoCountry(
            name = "Tanzania", capital = "Dodoma", iso2 = "tz", region = "Afrika",
            latitude = -6.4, longitude = 34.9, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Tanzania is het land van de Kilimanjaro—de hoogste berg van Afrika—en de Serengeti; Dodoma is de officiële hoofdstad."
        ),
        GeoCountry(
            name = "Cuba", capital = "Havana", iso2 = "cu", region = "Caraïben",
            latitude = 21.5, longitude = -77.8, popularity = ArticlePopularity.COMMON,
            fact = "Cuba is het grootste eiland in de Caribische Zee en Oud-Havana staat bekend om zijn 16e-eeuwse koloniale pleinen.",
            capitalAliases = listOf("La Habana"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Jamaica", capital = "Kingston", iso2 = "jm", region = "Caraïben",
            latitude = 18.1, longitude = -77.3, popularity = ArticlePopularity.COMMON,
            fact = "De groen-zwart-gele vlag van Jamaica is de enige nationale vlag ter wereld waarin noch rood, noch wit, noch blauw voorkomt.",
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Costa Rica", capital = "San José", iso2 = "cr", region = "Noord-Amerika",
            latitude = 9.7, longitude = -83.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Hoewel Costa Rica slechts 0,03% van het aardoppervlak beslaat, herbergt het land ongeveer 5% van alle biodiversiteit op aarde.",
            capitalAliases = listOf("San Jose")
        ),
        GeoCountry(
            name = "Panama", capital = "Panama-Stad", iso2 = "pa", region = "Noord-Amerika",
            latitude = 8.5, longitude = -80.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Panama verbindt Noord- en Zuid-Amerika via een smalle landengte met het 82 kilometer lange Panamakanaal.",
            capitalAliases = listOf("Panama Stad", "Panama City", "Panama")
        ),
        GeoCountry(
            name = "Venezuela", capital = "Caracas", iso2 = "ve", region = "Zuid-Amerika",
            latitude = 6.4, longitude = -66.6, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "In Venezuela bevindt zich de Ángelwaterval (Salto Ángel), met 979 meter de hoogste ononderbroken waterval ter wereld."
        ),
        GeoCountry(
            name = "Ecuador", capital = "Quito", iso2 = "ec", region = "Zuid-Amerika",
            latitude = -1.8, longitude = -78.2, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Ecuador is vernoemd naar de evenaar die door het land loopt en bestuurt ook de Galapagoseilanden in de Stille Oceaan."
        ),
        GeoCountry(
            name = "Nepal", capital = "Kathmandu", iso2 = "np", region = "Azië",
            latitude = 28.4, longitude = 84.1, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "De dubbele wimpelvlag van Nepal is de enige niet-rechthoekige nationale vlag ter wereld, en in het land ligt de Mount Everest."
        ),
        GeoCountry(
            name = "Sri Lanka", capital = "Sri Jayewardenepura Kotte", iso2 = "lk", region = "Azië",
            latitude = 7.9, longitude = 80.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Sri Jayewardenepura Kotte is de officiële bestuurlijke hoofdstad van Sri Lanka, direct naast handelsstad Colombo.",
            capitalAliases = listOf("Kotte", "Colombo", "Sri Jayawardenepura Kotte")
        ),
        GeoCountry(
            name = "Mongolië", capital = "Ulaanbaatar", iso2 = "mn", region = "Azië",
            latitude = 46.9, longitude = 103.8, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Mongolië is het dunstbevolkte soevereine land ter wereld en Ulaanbaatar is gemiddeld de koudste hoofdstad op aarde.",
            countryAliases = listOf("Mongolie", "Mongolia"),
            capitalAliases = listOf("Oelan-Bator", "Oelan Bator", "Ulan Bator")
        ),
        GeoCountry(
            name = "Kazachstan", capital = "Astana", iso2 = "kz", region = "Azië",
            latitude = 48.0, longitude = 66.9, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Kazachstan is het grootste geheel door land omsloten land ter wereld en strekt zich uit van de Kaspische Zee tot het Altajgebergte.",
            countryAliases = listOf("Kazakhstan"),
            capitalAliases = listOf("Nur-Sultan", "Noersoeltan")
        ),
        GeoCountry(
            name = "Jordanië", capital = "Amman", iso2 = "jo", region = "Azië",
            latitude = 30.6, longitude = 36.2, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Jordanië is wereldberoemd om de rozerode rotsstad Petra en de woestijnvallei Wadi Rum.",
            countryAliases = listOf("Jordanie", "Jordan")
        ),

        // === DEEP_DIVE (Uitdagende & bijzondere landen) ===
        GeoCountry(
            name = "Bhutan", capital = "Thimphu", iso2 = "bt", region = "Azië",
            latitude = 27.5, longitude = 90.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Bhutan meet nationale vooruitgang in Bruto Nationaal Geluk en hoofdstad Thimphu staat erom bekend geen verkeerslichten te hebben."
        ),
        GeoCountry(
            name = "Uruguay", capital = "Montevideo", iso2 = "uy", region = "Zuid-Amerika",
            latitude = -32.5, longitude = -55.8, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Uruguay organiseerde en won in 1930 in Montevideo het allereerste WK voetbal ooit."
        ),
        GeoCountry(
            name = "Paraguay", capital = "Asuncion", iso2 = "py", region = "Zuid-Amerika",
            latitude = -23.4, longitude = -58.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "De vlag van Paraguay is bijzonder omdat de voor- en achterkant twee verschillende emblemen tonen.",
            capitalAliases = listOf("Asunción")
        ),
        GeoCountry(
            name = "Bolivia", capital = "Sucre", iso2 = "bo", region = "Zuid-Amerika",
            latitude = -16.3, longitude = -63.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Sucre is de grondwettelijke hoofdstad van Bolivia, terwijl regeringszetel La Paz op 3.640 meter de hoogste bestuurshoofdstad ter wereld is.",
            capitalAliases = listOf("La Paz")
        ),
        GeoCountry(
            name = "Suriname", capital = "Paramaribo", iso2 = "sr", region = "Zuid-Amerika",
            latitude = 3.9, longitude = -56.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Suriname is het kleinste soevereine land van Zuid-Amerika, met Nederlands als officiële taal en ruim 90% ongerept regenwoud."
        ),
        GeoCountry(
            name = "Slovenië", capital = "Ljubljana", iso2 = "si", region = "Europa",
            latitude = 46.2, longitude = 14.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Slovenië verbindt de Julische Alpen, de Adriatische kust en karstgrotstelsels; de groene draak is het symbool van Ljubljana.",
            countryAliases = listOf("Slovenie", "Slovenia")
        ),
        GeoCountry(
            name = "Slowakije", capital = "Bratislava", iso2 = "sk", region = "Europa",
            latitude = 48.7, longitude = 19.7, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Bratislava is de enige hoofdstad ter wereld die rechtstreeks grenst aan twee andere landen: Oostenrijk en Hongarije.",
            countryAliases = listOf("Slovakia")
        ),
        GeoCountry(
            name = "Estland", capital = "Tallinn", iso2 = "ee", region = "Europa",
            latitude = 58.6, longitude = 25.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Estland ligt aan de Oostzee en de Finse Golf, met Tallinn als een van de best bewaarde middeleeuwse binnensteden van Noord-Europa.",
            countryAliases = listOf("Estonia")
        ),
        GeoCountry(
            name = "Letland", capital = "Riga", iso2 = "lv", region = "Europa",
            latitude = 56.9, longitude = 24.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Riga is de grootste stad van de Baltische staten en bezit een van de rijkste collecties jugendstilarchitectuur ter wereld.",
            countryAliases = listOf("Latvia")
        ),
        GeoCountry(
            name = "Litouwen", capital = "Vilnius", iso2 = "lt", region = "Europa",
            latitude = 55.2, longitude = 23.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Even ten noorden van de Litouwse hoofdstad Vilnius staat het monument dat het geografische middelpunt van Europa markeert.",
            countryAliases = listOf("Lithuania")
        ),
        GeoCountry(
            name = "Georgië", capital = "Tbilisi", iso2 = "ge", region = "Azië",
            latitude = 42.3, longitude = 43.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Georgië ligt op de grens van Europa en Azië in de Kaukasus en heeft een 8.000 jaar oude wijnbouwtraditie.",
            countryAliases = listOf("Georgie", "Georgia"),
            wikiCountryTitle = "Georgië (land)"
        ),
        GeoCountry(
            name = "Armenië", capital = "Jerevan", iso2 = "am", region = "Azië",
            latitude = 40.1, longitude = 45.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Jerevan heeft de bijnaam De Roze Stad omdat veel gebouwen zijn opgetrokken uit rozekleurige vulkanische tufsteen.",
            countryAliases = listOf("Armenie", "Armenia"),
            capitalAliases = listOf("Yerevan")
        ),
        GeoCountry(
            name = "Azerbeidzjan", capital = "Bakoe", iso2 = "az", region = "Azië",
            latitude = 40.1, longitude = 47.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Op 28 meter onder zeeniveau aan de Kaspische Zee is Bakoe de laagstgelegen hoofdstad ter wereld.",
            countryAliases = listOf("Azerbaijan"),
            capitalAliases = listOf("Baku")
        ),
        GeoCountry(
            name = "Oman", capital = "Masqat", iso2 = "om", region = "Azië",
            latitude = 21.5, longitude = 55.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Oman ligt in de zuidoosthoek van het Arabisch Schiereiland, waar het ruige Hadjargebergte de Arabische Zee ontmoet.",
            capitalAliases = listOf("Muscat")
        ),
        GeoCountry(
            name = "Oezbekistan", capital = "Tasjkent", iso2 = "uz", region = "Azië",
            latitude = 41.4, longitude = 64.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Oezbekistan is samen met Liechtenstein een van de slechts twee dubbel ingesloten landen op aarde en ligt aan de historische Zijderoute.",
            countryAliases = listOf("Uzbekistan"),
            capitalAliases = listOf("Tashkent")
        ),
        GeoCountry(
            name = "Cambodja", capital = "Phnom Penh", iso2 = "kh", region = "Azië",
            latitude = 12.6, longitude = 105.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Op de vlag van Cambodja staat tempelcomplex Angkor Wat—een van de zeer weinige nationale vlaggen met een echt gebouw erop.",
            countryAliases = listOf("Cambodia")
        ),
        GeoCountry(
            name = "Laos", capital = "Vientiane", iso2 = "la", region = "Azië",
            latitude = 19.9, longitude = 102.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Laos is het enige geheel door land omsloten land van Zuidoost-Azië en wordt over een groot deel gevolgd door de machtige Mekong."
        ),
        GeoCountry(
            name = "Madagaskar", capital = "Antananarivo", iso2 = "mg", region = "Afrika",
            latitude = -18.8, longitude = 46.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Madagaskar is het op drie na grootste eiland ter wereld; ruim 80% van de planten- en diersoorten—waaronder maki's—komt nergens anders voor.",
            countryAliases = listOf("Madagascar")
        ),
        GeoCountry(
            name = "Namibië", capital = "Windhoek", iso2 = "na", region = "Afrika",
            latitude = -22.9, longitude = 18.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Namibië dankt zijn naam aan de Namibwoestijn, die wordt beschouwd als de oudste kustwoestijn op aarde.",
            countryAliases = listOf("Namibie", "Namibia")
        ),
        GeoCountry(
            name = "Botswana", capital = "Gaborone", iso2 = "bw", region = "Afrika",
            latitude = -22.3, longitude = 24.7, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "In Botswana ligt de Okavangodelta, een van de grootste binnendelta's ter wereld die uitwaaiert in de Kalahariwoestijn."
        ),
        GeoCountry(
            name = "Senegal", capital = "Dakar", iso2 = "sn", region = "Afrika",
            latitude = 14.5, longitude = -14.5, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Dakar ligt op het schiereiland Kaap Verde, het meest westelijke punt van het Afrikaanse vasteland."
        ),
        GeoCountry(
            name = "Fiji", capital = "Suva", iso2 = "fj", region = "Oceanië",
            latitude = -17.7, longitude = 178.1, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Fiji is een eilandstaat in de Stille Oceaan met meer dan 330 eilanden waar de 180e meridiaan doorheen loopt.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Malta", capital = "Valletta", iso2 = "mt", region = "Europa",
            latitude = 35.9, longitude = 14.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Valletta is de kleinste hoofdstad van de Europese Unie qua oppervlakte en staat vol 16e-eeuwse vestingen en barokpaleizen."
        ),
        GeoCountry(
            name = "Albanië", capital = "Tirana", iso2 = "al", region = "Europa",
            latitude = 41.2, longitude = 20.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "De rode vlag van Albanië toont een tweekoppige zwarte adelaar, wat terugkomt in de Albanese naam Shqipëria—Land van de Adelaars.",
            countryAliases = listOf("Albanie", "Albania")
        ),
        GeoCountry(
            name = "Guyana", capital = "Georgetown", iso2 = "gy", region = "Zuid-Amerika",
            latitude = 4.9, longitude = -58.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Guyana is het enige Engelstalige land op het Zuid-Amerikaanse vasteland en herbergt de machtige Kaieteurwaterval."
        ),

        // === CARAÏBEN (Caribische eilandstaten) ===
        GeoCountry(
            name = "Dominicaanse Republiek", capital = "Santo Domingo", iso2 = "do", region = "Caraïben",
            latitude = 18.7, longitude = -70.2, popularity = ArticlePopularity.COMMON,
            fact = "De Dominicaanse Republiek beslaat het oostelijke deel van het eiland Hispaniola; Santo Domingo is de oudste Europese stad in Amerika.",
            countryAliases = listOf("Dominican Republic"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Haïti", capital = "Port-au-Prince", iso2 = "ht", region = "Caraïben",
            latitude = 19.0, longitude = -72.3, popularity = ArticlePopularity.COMMON,
            fact = "Haïti op het westen van Hispaniola werd in 1804 het eerste onafhankelijke land in Latijns-Amerika en het Caribisch gebied.",
            countryAliases = listOf("Haiti"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Bahama's", capital = "Nassau", iso2 = "bs", region = "Caraïben",
            latitude = 25.0, longitude = -77.4, popularity = ArticlePopularity.COMMON,
            fact = "De Bahama's vormen een archipel van meer dan 700 koraaleilanden en cays in de Atlantische Oceaan ten oosten van Florida.",
            countryAliases = listOf("De Bahama's", "Bahamas"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Barbados", capital = "Bridgetown", iso2 = "bb", region = "Caraïben",
            latitude = 13.2, longitude = -59.5, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Barbados is het meest oostelijke eiland van de Caraïben en toont op zijn vlag de gebroken drietand van Neptunus.",
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Trinidad en Tobago", capital = "Port of Spain", iso2 = "tt", region = "Caraïben",
            latitude = 10.5, longitude = -61.3, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Trinidad en Tobago ligt vlak voor de kust van Venezuela en is de bakermat van de steelpan en calypsomuziek.",
            countryAliases = listOf("Trinidad & Tobago", "Trinidad and Tobago"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Saint Lucia", capital = "Castries", iso2 = "lc", region = "Caraïben",
            latitude = 13.9, longitude = -61.0, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "De vlag van Saint Lucia verbeeldt de twee iconische vulkanische rotspieken van het eiland: de Gros en Petit Piton.",
            countryAliases = listOf("Sint-Lucia"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Antigua en Barbuda", capital = "Saint John's", iso2 = "ag", region = "Caraïben",
            latitude = 17.1, longitude = -61.8, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Volgens de lokale overlevering telt Antigua precies 365 stranden—één voor elke dag van het jaar.",
            countryAliases = listOf("Antigua & Barbuda", "Antigua and Barbuda"),
            capitalAliases = listOf("St. John's", "Saint Johns"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Grenada", capital = "Saint George's", iso2 = "gd", region = "Caraïben",
            latitude = 12.1, longitude = -61.7, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Grenada staat bekend als het Kruideneiland vanwege zijn nootmuskaatproductie, die zelfs op de nationale vlag staat afgebeeld.",
            capitalAliases = listOf("St. George's", "Saint Georges"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Dominica", capital = "Roseau", iso2 = "dm", region = "Caraïben",
            latitude = 15.4, longitude = -61.4, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Op de vlag van Dominica staat een zeldzame keizeramazonepapegaai met paarse veren—een van de weinige vlaggen met paars.",
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Saint Vincent en de Grenadines", capital = "Kingstown", iso2 = "vc", region = "Caraïben",
            latitude = 13.2, longitude = -61.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Deze eilandstaat bestaat uit het hoofdeiland Saint Vincent en een keten van ruim dertig koraaleilanden, de Grenadines.",
            countryAliases = listOf("Saint Vincent and the Grenadines", "St. Vincent"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),
        GeoCountry(
            name = "Saint Kitts en Nevis", capital = "Basseterre", iso2 = "kn", region = "Caraïben",
            latitude = 17.3, longitude = -62.7, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Saint Kitts en Nevis is qua oppervlakte en inwonertal het kleinste soevereine land op het Amerikaanse continent.",
            countryAliases = listOf("Saint Kitts and Nevis", "St. Kitts en Nevis"),
            geoRegion = GeoRegionOption.CARIBBEAN
        ),

        // === OCEANIË EILANDSTATEN (Aan/uit te vinken via 'Met of zonder eilanden') ===
        GeoCountry(
            name = "Papoea-Nieuw-Guinea", capital = "Port Moresby", iso2 = "pg", region = "Oceanië",
            latitude = -6.3, longitude = 143.9, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Papoea-Nieuw-Guinea is het taalkundig meest diverse land op aarde met meer dan 800 gesproken talen.",
            countryAliases = listOf("Papoea Nieuw Guinea", "Papua New Guinea"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Samoa", capital = "Apia", iso2 = "ws", region = "Oceanië",
            latitude = -13.8, longitude = -172.1, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Samoa ligt in Polynesië en verplaatste zich in 2011 naar de westkant van de internationale datumgrens om beter aan te sluiten bij Australië.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Tonga", capital = "Nuku'alofa", iso2 = "to", region = "Oceanië",
            latitude = -21.2, longitude = -175.2, popularity = ArticlePopularity.WELL_KNOWN,
            fact = "Het Koninkrijk Tonga bestaat uit ruim 170 eilanden in de zuidelijke Stille Oceaan en is nooit volledig gekoloniseerd geweest.",
            capitalAliases = listOf("Nukualofa"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Vanuatu", capital = "Port Vila", iso2 = "vu", region = "Oceanië",
            latitude = -15.4, longitude = 166.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Vanuatu is een Y-vormige archipel van ruim 80 vulkanische eilanden in Melanesië, ten oosten van Australië.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Salomonseilanden", capital = "Honiara", iso2 = "sb", region = "Oceanië",
            latitude = -9.6, longitude = 160.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "De Salomonseilanden liggen ten oosten van Papoea-Nieuw-Guinea en omvatten zes grote en honderden kleinere eilanden.",
            countryAliases = listOf("De Salomonseilanden", "Solomon Islands"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Kiribati", capital = "Zuid-Tarawa", iso2 = "ki", region = "Oceanië",
            latitude = 1.4, longitude = 173.0, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Kiribati is het enige land ter wereld dat op alle vier de halfronden ligt: noord, zuid, oost en west.",
            capitalAliases = listOf("Tarawa", "South Tarawa"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Palau", capital = "Ngerulmud", iso2 = "pw", region = "Oceanië",
            latitude = 7.5, longitude = 134.6, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Palau is een archipel van ruim 300 eilanden in Micronesië; hoofdstad Ngerulmud is de kleinste hoofdstad ter wereld.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Micronesië", capital = "Palikir", iso2 = "fm", region = "Oceanië",
            latitude = 6.9, longitude = 158.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "De Federale Staten van Micronesië bestaan uit meer dan 600 eilanden verspreid over bijna 3.000 kilometer Stille Oceaan.",
            countryAliases = listOf("Micronesie", "Federale Staten van Micronesië", "Micronesia"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Marshalleilanden", capital = "Majuro", iso2 = "mh", region = "Oceanië",
            latitude = 7.1, longitude = 171.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "De Marshalleilanden bestaan uit 29 lage koraalatollen en vijf eilanden midden in de Stille Oceaan.",
            countryAliases = listOf("De Marshalleilanden", "Marshall Islands"),
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Tuvalu", capital = "Funafuti", iso2 = "tv", region = "Oceanië",
            latitude = -8.5, longitude = 179.2, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Tuvalu is een van de kleinste en laagstgelegen landen op aarde, beroemd om het internetdomein .tv.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        ),
        GeoCountry(
            name = "Nauru", capital = "Yaren", iso2 = "nr", region = "Oceanië",
            latitude = -0.5, longitude = 166.9, popularity = ArticlePopularity.DEEP_DIVE,
            fact = "Nauru is met slechts 21 km² de kleinste eilandstaat ter wereld; Yaren fungeert als bestuurlijk centrum.",
            geoRegion = GeoRegionOption.OCEANIA,
            isOceaniaIsland = true
        )
    )

    val allEntriesWithUsStates: List<GeoCountry>
        get() = countries + UsStatesAtlas.states

    fun entriesForSelection(selection: GeographyRegionSelection): List<GeoCountry> =
        allEntriesWithUsStates.filter { selection.matches(it) }

    fun countForRegion(region: GeoRegionOption, includeOceaniaIslands: Boolean = true): Int {
        val singleSelection = GeographyRegionSelection(
            enabledRegions = setOf(region),
            includeOceaniaIslands = includeOceaniaIslands
        )
        return allEntriesWithUsStates.count { singleSelection.matches(it) }
    }
}
