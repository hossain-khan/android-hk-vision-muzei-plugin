package com.hossainkhan.vision.circuit.journal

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hossainkhan.vision.R
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import com.hossainkhan.vision.ui.components.AdaptiveImage
import com.hossainkhan.vision.ui.components.BookmarkIconButton
import com.hossainkhan.vision.ui.components.MarkdownReader
import com.hossainkhan.vision.ui.components.QuoteCard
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
import me.saket.telephoto.zoomable.rememberZoomablePeekOverlayState
import me.saket.telephoto.zoomable.zoomablePeekOverlay

@Serializable
@CircuitSerializable(AppScope::class)
data class EssayReaderScreen(
    val slug: String,
    val isPage: Boolean = false,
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
class EssayReaderPresenter(
    @Assisted private val screen: EssayReaderScreen,
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<EssayReaderScreen.State> {
    @Composable
    override fun present(): EssayReaderScreen.State {
        val scope = rememberCoroutineScope()
        var retryToken by remember { mutableIntStateOf(0) }
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var item by remember { mutableStateOf<ContentItem?>(null) }
        val bookmarkedIds by preferences.bookmarkedIds.collectAsState(initial = emptySet())

        LaunchedEffect(screen.slug, screen.isPage, retryToken) {
            isLoading = true
            errorMessage = null
            val result =
                if (screen.isPage) {
                    repository.getPage(screen.slug)
                } else {
                    repository.getPost(screen.slug)
                }
            result
                .onSuccess { item = it }
                .onFailure { errorMessage = it.message ?: "Unable to load story." }
            isLoading = false
        }

        val currentItem = item
        return EssayReaderScreen.State(
            isLoading = isLoading && currentItem == null,
            errorMessage = if (currentItem == null) errorMessage else null,
            item = currentItem,
            isBookmarked = currentItem?.id in bookmarkedIds,
        ) { event ->
            when (event) {
                EssayReaderScreen.Event.Back -> {
                    navigator.pop()
                }

                EssayReaderScreen.Event.Retry -> {
                    retryToken++
                }

                EssayReaderScreen.Event.ToggleBookmark -> {
                    currentItem?.let { target ->
                        scope.launch { preferences.toggleBookmark(target.id) }
                    }
                }
            }
        }
    }

    @CircuitInject(EssayReaderScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(
            screen: EssayReaderScreen,
            navigator: Navigator,
        ): EssayReaderPresenter
    }
}

@CircuitInject(EssayReaderScreen::class, AppScope::class)
@Composable
fun EssayReaderContent(
    state: EssayReaderScreen.State,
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
                        text = state.errorMessage ?: "Story not found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { state.eventSink(EssayReaderScreen.Event.Retry) }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                EssayReaderPane(
                    item = state.item,
                    isBookmarked = state.isBookmarked,
                    onBack = { state.eventSink(EssayReaderScreen.Event.Back) },
                    onToggleBookmark = { state.eventSink(EssayReaderScreen.Event.ToggleBookmark) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun EssayReaderPane(
    item: ContentItem,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val topBarHazeState = rememberHazeState()
    val scrollState = rememberScrollState()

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

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    item.date?.take(10)?.takeIf { it.isNotBlank() }?.let { date ->
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item.featuredImage?.let { hero ->
                        AdaptiveImage(
                            url = hero.preferredDetailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Fit,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 520.dp)
                                    .aspectRatio(hero.aspectRatio)
                                    .zoomablePeekOverlay(rememberZoomablePeekOverlayState())
                                    .clip(RoundedCornerShape(18.dp)),
                        )
                    }
                    item.quote?.let { quote ->
                        QuoteCard(quote = quote)
                    }
                    if (item.bodyMarkdownClean.isNotBlank()) {
                        val heroUrls =
                            remember(item.featuredImage) {
                                listOfNotNull(
                                    item.featuredImage?.url?.takeIf(String::isNotBlank),
                                    item.featuredImage?.path?.takeIf(String::isNotBlank),
                                ).toSet()
                            }
                        MarkdownReader(
                            markdown = item.bodyMarkdownClean,
                            ignoredImageUrls = heroUrls,
                        )
                    } else if (item.excerpt.isNotBlank()) {
                        Text(
                            text = item.excerpt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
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
                Text(
                    text = "JOURNAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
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
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save story",
                    onToggle = onToggleBookmark,
                )
            }

            // Hairline reading-progress bar driven in the layer phase (zero recomposition while scrolling).
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .graphicsLayer {
                            val maxScroll = scrollState.maxValue
                            scaleX = if (maxScroll > 0) (scrollState.value.toFloat() / maxScroll).coerceIn(0f, 1f) else 0f
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }.background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
