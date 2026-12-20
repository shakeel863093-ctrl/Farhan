package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ListeningInsights
import com.example.model.Track
import com.example.ui.components.GlassChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.GlassFillMid
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StatusLocalBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun LibraryScreen(
    localTracks: List<Track>,
    favoriteTracks: List<Track>,
    insights: ListeningInsights,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    contentPadding: PaddingValues,
    onImportLocal: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit
) {
    val accent = LocalMuseColors.current.accent
    var subTab by remember { mutableIntStateOf(0) } // 0 Local, 1 Favorites, 2 Insights

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Library", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                Text(
                    "Full local playback • works offline without login",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onImportLocal,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("library_import_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import Audio Files")
                    }
                    if (localTracks.isNotEmpty() && subTab == 0) {
                        Button(
                            onClick = { onPlayTrack(localTracks.first(), localTracks) },
                            colors = ButtonDefaults.buttonColors(containerColor = GlassFillMid, contentColor = TextPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play all local")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Local (${localTracks.size})", subTab == 0, { subTab = 0 }, Modifier.weight(1f))
                    GlassChip("Favorites (${favoriteTracks.size})", subTab == 1, { subTab = 1 }, Modifier.weight(1f))
                    GlassChip("Insights", subTab == 2, { subTab = 2 }, Modifier.weight(1f))
                }
            }
        }

        when (subTab) {
            0 -> {
                if (localTracks.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.LibraryMusic, null, tint = StatusLocalBadge, modifier = Modifier.size(44.dp))
                                Spacer(Modifier.height(12.dp))
                                Text("Add Your Full Songs", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Pick MP3, M4A, FLAC, WAV, or OGG files stored on your phone using Android's secure picker. No broad storage permissions required!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(localTracks, key = { "loc_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onPlay = { onPlayTrack(track, localTracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
            1 -> {
                if (favoriteTracks.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.Favorite, null, tint = accent, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("No Favorites Yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap the heart icon on any track to save it here and sync optionally with Google.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(favoriteTracks, key = { "fav_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = true,
                            onPlay = { onPlayTrack(track, favoriteTracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
            2 -> {
                item {
                    InsightsPanel(
                        insights = insights,
                        currentTrackId = currentTrackId,
                        favoriteIds = favoriteIds,
                        onPlayTrack = onPlayTrack,
                        onToggleFavorite = onToggleFavorite,
                        onMoreTrack = onMoreTrack
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsPanel(
    insights: ListeningInsights,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit
) {
    val accent = LocalMuseColors.current.accent

    if (insights.totalPlays == 0) {
        LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.BarChart, null, tint = accent, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("No Listening Insights Yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Play a few songs and SevenMuse will chart your 7-day trend, top artists, and language mix.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // KPI Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InsightStatCard("Plays", "${insights.totalPlays}", Modifier.weight(1f))
            InsightStatCard("Minutes", "${insights.totalMinutes}", Modifier.weight(1f))
            InsightStatCard("Artists", "${insights.uniqueArtists}", Modifier.weight(1f))
        }

        // 7-Day Listening Trend Bar Chart
        if (insights.recentTrend.isNotEmpty()) {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("7-Day Listening Trend", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(14.dp))
                    val maxPlays = insights.recentTrend.maxOf { it.plays }.coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        insights.recentTrend.forEach { point ->
                            val ratio = (point.plays.toFloat() / maxPlays.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height((76.dp * ratio))
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(if (point.plays > 0) accent else GlassFillMid)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(point.dayLabel.take(3), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            }
                        }
                    }
                }
            }
        }

        // Top Artists & Languages
        if (insights.topArtists.isNotEmpty()) {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Favourite Artists", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    insights.topArtists.forEach { stat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stat.artist, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${stat.plays} plays", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        }

        if (insights.topLanguages.isNotEmpty()) {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Language Mix", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    insights.topLanguages.forEach { stat ->
                        val ratio = stat.plays.toFloat() / insights.totalPlays.coerceAtLeast(1)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stat.language, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GlassFillMid)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceIn(0.05f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Most Played Tracks
        if (insights.mostPlayedTracks.isNotEmpty()) {
            SectionHeader(title = "Most Played")
            insights.mostPlayedTracks.forEach { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(track, insights.mostPlayedTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onMoreClick = { onMoreTrack(track) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun InsightStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    LiquidGlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = LocalMuseColors.current.accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}
