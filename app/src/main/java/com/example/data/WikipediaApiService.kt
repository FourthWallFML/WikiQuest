package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class WikiSummaryDto(
    @Json(name = "type") val type: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "extract") val extract: String? = null,
    @Json(name = "thumbnail") val thumbnail: WikiThumbnailDto? = null,
    @Json(name = "content_urls") val contentUrls: WikiContentUrlsDto? = null,
    @Json(name = "views") val views: Long? = null
)

@JsonClass(generateAdapter = true)
data class WikiThumbnailDto(
    @Json(name = "source") val source: String? = null
)

@JsonClass(generateAdapter = true)
data class WikiContentUrlsDto(
    @Json(name = "desktop") val desktop: WikiUrlPageDto? = null,
    @Json(name = "mobile") val mobile: WikiUrlPageDto? = null
)

@JsonClass(generateAdapter = true)
data class WikiUrlPageDto(
    @Json(name = "page") val page: String? = null
)

@JsonClass(generateAdapter = true)
data class WikiPagesQueryResponseDto(
    @Json(name = "query") val query: WikiPagesQueryDto? = null
)

@JsonClass(generateAdapter = true)
data class WikiPagesQueryDto(
    @Json(name = "pages") val pages: Map<String, WikiPageNodeDto>? = null
)

@JsonClass(generateAdapter = true)
data class WikiPageNodeDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "index") val searchIndex: Int? = null,
    @Json(name = "pageviews") val pageviews: Map<String, Long?>? = null,
    @Json(name = "links") val links: List<WikiLinkDto>? = null,
    @Json(name = "extract") val extract: String? = null
)

@JsonClass(generateAdapter = true)
data class WikiLinkDto(
    @Json(name = "title") val title: String? = null
)

@JsonClass(generateAdapter = true)
data class WikiFeaturedFeedDto(
    @Json(name = "tfa") val tfa: WikiSummaryDto? = null,
    @Json(name = "mostread") val mostRead: WikiMostReadDto? = null,
    @Json(name = "onthisday") val onThisDay: List<WikiOnThisDayDto>? = null
)

@JsonClass(generateAdapter = true)
data class WikiMostReadDto(
    @Json(name = "articles") val articles: List<WikiSummaryDto>? = null
)

@JsonClass(generateAdapter = true)
data class WikiOnThisDayDto(
    @Json(name = "text") val text: String? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "pages") val pages: List<WikiSummaryDto>? = null
)

@JsonClass(generateAdapter = true)
data class WikiParseResponseDto(
    @Json(name = "parse") val parse: WikiParseBodyDto? = null
)

@JsonClass(generateAdapter = true)
data class WikiParseBodyDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "text") val text: String? = null
)

interface WikipediaRestApi {
    @GET("api/rest_v1/page/random/summary")
    suspend fun getRandomSummary(): WikiSummaryDto

    @GET("api/rest_v1/page/summary/{title}")
    suspend fun getPageSummary(@Path("title") encodedTitle: String): WikiSummaryDto

    @GET("api/rest_v1/feed/featured/{year}/{month}/{day}")
    suspend fun getFeaturedFeed(
        @Path("year") year: String,
        @Path("month") month: String,
        @Path("day") day: String
    ): WikiFeaturedFeedDto

    @GET("w/api.php")
    suspend fun searchArticlesWithPageviews(
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "search",
        @Query("gsrsearch") searchQuery: String,
        @Query("gsrlimit") limit: Int = 25,
        @Query("gsrnamespace") namespace: Int = 0,
        @Query("prop") prop: String = "pageviews",
        @Query("pvipdays") pageviewDays: Int = 7,
        @Query("format") format: String = "json"
    ): WikiPagesQueryResponseDto

    @GET("w/api.php")
    suspend fun getPageLinks(
        @Query("action") action: String = "query",
        @Query("titles") pageTitle: String,
        @Query("prop") prop: String = "links",
        @Query("plnamespace") linkNamespace: Int = 0,
        @Query("pllimit") limit: Int = 500,
        @Query("format") format: String = "json"
    ): WikiPagesQueryResponseDto

    @GET("w/api.php")
    suspend fun getPageviewsBatch(
        @Query("action") action: String = "query",
        @Query("titles") pipeSeparatedTitles: String,
        @Query("prop") prop: String = "pageviews",
        @Query("pvipdays") pageviewDays: Int = 7,
        @Query("format") format: String = "json"
    ): WikiPagesQueryResponseDto

    @GET("w/api.php")
    suspend fun getIntroExtractsBatch(
        @Query("action") action: String = "query",
        @Query("titles") pipeSeparatedTitles: String,
        @Query("prop") prop: String = "extracts",
        @Query("exintro") exIntro: Int = 1,
        @Query("explaintext") explainText: Int = 1,
        @Query("exchars") exChars: Int = 1800,
        @Query("exlimit") exLimit: Int = 20,
        @Query("redirects") redirects: Int = 1,
        @Query("format") format: String = "json"
    ): WikiPagesQueryResponseDto

    @GET("w/api.php")
    suspend fun parsePageHtml(
        @Query("action") action: String = "parse",
        @Query("page") pageTitle: String,
        @Query("prop") prop: String = "text",
        @Query("formatversion") formatVersion: Int = 2,
        @Query("format") format: String = "json"
    ): WikiParseResponseDto
}

object WikipediaApiClient {
    private val userAgentInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("User-Agent", "WikiQuestAndroid/1.0 (https://wikiquest.app; trivia-client)")
            .header("Accept", "application/json")
            .build()
        chain.proceed(request)
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val api: WikipediaRestApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://nl.wikipedia.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(WikipediaRestApi::class.java)
    }
}
