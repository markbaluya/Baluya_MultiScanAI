package com.example.data

import com.example.model.ReferenceVerification
import com.example.model.VerificationStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

interface LandmarkVerifier {
    suspend fun verifyLandmark(
        name: String,
        cityMunicipality: String = "",
        province: String = "",
        region: String = "",
        country: String = ""
    ): ReferenceVerification
}

data class WikimediaSearchHit(
    val title: String = "",
    val snippet: String = ""
)

private data class WikimediaSearchQueryDto(
    val search: List<WikimediaSearchHit>? = null
)

private data class WikimediaSearchEnvelopeDto(
    val query: WikimediaSearchQueryDto? = null
)

data class WikimediaDesktopUrlDto(
    val page: String? = null
)

data class WikimediaContentUrlsDto(
    val desktop: WikimediaDesktopUrlDto? = null
)

data class WikimediaPageSummaryDto(
    val type: String? = null,
    val title: String? = null,
    val description: String? = null,
    val extract: String? = null,
    val content_urls: WikimediaContentUrlsDto? = null
)

object WikimediaParser {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val searchAdapter = moshi.adapter(WikimediaSearchEnvelopeDto::class.java)
    private val summaryAdapter = moshi.adapter(WikimediaPageSummaryDto::class.java)

    private val stopWords = setOf(
        "the", "and", "of", "in", "at", "de", "del", "la", "las", "los",
        "city", "municipality", "province", "region", "philippines",
        "church", "cathedral", "basilica", "parish", "shrine",
        "mount", "mt", "bridge", "museum", "park", "monument", "memorial",
        "falls", "island", "beach", "lake", "volcano", "heritage", "site"
    )

    fun buildSearchQuery(
        name: String,
        cityMunicipality: String,
        province: String,
        country: String
    ): String {
        val parts = mutableListOf(name.trim())
        val cleanCity = cityMunicipality.trim().takeIf { it.isRelevantPlaceToken() }
        val cleanProvince = province.trim().takeIf { it.isRelevantPlaceToken() }
        val cleanCountry = country.trim().takeIf { it.isRelevantPlaceToken() }
        if (cleanCity != null && !name.contains(cleanCity, ignoreCase = true)) {
            parts += cleanCity
        } else if (cleanProvince != null && !name.contains(cleanProvince, ignoreCase = true)) {
            parts += cleanProvince
        }
        if (cleanCountry != null && !name.contains(cleanCountry, ignoreCase = true)) {
            parts += cleanCountry
        }
        return parts.joinToString(" ").trim()
    }

    fun parseSearchHits(json: String): List<WikimediaSearchHit> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            searchAdapter.fromJson(json)?.query?.search.orEmpty()
        }.getOrDefault(emptyList())
    }

    fun selectBestSearchTitle(
        hits: List<WikimediaSearchHit>,
        landmarkName: String,
        cityMunicipality: String,
        province: String,
        region: String,
        country: String
    ): String? {
        if (hits.isEmpty()) return null
        val coreTokens = extractSignificantTokens(landmarkName)
        val geoTokens = buildList {
            if (cityMunicipality.isRelevantPlaceToken()) addAll(extractPlaceTokens(cityMunicipality))
            if (province.isRelevantPlaceToken()) addAll(extractPlaceTokens(province))
            if (region.isRelevantPlaceToken()) addAll(extractPlaceTokens(region))
            if (country.isRelevantPlaceToken()) addAll(extractPlaceTokens(country))
        }.distinct()

        return hits
            .asSequence()
            .filter { it.title.isNotBlank() }
            .map { hit ->
                val titleLower = hit.title.lowercase(Locale.US)
                val snippetClean = hit.snippet.replace(Regex("<[^>]+>"), " ").lowercase(Locale.US)
                val combined = "$titleLower $snippetClean"

                val tokenMatches = coreTokens.count { token -> combined.contains(token) }
                val titleMatches = coreTokens.count { token -> titleLower.contains(token) }
                val geoMatches = geoTokens.count { token -> combined.contains(token) }

                val isValid = when {
                    coreTokens.isNotEmpty() && titleMatches == 0 && tokenMatches == 0 -> false
                    geoTokens.isNotEmpty() && geoMatches == 0 && titleMatches == 0 -> false
                    else -> true
                }
                val score = if (!isValid) -1 else (titleMatches * 10) + (tokenMatches * 4) + (geoMatches * 3)
                hit.title to score
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first
    }

    fun parseSummaryAndVerify(
        json: String,
        landmarkName: String,
        cityMunicipality: String,
        province: String,
        region: String,
        country: String
    ): ReferenceVerification? {
        if (json.isBlank()) return null
        val summary = runCatching { summaryAdapter.fromJson(json) }.getOrNull() ?: return null
        if (summary.type.equals("disambiguation", ignoreCase = true)) {
            return null
        }

        val pageTitle = summary.title.orEmpty().trim()
        val extract = summary.extract.orEmpty().trim()
        val description = summary.description.orEmpty().trim()
        if (pageTitle.isEmpty() || extract.isEmpty()) return null

        val combined = "$pageTitle $description $extract".lowercase(Locale.US)
        val coreTokens = extractSignificantTokens(landmarkName)
        val hasSubjectMatch = if (coreTokens.isEmpty()) {
            pageTitle.contains(landmarkName.trim(), ignoreCase = true)
        } else {
            coreTokens.any { combined.contains(it) }
        }
        if (!hasSubjectMatch) return null

        val expectedPhilippineContext =
            country.equals("Philippines", ignoreCase = true) ||
                region.isPhilippineRegionHint()
        if (expectedPhilippineContext) {
            val phSignals = buildList {
                add("philippines")
                add("philippine")
                if (cityMunicipality.isRelevantPlaceToken()) addAll(extractPlaceTokens(cityMunicipality))
                if (province.isRelevantPlaceToken()) addAll(extractPlaceTokens(province))
                if (region.isRelevantPlaceToken()) addAll(extractPlaceTokens(region))
            }.distinct()
            val hasGeoMatch = phSignals.any { combined.contains(it) }
            if (!hasGeoMatch) {
                return null
            }
        }

        val rawPageUrl = summary.content_urls?.desktop?.page?.trim().orEmpty()
        val parsedPageUrl = rawPageUrl.toHttpUrlOrNull()
        val canonicalUrl = if (
            parsedPageUrl != null &&
            parsedPageUrl.isHttps &&
            (parsedPageUrl.host.equals("wikipedia.org", ignoreCase = true) ||
                parsedPageUrl.host.endsWith(".wikipedia.org", ignoreCase = true))
        ) {
            parsedPageUrl.toString()
        } else {
            "https://en.wikipedia.org/wiki/${encodePathSegment(pageTitle.replace(' ', '_'))}"
        }

        val snippet = if (extract.length > 260) {
            extract.take(257).trimEnd() + "..."
        } else {
            extract
        }

        return ReferenceVerification(
            status = VerificationStatus.VERIFIED_WIKIPEDIA,
            sourceName = "Wikipedia",
            matchedTitle = pageTitle,
            summarySnippet = snippet,
            referenceUrl = canonicalUrl,
            note = "Cross-checked with public Wikipedia article."
        )
    }

    internal fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, StandardCharsets.UTF_8.toString()).replace("+", "%20")

    private fun extractSignificantTokens(text: String): List<String> =
        text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()

    private fun extractPlaceTokens(text: String): List<String> =
        text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in setOf("city", "province", "region", "of", "the", "and") }
            .distinct()

    private fun String.isRelevantPlaceToken(): Boolean {
        val lower = trim().lowercase(Locale.US)
        return lower.isNotEmpty() &&
            !lower.contains("not clearly") &&
            !lower.contains("unknown") &&
            !lower.contains("unidentified")
    }

    private fun String.isPhilippineRegionHint(): Boolean {
        val lower = trim().lowercase(Locale.US)
        return lower.contains("luzon") ||
            lower.contains("visayas") ||
            lower.contains("mindanao") ||
            lower.contains("ilocos") ||
            lower.contains("cordillera") ||
            lower.contains("cagayan") ||
            lower.contains("calabarzon") ||
            lower.contains("mimaropa") ||
            lower.contains("bicol") ||
            lower.contains("caraga") ||
            lower.contains("davao") ||
            lower.contains("barmm") ||
            lower.contains("soccsksargen") ||
            lower.contains("zamboanga") ||
            lower == "ncr" ||
            lower.contains("metro manila")
    }
}

class WikimediaLandmarkVerifier(
    private val client: OkHttpClient = defaultHttpClient(),
    private val baseUrl: String = "https://en.wikipedia.org"
) : LandmarkVerifier {

    companion object {
        private const val USER_AGENT =
            "MultiScanAI-Android/1.0 (Philippine Landmark Verification)"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun verifyLandmark(
        name: String,
        cityMunicipality: String,
        province: String,
        region: String,
        country: String
    ): ReferenceVerification = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return@withContext ReferenceVerification(
                status = VerificationStatus.AI_ONLY,
                sourceName = "Gemini Vision",
                note = "Identification is AI-generated only."
            )
        }

        try {
            val searchQuery = WikimediaParser.buildSearchQuery(
                name = cleanName,
                cityMunicipality = cityMunicipality,
                province = province,
                country = country
            )
            val searchUrl = "$baseUrl/w/api.php".toHttpUrlOrNull()?.newBuilder()
                ?.addQueryParameter("action", "query")
                ?.addQueryParameter("list", "search")
                ?.addQueryParameter("srsearch", searchQuery)
                ?.addQueryParameter("srlimit", "5")
                ?.addQueryParameter("format", "json")
                ?.addQueryParameter("utf8", "1")
                ?.build()
                ?: return@withContext unavailableVerification()

            val searchJson = executeGet(searchUrl.toString())
                ?: return@withContext unavailableVerification()

            val hits = WikimediaParser.parseSearchHits(searchJson)
            val bestTitle = WikimediaParser.selectBestSearchTitle(
                hits = hits,
                landmarkName = cleanName,
                cityMunicipality = cityMunicipality,
                province = province,
                region = region,
                country = country
            ) ?: return@withContext ReferenceVerification(
                status = VerificationStatus.AI_ONLY,
                sourceName = "Gemini Vision",
                note = "No matching Wikipedia reference article was found; identification is AI-generated only."
            )

            val encodedTitle = WikimediaParser.encodePathSegment(bestTitle.replace(' ', '_'))
            val summaryUrl = "$baseUrl/api/rest_v1/page/summary/$encodedTitle"
            val summaryJson = executeGet(summaryUrl)
                ?: return@withContext unavailableVerification()

            WikimediaParser.parseSummaryAndVerify(
                json = summaryJson,
                landmarkName = cleanName,
                cityMunicipality = cityMunicipality,
                province = province,
                region = region,
                country = country
            ) ?: ReferenceVerification(
                status = VerificationStatus.AI_ONLY,
                sourceName = "Gemini Vision",
                note = "Wikipedia reference check was inconclusive; identification is AI-generated only."
            )
        } catch (_: IOException) {
            unavailableVerification()
        } catch (_: Exception) {
            unavailableVerification()
        }
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                if (response.code == 404) return "{}"
                return null
            }
            return response.body?.string()
        }
    }

    private fun unavailableVerification() = ReferenceVerification(
        status = VerificationStatus.UNAVAILABLE,
        sourceName = "Gemini Vision",
        note = "Wikipedia reference check unavailable (offline or timed out); details are AI-generated only."
    )
}
