package com.hossainkhan.vision.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import com.slack.circuit.sharedelements.SharedTransitionKey

/**
 * Typed Circuit [SharedTransitionKey] linking a photo card/tile to its hero frame on the detail screen.
 */
data class PhotoSharedTransitionKey(
    val slug: String,
    val type: ElementType = ElementType.Image,
) : SharedTransitionKey {
    enum class ElementType {
        Image,
    }
}

/**
 * Wraps [content] with a Circuit `SharedElementTransitionScope` modifier keyed by [slug].
 *
 * Uses `findAnimatedScope(Navigation)` rather than `requireAnimatedScope` so reusable panes
 * (such as tablet split-pane detail views and `@Preview`s) degrade safely to a no-op when no
 * navigation transition scope is active.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedPhotoTransition(
    slug: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    clipShape: Shape = RectangleShape,
    content: @Composable (Modifier) -> Unit,
) {
    if (!enabled) {
        content(modifier)
        return
    }
    SharedElementTransitionScope {
        val animatedScope = findAnimatedScope(SharedElementTransitionScope.AnimatedScope.Navigation)
        val sharedModifier =
            if (animatedScope != null) {
                Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = PhotoSharedTransitionKey(slug = slug)),
                    animatedVisibilityScope = animatedScope,
                    clipInOverlayDuringTransition = OverlayClip(clipShape),
                )
            } else {
                Modifier
            }
        content(sharedModifier.then(modifier))
    }
}
