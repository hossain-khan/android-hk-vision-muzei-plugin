package com.hossainkhan.vision.circuit.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.hossainkhan.vision.R
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import com.hossainkhan.vision.ui.components.AdaptiveImage
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.serialization.CircuitSerializable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
@CircuitSerializable(AppScope::class)
data object JournalScreen : Screen {
    @Immutable
    data class State(
        val isLoading: Boolean,
        val errorMessage: String? = null,
        val posts: List<ContentItem> = emptyList(),
        val selectedPost: ContentItem? = null,
        val bookmarkedIds: Set<String> = emptySet(),
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data class OpenPost(
            val post: ContentItem,
            val useSidePane: Boolean,
        ) : Event

        data class ToggleBookmark(
            val itemId: String,
        ) : Event

        data object CloseSidePane : Event
    }
}

@AssistedInject
class JournalPresenter(
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<JournalScreen.State> {
    @Composable
    override fun present(): JournalScreen.State {
        val scope = rememberCoroutineScope()
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var posts by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        var selectedPost by remember { mutableStateOf<ContentItem?>(null) }
        val bookmarkedIds by preferences.bookmarkedIds.collectAsState(initial = emptySet())

        LaunchedEffect(Unit) {
            isLoading = true
            repository
                .getPosts()
                .onSuccess {
                    posts = it
                    errorMessage = null
                }.onFailure { errorMessage = it.message ?: "Unable to load journal." }
            isLoading = false
        }

        return JournalScreen.State(
            isLoading = isLoading && posts.isEmpty(),
            errorMessage = if (posts.isEmpty()) errorMessage else null,
            posts = posts,
            selectedPost = selectedPost,
            bookmarkedIds = bookmarkedIds,
        ) { event ->
            when (event) {
                is JournalScreen.Event.OpenPost -> {
                    if (event.useSidePane) {
                        selectedPost = event.post
                    } else {
                        navigator.goTo(EssayReaderScreen(event.post.slug))
                    }
                }

                is JournalScreen.Event.ToggleBookmark -> {
                    scope.launch { preferences.toggleBookmark(event.itemId) }
                }

                JournalScreen.Event.CloseSidePane -> {
                    selectedPost = null
                }
            }
        }
    }

    @CircuitInject(JournalScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(navigator: Navigator): JournalPresenter
    }
}

@CircuitInject(JournalScreen::class, AppScope::class)
@Composable
fun JournalContent(
    state: JournalScreen.State,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isExpanded = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .weight(if (isExpanded && state.selectedPost != null) 0.45f else 1f)
                        .fillMaxHeight(),
            ) {
                Text(
                    text = "Journal & Essays",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )

                when {
                    state.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    state.errorMessage != null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = state.errorMessage,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(state.posts, key = { it.id }) { post ->
                                JournalCard(
                                    post = post,
                                    isBookmarked = post.id in state.bookmarkedIds,
                                    onClick = {
                                        state.eventSink(
                                            JournalScreen.Event.OpenPost(
                                                post = post,
                                                useSidePane = isExpanded,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (isExpanded && state.selectedPost != null) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                EssayReaderPane(
                    item = state.selectedPost,
                    isBookmarked = state.selectedPost.id in state.bookmarkedIds,
                    onBack = { state.eventSink(JournalScreen.Event.CloseSidePane) },
                    onToggleBookmark = {
                        state.eventSink(JournalScreen.Event.ToggleBookmark(state.selectedPost.id))
                    },
                    modifier =
                        Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun JournalCard(
    post: ContentItem,
    isBookmarked: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(onClick = onClick),
    ) {
        post.featuredImage?.preferredGridUrl?.let { url ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
            ) {
                AdaptiveImage(
                    url = url,
                    contentDescription = post.title,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isBookmarked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bookmark_filled),
                        contentDescription = "Saved",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(20.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            post.date?.take(10)?.takeIf { it.isNotBlank() }?.let { date ->
                Text(
                    text = date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = post.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (post.excerpt.isNotBlank()) {
                Text(
                    text = post.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
