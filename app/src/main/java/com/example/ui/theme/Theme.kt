package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DynamicMuseColors(
    val accent: Color = MuseCyan,
    val secondaryAccent: Color = MuseViolet,
    val background: Color = ObsidianBase,
    val isPureBlack: Boolean = false
)

val LocalMuseColors = staticCompositionLocalOf { DynamicMuseColors() }

val SevenMuseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SevenMuseTheme(
    targetAccent: Color = MuseCyan,
    targetSecondaryAccent: Color = MuseViolet,
    pureBlackBackground: Boolean = false,
    content: @Composable () -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 700),
        label = "accent_anim"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetSecondaryAccent,
        animationSpec = tween(durationMillis = 700),
        label = "secondary_accent_anim"
    )
    val bgColor = if (pureBlackBackground) ObsidianPureBlack else ObsidianBase

    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = ObsidianBase,
        primaryContainer = animatedAccent.copy(alpha = 0.18f),
        onPrimaryContainer = TextPrimary,
        secondary = animatedSecondary,
        onSecondary = ObsidianBase,
        secondaryContainer = animatedSecondary.copy(alpha = 0.18f),
        onSecondaryContainer = TextPrimary,
        tertiary = MuseRose,
        onTertiary = ObsidianBase,
        background = bgColor,
        onBackground = TextPrimary,
        surface = ObsidianElevated,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurface,
        onSurfaceVariant = TextSecondary,
        outline = GlassStroke,
        outlineVariant = GlassFillMid,
        error = StatusError,
        onError = ObsidianBase
    )

    val museColors = DynamicMuseColors(
        accent = animatedAccent,
        secondaryAccent = animatedSecondary,
        background = bgColor,
        isPureBlack = pureBlackBackground
    )

    CompositionLocalProvider(LocalMuseColors provides museColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SevenMuseTypography,
            shapes = SevenMuseShapes,
            content = content
        )
    }
}
