package com.hossainkhan.vision.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.MeshGradientPainter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.hossainkhan.vision.ui.theme.GalleryIvory
import com.hossainkhan.vision.ui.theme.GalleryObsidian
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

private val SheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Immutable
internal data class PaletteSwatch(
    val label: String,
    val color: Color,
)

/** Formats a [Color] as an uppercase `#RRGGBB` hex code using [Locale.US]. */
internal fun Color.toHexString(): String = String.format(Locale.US, "#%06X", toArgb() and 0x00FFFFFF)

/**
 * Chooses whichever ink color ([GalleryObsidian] or [GalleryIvory]) yields the higher WCAG
 * contrast ratio against [background] (so mid-tones like `#8898B8` get crisp dark ink).
 */
internal fun contrastingInkColor(background: Color): Color {
    val bgLum = background.luminance()
    val darkContrast = contrastRatio(bgLum, GalleryObsidian.luminance())
    val lightContrast = contrastRatio(bgLum, GalleryIvory.luminance())
    return if (darkContrast >= lightContrast) GalleryObsidian else GalleryIvory
}

private fun contrastRatio(
    lumA: Float,
    lumB: Float,
): Float {
    val lighter = maxOf(lumA, lumB)
    val darker = minOf(lumA, lumB)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Expands any non-empty palette list to [vertexCount] entries by cycling through the extracted
 * swatches so a 2x2 (9-vertex) mesh gradient is always populated even for monochromatic photos.
 *
 * When [seed] is non-null, swatches are deterministically shuffled before cycling so reopening the
 * sheet can vary the mesh layout while keeping every extracted swatch represented.
 */
internal fun buildMeshColors(
    colors: List<Color>,
    vertexCount: Int = 9,
    seed: Int? = null,
): List<Color> {
    if (colors.isEmpty() || vertexCount <= 0) return emptyList()
    val ordered = if (seed != null) colors.shuffled(Random(seed)) else colors
    return List(vertexCount) { index -> ordered[index % ordered.size] }
}

/**
 * Extracts dominant/vibrant/muted color swatches from [imageUrl] using Coil 3 and AndroidX Palette.
 * Tapping the strip opens a frosted-glass bottom sheet rendered over an animated
 * [MeshGradientPainter] where each swatch displays its `#RRGGBB` hex code and copies on tap.
 */
@Composable
fun ColorPaletteStrip(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var swatches by remember(imageUrl) { mutableStateOf<List<PaletteSwatch>>(emptyList()) }
    var showSheet by remember(imageUrl) { mutableStateOf(false) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) return@LaunchedEffect
        val extracted =
            withContext(Dispatchers.IO) {
                runCatching {
                    val loader = SingletonImageLoader.get(context)
                    val request =
                        ImageRequest
                            .Builder(context)
                            .data(imageUrl)
                            .size(200)
                            .allowHardware(false)
                            .build()
                    val result = loader.execute(request)
                    if (result is SuccessResult) {
                        val bitmap = result.image.toBitmap()
                        val palette = Palette.from(bitmap).generate()
                        buildList {
                            palette.dominantSwatch?.rgb?.let { add(PaletteSwatch("Dominant", Color(it))) }
                            palette.mutedSwatch?.rgb?.let { add(PaletteSwatch("Muted", Color(it))) }
                            palette.darkMutedSwatch?.rgb?.let { add(PaletteSwatch("Dark Muted", Color(it))) }
                            palette.lightMutedSwatch?.rgb?.let { add(PaletteSwatch("Light Muted", Color(it))) }
                            palette.vibrantSwatch?.rgb?.let { add(PaletteSwatch("Vibrant", Color(it))) }
                            palette.darkVibrantSwatch?.rgb?.let { add(PaletteSwatch("Dark Vibrant", Color(it))) }
                        }.distinctBy { it.color }.take(6)
                    } else {
                        emptyList()
                    }
                }.getOrDefault(emptyList())
            }
        swatches = extracted
    }

    if (swatches.isEmpty()) return

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Inspect color palette",
                    onClick = { showSheet = true },
                ).padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Palette",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Tap to copy",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            swatches.forEach { swatch ->
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(swatch.color)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(6.dp),
                            ),
                )
            }
        }
    }

    if (showSheet) {
        ColorPaletteBottomSheet(
            swatches = swatches,
            onDismiss = { showSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPaletteBottomSheet(
    swatches: List<PaletteSwatch>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val meshHazeState = rememberHazeState()

    // Pick a fresh seed each time the sheet enters composition (reopens) so the mesh layout varies,
    // while staying stable during recompositions while the sheet remains open.
    val meshSeed = remember { Random.nextInt() }
    val driftDirection = remember(meshSeed) { if (meshSeed % 2 == 0) 1f else -1f }
    val meshColors =
        remember(swatches, meshSeed) {
            buildMeshColors(swatches.map { it.color }, vertexCount = 9, seed = meshSeed)
        }
    val infiniteTransition = rememberInfiniteTransition(label = "paletteMeshDrift")
    val drift by infiniteTransition.animateFloat(
        initialValue = -0.07f * driftDirection,
        targetValue = 0.07f * driftDirection,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 4500, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "meshDrift",
    )

    // `MeshGradientPainter`'s configuration block executes in DrawScope, so reading the animated
    // `drift` state updates vertex positions smoothly without recreating the painter or shaders.
    val meshPainter =
        remember(meshColors) {
            MeshGradientPainter(rows = 2, columns = 2, hasBicubicColor = true) {
                // Row 0 (top edge)
                setVertex(0, 0, Offset(0f, 0f), meshColors[0])
                setVertex(0, 1, Offset(0.5f + drift, 0f), meshColors[1])
                setVertex(0, 2, Offset(1f, 0f), meshColors[2])

                // Row 1 (drifting middle band)
                setVertex(1, 0, Offset(0f, 0.5f - drift), meshColors[3])
                setVertex(1, 1, Offset(0.5f - drift, 0.5f + drift), meshColors[4])
                setVertex(1, 2, Offset(1f, 0.5f + drift), meshColors[5])

                // Row 2 (bottom edge)
                setVertex(2, 0, Offset(0f, 1f), meshColors[6])
                setVertex(2, 1, Offset(0.5f - drift, 1f), meshColors[7])
                setVertex(2, 2, Offset(1f, 1f), meshColors[8])
            }
        }

    fun copyAndClose(
        label: String,
        textToCopy: String,
        toastMessage: String,
    ) {
        context
            .getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(label, textToCopy))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    // Hide the default handle and make the sheet container transparent so our custom handle and
    // animated mesh gradient run edge-to-edge right into the rounded top corners.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(SheetTopShape),
        ) {
            // Live animated MeshGradientPainter rendered behind frosted Haze panels.
            // ModalBottomSheet uses a separate Dialog window, so Haze blurs this in-window mesh.
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .hazeSource(meshHazeState)
                        .paint(painter = meshPainter, contentScale = ContentScale.Crop),
            )

            // Subtle dark tint improves consistency across very bright sky/snow palettes.
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.22f)),
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Drag handle
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(GalleryIvory.copy(alpha = 0.65f)),
                )

                // Frosted Haze header card over the live mesh gradient
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .hazeBlur(
                                input = HazeInput.Sources(meshHazeState),
                                style = HazeMaterials.thin(),
                            ).border(
                                width = 0.75.dp,
                                color = GalleryIvory.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(18.dp),
                            ).padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Color Palette",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Tap a swatch to copy its hex",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                .border(
                                    width = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape,
                                ).clickable(role = Role.Button) {
                                    val allHex = swatches.joinToString(", ") { it.color.toHexString() }
                                    copyAndClose(
                                        label = "Color palette",
                                        textToCopy = allHex,
                                        toastMessage = "Copied ${swatches.size} colors",
                                    )
                                }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Copy all",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Swatch grid with hex codes inside each box (an odd final swatch spans full width)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    swatches.chunked(2).forEach { rowSwatches ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowSwatches.forEach { swatch ->
                                PaletteSwatchTile(
                                    swatch = swatch,
                                    onClick = {
                                        val hex = swatch.color.toHexString()
                                        copyAndClose(
                                            label = swatch.label,
                                            textToCopy = hex,
                                            toastMessage = "Copied $hex",
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Frosted footer container matching header blur strength for uniform contrast
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .hazeBlur(
                                input = HazeInput.Sources(meshHazeState),
                                style = HazeMaterials.thin(),
                            ).border(
                                width = 0.75.dp,
                                color = GalleryIvory.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(14.dp),
                            ).padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${swatches.size} colors extracted from this photo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatchTile(
    swatch: PaletteSwatch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hex = remember(swatch.color) { swatch.color.toHexString() }
    val ink = remember(swatch.color) { contrastingInkColor(swatch.color) }

    Column(
        modifier =
            modifier
                .height(88.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(swatch.color)
                .border(
                    width = 1.dp,
                    color = ink.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(18.dp),
                ).clickable(
                    role = Role.Button,
                    onClickLabel = "Copy ${swatch.label} color $hex",
                    onClick = onClick,
                ).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = swatch.label,
            style = MaterialTheme.typography.labelSmall,
            color = ink.copy(alpha = 0.8f),
        )
        Text(
            text = hex,
            style =
                MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
            color = ink,
        )
    }
}
