package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Track
import com.example.model.TrackSource
import com.example.ui.theme.GlassFillHigh
import com.example.ui.theme.GlassFillLow
import com.example.ui.theme.GlassFillMid
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.GlassStrokeStrong
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.MuseCyan
import com.example.ui.theme.StatusLocalBadge
import com.example.ui.theme.StatusPreviewBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DynamicAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 0.28f,
    animateOrbs: Boolean = false,
    content: @Composable () -> Unit
) {
    val muse = LocalMuseColors.current
    val phase = if (animateOrbs && !muse.isPureBlack) {
        val infinite = rememberInfiniteTransition(label = "liquid_orbs")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_phase"
        )
        value
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(muse.background)
            .drawBehind {
                if (!muse.isPureBlack) {
                    val driftX1 = sin(phase) * 0.14f
                    val driftY1 = cos(phase * 0.7f) * 0.08f
                    val driftX2 = cos(phase) * 0.16f
                    val driftY2 = sin(phase * 0.9f) * 0.12f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                muse.accent.copy(alpha = intensity),
                                muse.accent.copy(alpha = intensity * 0.30f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (0.18f + driftX1), size.height * (0.14f + driftY1)),
                            radius = size.width * 1.0f
                        ),
                        radius = size.width * 1.0f,
                        center = Offset(size.width * (0.18f + driftX1), size.height * (0.14f + driftY1))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                muse.secondaryAccent.copy(alpha = intensity * 0.78f),
                                muse.secondaryAccent.copy(alpha = intensity * 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (0.86f + driftX2), size.height * (0.44f + driftY2)),
                            radius = size.width * 0.9f
                        ),
                        radius = size.width * 0.9f,
                        center = Offset(size.width * (0.86f + driftX2), size.height * (0.44f + driftY2))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                muse.accent.copy(alpha = intensity * 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (0.48f - driftX1 * 0.8f), size.height * (0.90f - driftY2 * 0.5f)),
                            radius = size.width * 0.84f
                        ),
                        radius = size.width * 0.84f,
                        center = Offset(size.width * (0.48f - driftX1 * 0.8f), size.height * (0.90f - driftY2 * 0.5f))
                    )
                }
            }
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    highContrast: Boolean = false,
    tintColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    // Multi-stop translucent fill + specular top-left liquid glass rim
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            (tintColor ?: Color.White).copy(alpha = if (highContrast) 0.20f else 0.12f),
            (tintColor ?: Color.White).copy(alpha = if (highContrast) 0.09f else 0.055f),
            Color.White.copy(alpha = if (highContrast) 0.06f else 0.03f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (highContrast) 0.42f else 0.26f),
            Color.White.copy(alpha = 0.08f),
            (tintColor ?: Color.White).copy(alpha = if (highContrast) 0.22f else 0.12f)
        )
    )
    val baseModifier = modifier
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = baseModifier) {
        content()
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val accent = LocalMuseColors.current.accent
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.24f) else GlassFillLow,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.78f) else GlassStroke
        ),
        modifier = modifier
            .height(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TrackArtwork(
    artworkUrl: String,
    artworkResName: String = "",
    contentDescription: String = "Album artwork",
    size: Dp = 54.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val accent = LocalMuseColors.current.accent
    val fallbackRes = drawableResForName(artworkResName)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.28f), GlassFillMid)
                )
            )
            .border(1.dp, GlassStrokeStrong, shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            artworkUrl.isNotBlank() -> {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            fallbackRes != null -> {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = contentDescription,
                    tint = accent,
                    modifier = Modifier.size(size * 0.45f)
                )
            }
        }
    }
}

@Composable
fun SourceBadge(sourceType: TrackSource, modifier: Modifier = Modifier) {
    val color = when (sourceType) {
        TrackSource.LOCAL_FULL -> StatusLocalBadge
        TrackSource.AUDIUS_FULL -> MuseCyan
        TrackSource.ITUNES_PREVIEW -> StatusPreviewBadge
        TrackSource.CURATED_REF -> TextSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(0.75.dp, color.copy(alpha = 0.48f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = sourceType.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalMuseColors.current.accent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrent) accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (isCurrent) 1.dp else 0.dp,
                color = if (isCurrent) accent.copy(alpha = 0.40f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            TrackArtwork(
                artworkUrl = track.artworkUrl,
                artworkResName = track.artworkResName,
                contentDescription = "${track.title} artwork",
                size = 54.dp,
                cornerRadius = 12.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Now playing",
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) accent else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${track.artist} • ${track.language}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SourceBadge(sourceType = track.sourceType)
                if (track.durationMs > 0L) {
                    Text(
                        text = formatTimeMs(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            }
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.semantics { contentDescription = "Toggle favorite for ${track.title}" }
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = if (isFavorite) accent else TextTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.semantics { contentDescription = "More options for ${track.title}" }
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = CircleShape,
                color = GlassFillHigh,
                border = BorderStroke(1.dp, GlassStrokeStrong),
                modifier = Modifier.height(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalMuseColors.current.accent
                    )
                }
            }
        }
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun drawableResForName(name: String): Int? = when (name) {
    "img_hero_ambient" -> R.drawable.img_hero_ambient
    "img_album_midnight" -> R.drawable.img_album_midnight
    "img_album_sunset" -> R.drawable.img_album_sunset
    "img_album_lofi" -> R.drawable.img_album_lofi
    else -> null
}
