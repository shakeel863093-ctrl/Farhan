package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AsyncState
import com.example.model.LyricsResult
import com.example.model.Track
import com.example.model.TrackSource
import com.example.player.PlayerState
import com.example.ui.theme.GlassFillHigh
import com.example.ui.theme.GlassFillLow
import com.example.ui.theme.GlassStrokeStrong
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.MuseCyan
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StatusLocalBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun LyricsLiquidGlassStage(
    track: Track,
    playerState: PlayerState,
    lyricsState: AsyncState<LyricsResult>,
    lyricsOffsetMs: Long = 0L,
    onAdjustOffset: (Long) -> Unit = {},
    onResetOffset: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onRetry: () -> Unit,
    onPickLrcFile: () -> Unit,
    onClose: () -> Unit
) {
    val accent = LocalMuseColors.current.accent
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var fontScale by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Frosted Top Glass Mini-Header
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            tintColor = accent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    artworkUrl = track.artworkUrl,
                    artworkResName = track.artworkResName,
                    size = 46.dp,
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SourceBadge(sourceType = track.sourceType)
                    }
                }
                IconButton(
                    onClick = { fontScale = if (fontScale >= 1.25f) 0.9f else fontScale + 0.175f },
                    modifier = Modifier.testTag("lyrics_font_toggle")
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onPickLrcFile,
                    modifier = Modifier.testTag("lyrics_import_lrc_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = "Import .LRC lyrics file", tint = TextSecondary)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("lyrics_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close lyrics", tint = TextPrimary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Main Liquid Glass Lyrics Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (lyricsState) {
                AsyncState.Loading, AsyncState.Idle, is AsyncState.Streaming -> {
                    LiquidGlassCard(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = accent)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "Searching LRCLIB for synced lyrics…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "You can also tap the file icon above to load a local .LRC file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }
                is AsyncState.Error -> {
                    LiquidGlassCard(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f))
                                    .border(1.dp, accent.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Lyrics, null, tint = accent, modifier = Modifier.size(34.dp))
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = lyricsState.message,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "SevenMuse never invents lyrics or fakes sync. Import your own .LRC file for offline synced lyrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onPickLrcFile,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Load .LRC")
                                }
                                TextButton(
                                    onClick = onRetry,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Retry", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
                is AsyncState.Success -> {
                    val lyrics = lyricsState.data
                    val syncedPosMs = playerState.positionMs + lyricsOffsetMs + 180L
                    val activeIndex by remember(lyrics, syncedPosMs) {
                        derivedStateOf {
                            if (lyrics.isSynced) {
                                lyrics.syncedLines.indexOfLast { it.timeMs <= syncedPosMs }
                            } else -1
                        }
                    }
                    val showResyncPill by remember(activeIndex) {
                        derivedStateOf {
                            lyrics.isSynced && activeIndex >= 0 && listState.isScrollInProgress.not() && run {
                                val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
                                visible.isNotEmpty() && activeIndex !in visible
                            }
                        }
                    }

                    LiquidGlassCard(
                        shape = RoundedCornerShape(28.dp),
                        highContrast = false,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Source strip + fine sync offset tuner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    val badgeColor = if (lyrics.isSynced) StatusLocalBadge else MuseCyan
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = if (lyrics.isSynced) "SYNCED • ${lyrics.sourceLabel}" else "PLAIN • ${lyrics.sourceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor
                                    )
                                }
                                if (lyrics.isSynced) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(GlassFillLow)
                                            .border(0.75.dp, GlassStrokeStrong, CircleShape),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "−",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            modifier = Modifier
                                                .clickable { onAdjustOffset(-500L) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("lyrics_offset_minus")
                                        )
                                        Text(
                                            text = if (lyricsOffsetMs == 0L) "0.0s"
                                            else "%+.1fs".format(lyricsOffsetMs / 1000f),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (lyricsOffsetMs == 0L) TextSecondary else accent,
                                            modifier = Modifier
                                                .clickable { onResetOffset() }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                        )
                                        Text(
                                            text = "+",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            modifier = Modifier
                                                .clickable { onAdjustOffset(500L) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("lyrics_offset_plus")
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (lyrics.instrumental) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            "Instrumental Track",
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = TextSecondary
                                        )
                                    }
                                } else if (lyrics.isSynced) {
                                    LaunchedEffect(activeIndex) {
                                        if (activeIndex >= 0 && !listState.isScrollInProgress) {
                                            listState.animateScrollToItem(
                                                index = (activeIndex - 2).coerceAtLeast(0),
                                                scrollOffset = -12
                                            )
                                        }
                                    }
                                    LazyColumn(
                                        state = listState,
                                        contentPadding = PaddingValues(
                                            start = 20.dp,
                                            end = 20.dp,
                                            top = 56.dp,
                                            bottom = 120.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(20.dp)
                                    ) {
                                        itemsIndexed(lyrics.syncedLines) { idx, line ->
                                            val distance = if (activeIndex >= 0) abs(idx - activeIndex) else 2
                                            val isActive = idx == activeIndex
                                            val targetScale = when {
                                                isActive -> 1.06f
                                                distance == 1 -> 0.96f
                                                else -> 0.91f
                                            }
                                            val targetAlpha = when {
                                                isActive -> 1f
                                                distance == 1 -> 0.66f
                                                distance == 2 -> 0.40f
                                                else -> 0.22f
                                            }
                                            val scale by animateFloatAsState(
                                                targetValue = targetScale,
                                                animationSpec = spring(stiffness = 240f, dampingRatio = 0.76f),
                                                label = "lyric_scale"
                                            )
                                            val alpha by animateFloatAsState(
                                                targetValue = targetAlpha,
                                                animationSpec = tween(240),
                                                label = "lyric_alpha"
                                            )
                                            val lineColor by animateColorAsState(
                                                targetValue = if (isActive) TextPrimary else TextSecondary,
                                                animationSpec = tween(240),
                                                label = "lyric_color"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .graphicsLayer {
                                                        scaleX = scale
                                                        scaleY = scale
                                                        this.alpha = alpha
                                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                                    }
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        if (isActive) {
                                                            Brush.horizontalGradient(
                                                                listOf(
                                                                    accent.copy(alpha = 0.26f),
                                                                    accent.copy(alpha = 0.06f),
                                                                    Color.Transparent
                                                                )
                                                            )
                                                        } else {
                                                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                        }
                                                    )
                                                    .clickable { onSeek((line.timeMs - lyricsOffsetMs).coerceAtLeast(0L)) }
                                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = line.text,
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontSize = ((if (isActive) 26f else 20f) * fontScale).sp,
                                                        lineHeight = ((if (isActive) 34f else 27f) * fontScale).sp
                                                    ),
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                    color = lineColor
                                                )
                                            }
                                        }
                                    }

                                    // Floating Re-sync Pill
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showResyncPill,
                                        enter = fadeIn(tween(180)),
                                        exit = fadeOut(tween(180)),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(14.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                scope.launch {
                                                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                                                }
                                            },
                                            shape = CircleShape,
                                            color = accent.copy(alpha = 0.92f),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.MyLocation, null, tint = ObsidianBase, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Sync", style = MaterialTheme.typography.labelLarge, color = ObsidianBase)
                                            }
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
                                    ) {
                                        item {
                                            Text(
                                                text = lyrics.plainLyrics,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = (18f * fontScale).sp,
                                                    lineHeight = (30f * fontScale).sp
                                                ),
                                                color = TextPrimary.copy(alpha = 0.94f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Bottom Floating Liquid Glass Playback Control Pill
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            tintColor = accent,
            highContrast = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                val safeDuration = playerState.durationMs.coerceAtLeast(1L).toFloat()
                Slider(
                    value = playerState.positionMs.toFloat().coerceIn(0f, safeDuration),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..safeDuration,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = accent,
                        inactiveTrackColor = GlassFillHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTimeMs(playerState.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onSkipPrevious) {
                            Icon(Icons.Filled.SkipPrevious, "Previous", tint = TextPrimary, modifier = Modifier.size(28.dp))
                        }
                        Surface(
                            onClick = onTogglePlayPause,
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (playerState.isBuffering) {
                                    CircularProgressIndicator(color = ObsidianBase, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                } else {
                                    Icon(
                                        imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                        tint = ObsidianBase,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onSkipNext) {
                            Icon(Icons.Filled.SkipNext, "Next", tint = TextPrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        text = formatTimeMs(playerState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
