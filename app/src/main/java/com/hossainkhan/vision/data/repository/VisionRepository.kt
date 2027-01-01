package com.hossainkhan.vision.data.repository

import android.content.Context
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.HomeData
import com.hossainkhan.vision.data.model.SiteInfo
import com.hossainkhan.vision.data.network.VisionApi
import com.hossainkhan.vision.data.network.dto.ContentItemDto
import com.hossainkhan.vision.data.network.dto.HomeResponseDto
import com.hossainkhan.vision.data.network.dto.PaginatedItemsResponseDto
import com.hossainkhan.vision.data.network.dto.SiteResponseDto
import com.hossainkhan.vision.data.network.dto.toDomain
import com.hossainkhan.vision.di.ApplicationContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Local JSON snapshot store used as an offline fallback when the network is unavailable.
 */
interface VisionSnapshotStore {
    suspend fun read(key: String): String?

    suspend fun write(
        key: String,
        payload: String,
    )
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class FileVisionSnapshotStore(
    @ApplicationContext private val context: Context,
) : VisionSnapshotStore {
    private val cacheDir: File by lazy {
        File(context.filesDir, "vision_snapshots").apply { mkdirs() }
    }

    override suspend fun read(key: String): String? =
        withContext(Dispatchers.IO) {
            val file = File(cacheDir, "$key.json")
            if (file.exists()) file.readText() else null
        }

    override suspend fun write(
        key: String,
        payload: String,
    ) {
        withContext(Dispatchers.IO) {
            File(cacheDir, "$key.json").writeText(payload)
        }
    }
}

interface VisionRepository {
    suspend fun getHome(forceRefresh: Boolean = false): Result<HomeData>

    suspend fun getProjects(forceRefresh: Boolean = false): Result<List<ContentItem>>

    suspend fun getProject(slug: String): Result<ContentItem>

    suspend fun getPosts(forceRefresh: Boolean = false): Result<List<ContentItem>>

    suspend fun getPost(slug: String): Result<ContentItem>

    suspend fun getPages(forceRefresh: Boolean = false): Result<List<ContentItem>>

    suspend fun getPage(slug: String): Result<ContentItem>

    suspend fun getSiteInfo(forceRefresh: Boolean = false): Result<SiteInfo>
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class VisionRepositoryImpl(
    private val api: VisionApi,
    private val snapshotStore: VisionSnapshotStore,
    private val json: Json,
) : VisionRepository {
    private var cachedHome: HomeData? = null
    private var cachedProjects: List<ContentItem>? = null
    private var cachedPosts: List<ContentItem>? = null
    private var cachedPages: List<ContentItem>? = null
    private var cachedSite: SiteInfo? = null

    override suspend fun getHome(forceRefresh: Boolean): Result<HomeData> {
        if (!forceRefresh) cachedHome?.let { return Result.success(it) }
        return fetchWithSnapshot(
            snapshotKey = SNAPSHOT_HOME,
            remote = { api.getHome() },
            decode = { raw -> json.decodeFromString<HomeResponseDto>(raw) },
            encode = { dto -> json.encodeToString(dto) },
            map = { dto -> dto.toDomain() },
        ).onSuccess { cachedHome = it }
    }

    override suspend fun getProjects(forceRefresh: Boolean): Result<List<ContentItem>> {
        if (!forceRefresh) cachedProjects?.let { return Result.success(it) }
        return fetchWithSnapshot(
            snapshotKey = SNAPSHOT_PROJECTS,
            remote = { api.listProjects(page = 1, limit = DEFAULT_LIMIT) },
            decode = { raw -> json.decodeFromString<PaginatedItemsResponseDto>(raw) },
            encode = { dto -> json.encodeToString(dto) },
            map = { dto -> dto.items.map { it.toDomain() } },
        ).onSuccess { cachedProjects = it }
    }

    override suspend fun getProject(slug: String): Result<ContentItem> =
        fetchDetailWithSnapshot(
            snapshotKey = "project_$slug",
            remote = { api.getProject(slug).data },
            fallbackList = { cachedProjects },
            slug = slug,
        )

    override suspend fun getPosts(forceRefresh: Boolean): Result<List<ContentItem>> {
        if (!forceRefresh) cachedPosts?.let { return Result.success(it) }
        return fetchWithSnapshot(
            snapshotKey = SNAPSHOT_POSTS,
            remote = { api.listPosts(page = 1, limit = DEFAULT_LIMIT) },
            decode = { raw -> json.decodeFromString<PaginatedItemsResponseDto>(raw) },
            encode = { dto -> json.encodeToString(dto) },
            map = { dto -> dto.items.map { it.toDomain() } },
        ).onSuccess { cachedPosts = it }
    }

    override suspend fun getPost(slug: String): Result<ContentItem> =
        fetchDetailWithSnapshot(
            snapshotKey = "post_$slug",
            remote = { api.getPost(slug).data },
            fallbackList = { cachedPosts },
            slug = slug,
        )

    override suspend fun getPages(forceRefresh: Boolean): Result<List<ContentItem>> {
        if (!forceRefresh) cachedPages?.let { return Result.success(it) }
        return fetchWithSnapshot(
            snapshotKey = SNAPSHOT_PAGES,
            remote = { api.listPages(page = 1, limit = PAGES_LIMIT) },
            decode = { raw -> json.decodeFromString<PaginatedItemsResponseDto>(raw) },
            encode = { dto -> json.encodeToString(dto) },
            map = { dto -> dto.items.map { it.toDomain() } },
        ).onSuccess { cachedPages = it }
    }

    override suspend fun getPage(slug: String): Result<ContentItem> =
        fetchDetailWithSnapshot(
            snapshotKey = "page_$slug",
            remote = { api.getPage(slug).data },
            fallbackList = { cachedPages },
            slug = slug,
        )

    override suspend fun getSiteInfo(forceRefresh: Boolean): Result<SiteInfo> {
        if (!forceRefresh) cachedSite?.let { return Result.success(it) }
        return fetchWithSnapshot(
            snapshotKey = SNAPSHOT_SITE,
            remote = { api.getSite() },
            decode = { raw -> json.decodeFromString<SiteResponseDto>(raw) },
            encode = { dto -> json.encodeToString(dto) },
            map = { dto -> dto.toDomain() },
        ).onSuccess { cachedSite = it }
    }

    private suspend fun <DTO, T> fetchWithSnapshot(
        snapshotKey: String,
        remote: suspend () -> DTO,
        decode: (String) -> DTO,
        encode: (DTO) -> String,
        map: (DTO) -> T,
    ): Result<T> =
        try {
            val dto = remote()
            tryWriteSnapshot(snapshotKey, encode(dto))
            Result.success(map(dto))
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            val fallback =
                runCatching {
                    snapshotStore.read(snapshotKey)?.let { raw -> map(decode(raw)) }
                }.getOrNull()
            if (fallback != null) Result.success(fallback) else Result.failure(error)
        }

    private suspend fun fetchDetailWithSnapshot(
        snapshotKey: String,
        remote: suspend () -> ContentItemDto,
        fallbackList: () -> List<ContentItem>?,
        slug: String,
    ): Result<ContentItem> =
        try {
            val dto = remote()
            tryWriteSnapshot(snapshotKey, json.encodeToString(dto))
            Result.success(dto.toDomain())
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            val fromSnapshot =
                runCatching {
                    snapshotStore.read(snapshotKey)?.let { raw ->
                        json.decodeFromString<ContentItemDto>(raw).toDomain()
                    }
                }.getOrNull()
            val fromMemory = fallbackList()?.firstOrNull { it.slug == slug }
            val fallback = fromSnapshot ?: fromMemory
            if (fallback != null) Result.success(fallback) else Result.failure(error)
        }

    private suspend fun tryWriteSnapshot(
        key: String,
        payload: String,
    ) {
        try {
            snapshotStore.write(key, payload)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Snapshot persistence is best-effort for offline fallback.
        }
    }

    private companion object {
        const val DEFAULT_LIMIT = 50
        const val PAGES_LIMIT = 20
        const val SNAPSHOT_HOME = "home_v1"
        const val SNAPSHOT_PROJECTS = "projects_v1"
        const val SNAPSHOT_POSTS = "posts_v1"
        const val SNAPSHOT_PAGES = "pages_v1"
        const val SNAPSHOT_SITE = "site_v1"
    }
}
