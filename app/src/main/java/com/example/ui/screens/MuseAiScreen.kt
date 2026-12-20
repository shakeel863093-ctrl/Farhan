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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.remote.ExternalMusicService
import com.example.data.remote.ExternalServiceLauncher
import com.example.model.AsyncState
import com.example.model.MOOD_OPTIONS
import com.example.model.MuseRecommendation
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.Track
import com.example.model.TrackSource
import com.example.ui.MuseAiUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.GlassFillLow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun MuseAiScreen(
    uiState: MuseAiUiState,
    favoriteArtistCount: Int,
    recentCount: Int,
    contentPadding: PaddingValues,
    onSelectMood: (String) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onFindAndPlay: (Int, MuseRecommendation) -> Unit,
    onSaveToPlaylist: (Track) -> Unit
) {
    val accent = LocalMuseColors.current.accent
    val context = LocalContext.current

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Muse AI", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                }
                Text(
                    "Personalized recommendations across any language based on your mood, favorites & listening history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                LiquidGlassCard(tintColor = accent, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Taste Profile Active", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "$recentCount recent plays • $favoriteArtistCount favorite artists • ${uiState.selectedLanguages.size} languages",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Mood", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MOOD_OPTIONS) { mood ->
                        GlassChip(mood, uiState.selectedMood == mood, { onSelectMood(mood) })
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Languages", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SUPPORTED_LANGUAGES) { lang ->
                        GlassChip(lang, lang in uiState.selectedLanguages, { onToggleLanguage(lang) })
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uiState.customPrompt,
                    onValueChange = onPromptChange,
                    placeholder = { Text("Optional: e.g. rainy drive acoustic Hindi + Korean", color = TextTertiary) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = GlassStroke,
                        focusedContainerColor = GlassFillLow,
                        unfocusedContainerColor = GlassFillLow,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onGenerate,
                    enabled = uiState.state !is AsyncState.Loading && uiState.state !is AsyncState.Streaming,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("muse_ai_generate_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Curate with Muse AI", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        when (val state = uiState.state) {
            AsyncState.Idle -> {
                item {
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Ready to discover your next obsession?", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pick a mood & languages, then tap Curate. Muse AI uses Gemini via Firebase AI Logic with no API key needed in the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            AsyncState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = accent)
                            Spacer(Modifier.height(10.dp))
                            Text("Reading your listening taste…", color = TextSecondary)
                        }
                    }
                }
            }
            is AsyncState.Streaming -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = accent)
                            Spacer(Modifier.height(10.dp))
                            Text(state.message, color = accent)
                        }
                    }
                }
            }
            is AsyncState.Error -> {
                item {
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(state.message, color = StatusError, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onGenerate,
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
                if (uiState.headline.isNotBlank()) {
                    item {
                        Text(
                            text = uiState.headline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                itemsIndexed(state.data) { index, rec ->
                    LiquidGlassCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text("${rec.artist} • ${rec.language} • ${rec.mood}", style = MaterialTheme.typography.bodySmall, color = accent)
                                }
                                IconButton(
                                    onClick = {
                                        val refTrack = rec.matchedTrack ?: Track(
                                            id = "ai_${rec.title}_${rec.artist}".hashCode().toUInt().toString(),
                                            title = rec.title,
                                            artist = rec.artist,
                                            language = rec.language,
                                            genre = rec.mood,
                                            sourceType = TrackSource.CURATED_REF
                                        )
                                        onSaveToPlaylist(refTrack)
                                    }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Save to playlist", tint = TextPrimary)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(rec.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onFindAndPlay(index, rec) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    if (rec.isMatching) {
                                        CircularProgressIndicator(color = ObsidianBase, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (rec.matchedTrack != null) "Play" else "Find & Play")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        ExternalServiceLauncher.openTrack(
                                            context,
                                            ExternalMusicService.SPOTIFY,
                                            Track(
                                                id = "ext_${rec.title}",
                                                title = rec.title,
                                                artist = rec.artist,
                                                sourceType = TrackSource.CURATED_REF
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in Spotify", tint = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
