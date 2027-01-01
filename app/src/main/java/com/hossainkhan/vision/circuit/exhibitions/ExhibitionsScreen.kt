package com.hossainkhan.vision.circuit.exhibitions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.core.layout.WindowSizeClass
import com.hossainkhan.vision.R
import com.hossainkhan.vision.circuit.detail.PhotoDetailScreen
import com.hossainkhan.vision.circuit.gallery.GalleryScreen
import com.hossainkhan.vision.circuit.journal.EssayReaderScreen
import com.hossainkhan.vision.circuit.journal.JournalScreen
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.FeaturedExhibition
import com.hossainkhan.vision.data.model.FocalPoint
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
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.serialization.Serializable

@Serializable
@CircuitSerializable(AppScope::class)
data object ExhibitionsScreen : Screen {
    @Immutable
    data class State(
        val isLoading: Boolean,
        val isRefreshing: Boolean,
        val errorMessage: String? = null,
        val featuredProject: ContentItem? = null,
        val featuredEyebrow: String? = null,
        val featuredCtaLabel: String? = null,
        val featuredFocalPoint: FocalPoint? = null,
        val curatedProjects: List<ContentItem> = emptyList(),
        val recentPosts: List<ContentItem> = emptyList(),
        val savedItems: List<ContentItem> = emptyList(),
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data object Refresh : Event

        data object OpenGallery : Event

        data object OpenJournal : Event

        data class OpenProject(
            val slug: String,
        ) : Event

        data class OpenPost(
            val slug: String,
        ) : Event
    }
}

@AssistedInject
class ExhibitionsPresenter(
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<ExhibitionsScreen.State> {
    @Composable
    override fun present(): ExhibitionsScreen.State {
        var refreshToken by remember { mutableIntStateOf(0) }
        var isLoading by remember { mutableStateOf(true) }
        var isRefreshing by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var featuredExhibition by remember { mutableStateOf<FeaturedExhibition?>(null) }
        var curatedProjects by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        var recentPosts by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        var allProjects by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        var allPosts by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        val bookmarkedIds by preferences.bookmarkedIds.collectAsState(initial = emptySet())

        LaunchedEffect(refreshToken) {
            val forceRefresh = refreshToken > 0
            if (forceRefresh) isRefreshing = true else isLoading = true
            errorMessage = null

            val homeResult = repository.getHome(forceRefresh = forceRefresh)
            val homeData = homeResult.getOrNull()

            if (homeData?.featured != null) {
                featuredExhibition = homeData.featured
                curatedProjects = homeData.virtualRooms
                recentPosts = homeData.recentPosts
            } else {
                // Fall back to /projects + /posts if /home is unavailable or returns no featured item.
                val projectsResult = repository.getProjects(forceRefresh = forceRefresh)
                val postsResult = repository.getPosts(forceRefresh = forceRefresh)

                projectsResult
                    .onSuccess { list ->
                        allProjects = list
                        featuredExhibition = list.firstOrNull()?.let { FeaturedExhibition(item = it) }
                        curatedProjects = list.drop(1).take(12)
                    }.onFailure {
                        errorMessage = it.message ?: homeResult.exceptionOrNull()?.message ?: "Unable to load exhibitions."
                    }
                postsResult.onSuccess { list ->
                    allPosts = list
                    recentPosts = list.take(6)
                }
            }

            isLoading = false
            isRefreshing = false
        }

        // Resolve full lists only when the user actually has bookmarks, keeping cold launches to 1 API call.
        LaunchedEffect(bookmarkedIds.isNotEmpty(), refreshToken) {
            if (bookmarkedIds.isNotEmpty()) {
                val forceRefresh = refreshToken > 0
                if (forceRefresh || allProjects.isEmpty()) {
                    repository.getProjects(forceRefresh = forceRefresh).onSuccess { allProjects = it }
                }
                if (forceRefresh || allPosts.isEmpty()) {
                    repository.getPosts(forceRefresh = forceRefresh).onSuccess { allPosts = it }
                }
            }
        }

        val currentFeatured = featuredExhibition
        val saved =
            remember(allProjects, allPosts, currentFeatured, curatedProjects, recentPosts, bookmarkedIds) {
                val pool =
                    (allProjects + allPosts + listOfNotNull(currentFeatured?.item) + curatedProjects + recentPosts)
                        .distinctBy { it.id }
                pool.filter { it.id in bookmarkedIds }
            }

        return ExhibitionsScreen.State(
            isLoading = isLoading && currentFeatured == null && curatedProjects.isEmpty(),
            isRefreshing = isRefreshing,
            errorMessage = if (currentFeatured == null && curatedProjects.isEmpty()) errorMessage else null,
            featuredProject = currentFeatured?.item,
            featuredEyebrow = currentFeatured?.eyebrow,
            featuredCtaLabel = currentFeatured?.ctaLabel,
            featuredFocalPoint = currentFeatured?.focalPoint,
            curatedProjects = curatedProjects,
            recentPosts = recentPosts,
            savedItems = saved,
        ) { event ->
            when (event) {
                ExhibitionsScreen.Event.Refresh -> refreshToken++
                ExhibitionsScreen.Event.OpenGallery -> navigator.resetRoot(GalleryScreen)
                ExhibitionsScreen.Event.OpenJournal -> navigator.resetRoot(JournalScreen)
                is ExhibitionsScreen.Event.OpenProject -> navigator.goTo(PhotoDetailScreen(event.slug))
                is ExhibitionsScreen.Event.OpenPost -> navigator.goTo(EssayReaderScreen(event.slug))
            }
        }
    }

    @CircuitInject(ExhibitionsScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(navigator: Navigator): ExhibitionsPresenter
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(ExhibitionsScreen::class, AppScope::class)
@Composable
fun ExhibitionsContent(
    state: ExhibitionsScreen.State,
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

            state.errorMessage != null -> {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { state.eventSink(ExhibitionsScreen.Event.Refresh) }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { state.eventSink(ExhibitionsScreen.Event.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        item {
                            ExhibitionsHeader(
                                onSearchClick = { state.eventSink(ExhibitionsScreen.Event.OpenGallery) },
                            )
                        }

                        state.featuredProject?.let { hero ->
                            item {
                                FeaturedExhibitionCard(
                                    item = hero,
                                    eyebrowOverride = state.featuredEyebrow,
                                    ctaLabelOverride = state.featuredCtaLabel,
                                    focalPoint = state.featuredFocalPoint,
                                    onEnter = { state.eventSink(ExhibitionsScreen.Event.OpenProject(hero.slug)) },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }

                        if (state.curatedProjects.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "Virtual Rooms",
                                    actionLabel = "View all",
                                    onAction = { state.eventSink(ExhibitionsScreen.Event.OpenGallery) },
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(state.curatedProjects, key = { _, it -> it.id }) { index, item ->
                                        RoomCard(
                                            index = index + 1,
                                            item = item,
                                            onClick = { state.eventSink(ExhibitionsScreen.Event.OpenProject(item.slug)) },
                                        )
                                    }
                                }
                            }
                        }

                        if (state.savedItems.isNotEmpty()) {
                            item {
                                SectionHeader(title = "Saved Works")
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(state.savedItems, key = { it.id }) { item ->
                                        RoomCard(
                                            index = null,
                                            item = item,
                                            onClick = {
                                                if (item.type.apiValue == "post") {
                                                    state.eventSink(ExhibitionsScreen.Event.OpenPost(item.slug))
                                                } else {
                                                    state.eventSink(ExhibitionsScreen.Event.OpenProject(item.slug))
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (state.recentPosts.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "Essays & Journal",
                                    actionLabel = "All stories",
                                    onAction = { state.eventSink(ExhibitionsScreen.Event.OpenJournal) },
                                )
                            }
                            items(state.recentPosts, key = { it.id }) { post ->
                                JournalHighlightRow(
                                    item = post,
                                    onClick = { state.eventSink(ExhibitionsScreen.Event.OpenPost(post.slug)) },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExhibitionsHeader(onSearchClick: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "H.K. VISION • ARCHIVE",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onSearchClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = "Search Gallery",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Text(
            text = "Now Showing",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun FeaturedExhibitionCard(
    item: ContentItem,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrowOverride: String? = null,
    ctaLabelOverride: String? = null,
    focalPoint: FocalPoint? = null,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isWideScreen = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val sizingModifier =
        if (isWideScreen) {
            Modifier.height(420.dp)
        } else {
            Modifier.aspectRatio(0.92f)
        }
    val heroHazeState = rememberHazeState()
    val imageAlignment =
        remember(focalPoint) {
            if (focalPoint != null) {
                BiasAlignment(
                    horizontalBias = (focalPoint.x * 2f - 1f).coerceIn(-1f, 1f),
                    verticalBias = (focalPoint.y * 2f - 1f).coerceIn(-1f, 1f),
                )
            } else {
                Alignment.Center
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(sizingModifier)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onEnter),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(heroHazeState),
        ) {
            AdaptiveImage(
                url = item.featuredImage?.preferredDetailUrl,
                contentDescription = item.title,
                alignment = imageAlignment,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops =
                                    arrayOf(
                                        0.0f to Color.Transparent,
                                        0.45f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f),
                                        1.0f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f),
                                    ),
                            ),
                        ),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val badge =
                eyebrowOverride?.takeIf { it.isNotBlank() }
                    ?: buildString {
                        append("FEATURED EXHIBITION")
                        item.year?.let { append(" • $it") }
                    }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .hazeBlur(
                            input = HazeInput.Sources(heroHazeState),
                            style = HazeMaterials.ultraThin(),
                        ).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            item.displayExif?.compactSummary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onEnter,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            ) {
                val ctaLabel = ctaLabelOverride?.takeIf { it.isNotBlank() } ?: "Enter Exhibition"
                Text(text = "$ctaLabel →", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun RoomCard(
    index: Int?,
    item: ContentItem,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .width(156.dp)
                .aspectRatio(0.85f)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick),
    ) {
        AdaptiveImage(
            url = item.featuredImage?.preferredGridUrl,
            contentDescription = item.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.35f to Color.Transparent,
                            1.0f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f),
                        ),
                    ),
        )
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
        ) {
            if (index != null) {
                Text(
                    text = "${index.toString().padStart(2, '0')} /",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun JournalHighlightRow(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(onClick = onClick)
                .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AdaptiveImage(
            url = item.featuredImage?.preferredGridUrl,
            contentDescription = item.title,
            modifier =
                Modifier
                    .width(84.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp)),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item.year?.let { year ->
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.excerpt.isNotBlank()) {
                Text(
                    text = item.excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
