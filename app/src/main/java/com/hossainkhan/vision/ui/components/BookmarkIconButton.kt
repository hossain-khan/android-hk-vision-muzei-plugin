package com.hossainkhan.vision.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.hossainkhan.vision.R

/**
 * Bookmark toggle button with a spring scale bounce (skipping initial composition),
 * smooth tint transition, and haptic feedback on tap.
 */
@Composable
fun BookmarkIconButton(
    isBookmarked: Boolean,
    contentDescription: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    var hasRenderedInitialState by remember { mutableStateOf(false) }

    LaunchedEffect(isBookmarked) {
        if (!hasRenderedInitialState) {
            hasRenderedInitialState = true
            return@LaunchedEffect
        }
        scale.snapTo(1f)
        scale.animateTo(
            targetValue = 1.28f,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
        )
        scale.animateTo(
            targetValue = 1f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
        )
    }

    val tint by animateColorAsState(
        targetValue = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        label = "bookmarkTint",
    )

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggle()
        },
        modifier = modifier,
    ) {
        Icon(
            painter =
                painterResource(
                    if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline,
                ),
            contentDescription = contentDescription,
            tint = tint,
            modifier =
                Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
        )
    }
}
