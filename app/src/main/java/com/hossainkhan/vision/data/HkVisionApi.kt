package com.hossainkhan.vision.data

import com.hossainkhan.vision.model.VisionPhotos
import retrofit2.http.GET

/**
 * Retrofit API interface for the legacy `photos.json` feed used by the Muzei plugin.
 */
interface HkVisionApi {
    @GET("photos.json")
    suspend fun fetchPhotos(): VisionPhotos
}
