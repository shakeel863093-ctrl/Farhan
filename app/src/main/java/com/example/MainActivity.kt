package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.configureAppCheck
import com.example.model.AsyncState
import com.example.model.NavTab
import com.example.model.ThemeMode
import com.example.model.Track
import com.example.ui.SevenMuseViewModel
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.DynamicAmbientBackground
import com.example.ui.components.ExternalServiceSheet
import com.example.ui.components.FullScreenPlayerOverlay
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SevenMuseBottomDock
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MuseAiScreen
import com.example.ui.screens.PlaylistEditorDialog
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SevenMuseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge Liquid Glass canvas.
        enableEdgeToEdge()

        setContent {
            SevenMuseApp()
        }
    }
}

@Composable
private fun SevenMuseApp(viewModel: SevenMuseViewModel = viewModel()) {
    val context = LocalContext.current

    val prefs by viewModel.preferences.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsState()
    val isLyricsVisible by viewModel.isLyricsVisible.collectAsState()
    val isQueueVisible by viewModel.isQueueVisible.collectAsState()
    val homeFeed by viewModel.homeFeed.collectAsState()
    val localTracks by viewModel.localTracks.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val selectedPlaylist by viewModel.selectedPlaylist.collectAsState()
    val insights by viewModel.insights.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchFilter by viewModel.searchFilter.collectAsState()
    val searchLanguage by viewModel.searchLanguage.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val lyricsState by viewModel.lyricsState.collectAsState()
    val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsState()
    val isSyncedLyricsReady = (lyricsState as? AsyncState.Success)?.data?.isSynced == true
    val museAiState by viewModel.museAiState.collectAsState()
    val dynamicAccent by viewModel.dynamicAccent.collectAsState()
    val dynamicSecondary by viewModel.dynamicSecondary.collectAsState()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsState()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsState()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var trackForMenu by remember { mutableStateOf<Track?>(null) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var showQuickCreatePlaylist by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalAudio(uris)
        }
    }

    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLrcFile(uri)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAndPlayLocalVideo(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val targetAccent = when (prefs.themeMode) {
        ThemeMode.DYNAMIC -> if (playerState.currentTrack != null) dynamicAccent else prefs.accentPreset.primary
        ThemeMode.OBSIDIAN -> prefs.accentPreset.primary
        ThemeMode.AMOLED -> prefs.accentPreset.primary
    }
    val targetSecondary = when (prefs.themeMode) {
        ThemeMode.DYNAMIC -> if (playerState.currentTrack != null) dynamicSecondary else prefs.accentPreset.secondary
        ThemeMode.OBSIDIAN -> prefs.accentPreset.secondary
        ThemeMode.AMOLED -> prefs.accentPreset.secondary
    }

    SevenMuseTheme(
        targetAccent = targetAccent,
        targetSecondaryAccent = targetSecondary,
        pureBlackBackground = prefs.themeMode == ThemeMode.AMOLED
    ) {
        DynamicAmbientBackground {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        SevenMuseBottomDock(
                            activeTab = activeTab,
                            playerState = playerState,
                            isSyncedLyricsReady = isSyncedLyricsReady,
                            onTabSelected = { tab ->
                                viewModel.selectTab(tab)
                                if (tab != NavTab.PLAYLISTS) viewModel.selectPlaylist(null)
                            },
                            onExpandPlayer = { viewModel.setPlayerExpanded(true) },
                            onOpenLyricsDirect = { viewModel.openLyricsDirectly() },
                            onTogglePlayPause = { viewModel.player.togglePlayPause() },
                            onSkipNext = { viewModel.player.skipNext() },
                            onSkipPrevious = { viewModel.player.skipPrevious() }
                        )
                    }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "tab_content"
                    ) { tab ->
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                listenerName = currentUser?.displayName?.substringBefore(" ")
                                    ?: prefs.listenerName,
                                currentTrack = playerState.currentTrack,
                                recentlyPlayed = recentlyPlayed,
                                localTracks = localTracks,
                                playlists = playlists,
                                moodCollections = viewModel.moodCollections(),
                                homeFeed = homeFeed,
                                favoriteIds = favoriteIds,
                                contentPadding = innerPadding,
                                onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoreTrack = { trackForMenu = it },
                                onOpenMood = viewModel::openMoodCollection,
                                onOpenPlaylist = { pl ->
                                    viewModel.selectPlaylist(pl)
                                    viewModel.selectTab(NavTab.PLAYLISTS)
                                },
                                onImportLocal = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenMuseAi = { viewModel.selectTab(NavTab.MUSE_AI) },
                                onRetryFeed = viewModel::loadHomeFeeds
                            )
                            NavTab.SEARCH -> SearchScreen(
                                query = searchQuery,
                                activeFilter = searchFilter,
                                selectedLanguage = searchLanguage,
                                searchState = searchState,
                                localTracks = localTracks,
                                playlists = playlists,
                                currentTrackId = playerState.currentTrack?.id,
                                favoriteIds = favoriteIds,
                                contentPadding = innerPadding,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSubmitSearch = { viewModel.performSearch() },
                                onFilterSelected = viewModel::updateSearchFilter,
                                onLanguageSelected = viewModel::updateSearchLanguage,
                                onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoreTrack = { trackForMenu = it },
                                onOpenPlaylist = { pl ->
                                    viewModel.selectPlaylist(pl)
                                    viewModel.selectTab(NavTab.PLAYLISTS)
                                }
                            )
                            NavTab.LIBRARY -> LibraryScreen(
                                localTracks = localTracks,
                                favoriteTracks = favoriteTracks,
                                insights = insights,
                                currentTrackId = playerState.currentTrack?.id,
                                favoriteIds = favoriteIds,
                                contentPadding = innerPadding,
                                onImportLocal = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoreTrack = { trackForMenu = it }
                            )
                            NavTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                favoriteTracks = favoriteTracks,
                                selectedPlaylist = selectedPlaylist,
                                currentTrackId = playerState.currentTrack?.id,
                                favoriteIds = favoriteIds,
                                contentPadding = innerPadding,
                                observePlaylistTracks = viewModel::observeTracksForPlaylist,
                                onSelectPlaylist = viewModel::selectPlaylist,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                onPlayQueue = viewModel::playQueue,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onMoreTrack = { trackForMenu = it }
                            )
                            NavTab.MUSE_AI -> MuseAiScreen(
                                uiState = museAiState,
                                favoriteArtistCount = insights.topArtists.size + favoriteTracks.distinctBy { it.artist }.size,
                                recentCount = recentlyPlayed.size,
                                contentPadding = innerPadding,
                                onSelectMood = viewModel::setMuseMood,
                                onToggleLanguage = viewModel::toggleMuseLanguage,
                                onPromptChange = viewModel::setMusePrompt,
                                onGenerate = viewModel::requestMuseRecommendations,
                                onFindAndPlay = viewModel::findAndPlayRecommendation,
                                onSaveToPlaylist = { trackForPlaylist = it }
                            )
                            NavTab.SETTINGS -> SettingsScreen(
                                preferences = prefs,
                                currentUser = currentUser,
                                isCloudSyncing = isCloudSyncing,
                                cloudSyncStatus = cloudSyncStatus,
                                sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                                contentPadding = innerPadding,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetAccent = viewModel::setAccentPreset,
                                onSetAutoPlayNext = viewModel::setAutoPlayNext,
                                onSetSaveHistory = viewModel::setSaveListeningHistory,
                                onSetHighContrastGlass = viewModel::setHighContrastGlass,
                                onSetShowPreviewNotice = viewModel::setShowPreviewNotice,
                                onToggleLanguage = viewModel::togglePreferredLanguage,
                                onSetListenerName = viewModel::setListenerName,
                                onSetSleepTimer = { viewModel.player.setSleepTimerMinutes(it) },
                                onSyncCloudNow = viewModel::syncWithCloudNow,
                                onAuthChanged = { currentUser = Firebase.auth.currentUser },
                                onClearHistory = viewModel::clearHistory
                            )
                        }
                    }
                }

                // Full-screen Music Player Overlay with smooth spring expansion
                AnimatedVisibility(
                    visible = isPlayerExpanded && playerState.currentTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(280)
                    ) + fadeOut(tween(180))
                ) {
                    val cur = playerState.currentTrack
                    FullScreenPlayerOverlay(
                        playerState = playerState,
                        isFavorite = cur != null && cur.id in favoriteIds,
                        isLyricsVisible = isLyricsVisible,
                        lyricsState = lyricsState,
                        lyricsOffsetMs = lyricsOffsetMs,
                        isSyncedLyricsReady = isSyncedLyricsReady,
                        onClose = { viewModel.setPlayerExpanded(false) },
                        onTogglePlayPause = { viewModel.player.togglePlayPause() },
                        onSeek = { viewModel.player.seekTo(it) },
                        onSkipNext = { viewModel.player.skipNext() },
                        onSkipPrevious = { viewModel.player.skipPrevious() },
                        onToggleShuffle = { viewModel.player.toggleShuffle() },
                        onCycleRepeat = { viewModel.player.cycleRepeatMode() },
                        onToggleFavorite = { cur?.let(viewModel::toggleFavorite) },
                        onOpenLyrics = viewModel::openLyrics,
                        onCloseLyrics = viewModel::closeLyrics,
                        onRetryLyrics = { cur?.let(viewModel::loadLyricsFor) },
                        onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
                        onResetLyricsOffset = viewModel::resetLyricsOffset,
                        onPickLrcFile = { lrcPickerLauncher.launch(arrayOf("*/*")) },
                        onAttachVideoSurface = { viewModel.player.attachVideoSurface(it) },
                        onSetVideoMode = { viewModel.player.setVideoMode(it) },
                        onPickLocalVideo = { videoPickerLauncher.launch(arrayOf("video/*")) },
                        onOpenQueue = { viewModel.setQueueVisible(true) },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onOpenExternalSheet = { trackForMenu = it }
                    )
                }

                // Queue Bottom Sheet
                if (isQueueVisible) {
                    QueueBottomSheet(
                        playerState = playerState,
                        onDismiss = { viewModel.setQueueVisible(false) },
                        onPlayIndex = { idx ->
                            playerState.queue.getOrNull(idx)?.let { t ->
                                viewModel.playTrack(t, playerState.queue)
                            }
                        },
                        onRemoveIndex = { idx -> viewModel.player.removeFromQueue(idx) },
                        onClearQueue = {
                            viewModel.player.clearQueue()
                            viewModel.setQueueVisible(false)
                            viewModel.setPlayerExpanded(false)
                        }
                    )
                }

                // Track Options & Official External Service Sheet
                trackForMenu?.let { track ->
                    ExternalServiceSheet(
                        track = track,
                        isFavorite = track.id in favoriteIds,
                        onDismiss = { trackForMenu = null },
                        onAddToQueue = { viewModel.addToQueue(track) },
                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                        onAddToPlaylist = { trackForPlaylist = track }
                    )
                }

                // Add to Playlist Dialog
                trackForPlaylist?.let { track ->
                    AddToPlaylistDialog(
                        track = track,
                        playlists = playlists,
                        onDismiss = { trackForPlaylist = null },
                        onSelectPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, track) },
                        onQuickCreate = { showQuickCreatePlaylist = true }
                    )
                }

                if (showQuickCreatePlaylist) {
                    PlaylistEditorDialog(
                        title = "New Playlist",
                        initialName = "",
                        initialDesc = "",
                        initialMood = "Midnight",
                        initialLanguage = "Multi",
                        onDismiss = { showQuickCreatePlaylist = false },
                        onSave = { name, desc, mood, lang ->
                            viewModel.createPlaylist(name, desc, mood, lang)
                            showQuickCreatePlaylist = false
                        }
                    )
                }
            }
        }
    }
}
