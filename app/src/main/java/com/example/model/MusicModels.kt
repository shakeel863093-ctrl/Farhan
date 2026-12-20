package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MuseAmber
import com.example.ui.theme.MuseCyan
import com.example.ui.theme.MuseEmerald
import com.example.ui.theme.MuseIndigo
import com.example.ui.theme.MuseRose
import com.example.ui.theme.MuseViolet

enum class NavTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library"),
    PLAYLISTS("Playlists"),
    MUSE_AI("Muse AI"),
    SETTINGS("Settings")
}

enum class TrackSource(val label: String, val isFullTrack: Boolean) {
    LOCAL_FULL("LOCAL • FULL", true),
    AUDIUS_FULL("FULL STREAM", true),
    ITUNES_PREVIEW("30s PREVIEW", false),
    CURATED_REF("EXTERNAL LINK", false)
}

enum class RepeatMode { OFF, ALL, ONE }

enum class SearchFilter(val label: String) {
    ALL("All"),
    FULL_SONGS("Full Songs"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists"),
    LOCAL("Local")
}

enum class ThemeMode(val label: String) {
    DYNAMIC("Dynamic from Song"),
    OBSIDIAN("Obsidian Glass"),
    AMOLED("AMOLED Pure Black")
}

enum class AccentPreset(val label: String, val primary: Color, val secondary: Color) {
    CYAN("Electric Cyan", MuseCyan, MuseViolet),
    ROSE("Velvet Rose", MuseRose, MuseAmber),
    EMERALD("Jade Pulse", MuseEmerald, MuseCyan),
    AMBER("Amber Dusk", MuseAmber, MuseRose),
    INDIGO("Deep Indigo", MuseIndigo, MuseCyan)
}

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String = "",
    val artworkResName: String = "",
    val mediaUri: String = "",
    val previewUrl: String = "",
    val externalUrl: String = "",
    val language: String = "Multi",
    val genre: String = "Music",
    val sourceType: TrackSource = TrackSource.ITUNES_PREVIEW,
    val dominantColorHex: Long = 0xFF3BE4FFL,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L
) {
    val playableUrl: String
        get() = when (sourceType) {
            TrackSource.LOCAL_FULL -> mediaUri
            TrackSource.AUDIUS_FULL -> previewUrl
            TrackSource.ITUNES_PREVIEW -> previewUrl
            TrackSource.CURATED_REF -> previewUrl
        }

    val canPlayInline: Boolean
        get() = playableUrl.isNotBlank()
}

@Immutable
data class PlaylistSummary(
    val id: String,
    val name: String,
    val description: String,
    val mood: String,
    val language: String,
    val trackCount: Int,
    val coverArtworkUrl: String = "",
    val coverResName: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Immutable
data class MoodCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val searchQuery: String,
    val accent: Color,
    val secondaryAccent: Color,
    val resName: String
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String
)

@Immutable
data class LyricsResult(
    val trackTitle: String,
    val artist: String,
    val isSynced: Boolean,
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String = "",
    val sourceLabel: String = "LRCLIB",
    val instrumental: Boolean = false
)

@Immutable
data class MuseRecommendation(
    val title: String,
    val artist: String,
    val language: String,
    val mood: String,
    val reason: String,
    val matchedTrack: Track? = null,
    val isMatching: Boolean = false
)

@Immutable
data class TopArtistStat(
    val artist: String,
    val plays: Int
)

@Immutable
data class LanguageStat(
    val language: String,
    val plays: Int
)

@Immutable
data class DailyPlayPoint(
    val dayLabel: String,
    val plays: Int
)

@Immutable
data class ListeningInsights(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val uniqueArtists: Int = 0,
    val topArtists: List<TopArtistStat> = emptyList(),
    val topLanguages: List<LanguageStat> = emptyList(),
    val mostPlayedTracks: List<Track> = emptyList(),
    val recentTrend: List<DailyPlayPoint> = emptyList()
)

sealed interface AsyncState<out T> {
    data object Idle : AsyncState<Nothing>
    data object Loading : AsyncState<Nothing>
    data class Streaming(val message: String) : AsyncState<Nothing>
    data class Success<T>(val data: T) : AsyncState<T>
    data class Error(val message: String) : AsyncState<Nothing>
}

val SUPPORTED_LANGUAGES = listOf(
    "English", "Hindi", "Urdu", "Korean", "Japanese",
    "Spanish", "Arabic", "French", "Punjabi", "Tamil", "Turkish"
)

val MOOD_OPTIONS = listOf(
    "Midnight", "Chill", "Energy", "Focus", "Heartbreak", "Lo-Fi", "Workout", "Dreamy"
)

val DEFAULT_MOOD_COLLECTIONS = listOf(
    MoodCollection(
        id = "midnight",
        title = "Midnight Glass",
        subtitle = "Nocturnal synth, R&B & rain vibes",
        searchQuery = "midnight chill synthwave r&b",
        accent = MuseCyan,
        secondaryAccent = MuseIndigo,
        resName = "img_album_midnight"
    ),
    MoodCollection(
        id = "sunset",
        title = "Velvet Dusk",
        subtitle = "Warm acoustic, soul & golden hour",
        searchQuery = "warm acoustic indie soul",
        accent = MuseAmber,
        secondaryAccent = MuseRose,
        resName = "img_album_sunset"
    ),
    MoodCollection(
        id = "lofi",
        title = "Emerald Focus",
        subtitle = "Deep lo-fi beats & ambient clarity",
        searchQuery = "lofi hip hop instrumental study",
        accent = MuseEmerald,
        secondaryAccent = MuseCyan,
        resName = "img_album_lofi"
    ),
    MoodCollection(
        id = "global_pop",
        title = "Global Pulse",
        subtitle = "Hits across Korean, Hindi, Latin & Pop",
        searchQuery = "top global hits pop",
        accent = MuseViolet,
        secondaryAccent = MuseRose,
        resName = "img_hero_ambient"
    )
)
