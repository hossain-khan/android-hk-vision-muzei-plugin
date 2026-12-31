package com.hossainkhan.vision.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts dominant/vibrant/muted color swatches from [imageUrl] using Coil 3 and AndroidX Palette.
 */
@Composable
fun ColorPaletteStrip(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var swatches by remember(imageUrl) { mutableStateOf<List<Color>>(emptyList()) }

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
                            palette.dominantSwatch?.rgb?.let { add(Color(it)) }
                            palette.mutedSwatch?.rgb?.let { add(Color(it)) }
                            palette.darkMutedSwatch?.rgb?.let { add(Color(it)) }
                            palette.lightMutedSwatch?.rgb?.let { add(Color(it)) }
                            palette.vibrantSwatch?.rgb?.let { add(Color(it)) }
                            palette.darkVibrantSwatch?.rgb?.let { add(Color(it)) }
                        }.distinct().take(6)
                    } else {
                        emptyList()
                    }
                }.getOrDefault(emptyList())
            }
        swatches = extracted
    }

    if (swatches.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Palette",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                            .background(swatch)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(6.dp),
                            ),
                )
            }
        }
    }
}
