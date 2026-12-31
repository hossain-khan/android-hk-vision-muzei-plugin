package com.hossainkhan.vision.circuit.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hossainkhan.vision.R
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import com.hossainkhan.vision.ui.components.BookmarkIconButton
import com.hossainkhan.vision.ui.components.ColorPaletteStrip
import com.hossainkhan.vision.ui.components.ExifBadgeRow
import com.hossainkhan.vision.ui.components.MarkdownReader
import com.hossainkhan.vision.ui.components.QuoteCard
import com.hossainkhan.vision.ui.components.SharedPhotoTransition
import com.hossainkhan.vision.ui.components.ZoomableGalleryPager
import com.hossainkhan.vision.ui.components.openInCustomTab
import com.hossainkhan.vision.ui.components.shareLink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.serialization.CircuitSerializable
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
@CircuitSerializable(AppScope::class)
data class PhotoDetailScreen(
    val slug: String,
) : Screen {
    @Immutable
    data class State(
        val isLoading: Boolean,
        val errorMessage: String? = null,
        val item: ContentItem? = null,
        val isBookmarked: Boolean = false,
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data object Back : Event

        data object Retry : Event

        data object ToggleBookmark : Event
    }
}

@AssistedInject
class PhotoDetailPresenter(
    @Assisted private val screen: PhotoDetailScreen,
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<PhotoDetailScreen.State> {
    @Composable
    override fun present(): PhotoDetailScreen.State {
        val scope = rememberCoroutineScope()
        var retryToken by remember { mutableIntStateOf(0) }
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var item by remember { mutableStateOf<ContentItem?>(null) }
        val bookmarkedIds by preferences.bookmarkedIds.collectAsState(initial = emptySet())

        LaunchedEffect(screen.slug, retryToken) {
            isLoading = true
            errorMessage = null
            repository
                .getProject(screen.slug)
                .onSuccess { item = it }
                .onFailure { errorMessage = it.message ?: "Unable to load exhibition." }
            isLoading = false
        }

        val currentItem = item
        return PhotoDetailScreen.State(
            isLoading = isLoading && currentItem == null,
            errorMessage = if (currentItem == null) errorMessage else null,
            item = currentItem,
            isBookmarked = currentItem?.id in bookmarkedIds,
        ) { event ->
            when (event) {
                PhotoDetailScreen.Event.Back -> {
                    navigator.pop()
                }

                PhotoDetailScreen.Event.Retry -> {
                    retryToken++
                }

                PhotoDetailScreen.Event.ToggleBookmark -> {
                    currentItem?.let { target ->
                        scope.launch { preferences.toggleBookmark(target.id) }
                    }
                }
            }
        }
    }

    @CircuitInject(PhotoDetailScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(
            screen: PhotoDetailScreen,
            navigator: Navigator,
        ): PhotoDetailPresenter
    }
}

@CircuitInject(PhotoDetailScreen::class, AppScope::class)
@Composable
fun PhotoDetailContent(
    state: PhotoDetailScreen.State,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            state.errorMessage != null || state.item == null -> {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = state.errorMessage ?: "Photo not found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { state.eventSink(PhotoDetailScreen.Event.Retry) }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                PhotoDetailPane(
                    item = state.item,
                    isBookmarked = state.isBookmarked,
                    onBack = { state.eventSink(PhotoDetailScreen.Event.Back) },
                    onToggleBookmark = { state.eventSink(PhotoDetailScreen.Event.ToggleBookmark) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun PhotoDetailPane(
    item: ContentItem,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
    enableSharedElement: Boolean = true,
) {
    val context = LocalContext.current
    val images = remember(item) { item.allImages }
    var activePage by remember(item.id) { mutableIntStateOf(0) }
    val activeImage = images.getOrNull(activePage) ?: item.featuredImage
    val topBarHazeState = rememberHazeState()
    val scrollState = rememberScrollState()
    var heroHeightPx by remember(item.id) { mutableIntStateOf(0) }

    Box(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(topBarHazeState)
                    .verticalScroll(scrollState),
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            if (images.isNotEmpty()) {
                // Attach sharedElement to the outer hero container (outside Telephoto's zoom layer
                // and outside the parallax graphicsLayer) so morph and pinch-zoom transforms don't conflict.
                SharedPhotoTransition(
                    slug = item.slug,
                    enabled = enableSharedElement,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clipToBounds()
                            .onSizeChanged { heroHeightPx = it.height }
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                ) { sharedModifier ->
                    Box(modifier = sharedModifier) {
                        ZoomableGalleryPager(
                            images = images,
                            onPageChanged = { activePage = it },
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = scrollState.value * 0.3f
                                    },
                        )
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(24.dp),
                        ).clip(RoundedCornerShape(24.dp))
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val heading =
                        buildString {
                            append(item.title)
                            item.year?.let { append(", $it") }
                        }
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    item.date?.take(10)?.takeIf { it.isNotBlank() }?.let { date ->
                        Text(
                            text = "Captured $date",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                (activeImage?.exif?.takeUnless { it.isEmpty } ?: item.displayExif)?.let { exif ->
                    ExifBadgeRow(exif = exif)
                }

                ColorPaletteStrip(imageUrl = activeImage?.preferredGridUrl)

                item.quote?.let { quote ->
                    QuoteCard(quote = quote)
                }

                if (item.bodyMarkdownClean.isNotBlank()) {
                    val galleryUrls =
                        remember(images) {
                            images
                                .flatMap { listOfNotNull(it.url.takeIf(String::isNotBlank), it.path.takeIf(String::isNotBlank)) }
                                .toSet()
                        }
                    // Avoid repeating titles that API markdown bodies emit right below the hero image
                    // (e.g. `## The Cactus Pot 🏖️`), since it is already in the top bar and card header.
                    MarkdownReader(
                        markdown = item.bodyMarkdownClean,
                        ignoredImageUrls = galleryUrls,
                        duplicateTitle = item.title,
                    )
                } else if (item.excerpt.isNotBlank()) {
                    Text(
                        text = item.excerpt,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .hazeBlur(
                        input = HazeInput.Sources(topBarHazeState),
                        style = HazeMaterials.thin(),
                    ).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            // Fade the top-bar title in only after the hero scrolls out of view (deferred read)
            // so the same exhibition title isn't echoed twice on screen at the same time.
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha =
                                when {
                                    images.isEmpty() -> {
                                        1f
                                    }

                                    heroHeightPx <= 0 -> {
                                        0f
                                    }

                                    else -> {
                                        val fadeStart = heroHeightPx * 0.65f
                                        val fadeEnd = heroHeightPx.toFloat()
                                        ((scrollState.value - fadeStart) / (fadeEnd - fadeStart)).coerceIn(0f, 1f)
                                    }
                                }
                        },
            )
            IconButton(onClick = { shareLink(context, item.title, item.url) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = "Share",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = { openInCustomTab(context, item.url) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_open_in_browser),
                    contentDescription = "Open in browser",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            BookmarkIconButton(
                isBookmarked = isBookmarked,
                contentDescription = if (isBookmarked) "Remove bookmark" else "Save photo",
                onToggle = onToggleBookmark,
            )
        }
    }
}
