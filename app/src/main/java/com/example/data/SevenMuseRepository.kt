package com.example.data

import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.SevenMuseDao
import com.example.data.local.TrackEntity
import com.example.data.remote.AUDIUS_BASE_URL
import com.example.data.remote.AUDIUS_FALLBACK_URL
import com.example.data.remote.MusicNetworkClient
import com.example.data.remote.toDomainTrack
import com.example.data.remote.toLyricsResult
import com.example.model.DailyPlayPoint
import com.example.model.LanguageStat
import com.example.model.ListeningInsights
import com.example.model.LyricsResult
import com.example.model.PlaylistSummary
import com.example.model.TopArtistStat
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class SevenMuseRepository(private val dao: SevenMuseDao) {

    val localTracks: Flow<List<Track>> = dao.observeLocalTracks().map { list -> list.map { it.toDomain() } }
    val favoriteTracks: Flow<List<Track>> = dao.observeFavoriteTracks().map { list -> list.map { it.toDomain() } }
    val recentlyPlayed: Flow<List<Track>> = dao.observeRecentlyPlayed().map { list -> list.map { it.toDomain() } }
    val allSavedTracks: Flow<List<Track>> = dao.observeAllTracks().map { list -> list.map { it.toDomain() } }

    val playlists: Flow<List<PlaylistSummary>> = combine(
        dao.observeAllPlaylists(),
        dao.observeAllPlaylistRefs(),
        dao.observeAllTracks()
    ) { playlists, refs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { pl ->
            val plRefs = refsByPlaylist[pl.id].orEmpty()
            val firstTrack = plRefs.firstOrNull()?.let { trackMap[it.trackId] }
            PlaylistSummary(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                mood = pl.mood,
                language = pl.language,
                trackCount = plRefs.size,
                coverArtworkUrl = firstTrack?.artworkUrl.orEmpty(),
                coverResName = firstTrack?.artworkResName.orEmpty(),
                createdAt = pl.createdAt,
                updatedAt = pl.updatedAt
            )
        }
    }

    val insights: Flow<ListeningInsights> = combine(
        dao.observeListeningHistory(),
        dao.observeMostPlayed()
    ) { history, mostPlayed ->
        if (history.isEmpty()) {
            ListeningInsights()
        } else {
            val totalPlays = history.size
            val totalMinutes = (history.sumOf { it.durationListenedMs } / 60_000L).toInt().coerceAtLeast(1)
            val topArtists = history.groupingBy { it.artist }.eachCount()
                .entries.sortedByDescending { it.value }.take(5)
                .map { TopArtistStat(it.key, it.value) }
            val topLanguages = history.groupingBy { it.language.ifBlank { "Multi" } }.eachCount()
                .entries.sortedByDescending { it.value }.take(5)
                .map { LanguageStat(it.key, it.value) }

            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val cal = Calendar.getInstance()
            val trendBuckets = LinkedHashMap<String, Int>()
            for (i in 6 downTo 0) {
                cal.timeInMillis = System.currentTimeMillis()
                cal.add(Calendar.DAY_OF_YEAR, -i)
                val key = dayFormat.format(cal.time)
                trendBuckets[key] = 0
            }
            history.forEach { ev ->
                val day = dayFormat.format(ev.playedAt)
                if (day in trendBuckets) {
                    trendBuckets[day] = (trendBuckets[day] ?: 0) + 1
                }
            }

            ListeningInsights(
                totalPlays = totalPlays,
                totalMinutes = totalMinutes,
                uniqueArtists = history.map { it.artist }.distinct().size,
                topArtists = topArtists,
                topLanguages = topLanguages,
                mostPlayedTracks = mostPlayed.map { it.toDomain() },
                recentTrend = trendBuckets.map { DailyPlayPoint(it.key, it.value) }
            )
        }
    }

    fun observeTracksForPlaylist(playlistId: String): Flow<List<Track>> {
        return dao.observeTracksForPlaylist(playlistId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun getTrackIdsForPlaylist(playlistId: String): List<String> {
        return dao.getTrackIdsForPlaylist(playlistId)
    }

    suspend fun saveImportedTracks(tracks: List<Track>) {
        tracks.forEach { dao.upsertTrack(it.toEntity()) }
    }

    suspend fun ensureTrackSaved(track: Track) {
        dao.insertTrackIfMissing(track.toEntity())
    }

    suspend fun toggleFavorite(track: Track): Boolean {
        val existing = dao.getTrackById(track.id)
        val newState = !(existing?.isFavorite ?: track.isFavorite)
        if (existing == null) {
            dao.upsertTrack(track.copy(isFavorite = newState).toEntity())
        } else {
            dao.setFavorite(track.id, newState)
        }
        return newState
    }

    suspend fun recordPlay(track: Track, saveHistory: Boolean) {
        ensureTrackSaved(track)
        val now = System.currentTimeMillis()
        dao.incrementPlayCount(track.id, now)
        if (saveHistory) {
            val listened = when (track.sourceType) {
                TrackSource.LOCAL_FULL,
                TrackSource.AUDIUS_FULL -> track.durationMs.coerceAtLeast(30_000L)
                TrackSource.ITUNES_PREVIEW -> 30_000L
                TrackSource.CURATED_REF -> 15_000L
            }
            dao.insertListeningEvent(
                ListeningHistoryEntity(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    language = track.language,
                    genre = track.genre,
                    durationListenedMs = listened,
                    playedAt = now
                )
            )
        }
    }

    suspend fun updateTrackColor(trackId: String, colorHex: Long) {
        dao.updateTrackColor(trackId, colorHex)
    }

    suspend fun createPlaylist(name: String, description: String, mood: String, language: String): PlaylistSummary {
        val now = System.currentTimeMillis()
        val id = "pl_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val entity = PlaylistEntity(
            id = id,
            name = name.trim().take(80).ifBlank { "My Playlist" },
            description = description.trim().take(300),
            mood = mood.trim().take(40).ifBlank { "Chill" },
            language = language.trim().take(40).ifBlank { "Multi" },
            createdAt = now,
            updatedAt = now
        )
        dao.upsertPlaylist(entity)
        return PlaylistSummary(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            mood = entity.mood,
            language = entity.language,
            trackCount = 0,
            createdAt = now,
            updatedAt = now
        )
    }

    suspend fun renamePlaylist(id: String, name: String, description: String, mood: String, language: String) {
        dao.renamePlaylist(
            id = id,
            name = name.trim().take(80).ifBlank { "Untitled Playlist" },
            description = description.trim().take(300),
            mood = mood.trim().take(40),
            language = language.trim().take(40),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deletePlaylist(id: String) {
        dao.clearPlaylistRefs(id)
        dao.deletePlaylist(id)
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) {
        ensureTrackSaved(track)
        val existingIds = dao.getTrackIdsForPlaylist(playlistId)
        dao.addTrackToPlaylist(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = track.id,
                position = existingIds.size,
                addedAt = System.currentTimeMillis()
            )
        )
        dao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
        dao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun clearListeningHistory() {
        dao.clearListeningHistory()
    }

    suspend fun fetchAudiusTrending(limit: Int = 16): List<Track> = withContext(Dispatchers.IO) {
        try {
            MusicNetworkClient.audiusApi.getTrending(limit = limit).data
                .mapNotNull { it.toDomainTrack(AUDIUS_BASE_URL) }
        } catch (_: Exception) {
            MusicNetworkClient.audiusFallbackApi.getTrending(limit = limit).data
                .mapNotNull { it.toDomainTrack(AUDIUS_FALLBACK_URL) }
        }
    }

    suspend fun searchAudius(query: String, limit: Int = 18): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        try {
            MusicNetworkClient.audiusApi.searchTracks(query = clean, limit = limit).data
                .mapNotNull { it.toDomainTrack(AUDIUS_BASE_URL) }
        } catch (_: Exception) {
            MusicNetworkClient.audiusFallbackApi.searchTracks(query = clean, limit = limit).data
                .mapNotNull { it.toDomainTrack(AUDIUS_FALLBACK_URL) }
        }
    }

    suspend fun searchItunes(query: String, languageHint: String = "Multi", limit: Int = 25): List<Track> =
        withContext(Dispatchers.IO) {
            val effectiveQuery = if (languageHint != "All" && languageHint != "Multi" && !query.contains(languageHint, ignoreCase = true)) {
                "$query $languageHint"
            } else {
                query
            }.trim()
            if (effectiveQuery.isBlank()) return@withContext emptyList()
            val response = MusicNetworkClient.itunesApi.search(term = effectiveQuery, limit = limit)
            response.results.mapNotNull { it.toDomainTrack(languageHint) }
        }

    suspend fun fetchLyrics(track: Track): LyricsResult? = withContext(Dispatchers.IO) {
        val cleanTitle = track.title
            .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), "")
            .replace(Regex("""\s*-\s*(official|lyrics|audio|video|remix|slowed|reverb|single|explicit|clean).*$""", RegexOption.IGNORE_CASE), "")
            .substringBefore("|")
            .trim()
            .ifBlank { track.title.trim() }
        val cleanArtist = track.artist
            .split(",", "&", "feat.", "ft.", "x ", "X ")
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .ifBlank { track.artist.trim() }

        var plainFallback: LyricsResult? = null

        try {
            val exact = MusicNetworkClient.lrcLibApi.getLyrics(
                trackName = cleanTitle,
                artistName = cleanArtist,
                albumName = track.album.takeIf { it.isNotBlank() && !it.contains("Audius", ignoreCase = true) && !it.contains("Local Video", ignoreCase = true) }
            )
            exact.toLyricsResult(track.title, track.artist)?.let { res ->
                if (res.isSynced) return@withContext res
                plainFallback = res
            }
        } catch (_: Exception) {
            // Fall through to LRCLIB search endpoint
        }

        // Search endpoint: strongly prefer synchronized lyrics over plain lyrics
        try {
            val matches = MusicNetworkClient.lrcLibApi.searchLyrics(
                trackName = cleanTitle,
                artistName = cleanArtist
            )
            matches.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                ?.toLyricsResult(track.title, track.artist)
                ?.let { return@withContext it }
            if (plainFallback == null) {
                plainFallback = matches.firstOrNull { !it.plainLyrics.isNullOrBlank() || it.instrumental == true }
                    ?.toLyricsResult(track.title, track.artist)
            }
        } catch (_: Exception) {}

        // Broader title-only fallback for indie / remix tracks with differing artist credits
        if (plainFallback == null) {
            try {
                val broader = MusicNetworkClient.lrcLibApi.searchLyrics(
                    trackName = cleanTitle,
                    artistName = ""
                )
                broader.firstOrNull {
                    !it.syncedLyrics.isNullOrBlank() &&
                        it.artistName.orEmpty().contains(cleanArtist.take(5), ignoreCase = true)
                }?.toLyricsResult(track.title, track.artist)?.let { return@withContext it }
            } catch (_: Exception) {}
        }

        plainFallback
    }
}

fun TrackEntity.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    artworkResName = artworkResName,
    mediaUri = mediaUri,
    previewUrl = previewUrl,
    externalUrl = externalUrl,
    language = language,
    genre = genre,
    sourceType = TrackSource.entries.firstOrNull { it.name == sourceType } ?: TrackSource.ITUNES_PREVIEW,
    dominantColorHex = dominantColorHex,
    isFavorite = isFavorite,
    playCount = playCount,
    lastPlayedAt = lastPlayedAt
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    artworkResName = artworkResName,
    mediaUri = mediaUri,
    previewUrl = previewUrl,
    externalUrl = externalUrl,
    language = language,
    genre = genre,
    sourceType = sourceType.name,
    dominantColorHex = dominantColorHex,
    isFavorite = isFavorite,
    playCount = playCount,
    lastPlayedAt = lastPlayedAt
)
