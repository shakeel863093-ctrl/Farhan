package com.example.data.remote

import com.example.model.LyricLine
import com.example.model.LyricsResult
import com.example.model.Track
import com.example.model.TrackSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

const val AUDIUS_APP_NAME = "SevenMuse"
const val AUDIUS_BASE_URL = "https://api.audius.co/"
const val AUDIUS_FALLBACK_URL = "https://discoveryprovider.audius.co/"

@JsonClass(generateAdapter = false)
data class AudiusListResponse(
    @Json(name = "data") val data: List<AudiusTrackDto> = emptyList()
)

@JsonClass(generateAdapter = false)
data class AudiusTrackDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "mood") val mood: String? = null,
    @Json(name = "duration") val duration: Long? = null,
    @Json(name = "permalink") val permalink: String? = null,
    @Json(name = "is_stream_gated") val isStreamGated: Boolean? = null,
    @Json(name = "is_streamable") val isStreamable: Boolean? = null,
    @Json(name = "artwork") val artwork: AudiusArtworkDto? = null,
    @Json(name = "user") val user: AudiusUserDto? = null
)

@JsonClass(generateAdapter = false)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null
)

@JsonClass(generateAdapter = false)
data class AudiusUserDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "handle") val handle: String? = null
)

@JsonClass(generateAdapter = false)
data class ItunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ItunesTrackDto> = emptyList()
)

@JsonClass(generateAdapter = false)
data class ItunesTrackDto(
    @Json(name = "trackId") val trackId: Long? = null,
    @Json(name = "collectionId") val collectionId: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "trackViewUrl") val trackViewUrl: String? = null,
    @Json(name = "collectionViewUrl") val collectionViewUrl: String? = null,
    @Json(name = "trackTimeMillis") val trackTimeMillis: Long? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "wrapperType") val wrapperType: String? = null
)

@JsonClass(generateAdapter = false)
data class LrcLibResponse(
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "plainLyrics") val plainLyrics: String? = null,
    @Json(name = "syncedLyrics") val syncedLyrics: String? = null,
    @Json(name = "instrumental") val instrumental: Boolean? = null
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrending(
        @Query("time") time: String = "week",
        @Query("limit") limit: Int = 20,
        @Query("app_name") appName: String = AUDIUS_APP_NAME
    ): AudiusListResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 20,
        @Query("app_name") appName: String = AUDIUS_APP_NAME
    ): AudiusListResponse
}

interface ItunesApiService {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25,
        @Query("country") country: String = "US"
    ): ItunesSearchResponse
}

interface LrcLibApiService {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null
    ): LrcLibResponse

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String
    ): List<LrcLibResponse>
}

object MusicNetworkClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "SevenMuse-Android/1.0.0")
                .build()
            chain.proceed(request)
        }
        .build()

    val audiusApi: AudiusApiService by lazy {
        Retrofit.Builder()
            .baseUrl(AUDIUS_BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AudiusApiService::class.java)
    }

    val audiusFallbackApi: AudiusApiService by lazy {
        Retrofit.Builder()
            .baseUrl(AUDIUS_FALLBACK_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AudiusApiService::class.java)
    }

    val itunesApi: ItunesApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ItunesApiService::class.java)
    }

    val lrcLibApi: LrcLibApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://lrclib.net/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LrcLibApiService::class.java)
    }
}

fun AudiusTrackDto.toDomainTrack(baseUrl: String = AUDIUS_BASE_URL): Track? {
    val trackId = id?.takeIf { it.isNotBlank() } ?: return null
    val rawTitle = title?.takeIf { it.isNotBlank() } ?: return null
    if (isStreamGated == true || isStreamable == false) return null
    val artistName = user?.name?.takeIf { it.isNotBlank() }
        ?: user?.handle?.takeIf { it.isNotBlank() }
        ?: "Audius Artist"
    val art = artwork?.large?.takeIf { it.isNotBlank() }
        ?: artwork?.medium?.takeIf { it.isNotBlank() }
        ?: artwork?.small.orEmpty()
    val streamUrl = "${baseUrl}v1/tracks/$trackId/stream?app_name=$AUDIUS_APP_NAME"
    val external = permalink?.takeIf { it.isNotBlank() }?.let { "https://audius.co$it" }.orEmpty()
    val genreName = genre?.takeIf { it.isNotBlank() } ?: "Electronic"

    return Track(
        id = "audius_$trackId",
        title = rawTitle,
        artist = artistName,
        album = mood?.takeIf { it.isNotBlank() }?.let { "$it • Original Stream" } ?: "Original Full Stream",
        durationMs = (duration ?: 0L) * 1000L,
        artworkUrl = art,
        previewUrl = streamUrl,
        externalUrl = external,
        language = inferLanguageFromGenre(genreName),
        genre = genreName,
        sourceType = TrackSource.AUDIUS_FULL,
        dominantColorHex = genreAccentHex(genreName)
    )
}

fun ItunesTrackDto.toDomainTrack(languageHint: String = "Multi"): Track? {
    val rawTitle = trackName?.takeIf { it.isNotBlank() }
        ?: collectionName?.takeIf { it.isNotBlank() }
        ?: return null
    val rawArtist = artistName?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
    val idSuffix = trackId?.toString() ?: collectionId?.toString() ?: "${rawTitle}_${rawArtist}".hashCode().toUInt().toString()
    val hiResArt = artworkUrl100?.replace("100x100bb", "1000x1000bb") ?: ""
    val inferredLanguage = if (languageHint != "All" && languageHint != "Multi") {
        languageHint
    } else {
        inferLanguageFromGenre(primaryGenreName.orEmpty())
    }
    return Track(
        id = "itunes_$idSuffix",
        title = rawTitle,
        artist = rawArtist,
        album = collectionName.orEmpty(),
        durationMs = trackTimeMillis ?: 30_000L,
        artworkUrl = hiResArt,
        previewUrl = previewUrl.orEmpty(),
        externalUrl = trackViewUrl ?: collectionViewUrl.orEmpty(),
        language = inferredLanguage,
        genre = primaryGenreName ?: "Music",
        sourceType = TrackSource.ITUNES_PREVIEW,
        dominantColorHex = genreAccentHex(primaryGenreName.orEmpty())
    )
}

fun inferLanguageFromGenre(genre: String): String {
    val g = genre.lowercase()
    return when {
        "k-pop" in g || "korean" in g -> "Korean"
        "j-pop" in g || "anime" in g || "japanese" in g -> "Japanese"
        "bollywood" in g || "hindi" in g || "indian" in g -> "Hindi"
        "punjabi" in g || "bhangra" in g -> "Punjabi"
        "tamil" in g -> "Tamil"
        "urdu" in g || "ghazal" in g || "qawwali" in g -> "Urdu"
        "latin" in g || "reggaeton" in g || "spanish" in g -> "Spanish"
        "arabic" in g || "khaleeji" in g -> "Arabic"
        "french" in g -> "French"
        "turkish" in g -> "Turkish"
        else -> "English"
    }
}

private fun genreAccentHex(genre: String): Long {
    val g = genre.lowercase()
    return when {
        "k-pop" in g || "pop" in g -> 0xFFFF5E8EL
        "electronic" in g || "dance" in g || "synth" in g -> 0xFF3BE4FFL
        "hip-hop" in g || "rap" in g || "r&b" in g -> 0xFF9B7BFFL
        "rock" in g || "alternative" in g || "indie" in g -> 0xFFFFB24DL
        "jazz" in g || "ambient" in g || "classical" in g -> 0xFF38E8A5L
        else -> 0xFF6B8AFFL
    }
}

fun LrcLibResponse.toLyricsResult(fallbackTitle: String, fallbackArtist: String): LyricsResult? {
    val synced = syncedLyrics?.takeIf { it.isNotBlank() }?.let(::parseLrc) ?: emptyList()
    val plain = plainLyrics.orEmpty().trim()
    val isInstrumental = instrumental == true
    if (synced.isEmpty() && plain.isEmpty() && !isInstrumental) return null
    return LyricsResult(
        trackTitle = trackName?.takeIf { it.isNotBlank() } ?: fallbackTitle,
        artist = artistName?.takeIf { it.isNotBlank() } ?: fallbackArtist,
        isSynced = synced.isNotEmpty(),
        syncedLines = synced,
        plainLyrics = plain,
        sourceLabel = "LRCLIB",
        instrumental = isInstrumental
    )
}

private val LRC_LINE_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")

fun parseLrc(rawLrc: String): List<LyricLine> {
    val lines = mutableListOf<LyricLine>()
    rawLrc.lineSequence().forEach { line ->
        val match = LRC_LINE_REGEX.matchEntire(line.trim()) ?: return@forEach
        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
        val fracRaw = match.groupValues[3]
        val millis = when (fracRaw.length) {
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            3 -> fracRaw.toLongOrNull() ?: 0L
            else -> 0L
        }
        val text = match.groupValues[4].trim()
        if (text.isNotEmpty()) {
            lines.add(LyricLine(timeMs = (minutes * 60_000L) + (seconds * 1_000L) + millis, text = text))
        }
    }
    return lines.sortedBy { it.timeMs }
}
