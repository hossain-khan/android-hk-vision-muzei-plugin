package com.hossainkhan.vision.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.hossainkhan.vision.data.model.ImageAsset
import com.hossainkhan.vision.ui.theme.GalleryIvory
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState

/**
 * Swipeable full-screen gallery pager powered by Telephoto (`ZoomableAsyncImage`)
 * for automatic bitmap sub-sampling, fling panning, double-tap & quick zoom,
 * and smooth placeholder-to-original transitions.
 */
@Composable
fun ZoomableGalleryPager(
    images: List<ImageAsset>,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    onPageChanged: (Int) -> Unit = {},
) {
    if (images.isEmpty()) return

    val context = LocalContext.current
    val pagerState =
        rememberPagerState(
            initialPage = initialPage.coerceIn(0, images.lastIndex),
            pageCount = { images.size },
        )
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
        onPageChanged(pagerState.currentPage)
    }

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isCurrentPageZoomed,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val asset = images[page]
            val zoomableState = rememberZoomableImageState()
            val zoomFraction = zoomableState.zoomableState.zoomFraction

            LaunchedEffect(zoomFraction, pagerState.currentPage) {
                if (page == pagerState.currentPage) {
                    isCurrentPageZoomed = (zoomFraction ?: 0f) > 0.01f
                }
            }

            val model =
                remember(asset.url, asset.preferredGridUrl) {
                    ImageRequest
                        .Builder(context)
                        .data(asset.preferredDetailUrl.ifBlank { asset.url })
                        .placeholderMemoryCacheKey(asset.preferredGridUrl)
                        .crossfade(true)
                        .build()
                }

            ZoomableAsyncImage(
                model = model,
                state = zoomableState,
                contentDescription = asset.alt.ifBlank { "Photo ${page + 1}" },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (images.size > 1) {
            val dotCount = images.size.coerceAtMost(10)
            // Use a higher-opacity dark scrim pill with a light border and fixed light inactive dots
            // so the indicator stays legible over busy/dark photography in both light and dark themes.
            // (`onSurface` would turn near-black in light mode and disappear against `scrim`.)
            Row(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .background(
                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f),
                            shape = CircleShape,
                        ).border(
                            width = 0.5.dp,
                            color = GalleryIvory.copy(alpha = 0.22f),
                            shape = CircleShape,
                        ).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(dotCount) { index ->
                    val selected = pagerState.currentPage % dotCount == index
                    Box(
                        modifier =
                            Modifier
                                .size(if (selected) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        GalleryIvory.copy(alpha = 0.65f)
                                    },
                                ),
                    )
                }
            }
        }
    }
}
