package com.hossainkhan.vision.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hossainkhan.vision.data.model.ExifInfo

/**
 * Displays structured EXIF camera metadata as compact gallery badges.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExifBadgeRow(
    exif: ExifInfo,
    modifier: Modifier = Modifier,
) {
    val badges =
        buildList {
            exif.camera?.takeIf { it.isNotBlank() }?.let { add(it) }
            exif.focalLength?.takeIf { it.isNotBlank() }?.let { add(it) }
            exif.aperture?.takeIf { it.isNotBlank() }?.let { add("f/$it") }
            exif.shutterSpeed?.takeIf { it.isNotBlank() }?.let { add("${it}s") }
            exif.iso?.takeIf { it.isNotBlank() }?.let { add("ISO $it") }
        }.ifEmpty {
            listOfNotNull(exif.raw?.takeIf { it.isNotBlank() })
        }

    if (badges.isEmpty()) return

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        badges.forEach { badge ->
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(8.dp),
                        ).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
