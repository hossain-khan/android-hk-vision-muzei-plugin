package com.hossainkhan.vision.data.repository

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.data.network.VisionApi
import com.hossainkhan.vision.data.network.dto.ContentItemDto
import com.hossainkhan.vision.data.network.dto.ItemDetailResponseDto
import com.hossainkhan.vision.data.network.dto.PaginatedItemsResponseDto
import com.hossainkhan.vision.data.network.dto.SiteInfoDto
import com.hossainkhan.vision.data.network.dto.SiteResponseDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.IOException

class VisionRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `caches projects in memory and persists snapshot`() =
        runTest {
            val api = FakeVisionApi()
            val store = InMemorySnapshotStore()
            val repo = VisionRepositoryImpl(api, store, json)

            val first = repo.getProjects()
            val second = repo.getProjects()

            assertThat(first.isSuccess).isTrue()
            assertThat(first.getOrThrow()).hasSize(1)
            assertThat(second.getOrThrow()).hasSize(1)
            assertThat(api.projectsCalls).isEqualTo(1)
            assertThat(store.data.containsKey("projects_v1")).isTrue()
        }

    @Test
    fun `falls back to persisted snapshot when network fails`() =
        runTest {
            val api = FakeVisionApi()
            val store = InMemorySnapshotStore()
            val warmRepo = VisionRepositoryImpl(api, store, json)
            warmRepo.getProjects(forceRefresh = true)

            api.shouldFail = true
            val coldRepo = VisionRepositoryImpl(api, store, json)
            val result = coldRepo.getProjects()

            assertThat(result.isSuccess).isTrue()
            assertThat(result.getOrThrow().first().slug).isEqualTo("sample-project")
        }

    @Test
    fun `returns failure when network fails and no snapshot exists`() =
        runTest {
            val api = FakeVisionApi(shouldFail = true)
            val store = InMemorySnapshotStore()
            val repo = VisionRepositoryImpl(api, store, json)

            val result = repo.getProjects()

            assertThat(result.isFailure).isTrue()
        }

    @Test
    fun `getProject falls back to list cache when detail endpoint fails`() =
        runTest {
            val api = FakeVisionApi()
            val store = InMemorySnapshotStore()
            val repo = VisionRepositoryImpl(api, store, json)
            repo.getProjects()

            api.shouldFail = true
            val detail = repo.getProject("sample-project")

            assertThat(detail.isSuccess).isTrue()
            assertThat(detail.getOrThrow().title).isEqualTo("Sample Project")
        }

    private class InMemorySnapshotStore : VisionSnapshotStore {
        val data = mutableMapOf<String, String>()

        override suspend fun read(key: String): String? = data[key]

        override suspend fun write(
            key: String,
            payload: String,
        ) {
            data[key] = payload
        }
    }

    private class FakeVisionApi(
        var shouldFail: Boolean = false,
    ) : VisionApi {
        var projectsCalls: Int = 0

        private val sampleProject =
            ContentItemDto(
                id = "project:sample-project",
                type = "project",
                slug = "sample-project",
                title = "Sample Project",
                url = "https://vision.hossainkhan.com/project/sample-project",
                path = "/project/sample-project",
            )

        override suspend fun getSite(): SiteResponseDto {
            if (shouldFail) throw IOException("offline")
            return SiteResponseDto(site = SiteInfoDto(title = "H.K. Vision", url = "https://vision.hossainkhan.com"))
        }

        override suspend fun listProjects(
            page: Int,
            limit: Int,
            query: String?,
            year: Int?,
            camera: String?,
            lens: String?,
            sort: String?,
        ): PaginatedItemsResponseDto {
            projectsCalls++
            if (shouldFail) throw IOException("offline")
            return PaginatedItemsResponseDto(items = listOf(sampleProject))
        }

        override suspend fun getProject(slug: String): ItemDetailResponseDto {
            if (shouldFail) throw IOException("offline")
            return ItemDetailResponseDto(data = sampleProject.copy(slug = slug))
        }

        override suspend fun listPosts(
            page: Int,
            limit: Int,
            query: String?,
            year: Int?,
            camera: String?,
            lens: String?,
            sort: String?,
        ): PaginatedItemsResponseDto {
            if (shouldFail) throw IOException("offline")
            return PaginatedItemsResponseDto()
        }

        override suspend fun getPost(slug: String): ItemDetailResponseDto {
            if (shouldFail) throw IOException("offline")
            return ItemDetailResponseDto(data = sampleProject.copy(type = "post", slug = slug))
        }

        override suspend fun listPages(
            page: Int,
            limit: Int,
        ): PaginatedItemsResponseDto {
            if (shouldFail) throw IOException("offline")
            return PaginatedItemsResponseDto()
        }

        override suspend fun getPage(slug: String): ItemDetailResponseDto {
            if (shouldFail) throw IOException("offline")
            return ItemDetailResponseDto(data = sampleProject.copy(type = "page", slug = slug))
        }

        override suspend fun search(
            query: String,
            type: String?,
            year: Int?,
            camera: String?,
            lens: String?,
            sort: String?,
            page: Int,
            limit: Int,
        ): PaginatedItemsResponseDto {
            if (shouldFail) throw IOException("offline")
            return PaginatedItemsResponseDto(items = listOf(sampleProject))
        }
    }
}
