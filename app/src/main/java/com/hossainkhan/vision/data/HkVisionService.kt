package com.hossainkhan.vision.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Singleton service for the legacy `photos.json` feed used by the Muzei plugin.
 */
object HkVisionService {
    private const val BASE_URL = "https://vision.hossainkhan.com/"

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder().build()

    private val json: Json = Json { ignoreUnknownKeys = true }

    val api: HkVisionApi by lazy {
        Retrofit
            .Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HkVisionApi::class.java)
    }
}
