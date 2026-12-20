package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MOOD_OPTIONS
import com.example.model.PlaylistSummary
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.Track
import com.example.ui.components.GlassChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.flow.Flow

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    favoriteTracks: List<Track>,
    selectedPlaylist: PlaylistSummary?,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    contentPadding: PaddingValues,
    observePlaylistTracks: (String) -> Flow<List<Track>>,
    onSelectPlaylist: (PlaylistSummary?) -> Unit,
    onCreatePlaylist: (name: String, desc: String, mood: String, language: String) -> Unit,
    onRenamePlaylist: (id: String, name: String, desc: String, mood: String, language: String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (playlistId: String, trackId: String) -> Unit,
    onPlayQueue: (List<Track>, Int) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit
) {
    val accent = LocalMuseColors.current.accent
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
    var filterMood by remember { mutableStateOf("All") }

    if (selectedPlaylist != null) {
        BackHandler { onSelectPlaylist(null) }
        val tracks by observePlaylistTracks(selectedPlaylist.id).collectAsState(initial = emptyList())

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSelectPlaylist(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to playlists", tint = TextPrimary)
                        }
                        Row {
                            IconButton(onClick = { editingPlaylist = selectedPlaylist }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename playlist", tint = TextSecondary)
                            }
                            IconButton(onClick = { onDeletePlaylist(selectedPlaylist.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = StatusError)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(selectedPlaylist.name, style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                    if (selectedPlaylist.description.isNotBlank()) {
                        Text(selectedPlaylist.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text(
                        "${selectedPlaylist.mood} • ${selectedPlaylist.language} • ${tracks.size} songs",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Spacer(Modifier.height(12.dp))
                    if (tracks.isNotEmpty()) {
                        Button(
                            onClick = { onPlayQueue(tracks, 0) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Play Playlist")
                        }
                    }
                }
            }
            if (tracks.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("This playlist is empty", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Use the 3-dot menu on any track in Home, Search, Library, or Muse AI to add it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(tracks, key = { "pt_${it.id}" }) { track ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onPlay = { onPlayQueue(tracks, tracks.indexOf(track).coerceAtLeast(0)) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveTrackFromPlaylist(selectedPlaylist.id, track.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from playlist", tint = TextTertiary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    } else {
        val visiblePlaylists = remember(playlists, filterMood) {
            if (filterMood == "All") playlists else playlists.filter { it.mood.equals(filterMood, ignoreCase = true) }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Playlists", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                        Text("Organize by mood & language", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp).testTag("create_playlist_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            // Mood Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf("All") + MOOD_OPTIONS) { mood ->
                        GlassChip(mood, filterMood == mood, { filterMood = mood })
                    }
                }
            }

            // Smart Favorites Card
            item {
                LiquidGlassCard(
                    onClick = { if (favoriteTracks.isNotEmpty()) onPlayQueue(favoriteTracks, 0) },
                    tintColor = accent,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Favorite, null, tint = accent, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Favorite Songs", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${favoriteTracks.size} saved tracks • tap to play all", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        if (favoriteTracks.isNotEmpty()) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play favorites", tint = accent)
                        }
                    }
                }
            }

            if (visiblePlaylists.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = accent, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Create Your First Playlist", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Group local full tracks and discovered songs by mood or language.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(visiblePlaylists, key = { it.id }) { pl ->
                    LiquidGlassCard(
                        onClick = { onSelectPlaylist(pl) },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                artworkUrl = pl.coverArtworkUrl,
                                artworkResName = pl.coverResName.ifBlank { "img_album_sunset" },
                                size = 60.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.trackCount} songs • ${pl.mood} • ${pl.language}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = { editingPlaylist = pl }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit playlist", tint = TextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "New Playlist",
            initialName = "",
            initialDesc = "",
            initialMood = "Midnight",
            initialLanguage = "Multi",
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, mood, lang ->
                onCreatePlaylist(name, desc, mood, lang)
                showCreateDialog = false
            }
        )
    }

    editingPlaylist?.let { target ->
        PlaylistEditorDialog(
            title = "Edit Playlist",
            initialName = target.name,
            initialDesc = target.description,
            initialMood = target.mood,
            initialLanguage = target.language,
            onDismiss = { editingPlaylist = null },
            onSave = { name, desc, mood, lang ->
                onRenamePlaylist(target.id, name, desc, mood, lang)
                editingPlaylist = null
            }
        )
    }
}

@Composable
fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    initialDesc: String,
    initialMood: String,
    initialLanguage: String,
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String, mood: String, language: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDesc) }
    var mood by remember { mutableStateOf(initialMood) }
    var language by remember { mutableStateOf(initialLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(title, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it.take(200) },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Mood", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MOOD_OPTIONS) { m -> GlassChip(m, mood == m, { mood = m }) }
                }
                Text("Language", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Multi") + SUPPORTED_LANGUAGES) { l -> GlassChip(l, language == l, { language = l }) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.ifBlank { "My Playlist" }, desc, mood, language) }
            ) {
                Text("Save", color = LocalMuseColors.current.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
