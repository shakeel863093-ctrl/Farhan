package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import android.graphics.SurfaceTexture
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ExternalMusicService
import com.example.data.remote.ExternalServiceLauncher
import com.example.model.AsyncState
import com.example.model.LyricsResult
import com.example.model.NavTab
import com.example.model.PlaylistSummary
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.TrackSource
import com.example.player.PlayerState
import com.example.ui.theme.AppleMusicPink
import com.example.ui.theme.GlassFillHigh
import com.example.ui.theme.GlassFillLow
import com.example.ui.theme.GlassFillMid
import com.example.ui.theme.GlassNavFill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.GlassStrokeStrong
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.MuseCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusLocalBadge
import com.example.ui.theme.StatusPreviewBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.YouTubeMusicRed
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SevenMuseBottomDock(
    activeTab: NavTab,
    playerState: PlayerState,
    isSyncedLyricsReady: Boolean = false,
    onTabSelected: (NavTab) -> Unit,
    onExpandPlayer: () -> Unit,
    onOpenLyricsDirect: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Stacking Mini-Player and NavBar in a single Column guarantees zero overlap.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ObsidianElevated.copy(alpha = 0.72f),
                        GlassNavFill.copy(alpha = 0.96f)
                    )
                )
            )
            .navigationBarsPadding()
            .padding(bottom = 4.dp)
    ) {
        AnimatedVisibility(
            visible = playerState.currentTrack != null,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut()
        ) {
            playerState.currentTrack?.let { track ->
                MiniPlayerBar(
                    track = track,
                    playerState = playerState,
                    isSyncedLyricsReady = isSyncedLyricsReady,
                    onClick = onExpandPlayer,
                    onOpenLyrics = onOpenLyricsDirect,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        LiquidGlassBottomNav(
            activeTab = activeTab,
            onTabSelected = onTabSelected,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MiniPlayerBar(
    track: Track,
    playerState: PlayerState,
    isSyncedLyricsReady: Boolean,
    onClick: () -> Unit,
    onOpenLyrics: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val muse = LocalMuseColors.current
    val accent = muse.accent
    val secondary = muse.secondaryAccent
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val shape = RoundedCornerShape(22.dp)
    val swipeThresholdPx = with(density) { 78.dp.toPx() }
    val expandThresholdPx = with(density) { 46.dp.toPx() }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "mini_press_scale"
    )

    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val sourceDotColor = when (track.sourceType) {
        TrackSource.LOCAL_FULL -> StatusLocalBadge
        TrackSource.AUDIUS_FULL -> MuseCyan
        TrackSource.ITUNES_PREVIEW -> StatusPreviewBadge
        TrackSource.CURATED_REF -> TextTertiary
    }
    val sourceShortLabel = when (track.sourceType) {
        TrackSource.LOCAL_FULL -> "LOCAL"
        TrackSource.AUDIUS_FULL -> "FULL"
        TrackSource.ITUNES_PREVIEW -> "30s"
        TrackSource.CURATED_REF -> "LINK"
    }

    val glassRimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.10f),
            accent.copy(alpha = 0.18f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = dragX.value
                translationY = dragY.value
                val swipeProgress = (abs(dragX.value) / (swipeThresholdPx * 2.2f)).coerceIn(0f, 0.32f)
                alpha = 1f - swipeProgress
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.78f)
            )
            .clip(shape)
            .background(Color(0xE0111420), shape)
            .drawBehind {
                // Soft Apple Music song-colored bloom radiating behind the artwork
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (playerState.isPlaying) 0.34f else 0.22f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.height * 0.65f, size.height * 0.5f),
                        radius = size.width * 0.56f
                    ),
                    radius = size.width * 0.56f,
                    center = Offset(size.height * 0.65f, size.height * 0.5f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.25f),
                        radius = size.width * 0.44f
                    ),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.92f, size.height * 0.25f)
                )
                // Specular top sheen inside the glass pill
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f
                    )
                )
            }
            .border(width = 0.9.dp, brush = glassRimBrush, shape = shape)
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val offset = dragX.value
                        scope.launch {
                            when {
                                offset <= -swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSkipNext()
                                }
                                offset >= swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSkipPrevious()
                                }
                            }
                            dragX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.75f)) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            dragX.snapTo((dragX.value + dragAmount * 0.78f).coerceIn(-160f, 160f))
                        }
                    }
                )
            }
            .pointerInput(track.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val y = dragY.value
                        scope.launch {
                            if (y <= -expandThresholdPx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            }
                            dragY.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium))
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragY.animateTo(0f, spring(dampingRatio = 0.75f)) }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount < 0f || dragY.value < 0f) {
                            change.consume()
                            scope.launch {
                                dragY.snapTo((dragY.value + dragAmount * 0.6f).coerceIn(-80f, 0f))
                            }
                        }
                    }
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle Apple Music grabber hairline centered at top of the pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated artwork + track info crossfade when skipping
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)))
                    },
                    label = "mini_track_transition",
                    modifier = Modifier.weight(1f)
                ) { current ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(11.dp),
                                ambientColor = Color.Black,
                                spotColor = accent.copy(alpha = 0.4f)
                            )
                        ) {
                            TrackArtwork(
                                artworkUrl = current.artworkUrl,
                                artworkResName = current.artworkResName,
                                size = 44.dp,
                                cornerRadius = 11.dp
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 1600
                                )
                            )
                            Spacer(Modifier.height(1.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (playerState.isPlaying && !playerState.isBuffering) {
                                    MiniEqualizerBars(color = accent)
                                }
                                Text(
                                    text = current.artist,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = TextPrimary.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(sourceDotColor)
                                )
                                Text(
                                    text = sourceShortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = sourceDotColor.copy(alpha = 0.92f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Apple Music right-side controls (48.dp touch targets guaranteed)
                IconButton(
                    onClick = onOpenLyrics,
                    modifier = Modifier.testTag("mini_lyrics_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Lyrics,
                            contentDescription = if (isSyncedLyricsReady) "Open synced lyrics" else "Open lyrics",
                            tint = if (isSyncedLyricsReady) StatusLocalBadge else TextPrimary.copy(alpha = 0.78f),
                            modifier = Modifier.size(19.dp)
                        )
                        if (isSyncedLyricsReady) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(StatusLocalBadge)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause")
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            color = TextPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        AnimatedContent(
                            targetState = playerState.isPlaying,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.72f, animationSpec = tween(160)) + fadeIn(tween(140))) togetherWith
                                    (scaleOut(targetScale = 0.72f, animationSpec = tween(120)) + fadeOut(tween(100)))
                            },
                            label = "mini_play_icon"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = TextPrimary,
                                modifier = Modifier.size(29.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Next track",
                        tint = TextPrimary.copy(alpha = 0.90f),
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            // Inset luminous hairline progress track inside rounded pill curve
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 5.dp)
                    .height(2.2.dp)
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    size = size,
                    cornerRadius = radius
                )
                if (progress > 0f) {
                    val activeWidth = (size.width * progress).coerceAtLeast(size.height)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), accent),
                            startX = 0f,
                            endX = activeWidth
                        ),
                        size = Size(activeWidth, size.height),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(color: Color) {
    val infinite = rememberInfiniteTransition(label = "mini_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Restart
        ),
        label = "mini_eq_phase"
    )
    Canvas(modifier = Modifier.size(width = 11.dp, height = 10.dp)) {
        val barWidth = size.width / 5f
        val gap = barWidth
        val fractions = listOf(
            0.35f + 0.65f * ((sin(phase) + 1f) / 2f),
            0.30f + 0.70f * ((sin(phase + 2.1f) + 1f) / 2f),
            0.35f + 0.65f * ((sin(phase + 4.2f) + 1f) / 2f)
        )
        fractions.forEachIndexed { idx, frac ->
            val h = size.height * frac
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun LiquidGlassBottomNav(
    activeTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalMuseColors.current.accent
    val navShape = RoundedCornerShape(26.dp)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = navShape,
                ambientColor = Color.Black,
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(navShape)
            .background(Color(0xDE0B0E18), navShape)
            .border(0.85.dp, rimBrush, navShape)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon: ImageVector = when (tab) {
                NavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                NavTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                NavTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                NavTab.PLAYLISTS -> if (selected) Icons.AutoMirrored.Filled.QueueMusic else Icons.Outlined.PlaylistPlay
                NavTab.MUSE_AI -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                NavTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (selected) {
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.10f))
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onTabSelected(tab) }
                    .testTag("nav_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) accent else TextTertiary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (tab == NavTab.PLAYLISTS) "Lists" else tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = if (selected) accent else TextTertiary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenPlayerOverlay(
    playerState: PlayerState,
    isFavorite: Boolean,
    isLyricsVisible: Boolean,
    lyricsState: AsyncState<LyricsResult>,
    lyricsOffsetMs: Long = 0L,
    isSyncedLyricsReady: Boolean = false,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onCloseLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit = {},
    onResetLyricsOffset: () -> Unit = {},
    onPickLrcFile: () -> Unit,
    onAttachVideoSurface: (AndroidSurface?) -> Unit = {},
    onSetVideoMode: (Boolean) -> Unit = {},
    onPickLocalVideo: () -> Unit = {},
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenExternalSheet: (Track) -> Unit
) {
    val track = playerState.currentTrack ?: return
    val accent = LocalMuseColors.current.accent
    val context = LocalContext.current
    var showVideoOptions by remember { mutableStateOf(false) }

    // Apple Music breathing album cover: lifts full when playing, settles softly when paused
    val artScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1.0f else 0.87f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "player_art_breath"
    )

    BackHandler(enabled = true) {
        if (isLyricsVisible) onCloseLyrics() else onClose()
    }

    DynamicAmbientBackground(intensity = 0.48f, animateOrbs = playerState.isPlaying) {
        AnimatedContent(
            targetState = isLyricsVisible,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
            },
            label = "player_lyrics_crossfade"
        ) { showingLyrics ->
            if (showingLyrics) {
                LyricsLiquidGlassStage(
                    track = track,
                    playerState = playerState,
                    lyricsState = lyricsState,
                    lyricsOffsetMs = lyricsOffsetMs,
                    onAdjustOffset = onAdjustLyricsOffset,
                    onResetOffset = onResetLyricsOffset,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeek = onSeek,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onRetry = onRetryLyrics,
                    onPickLrcFile = onPickLrcFile,
                    onClose = onCloseLyrics
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header with swipe-down hint
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount > 26f) onClose()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("player_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Close player",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (playerState.hasVideoTrack) {
                                    // Crisp Audio / Video switch pill when playing a local music video
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(GlassFillHigh)
                                            .border(0.75.dp, GlassStrokeStrong, CircleShape)
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (!playerState.isVideoMode) accent else Color.Transparent)
                                                .clickable { onSetVideoMode(false) }
                                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                "Audio",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (!playerState.isVideoMode) Color(0xFF06070B) else TextSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (playerState.isVideoMode) accent else Color.Transparent)
                                                .clickable { onSetVideoMode(true) }
                                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                "Video",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (playerState.isVideoMode) Color(0xFF06070B) else TextSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "NOW PLAYING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    SourceBadge(sourceType = track.sourceType)
                                }
                            }
                            IconButton(onClick = { onOpenExternalSheet(track) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open full track in official service",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(0.55f))

                    // Center Stage: Smooth switch between In-App Video TextureView and Breathing Original Cover Art
                    AnimatedContent(
                        targetState = playerState.isVideoMode && playerState.hasVideoTrack,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                        },
                        label = "stage_video_audio_switch"
                    ) { showVideo ->
                        if (showVideo) {
                            val ratio = if (playerState.videoWidth > 0 && playerState.videoHeight > 0) {
                                (playerState.videoWidth.toFloat() / playerState.videoHeight.toFloat()).coerceIn(0.65f, 2.2f)
                            } else 16f / 9f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                                    .shadow(
                                        elevation = 24.dp,
                                        shape = RoundedCornerShape(24.dp),
                                        ambientColor = accent.copy(alpha = 0.35f),
                                        spotColor = Color.Black
                                    )
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.Black)
                                    .border(1.dp, GlassStrokeStrong, RoundedCornerShape(24.dp))
                                    .clickable { onTogglePlayPause() }
                                    .testTag("player_video_stage"),
                                contentAlignment = Alignment.Center
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        TextureView(ctx).apply {
                                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                                    onAttachVideoSurface(AndroidSurface(st))
                                                }
                                                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                                                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                                    onAttachVideoSurface(null)
                                                    return true
                                                }
                                                override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (!playerState.isPlaying && !playerState.isBuffering) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.52f))
                                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, "Play video", tint = Color.White, modifier = Modifier.size(34.dp))
                                    }
                                }
                            }
                        } else {
                            AnimatedContent(
                                targetState = track,
                                transitionSpec = {
                                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.92f, animationSpec = tween(280))) togetherWith
                                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180)))
                                },
                                label = "player_cover_crossfade"
                            ) { activeTrack ->
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = artScale
                                            scaleY = artScale
                                        }
                                        .shadow(
                                            elevation = if (playerState.isPlaying) 30.dp else 14.dp,
                                            shape = RoundedCornerShape(30.dp),
                                            ambientColor = accent.copy(alpha = 0.45f),
                                            spotColor = accent.copy(alpha = 0.55f)
                                        )
                                ) {
                                    TrackArtwork(
                                        artworkUrl = activeTrack.artworkUrl,
                                        artworkResName = activeTrack.artworkResName,
                                        contentDescription = "${activeTrack.title} original cover art",
                                        size = 300.dp,
                                        cornerRadius = 30.dp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 1600
                                )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(track.artist)
                                    if (track.album.isNotBlank()) append(" • ${track.album}")
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("player_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (isFavorite) accent else TextSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    if (!playerState.errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = playerState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(14.dp))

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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTimeMs(playerState.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = formatTimeMs(playerState.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = "Toggle shuffle",
                                tint = if (playerState.shuffleEnabled) accent else TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = onSkipPrevious) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Surface(
                            onClick = onTogglePlayPause,
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier
                                .size(72.dp)
                                .shadow(
                                    elevation = 16.dp,
                                    shape = CircleShape,
                                    ambientColor = accent.copy(alpha = 0.5f),
                                    spotColor = accent.copy(alpha = 0.5f)
                                )
                                .testTag("player_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (playerState.isBuffering) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF06070B),
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    AnimatedContent(
                                        targetState = playerState.isPlaying,
                                        transitionSpec = {
                                            (scaleIn(initialScale = 0.7f, animationSpec = tween(150)) + fadeIn()) togetherWith
                                                (scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut())
                                        },
                                        label = "player_main_play_icon"
                                    ) { playing ->
                                        Icon(
                                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (playing) "Pause" else "Play",
                                            tint = Color(0xFF06070B),
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = onSkipNext) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next track",
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (playerState.repeatMode == RepeatMode.ONE) {
                                    Icons.Filled.RepeatOne
                                } else {
                                    Icons.Filled.Repeat
                                },
                                contentDescription = "Cycle repeat mode",
                                tint = if (playerState.repeatMode != RepeatMode.OFF) accent else TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            PlayerActionButton(
                                icon = Icons.Filled.Lyrics,
                                label = if (isSyncedLyricsReady) "Synced" else "Lyrics",
                                highlightDotColor = if (isSyncedLyricsReady) StatusLocalBadge else null,
                                onClick = onOpenLyrics
                            )
                            PlayerActionButton(
                                icon = Icons.Filled.OndemandVideo,
                                label = "Video",
                                highlightDotColor = if (playerState.hasVideoTrack) accent else null,
                                onClick = { showVideoOptions = true }
                            )
                            PlayerActionButton(Icons.AutoMirrored.Filled.QueueMusic, "Queue", null, onOpenQueue)
                            PlayerActionButton(Icons.Filled.Add, "Save", null) { onAddToPlaylist(track) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    if (showVideoOptions) {
        AlertDialog(
            onDismissRequest = { showVideoOptions = false },
            containerColor = ObsidianElevated,
            title = { Text("Music Video", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Play a local music video directly inside SevenMuse, or open the official video on YouTube.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    ServiceOpenRow("Play Local Video (.mp4 / .webm)", MuseCyan, icon = Icons.Filled.VideoFile) {
                        showVideoOptions = false
                        onPickLocalVideo()
                    }
                    ServiceOpenRow("Official Video on YouTube", YouTubeMusicRed, icon = Icons.Filled.OndemandVideo) {
                        showVideoOptions = false
                        ExternalServiceLauncher.openMusicVideo(context, track)
                    }
                    ServiceOpenRow("Full Song in Official Apps", accent, icon = Icons.AutoMirrored.Filled.OpenInNew) {
                        showVideoOptions = false
                        onOpenExternalSheet(track)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVideoOptions = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlayerActionButton(
    icon: ImageVector,
    label: String,
    highlightDotColor: Color? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = highlightDotColor ?: TextPrimary,
                modifier = Modifier.size(21.dp)
            )
            if (highlightDotColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(highlightDotColor)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = highlightDotColor ?: TextSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playerState: PlayerState,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianElevated,
        contentColor = TextPrimary
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Up Next (${playerState.queue.size})", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                if (playerState.queue.isNotEmpty()) {
                    TextButton(onClick = onClearQueue) {
                        Text("Clear", color = StatusError)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (playerState.queue.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Queue is empty.", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(playerState.queue) { index, track ->
                        val active = index == playerState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) LocalMuseColors.current.accent.copy(alpha = 0.14f) else GlassFillLow)
                                .clickable { onPlayIndex(index) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(track.artworkUrl, track.artworkResName, size = 44.dp, cornerRadius = 10.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = if (active) LocalMuseColors.current.accent else TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                            }
                            IconButton(onClick = { onRemoveIndex(index) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from queue", tint = TextTertiary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onQuickCreate: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("Add to Playlist", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "\"${track.title}\" by ${track.artist}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlists.isEmpty()) {
                    Text(
                        "You haven't created a playlist yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextTertiary
                    )
                } else {
                    playlists.forEach { pl ->
                        LiquidGlassCard(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                onSelectPlaylist(pl.id)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = LocalMuseColors.current.accent)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${pl.trackCount} tracks • ${pl.mood}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onQuickCreate()
            }) {
                Text("New Playlist", color = LocalMuseColors.current.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@Composable
fun ExternalServiceSheet(
    track: Track,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Column {
                Text(track.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip(if (isFavorite) "Saved" else "Favorite", isFavorite, { onToggleFavorite(); onDismiss() }, Modifier.weight(1f))
                    GlassChip("Queue", false, { onAddToQueue(); onDismiss() }, Modifier.weight(1f))
                    GlassChip("Playlist", false, { onDismiss(); onAddToPlaylist() }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text("Open full track in official app:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                ServiceOpenRow("Spotify", SpotifyGreen) {
                    ExternalServiceLauncher.openTrack(context, ExternalMusicService.SPOTIFY, track)
                    onDismiss()
                }
                ServiceOpenRow("Apple Music", AppleMusicPink) {
                    ExternalServiceLauncher.openTrack(context, ExternalMusicService.APPLE_MUSIC, track)
                    onDismiss()
                }
                ServiceOpenRow("YouTube Music", YouTubeMusicRed) {
                    ExternalServiceLauncher.openTrack(context, ExternalMusicService.YOUTUBE_MUSIC, track)
                    onDismiss()
                }
                ServiceOpenRow("Watch Official Video", YouTubeMusicRed, icon = Icons.Filled.OndemandVideo) {
                    ExternalServiceLauncher.openMusicVideo(context, track)
                    onDismiss()
                }
                Text(
                    "Note: SevenMuse streams full original tracks via Audius and plays your local files & videos. Commercial labels remain linked to official apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = LocalMuseColors.current.accent) }
        }
    )
}

@Composable
private fun ServiceOpenRow(
    name: String,
    brandColor: Color,
    icon: ImageVector = Icons.AutoMirrored.Filled.OpenInNew,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = brandColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(icon, contentDescription = null, tint = brandColor, modifier = Modifier.size(18.dp))
        }
    }
}
