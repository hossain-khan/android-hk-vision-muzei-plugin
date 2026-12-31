package com.hossainkhan.vision.circuit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.hossainkhan.vision.R
import com.hossainkhan.vision.circuit.detail.PhotoDetailPane
import com.hossainkhan.vision.circuit.detail.PhotoDetailScreen
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.GalleryFilter
import com.hossainkhan.vision.data.model.SortOrder
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import com.hossainkhan.vision.ui.components.AdaptiveImage
import com.hossainkhan.vision.ui.components.SharedPhotoTransition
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
data object GalleryScreen : Screen {
    @Immutable
    data class State(
        val isLoading: Boolean,
        val errorMessage: String? = null,
        val items: List<ContentItem> = emptyList(),
        val selectedItem: ContentItem? = null,
        val filter: GalleryFilter = GalleryFilter(),
        val availableYears: List<Int> = emptyList(),
        val availableCameras: List<String> = emptyList(),
        val bookmarkedIds: Set<String> = emptySet(),
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data class UpdateQuery(
            val query: String,
        ) : Event

        data class SelectYear(
            val year: Int?,
        ) : Event

        data class SelectCamera(
            val camera: String?,
        ) : Event

        data object ToggleBookmarkedOnly : Event

        data object CycleSort : Event

        data object ClearFilters : Event

        data class OpenItem(
            val item: ContentItem,
            val useSidePane: Boolean,
        ) : Event

        data class ToggleBookmark(
            val itemId: String,
        ) : Event

        data object CloseSidePane : Event
    }
}

@AssistedInject
class GalleryPresenter(
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<GalleryScreen.State> {
    @Composable
    override fun present(): GalleryScreen.State {
        val scope = rememberCoroutineScope()
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var allProjects by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        var filter by remember { mutableStateOf(GalleryFilter()) }
        var selectedItem by remember { mutableStateOf<ContentItem?>(null) }
        val bookmarkedIds by preferences.bookmarkedIds.collectAsState(initial = emptySet())

        LaunchedEffect(Unit) {
            isLoading = true
            repository
                .getProjects()
                .onSuccess {
                    allProjects = it
                    errorMessage = null
                }.onFailure { errorMessage = it.message ?: "Unable to load gallery." }
            isLoading = false
        }

        val years =
            remember(allProjects) {
                allProjects.mapNotNull { it.year }.distinct().sortedDescending()
            }
        val cameras =
            remember(allProjects) {
                allProjects
                    .mapNotNull { it.displayExif?.camera?.takeIf(String::isNotBlank) }
                    .distinct()
                    .sorted()
            }
        val filtered =
            remember(allProjects, filter, bookmarkedIds) {
                applyGalleryFilter(allProjects, filter, bookmarkedIds)
            }

        return GalleryScreen.State(
            isLoading = isLoading && allProjects.isEmpty(),
            errorMessage = if (allProjects.isEmpty()) errorMessage else null,
            items = filtered,
            selectedItem = selectedItem,
            filter = filter,
            availableYears = years,
            availableCameras = cameras,
            bookmarkedIds = bookmarkedIds,
        ) { event ->
            when (event) {
                is GalleryScreen.Event.UpdateQuery -> {
                    filter = filter.copy(query = event.query)
                }

                is GalleryScreen.Event.SelectYear -> {
                    filter = filter.copy(year = if (filter.year == event.year) null else event.year)
                }

                is GalleryScreen.Event.SelectCamera -> {
                    filter = filter.copy(camera = if (filter.camera == event.camera) null else event.camera)
                }

                GalleryScreen.Event.ToggleBookmarkedOnly -> {
                    filter = filter.copy(bookmarkedOnly = !filter.bookmarkedOnly)
                }

                GalleryScreen.Event.CycleSort -> {
                    val values = SortOrder.entries
                    val next = values[(values.indexOf(filter.sort) + 1) % values.size]
                    filter = filter.copy(sort = next)
                }

                GalleryScreen.Event.ClearFilters -> {
                    filter = GalleryFilter()
                }

                is GalleryScreen.Event.OpenItem -> {
                    if (event.useSidePane) {
                        selectedItem = event.item
                    } else {
                        navigator.goTo(PhotoDetailScreen(event.item.slug))
                    }
                }

                is GalleryScreen.Event.ToggleBookmark -> {
                    scope.launch { preferences.toggleBookmark(event.itemId) }
                }

                GalleryScreen.Event.CloseSidePane -> {
                    selectedItem = null
                }
            }
        }
    }

    @CircuitInject(GalleryScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(navigator: Navigator): GalleryPresenter
    }
}

internal fun applyGalleryFilter(
    items: List<ContentItem>,
    filter: GalleryFilter,
    bookmarkedIds: Set<String>,
): List<ContentItem> {
    val q = filter.query.trim().lowercase()
    val filtered =
        items.filter { item ->
            val matchesQuery =
                q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    (
                        item.displayExif
                            ?.camera
                            ?.lowercase()
                            ?.contains(q) == true
                    ) ||
                    item.excerpt.lowercase().contains(q)
            val matchesYear = filter.year == null || item.year == filter.year
            val matchesCamera = filter.camera == null || item.displayExif?.camera == filter.camera
            val matchesBookmark = !filter.bookmarkedOnly || item.id in bookmarkedIds
            matchesQuery && matchesYear && matchesCamera && matchesBookmark
        }
    return when (filter.sort) {
        SortOrder.NEWEST -> filtered.sortedByDescending { it.date.orEmpty() }
        SortOrder.OLDEST -> filtered.sortedBy { it.date.orEmpty() }
        SortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
    }
}

@CircuitInject(GalleryScreen::class, AppScope::class)
@Composable
fun GalleryContent(
    state: GalleryScreen.State,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isExpanded = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    val isSidePaneOpen = isExpanded && state.selectedItem != null
    val columnCount =
        when {
            isSidePaneOpen -> 2
            windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> 3
            else -> 2
        }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .weight(if (isExpanded && state.selectedItem != null) 0.55f else 1f)
                        .fillMaxHeight(),
            ) {
                OutlinedTextField(
                    value = state.filter.query,
                    onValueChange = { state.eventSink(GalleryScreen.Event.UpdateQuery(it)) },
                    placeholder = {
                        Text(
                            text = "Search photos, cameras…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (state.filter.query.isNotEmpty()) {
                            IconButton(onClick = { state.eventSink(GalleryScreen.Event.UpdateQuery("")) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = !state.filter.hasActiveFilters,
                            onClick = { state.eventSink(GalleryScreen.Event.ClearFilters) },
                            label = { Text("All") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.filter.bookmarkedOnly,
                            onClick = { state.eventSink(GalleryScreen.Event.ToggleBookmarkedOnly) },
                            label = { Text("Saved") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.filter.sort != SortOrder.NEWEST,
                            onClick = { state.eventSink(GalleryScreen.Event.CycleSort) },
                            label = { Text("Sort: ${state.filter.sort.label}") },
                        )
                    }
                    items(state.availableYears) { year ->
                        FilterChip(
                            selected = state.filter.year == year,
                            onClick = { state.eventSink(GalleryScreen.Event.SelectYear(year)) },
                            label = { Text(year.toString()) },
                        )
                    }
                    items(state.availableCameras) { camera ->
                        FilterChip(
                            selected = state.filter.camera == camera,
                            onClick = { state.eventSink(GalleryScreen.Event.SelectCamera(camera)) },
                            label = { Text(camera, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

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

                    state.items.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No photos match these filters.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        val uniqueItems = remember(state.items) { state.items.distinctBy { it.id } }
                        key(
                            uniqueItems.size,
                            state.filter.year,
                            state.filter.camera,
                            state.filter.bookmarkedOnly,
                            state.filter.sort,
                        ) {
                            val gridState = rememberLazyStaggeredGridState()
                            LazyVerticalStaggeredGrid(
                                state = gridState,
                                columns = StaggeredGridCells.Fixed(columnCount),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 12.dp,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(uniqueItems, key = { it.id }) { item ->
                                    GalleryTile(
                                        item = item,
                                        isBookmarked = item.id in state.bookmarkedIds,
                                        enableSharedElement = !isExpanded,
                                        onClick = {
                                            state.eventSink(
                                                GalleryScreen.Event.OpenItem(
                                                    item = item,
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
            }

            if (isExpanded && state.selectedItem != null) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PhotoDetailPane(
                    item = state.selectedItem,
                    isBookmarked = state.selectedItem.id in state.bookmarkedIds,
                    enableSharedElement = false,
                    onBack = { state.eventSink(GalleryScreen.Event.CloseSidePane) },
                    onToggleBookmark = {
                        state.eventSink(GalleryScreen.Event.ToggleBookmark(state.selectedItem.id))
                    },
                    modifier =
                        Modifier
                            .weight(0.45f)
                            .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun GalleryTile(
    item: ContentItem,
    isBookmarked: Boolean,
    enableSharedElement: Boolean,
    onClick: () -> Unit,
) {
    val ratio = item.featuredImage?.aspectRatio?.coerceIn(0.72f, 1.55f) ?: 1f
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
    ) {
        SharedPhotoTransition(
            slug = item.slug,
            enabled = enableSharedElement,
            clipShape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) { sharedModifier ->
            AdaptiveImage(
                url = item.featuredImage?.preferredGridUrl,
                contentDescription = item.title,
                modifier = sharedModifier,
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.5f to Color.Transparent,
                            1.0f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.82f),
                        ),
                    ),
        )
        if (isBookmarked) {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark_filled),
                contentDescription = "Saved",
                tint = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(18.dp),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item.displayExif?.camera?.takeIf { it.isNotBlank() }?.let { camera ->
                Text(
                    text = camera.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                                shape = CircleShape,
                            ).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
