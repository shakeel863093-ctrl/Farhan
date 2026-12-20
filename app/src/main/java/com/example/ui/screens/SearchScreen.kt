package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AsyncState
import com.example.model.PlaylistSummary
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.SearchFilter
import com.example.model.Track
import com.example.ui.components.GlassChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.GlassFillLow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun SearchScreen(
    query: String,
    activeFilter: SearchFilter,
    selectedLanguage: String,
    searchState: AsyncState<List<Track>>,
    localTracks: List<Track>,
    playlists: List<PlaylistSummary>,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    contentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onFilterSelected: (SearchFilter) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit
) {
    val accent = LocalMuseColors.current.accent
    val focusManager = LocalFocusManager.current
    val languages = remember { listOf("All") + SUPPORTED_LANGUAGES }

    val matchingLocal = remember(query, localTracks) {
        if (query.isBlank()) localTracks
        else localTracks.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
    }
    val matchingPlaylists = remember(query, playlists) {
        if (query.isBlank()) playlists
        else playlists.filter {
            it.name.contains(query, true) || it.mood.contains(query, true) || it.language.contains(query, true)
        }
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
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Search", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                Text(
                    "Songs, artists, albums, playlists & local files in any language",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search Arijit, BTS, Drake, anime OST…", color = TextTertiary) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = accent) },
                    trailingIcon = {
                        Row {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                                }
                            }
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSubmitSearch()
                                },
                                modifier = Modifier.testTag("search_submit_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Run search", tint = accent)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            onSubmitSearch()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = GlassStroke,
                        focusedContainerColor = GlassFillLow,
                        unfocusedContainerColor = GlassFillLow,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )
            }
        }

        // Category Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchFilter.entries) { filter ->
                    GlassChip(
                        label = filter.label,
                        selected = filter == activeFilter,
                        onClick = { onFilterSelected(filter) },
                        testTag = "filter_${filter.name.lowercase()}"
                    )
                }
            }
        }

        // Language Pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(languages) { lang ->
                    GlassChip(
                        label = lang,
                        selected = lang == selectedLanguage,
                        onClick = { onLanguageSelected(lang) }
                    )
                }
            }
        }

        // Local Results Section
        if (activeFilter == SearchFilter.LOCAL || (activeFilter == SearchFilter.ALL && matchingLocal.isNotEmpty() && query.isNotBlank())) {
            item {
                Text(
                    "Local Full Songs (${matchingLocal.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (matchingLocal.isEmpty()) {
                item {
                    Text(
                        "No matching local files yet. Import MP3/FLAC/M4A songs from the Library tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextTertiary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(matchingLocal, key = { "sloc_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onPlay = { onPlayTrack(track, matchingLocal) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onMoreClick = { onMoreTrack(track) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        // Playlist Results Section
        if (activeFilter == SearchFilter.PLAYLISTS || (activeFilter == SearchFilter.ALL && matchingPlaylists.isNotEmpty() && query.isNotBlank())) {
            item {
                Text(
                    "Playlists (${matchingPlaylists.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(matchingPlaylists, key = { "spl_${it.id}" }) { pl ->
                LiquidGlassCard(
                    onClick = { onOpenPlaylist(pl) },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = accent, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${pl.trackCount} tracks • ${pl.mood} • ${pl.language}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Remote Catalog Results (iTunes Search API)
        if (activeFilter != SearchFilter.LOCAL && activeFilter != SearchFilter.PLAYLISTS) {
            when (searchState) {
                AsyncState.Idle -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.Search, null, tint = accent, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("Global Multi-Language Catalog", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Powered by the free public iTunes Search API. Plays honest 30-second previews inline and lets you open full tracks in Spotify, Apple Music, or YouTube Music.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                AsyncState.Loading, is AsyncState.Streaming -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = accent)
                        }
                    }
                }
                is AsyncState.Error -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(searchState.message, color = StatusError, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onSubmitSearch,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase)
                                ) {
                                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }
                is AsyncState.Success -> {
                    val filtered = when (activeFilter) {
                        SearchFilter.FULL_SONGS -> searchState.data.filter { it.sourceType.isFullTrack }
                        SearchFilter.ARTISTS -> searchState.data.distinctBy { it.artist }
                        SearchFilter.ALBUMS -> searchState.data.distinctBy { it.album.ifBlank { it.title } }
                        else -> searchState.data
                    }
                    val fullCount = filtered.count { it.sourceType.isFullTrack }
                    if (filtered.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No songs matched \"$query\". Try another language or keyword.", color = TextSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = if (activeFilter == SearchFilter.FULL_SONGS) {
                                    "Full-Length Songs ($fullCount) • Audius"
                                } else {
                                    "Results (${filtered.size}) • $fullCount full streams first"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        items(filtered, key = { "res_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isFavorite = track.id in favoriteIds,
                                onPlay = { onPlayTrack(track, filtered) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onMoreClick = { onMoreTrack(track) },
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
