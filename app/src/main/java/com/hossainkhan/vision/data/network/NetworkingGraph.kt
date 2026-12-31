package com.hossainkhan.vision.data.network

import android.content.Context
import com.hossainkhan.vision.BuildConfig
import com.hossainkhan.vision.data.HkVisionApi
import com.hossainkhan.vision.di.ApplicationContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

@ContributesTo(AppScope::class)
@BindingContainer
object NetworkingGraph {
    private const val VISION_API_BASE_URL = "https://vision-api.hossainkhan.com/"
    private const val LEGACY_SITE_BASE_URL = "https://vision.hossainkhan.com/"
    private const val HTTP_CACHE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB

    @Provides
    @SingleIn(AppScope::class)
    fun provideJson(): Json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
    ): OkHttpClient {
        val cacheDir = File(context.cacheDir, "http_cache")
        val loggingInterceptor =
            HttpLoggingInterceptor().apply {
                level =
                    if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BASIC
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
            }
        return OkHttpClient
            .Builder()
            .cache(Cache(cacheDir, HTTP_CACHE_SIZE_BYTES))
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideVisionApi(
        okHttpClient: OkHttpClient,
        json: Json,
    ): VisionApi =
        Retrofit
            .Builder()
            .baseUrl(VISION_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(VisionApi::class.java)

    @Provides
    @SingleIn(AppScope::class)
    fun provideLegacyHkVisionApi(
        okHttpClient: OkHttpClient,
        json: Json,
    ): HkVisionApi =
        Retrofit
            .Builder()
            .baseUrl(LEGACY_SITE_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HkVisionApi::class.java)
}
