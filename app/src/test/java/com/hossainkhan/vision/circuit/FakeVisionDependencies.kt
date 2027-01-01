package com.hossainkhan.vision.circuit

import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.ContentType
import com.hossainkhan.vision.data.model.ExifInfo
import com.hossainkhan.vision.data.model.FeaturedExhibition
import com.hossainkhan.vision.data.model.FocalPoint
import com.hossainkhan.vision.data.model.HomeData
import com.hossainkhan.vision.data.model.SiteCounts
import com.hossainkhan.vision.data.model.SiteInfo
import com.hossainkhan.vision.data.preferences.ThemeMode
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException

internal class FakeVisionRepository(
    var shouldFail: Boolean = false,
    var homeShouldFail: Boolean = false,
    var projects: List<ContentItem> = defaultProjects(),
    var posts: List<ContentItem> = defaultPosts(),
    var pages: List<ContentItem> = defaultPages(),
    var homeData: HomeData? =
        HomeData(
            featured =
                FeaturedExhibition(
                    item = defaultProjects().first(),
                    mode = "pinned",
                    eyebrow = "FEATURED EXHIBITION • 2026",
                    ctaLabel = "Enter Exhibition",
                    focalPoint = FocalPoint(x = 0.5f, y = 0.65f),
                ),
            virtualRooms = defaultProjects().drop(1),
            recentPosts = defaultPosts(),
        ),
    var siteInfo: SiteInfo =
        SiteInfo(
            title = "H.K. Vision",
            url = "https://vision.hossainkhan.com",
            tagline = "Photography archive",
            counts = SiteCounts(projects = 2, posts = 1, pages = 1),
        ),
) : VisionRepository {
    override suspend fun getHome(forceRefresh: Boolean): Result<HomeData> =
        if (shouldFail || homeShouldFail || homeData == null) {
            Result.failure(IOException("home unavailable"))
        } else {
            Result.success(homeData!!)
        }

    override suspend fun getProjects(forceRefresh: Boolean): Result<List<ContentItem>> =
        if (shouldFail) Result.failure(IOException("offline")) else Result.success(projects)

    override suspend fun getProject(slug: String): Result<ContentItem> =
        if (shouldFail) {
            Result.failure(IOException("offline"))
        } else {
            projects.firstOrNull { it.slug == slug }?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException(slug))
        }

    override suspend fun getPosts(forceRefresh: Boolean): Result<List<ContentItem>> =
        if (shouldFail) Result.failure(IOException("offline")) else Result.success(posts)

    override suspend fun getPost(slug: String): Result<ContentItem> =
        if (shouldFail) {
            Result.failure(IOException("offline"))
        } else {
            posts.firstOrNull { it.slug == slug }?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException(slug))
        }

    override suspend fun getPages(forceRefresh: Boolean): Result<List<ContentItem>> =
        if (shouldFail) Result.failure(IOException("offline")) else Result.success(pages)

    override suspend fun getPage(slug: String): Result<ContentItem> =
        if (shouldFail) {
            Result.failure(IOException("offline"))
        } else {
            pages.firstOrNull { it.slug == slug }?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException(slug))
        }

    override suspend fun getSiteInfo(forceRefresh: Boolean): Result<SiteInfo> =
        if (shouldFail) Result.failure(IOException("offline")) else Result.success(siteInfo)

    companion object {
        fun defaultProjects(): List<ContentItem> =
            listOf(
                ContentItem(
                    id = "project:crimson-carpet",
                    type = ContentType.PROJECT,
                    slug = "crimson-carpet",
                    title = "Crimson Carpet",
                    date = "2025-10-17T13:24:00Z",
                    year = 2025,
                    url = "https://vision.hossainkhan.com/project/crimson-carpet",
                    path = "/project/crimson-carpet",
                    exif = ExifInfo(camera = "Pixel 9 Pro XL"),
                ),
                ContentItem(
                    id = "project:mountain-falls",
                    type = ContentType.PROJECT,
                    slug = "mountain-falls",
                    title = "Mountain Falls",
                    date = "2017-12-28T13:34:11Z",
                    year = 2017,
                    url = "https://vision.hossainkhan.com/project/mountain-falls",
                    path = "/project/mountain-falls",
                    exif = ExifInfo(camera = "Sony RX-100"),
                ),
            )

        fun defaultPosts(): List<ContentItem> =
            listOf(
                ContentItem(
                    id = "post:exploring-small-town",
                    type = ContentType.POST,
                    slug = "exploring-small-town",
                    title = "Exploring Small Town",
                    date = "2020-01-21T13:48:00Z",
                    year = 2020,
                    url = "https://vision.hossainkhan.com/blog/exploring-small-town",
                    path = "/blog/exploring-small-town",
                ),
            )

        fun defaultPages(): List<ContentItem> =
            listOf(
                ContentItem(
                    id = "page:about",
                    type = ContentType.PAGE,
                    slug = "about",
                    title = "About",
                    url = "https://vision.hossainkhan.com/about",
                    path = "/about",
                ),
            )
    }
}

internal class FakeUserPreferencesRepository(
    initialTheme: ThemeMode = ThemeMode.DARK,
    initialBookmarks: Set<String> = emptySet(),
) : UserPreferencesRepository {
    private val themeState = MutableStateFlow(initialTheme)
    private val bookmarksState = MutableStateFlow(initialBookmarks)

    override val themeMode: Flow<ThemeMode> = themeState
    override val bookmarkedIds: Flow<Set<String>> = bookmarksState

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeState.value = mode
    }

    override suspend fun toggleBookmark(itemId: String) {
        bookmarksState.update { current ->
            if (itemId in current) current - itemId else current + itemId
        }
    }
}
