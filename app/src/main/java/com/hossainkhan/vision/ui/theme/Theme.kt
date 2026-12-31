package com.hossainkhan.vision.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkGalleryColorScheme =
    darkColorScheme(
        primary = GalleryAmber,
        onPrimary = GalleryOnAmber,
        primaryContainer = GalleryAmberContainer,
        onPrimaryContainer = GalleryIvory,
        secondary = GalleryWarmGold,
        onSecondary = GalleryObsidian,
        secondaryContainer = GallerySurfaceContainerHigh,
        onSecondaryContainer = GalleryIvory,
        background = GalleryObsidian,
        onBackground = GalleryIvory,
        surface = GalleryObsidian,
        onSurface = GalleryIvory,
        surfaceVariant = GallerySurfaceContainer,
        onSurfaceVariant = GalleryMutedSand,
        surfaceContainerLowest = GalleryObsidian,
        surfaceContainerLow = GalleryCharcoal,
        surfaceContainer = GallerySurfaceContainer,
        surfaceContainerHigh = GallerySurfaceContainerHigh,
        surfaceContainerHighest = GallerySurfaceContainerHighest,
        outline = GalleryOutline,
        outlineVariant = GalleryOutlineVariant,
        error = GalleryError,
    )

private val LightGalleryColorScheme =
    lightColorScheme(
        primary = GalleryLightPrimary,
        onPrimary = GalleryLightBackground,
        primaryContainer = GalleryLightPrimaryContainer,
        onPrimaryContainer = GalleryLightOnBackground,
        secondary = GalleryLightOnSurfaceVariant,
        onSecondary = GalleryLightBackground,
        secondaryContainer = GalleryLightSurfaceContainer,
        onSecondaryContainer = GalleryLightOnBackground,
        background = GalleryLightBackground,
        onBackground = GalleryLightOnBackground,
        surface = GalleryLightBackground,
        onSurface = GalleryLightOnBackground,
        surfaceVariant = GalleryLightSurface,
        onSurfaceVariant = GalleryLightOnSurfaceVariant,
        surfaceContainerLow = GalleryLightSurface,
        surfaceContainer = GalleryLightSurfaceContainer,
        surfaceContainerHigh = GalleryLightSurfaceContainerHigh,
        outline = GalleryLightOutline,
    )

@Composable
fun HkVisionAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkGalleryColorScheme else LightGalleryColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HkVisionTypography,
        content = content,
    )
}
