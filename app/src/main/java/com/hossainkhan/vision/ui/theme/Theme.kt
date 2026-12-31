package com.hossainkhan.vision.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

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

val HkVisionShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HkVisionAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkGalleryColorScheme else LightGalleryColorScheme
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = HkVisionTypography,
        shapes = HkVisionShapes,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
