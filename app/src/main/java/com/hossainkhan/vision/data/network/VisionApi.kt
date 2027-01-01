package com.hossainkhan.vision.data.network

import com.hossainkhan.vision.data.network.dto.HomeResponseDto
import com.hossainkhan.vision.data.network.dto.ItemDetailResponseDto
import com.hossainkhan.vision.data.network.dto.PaginatedItemsResponseDto
import com.hossainkhan.vision.data.network.dto.SiteResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for the H.K. Vision v1 edge API (`https://vision-api.hossainkhan.com`).
 */
interface VisionApi {
    @GET("api/v1/site")
    suspend fun getSite(): SiteResponseDto

    @GET("api/v1/home")
    suspend fun getHome(): HomeResponseDto

    @GET("api/v1/projects")
    suspend fun listProjects(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("q") query: String? = null,
        @Query("year") year: Int? = null,
        @Query("camera") camera: String? = null,
        @Query("lens") lens: String? = null,
        @Query("sort") sort: String? = null,
    ): PaginatedItemsResponseDto

    @GET("api/v1/projects/{slug}")
    suspend fun getProject(
        @Path("slug") slug: String,
    ): ItemDetailResponseDto

    @GET("api/v1/posts")
    suspend fun listPosts(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("q") query: String? = null,
        @Query("year") year: Int? = null,
        @Query("camera") camera: String? = null,
        @Query("lens") lens: String? = null,
        @Query("sort") sort: String? = null,
    ): PaginatedItemsResponseDto

    @GET("api/v1/posts/{slug}")
    suspend fun getPost(
        @Path("slug") slug: String,
    ): ItemDetailResponseDto

    @GET("api/v1/pages")
    suspend fun listPages(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): PaginatedItemsResponseDto

    @GET("api/v1/pages/{slug}")
    suspend fun getPage(
        @Path("slug") slug: String,
    ): ItemDetailResponseDto

    @GET("api/v1/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String? = null,
        @Query("year") year: Int? = null,
        @Query("camera") camera: String? = null,
        @Query("lens") lens: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30,
    ): PaginatedItemsResponseDto
}
