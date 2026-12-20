package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MoodCollection
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.HomeFeedState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.drawableResForName
import com.example.ui.theme.GlassFillHigh
import com.example.ui.theme.GlassStrokeStrong
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StatusPreviewBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Calendar

@Composable
fun HomeScreen(
    listenerName: String,
    currentTrack: Track?,
    recentlyPlayed: List<Track>,
    localTracks: List<Track>,
    playlists: List<PlaylistSummary>,
    moodCollections: List<MoodCollection>,
    homeFeed: HomeFeedState,
    favoriteIds: Set<String>,
    contentPadding: PaddingValues,
    onPlayTrack: (Track, List<Track>?) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onOpenMood: (MoodCollection) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onImportLocal: () -> Unit,
    onOpenMuseAi: () -> Unit,
    onRetryFeed: () -> Unit
) {
    val accent = LocalMuseColors.current.accent
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            hour < 22 -> "Good evening"
            else -> "Late night session"
        }
    }
    val headlineTrack = currentTrack ?: recentlyPlayed.firstOrNull()
    val dynamicHeadline = when {
        currentTrack != null -> "Resonating with ${currentTrack.artist}"
        headlineTrack != null -> "Pick up from ${headlineTrack.title}"
        localTracks.isNotEmpty() -> "${localTracks.size} full local songs ready"
        else -> "Sound shaped in liquid glass"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Greeting & Dynamic Hero Banner
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greeting, $listenerName",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "SevenMuse",
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary
                        )
                    }
                    Surface(
                        onClick = onOpenMuseAi,
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_muse_ai_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Muse AI", tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Muse AI", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Atmospheric Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable {
                            val playTarget = headlineTrack
                                ?: homeFeed.fullStreamTracks.firstOrNull()
                                ?: localTracks.firstOrNull()
                                ?: homeFeed.dailyMix.firstOrNull()
                            if (playTarget != null) {
                                onPlayTrack(playTarget, homeFeed.fullStreamTracks.ifEmpty { homeFeed.dailyMix.ifEmpty { null } })
                            } else onImportLocal()
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_ambient),
                        contentDescription = "SevenMuse ambient hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBase.copy(alpha = 0.18f),
                                        ObsidianBase.copy(alpha = 0.65f),
                                        ObsidianBase.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.25f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (currentTrack != null) "NOW ADAPTING THEME" else "PERSONALIZED STAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Column {
                            Text(
                                text = dynamicHeadline,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    onClick = onImportLocal,
                                    shape = CircleShape,
                                    color = GlassFillHigh,
                                    border = BorderStroke(1.dp, GlassStrokeStrong),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_import_local_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Import Local", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                                if (headlineTrack != null || homeFeed.fullStreamTracks.isNotEmpty() || homeFeed.dailyMix.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            val target = headlineTrack
                                                ?: homeFeed.fullStreamTracks.firstOrNull()
                                                ?: homeFeed.dailyMix.first()
                                            onPlayTrack(target, homeFeed.fullStreamTracks.ifEmpty { homeFeed.dailyMix.ifEmpty { null } })
                                        },
                                        shape = CircleShape,
                                        color = accent,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ObsidianBase, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Play Full", style = MaterialTheme.typography.labelLarge, color = ObsidianBase)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Length Streams (Audius Open Protocol)
        if (homeFeed.fullStreamTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Full-Length Songs",
                        subtitle = "Complete tracks streaming free via Audius • no login needed"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeFeed.fullStreamTracks, key = { "full_${it.id}" }) { track ->
                            SquareTrackCard(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, homeFeed.fullStreamTracks) }
                            )
                        }
                    }
                }
            }
        }

        // Mood Collections
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Mood Collections", subtitle = "Tap any mood to explore tracks")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(moodCollections, key = { it.id }) { mood ->
                        MoodCard(mood = mood, onClick = { onOpenMood(mood) })
                    }
                }
            }
        }

        // Recently Played
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Recently Played", subtitle = "Jump right back in")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { track ->
                            SquareTrackCard(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, recentlyPlayed) }
                            )
                        }
                    }
                }
            }
        }

        // Featured / User Playlists
        if (playlists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Your Playlists", subtitle = "Mood & language collections")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            LiquidGlassCard(
                                onClick = { onOpenPlaylist(pl) },
                                modifier = Modifier.width(164.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    TrackArtwork(
                                        artworkUrl = pl.coverArtworkUrl,
                                        artworkResName = pl.coverResName.ifBlank { "img_album_midnight" },
                                        size = 140.dp,
                                        cornerRadius = 16.dp
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pl.trackCount} songs • ${pl.mood}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feed loading / error state
        if (homeFeed.isLoading && homeFeed.popularTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = accent)
                        Spacer(Modifier.height(10.dp))
                        Text("Loading multi-language discovery…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        } else if (!homeFeed.errorMessage.isNullOrBlank() && homeFeed.popularTracks.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Mode", style = MaterialTheme.typography.titleMedium, color = StatusPreviewBadge)
                            Text(homeFeed.errorMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Surface(
                            onClick = onRetryFeed,
                            shape = CircleShape,
                            color = GlassFillHigh,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Retry feed", tint = accent)
                            }
                        }
                    }
                }
            }
        }

        // Daily Mix
        if (homeFeed.dailyMix.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Daily Mix",
                        subtitle = "Legal 30s previews • full tracks on Spotify / Apple Music / YT Music"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeFeed.dailyMix, key = { "mix_${it.id}" }) { track ->
                            SquareTrackCard(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, homeFeed.dailyMix) }
                            )
                        }
                    }
                }
            }
        }

        // Popular Songs
        if (homeFeed.popularTracks.isNotEmpty()) {
            item {
                SectionHeader(title = "Popular Right Now", subtitle = "Tap any song to preview or save")
            }
            items(homeFeed.popularTracks.take(6), key = { "pop_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = currentTrack?.id == track.id,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(track, homeFeed.popularTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onMoreClick = { onMoreTrack(track) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // New Releases
        if (homeFeed.newReleases.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "New Releases", subtitle = "Fresh drops across your languages")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeFeed.newReleases, key = { "rel_${it.id}" }) { track ->
                            SquareTrackCard(
                                track = track,
                                isCurrent = currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, homeFeed.newReleases) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodCard(mood: MoodCollection, onClick: () -> Unit) {
    val res = drawableResForName(mood.resName)
    Box(
        modifier = Modifier
            .width(188.dp)
            .height(118.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        if (res != null) {
            Image(
                painter = painterResource(id = res),
                contentDescription = mood.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(mood.accent.copy(alpha = 0.25f), ObsidianBase.copy(alpha = 0.85f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(mood.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(mood.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SquareTrackCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalMuseColors.current.accent
    LiquidGlassCard(
        onClick = onClick,
        tintColor = if (isCurrent) accent else null,
        modifier = Modifier.width(146.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TrackArtwork(
                artworkUrl = track.artworkUrl,
                artworkResName = track.artworkResName,
                size = 126.dp,
                cornerRadius = 14.dp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) accent else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            SourceBadge(sourceType = track.sourceType)
        }
    }
}
