package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MuseAiRepository
import com.example.data.SevenMuseRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.SevenMuseDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.model.AccentPreset
import com.example.model.AsyncState
import com.example.model.DEFAULT_MOOD_COLLECTIONS
import com.example.model.ListeningInsights
import com.example.model.LyricsResult
import com.example.model.MoodCollection
import com.example.model.MuseRecommendation
import com.example.model.NavTab
import com.example.model.PlaylistSummary
import com.example.model.SearchFilter
import com.example.model.ThemeMode
import com.example.model.Track
import com.example.model.TrackSource
import com.example.player.ArtworkColorExtractor
import com.example.player.LocalAudioImporter
import com.example.player.PlayerState
import com.example.player.SevenMusePlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.data.remote.parseLrc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeFeedState(
    val fullStreamTracks: List<Track> = emptyList(),
    val popularTracks: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val dailyMix: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class MuseAiUiState(
    val selectedMood: String = "Midnight",
    val selectedLanguages: Set<String> = setOf("English", "Hindi", "Korean"),
    val customPrompt: String = "",
    val headline: String = "",
    val state: AsyncState<List<MuseRecommendation>> = AsyncState.Idle
)

class SevenMuseViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = SevenMuseDatabase.getInstance(application)
    private val repository = SevenMuseRepository(database.dao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val museAiRepo = MuseAiRepository()
    private val cloudSyncRepo by lazy { CloudSyncRepository(application) }

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val player = SevenMusePlayer(
        context = application,
        onTrackStarted = { track ->
            viewModelScope.launch {
                repository.recordPlay(track, preferences.value.saveListeningHistory)
            }
            extractDynamicColorIfNeeded(track)
        },
        isAutoPlayNextEnabled = { preferences.value.autoPlayNext }
    )

    val playerState: StateFlow<PlayerState> = player.state
    val localTracks: StateFlow<List<Track>> = repository.localTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentlyPlayed: StateFlow<List<Track>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val insights: StateFlow<ListeningInsights> = repository.insights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningInsights())

    val favoriteIds: StateFlow<Set<String>> = favoriteTracks
        .combine(MutableStateFlow(Unit)) { list, _ -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _activeTab = MutableStateFlow(NavTab.HOME)
    val activeTab: StateFlow<NavTab> = _activeTab.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _isLyricsVisible = MutableStateFlow(false)
    val isLyricsVisible: StateFlow<Boolean> = _isLyricsVisible.asStateFlow()

    private val _isQueueVisible = MutableStateFlow(false)
    val isQueueVisible: StateFlow<Boolean> = _isQueueVisible.asStateFlow()

    private val _homeFeed = MutableStateFlow(HomeFeedState())
    val homeFeed: StateFlow<HomeFeedState> = _homeFeed.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchLanguage = MutableStateFlow("All")
    val searchLanguage: StateFlow<String> = _searchLanguage.asStateFlow()

    private val _searchState = MutableStateFlow<AsyncState<List<Track>>>(AsyncState.Idle)
    val searchState: StateFlow<AsyncState<List<Track>>> = _searchState.asStateFlow()

    private val _lyricsState = MutableStateFlow<AsyncState<LyricsResult>>(AsyncState.Idle)
    val lyricsState: StateFlow<AsyncState<LyricsResult>> = _lyricsState.asStateFlow()

    private val _lyricsOffsetMs = MutableStateFlow(0L)
    val lyricsOffsetMs: StateFlow<Long> = _lyricsOffsetMs.asStateFlow()

    private var lyricsJob: Job? = null
    private var lastLyricsTrackId: String? = null

    private val _museAiState = MutableStateFlow(MuseAiUiState())
    val museAiState: StateFlow<MuseAiUiState> = _museAiState.asStateFlow()

    private val _dynamicAccent = MutableStateFlow(AccentPreset.CYAN.primary)
    val dynamicAccent: StateFlow<Color> = _dynamicAccent.asStateFlow()

    private val _dynamicSecondary = MutableStateFlow(AccentPreset.CYAN.secondary)
    val dynamicSecondary: StateFlow<Color> = _dynamicSecondary.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow<String?>(null)
    val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _selectedPlaylist = MutableStateFlow<PlaylistSummary?>(null)
    val selectedPlaylist: StateFlow<PlaylistSummary?> = _selectedPlaylist.asStateFlow()

    init {
        loadHomeFeeds()
    }

    fun selectTab(tab: NavTab) {
        _activeTab.value = tab
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
        if (!expanded) {
            _isLyricsVisible.value = false
            _isQueueVisible.value = false
        }
    }

    fun openLyrics() {
        val track = playerState.value.currentTrack ?: return
        _isLyricsVisible.value = true
        if (lastLyricsTrackId != track.id || _lyricsState.value is AsyncState.Idle || _lyricsState.value is AsyncState.Error) {
            loadLyricsFor(track)
        }
    }

    fun openLyricsDirectly() {
        val track = playerState.value.currentTrack ?: return
        _isPlayerExpanded.value = true
        _isLyricsVisible.value = true
        if (lastLyricsTrackId != track.id || _lyricsState.value is AsyncState.Idle || _lyricsState.value is AsyncState.Error) {
            loadLyricsFor(track)
        }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        _lyricsOffsetMs.update { (it + deltaMs).coerceIn(-10_000L, 10_000L) }
    }

    fun resetLyricsOffset() {
        _lyricsOffsetMs.value = 0L
    }

    fun importLrcFile(uri: Uri) {
        val track = playerState.value.currentTrack ?: return
        viewModelScope.launch {
            try {
                val rawText = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        .orEmpty()
                }
                if (rawText.isBlank()) {
                    _toastMessages.tryEmit("Selected lyrics file is empty.")
                    return@launch
                }
                val parsed = parseLrc(rawText)
                _lyricsState.value = AsyncState.Success(
                    LyricsResult(
                        trackTitle = track.title,
                        artist = track.artist,
                        isSynced = parsed.isNotEmpty(),
                        syncedLines = parsed,
                        plainLyrics = rawText.trim(),
                        sourceLabel = "LOCAL .LRC"
                    )
                )
                _toastMessages.tryEmit(
                    if (parsed.isNotEmpty()) "Loaded ${parsed.size} synced lyric lines!" else "Loaded plain lyrics file."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SevenMuseVM", "Failed to read .LRC file", e)
                _toastMessages.tryEmit("Could not read lyrics file.")
            }
        }
    }

    fun closeLyrics() {
        _isLyricsVisible.value = false
    }

    fun setQueueVisible(visible: Boolean) {
        _isQueueVisible.value = visible
    }

    fun selectPlaylist(playlist: PlaylistSummary?) {
        _selectedPlaylist.value = playlist
    }

    fun observeTracksForPlaylist(playlistId: String): Flow<List<Track>> {
        return repository.observeTracksForPlaylist(playlistId)
    }

    fun loadHomeFeeds() {
        viewModelScope.launch {
            _homeFeed.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val primaryLang = preferences.value.preferredLanguages.firstOrNull() ?: "English"
                val audiusDeferred = async {
                    try { repository.fetchAudiusTrending(limit = 14) } catch (_: Exception) { emptyList() }
                }
                val popularDeferred = async {
                    try { repository.searchItunes("top hits pop", "All", limit = 12) } catch (_: Exception) { emptyList() }
                }
                val releasesDeferred = async {
                    try { repository.searchItunes("new music 2025 2026", primaryLang, limit = 12) } catch (_: Exception) { emptyList() }
                }
                val mixDeferred = async {
                    try { repository.searchItunes("chill night ambient acoustic", "All", limit = 10) } catch (_: Exception) { emptyList() }
                }

                val fullStreams = audiusDeferred.await()
                val popular = popularDeferred.await()
                val releases = releasesDeferred.await()
                val mix = mixDeferred.await()

                val allEmpty = fullStreams.isEmpty() && popular.isEmpty() && releases.isEmpty() && mix.isEmpty()
                _homeFeed.value = HomeFeedState(
                    fullStreamTracks = fullStreams,
                    popularTracks = popular,
                    newReleases = releases,
                    dailyMix = mix,
                    isLoading = false,
                    errorMessage = if (allEmpty) {
                        "Could not load online discovery feeds. Your local music & playlists still work offline."
                    } else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SevenMuseVM", "Failed to load home discovery feeds", e)
                _homeFeed.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Could not load online discovery feed. Your local music & playlists still work offline."
                    )
                }
            }
        }
    }

    fun openMoodCollection(collection: MoodCollection) {
        _searchQuery.value = collection.searchQuery
        _searchFilter.value = SearchFilter.SONGS
        _searchLanguage.value = "All"
        _activeTab.value = NavTab.SEARCH
        performSearch(collection.searchQuery)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun updateSearchLanguage(language: String) {
        _searchLanguage.value = language
        if (_searchQuery.value.isNotBlank()) {
            performSearch(_searchQuery.value)
        } else if (language != "All") {
            performSearch("$language hits")
        }
    }

    fun performSearch(overrideQuery: String? = null) {
        val raw = (overrideQuery ?: _searchQuery.value).trim()
        if (raw.isBlank() && _searchLanguage.value == "All") {
            _searchState.value = AsyncState.Idle
            return
        }
        val query = if (raw.isBlank()) "${_searchLanguage.value} popular music" else raw
        _searchQuery.value = raw
        viewModelScope.launch {
            _searchState.value = AsyncState.Loading
            try {
                val audiusDeferred = async {
                    try { repository.searchAudius(query, limit = 15) } catch (_: Exception) { emptyList() }
                }
                val itunesDeferred = async {
                    try { repository.searchItunes(query, _searchLanguage.value, limit = 20) } catch (_: Exception) { emptyList() }
                }
                val fullStreams = audiusDeferred.await()
                val previews = itunesDeferred.await()
                val combined = fullStreams + previews
                _searchState.value = if (combined.isEmpty()) {
                    AsyncState.Success(emptyList())
                } else {
                    AsyncState.Success(combined)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SevenMuseVM", "Search failed", e)
                _searchState.value = AsyncState.Error(
                    "Search could not reach the music catalog. Check your connection and retry."
                )
            }
        }
    }

    fun playTrack(track: Track, queue: List<Track>? = null) {
        if (lastLyricsTrackId != track.id) {
            _lyricsOffsetMs.value = 0L
        }
        player.playTrack(track, queue)
        applyTrackColorImmediate(track)
        loadLyricsFor(track, silent = !_isLyricsVisible.value)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val startTrack = tracks[startIndex.coerceIn(tracks.indices)]
        if (lastLyricsTrackId != startTrack.id) {
            _lyricsOffsetMs.value = 0L
        }
        player.playQueue(tracks, startIndex)
        applyTrackColorImmediate(startTrack)
        loadLyricsFor(startTrack, silent = !_isLyricsVisible.value)
    }

    fun importAndPlayLocalVideo(uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                try {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                val videoTrack = withContext(Dispatchers.IO) {
                    val retriever = MediaMetadataRetriever()
                    var title = "Local Music Video"
                    var artist = "Local Video"
                    var durationMs = 0L
                    var coverUri = ""
                    try {
                        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx >= 0) {
                                    title = c.getString(nameIdx)?.substringBeforeLast(".")?.trim().orEmpty().ifBlank { title }
                                }
                            }
                        }
                        retriever.setDataSource(app, uri)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                            ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
                        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        val embedded = retriever.embeddedPicture
                        if (embedded != null && embedded.isNotEmpty()) {
                            val dir = java.io.File(app.cacheDir, "covers").apply { mkdirs() }
                            val file = java.io.File(dir, "vid_${uri.toString().hashCode().toUInt()}.jpg")
                            file.writeBytes(embedded)
                            coverUri = Uri.fromFile(file).toString()
                        }
                    } catch (_: Exception) {
                    } finally {
                        try { retriever.release() } catch (_: Exception) {}
                    }
                    Track(
                        id = "video_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                        title = title,
                        artist = artist,
                        album = "Local Video",
                        durationMs = durationMs,
                        artworkUrl = coverUri,
                        mediaUri = uri.toString(),
                        language = "Local",
                        genre = "Music Video",
                        sourceType = TrackSource.LOCAL_FULL,
                        dominantColorHex = 0xFF3BE4FFL
                    )
                }

                repository.saveImportedTracks(listOf(videoTrack))
                _isLyricsVisible.value = false
                _isPlayerExpanded.value = true
                playTrack(videoTrack)
                _toastMessages.tryEmit("Playing local video: ${videoTrack.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SevenMuseVM", "Local video import failed", e)
                _toastMessages.tryEmit("Could not open selected video.")
            }
        }
    }

    fun addToQueue(track: Track) {
        player.addToQueue(track)
        _toastMessages.tryEmit("Added \"${track.title}\" to queue")
    }

    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            try {
                val imported = LocalAudioImporter.importAudioUris(getApplication(), uris)
                if (imported.isNotEmpty()) {
                    repository.saveImportedTracks(imported)
                    _toastMessages.tryEmit("Imported ${imported.size} local track${if (imported.size > 1) "s" else ""} to Library")
                } else {
                    _toastMessages.tryEmit("No playable audio files found in selection.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SevenMuseVM", "Local audio import failed", e)
                _toastMessages.tryEmit("Import failed: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val nowFav = repository.toggleFavorite(track)
            _toastMessages.tryEmit(if (nowFav) "Saved to Favorites" else "Removed from Favorites")
            // Optional cloud mirror when signed in
            if (Firebase.auth.currentUser != null) {
                if (nowFav) {
                    cloudSyncRepo.pushFavorite(track.copy(isFavorite = true))
                } else {
                    cloudSyncRepo.removeFavorite(track.id)
                }
            }
        }
    }

    fun createPlaylist(name: String, description: String, mood: String, language: String) {
        viewModelScope.launch {
            val created = repository.createPlaylist(name, description, mood, language)
            _toastMessages.tryEmit("Created playlist \"${created.name}\"")
            if (Firebase.auth.currentUser != null) {
                cloudSyncRepo.pushPlaylist(created, emptyList())
            }
        }
    }

    fun renamePlaylist(id: String, name: String, description: String, mood: String, language: String) {
        viewModelScope.launch {
            repository.renamePlaylist(id, name, description, mood, language)
            _selectedPlaylist.value = _selectedPlaylist.value?.let {
                if (it.id == id) it.copy(name = name, description = description, mood = mood, language = language) else it
            }
            _toastMessages.tryEmit("Updated playlist")
            if (Firebase.auth.currentUser != null) {
                val trackIds = repository.getTrackIdsForPlaylist(id)
                val summary = playlists.value.firstOrNull { it.id == id }
                    ?.copy(name = name, description = description, mood = mood, language = language)
                if (summary != null) cloudSyncRepo.pushPlaylist(summary, trackIds)
            }
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
            if (_selectedPlaylist.value?.id == id) _selectedPlaylist.value = null
            _toastMessages.tryEmit("Deleted playlist")
            if (Firebase.auth.currentUser != null) {
                cloudSyncRepo.deleteCloudPlaylist(id)
            }
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            val plName = playlists.value.firstOrNull { it.id == playlistId }?.name ?: "playlist"
            _toastMessages.tryEmit("Added to $plName")
            if (Firebase.auth.currentUser != null) {
                val summary = playlists.value.firstOrNull { it.id == playlistId }
                val ids = repository.getTrackIdsForPlaylist(playlistId)
                if (summary != null) cloudSyncRepo.pushPlaylist(summary, ids)
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            if (Firebase.auth.currentUser != null) {
                val summary = playlists.value.firstOrNull { it.id == playlistId }
                val ids = repository.getTrackIdsForPlaylist(playlistId)
                if (summary != null) cloudSyncRepo.pushPlaylist(summary, ids)
            }
        }
    }

    fun loadLyricsFor(track: Track, silent: Boolean = false) {
        lyricsJob?.cancel()
        lastLyricsTrackId = track.id
        lyricsJob = viewModelScope.launch {
            if (!silent || _lyricsState.value !is AsyncState.Loading) {
                _lyricsState.value = AsyncState.Loading
            }
            try {
                val result = repository.fetchLyrics(track)
                if (lastLyricsTrackId != track.id) return@launch
                if (result != null) {
                    _lyricsState.value = AsyncState.Success(result)
                } else {
                    _lyricsState.value = AsyncState.Error(
                        "No verified lyrics found on LRCLIB for \"${track.title}\" by ${track.artist}."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (lastLyricsTrackId != track.id) return@launch
                Log.w("SevenMuseVM", "Lyrics lookup failed", e)
                _lyricsState.value = AsyncState.Error(
                    "Unable to fetch lyrics right now. Check your internet connection."
                )
            }
        }
    }

    // Muse AI
    fun setMuseMood(mood: String) {
        _museAiState.update { it.copy(selectedMood = mood) }
    }

    fun toggleMuseLanguage(language: String) {
        _museAiState.update { current ->
            val next = if (language in current.selectedLanguages && current.selectedLanguages.size > 1) {
                current.selectedLanguages - language
            } else {
                current.selectedLanguages + language
            }
            current.copy(selectedLanguages = next)
        }
    }

    fun setMusePrompt(prompt: String) {
        _museAiState.update { it.copy(customPrompt = prompt) }
    }

    fun requestMuseRecommendations() {
        val current = _museAiState.value
        viewModelScope.launch {
            _museAiState.update { it.copy(state = AsyncState.Loading) }
            try {
                val favArtists = (favoriteTracks.value.map { it.artist } +
                    insights.value.topArtists.map { it.artist }).distinct()
                val recentTitles = recentlyPlayed.value.map { "${it.title} by ${it.artist}" }
                val languages = current.selectedLanguages.toList()
                    .ifEmpty { preferences.value.preferredLanguages.toList() }

                val batch = museAiRepo.getRecommendations(
                    selectedMood = current.selectedMood,
                    selectedLanguages = languages,
                    favoriteArtists = favArtists,
                    recentlyPlayedTitles = recentTitles,
                    customPrompt = current.customPrompt,
                    onStreamingHint = { hint ->
                        _museAiState.update { it.copy(state = AsyncState.Streaming(hint)) }
                    }
                )
                _museAiState.update {
                    it.copy(
                        headline = batch.headline,
                        state = AsyncState.Success(batch.recommendations)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("SevenMuseVM", "Muse AI timed out", e)
                _museAiState.update {
                    it.copy(state = AsyncState.Error("Muse AI timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SevenMuseVM", "Muse AI failed", e)
                _museAiState.update {
                    it.copy(
                        state = AsyncState.Error(
                            e.localizedMessage ?: "Muse AI could not generate recommendations right now."
                        )
                    )
                }
            }
        }
    }

    fun findAndPlayRecommendation(index: Int, rec: MuseRecommendation) {
        val currentSuccess = _museAiState.value.state as? AsyncState.Success ?: return
        val existingMatch = rec.matchedTrack
        if (existingMatch != null) {
            playTrack(existingMatch)
            return
        }

        val updated = currentSuccess.data.toMutableList()
        if (index !in updated.indices) return
        updated[index] = rec.copy(isMatching = true)
        _museAiState.update { it.copy(state = AsyncState.Success(updated)) }

        viewModelScope.launch {
            try {
                val fullMatches = try {
                    repository.searchAudius("${rec.title} ${rec.artist}", limit = 3)
                } catch (_: Exception) { emptyList() }
                val bestFull = fullMatches.firstOrNull {
                    it.title.contains(rec.title.take(8), ignoreCase = true)
                }
                val best = bestFull ?: repository.searchItunes("${rec.title} ${rec.artist}", "All", limit = 3).firstOrNull()
                val refreshed = (_museAiState.value.state as? AsyncState.Success)?.data?.toMutableList()
                if (refreshed != null && index in refreshed.indices) {
                    refreshed[index] = rec.copy(matchedTrack = best, isMatching = false)
                    _museAiState.update { it.copy(state = AsyncState.Success(refreshed)) }
                }
                if (best != null) {
                    playTrack(best)
                } else {
                    _toastMessages.tryEmit("No stream found. Try opening \"${rec.title}\" in Spotify or YouTube Music.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val refreshed = (_museAiState.value.state as? AsyncState.Success)?.data?.toMutableList()
                if (refreshed != null && index in refreshed.indices) {
                    refreshed[index] = rec.copy(isMatching = false)
                    _museAiState.update { it.copy(state = AsyncState.Success(refreshed)) }
                }
                _toastMessages.tryEmit("Lookup failed. Check connection or open externally.")
            }
        }
    }

    // Cloud Sync (Optional, only when signed in with Google)
    fun syncWithCloudNow() {
        val user = Firebase.auth.currentUser
        if (user == null) {
            _cloudSyncStatus.value = "Sign in with Google to sync playlists & favorites."
            return
        }
        viewModelScope.launch {
            _isCloudSyncing.value = true
            _cloudSyncStatus.value = "Syncing with cloud…"
            var failed = 0
            playlists.value.forEach { pl ->
                val ids = repository.getTrackIdsForPlaylist(pl.id)
                if (cloudSyncRepo.pushPlaylist(pl, ids).isFailure) failed++
            }
            favoriteTracks.value.forEach { fav ->
                if (cloudSyncRepo.pushFavorite(fav).isFailure) failed++
            }
            _isCloudSyncing.value = false
            _cloudSyncStatus.value = if (failed == 0) {
                "Synced ${playlists.value.size} playlists & ${favoriteTracks.value.size} favorites"
            } else {
                "Sync finished with $failed error${if (failed > 1) "s" else ""}. Check logs or retry."
            }
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoPlayNext(enabled) }
    }

    fun setSaveListeningHistory(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSaveListeningHistory(enabled) }
    }

    fun setHighContrastGlass(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHighContrastGlass(enabled) }
    }

    fun setShowPreviewNotice(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowPreviewNotice(enabled) }
    }

    fun togglePreferredLanguage(language: String) {
        viewModelScope.launch { prefsRepo.toggleLanguage(language) }
    }

    fun setListenerName(name: String) {
        viewModelScope.launch { prefsRepo.setListenerName(name) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearListeningHistory()
            _toastMessages.tryEmit("Listening history cleared")
        }
    }

    private fun applyTrackColorImmediate(track: Track) {
        val primary = Color(track.dominantColorHex)
        _dynamicAccent.value = primary
        _dynamicSecondary.value = ArtworkColorExtractor.secondaryCompanion(primary)
    }

    private fun extractDynamicColorIfNeeded(track: Track) {
        if (track.artworkUrl.isBlank()) return
        viewModelScope.launch {
            val extractedHex = ArtworkColorExtractor.extractFromUrl(getApplication(), track.artworkUrl)
            if (extractedHex != null) {
                val primary = Color(extractedHex)
                _dynamicAccent.value = primary
                _dynamicSecondary.value = ArtworkColorExtractor.secondaryCompanion(primary)
                repository.updateTrackColor(track.id, extractedHex)
            }
        }
    }

    fun moodCollections(): List<MoodCollection> = DEFAULT_MOOD_COLLECTIONS

    override fun onCleared() {
        super.onCleared()
        player.release()
    }
}
