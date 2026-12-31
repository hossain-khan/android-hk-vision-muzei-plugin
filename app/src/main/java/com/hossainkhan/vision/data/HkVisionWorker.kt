package com.hossainkhan.vision.data

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.apps.muzei.api.provider.Artwork
import com.google.android.apps.muzei.api.provider.ProviderContract
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.hossainkhan.vision.BuildConfig.HK_VISION_MUZEI_PROVIDER_AUTHORITY
import com.hossainkhan.vision.di.AppWorkerFactory
import com.hossainkhan.vision.di.ApplicationContext
import com.hossainkhan.vision.di.WorkerKey
import com.hossainkhan.vision.model.VisionPhotos
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import kotlin.coroutines.cancellation.CancellationException

/**
 * Background worker that fetches photos from the legacy `photos.json` feed and registers
 * them as [Artwork] items with the Muzei [ProviderContract].
 *
 * Kept strictly compatible with existing Muzei plugin installations.
 */
@AssistedInject
class HkVisionWorker(
    @ApplicationContext context: Context,
    @Assisted params: WorkerParameters,
    private val hkVisionApi: HkVisionApi,
) : CoroutineWorker(context, params) {
    @WorkerKey(HkVisionWorker::class)
    @ContributesIntoMap(AppScope::class, binding = binding<AppWorkerFactory.WorkerInstanceFactory<*>>())
    @AssistedFactory
    internal interface Factory : AppWorkerFactory.WorkerInstanceFactory<HkVisionWorker>

    override suspend fun doWork(): Result {
        val visionPhotos: VisionPhotos =
            try {
                FirebaseCrashlytics.getInstance().log("Loading HK Vision Photos for Muzei")
                hkVisionApi.fetchPhotos()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                Log.w(LOG_TAG, "Error reading Muzei photos response", error)
                FirebaseCrashlytics.getInstance().recordException(error)
                return Result.retry()
            }

        if (visionPhotos.featuredPhotos.isEmpty()) {
            Log.w(LOG_TAG, "Muzei photo response is empty")
            FirebaseCrashlytics.getInstance().recordException(
                IllegalStateException("Photo response is invalid or empty: ${visionPhotos.featuredPhotos.size}"),
            )
            return Result.retry()
        }

        FirebaseCrashlytics.getInstance().log("Found total photos: ${visionPhotos.featuredPhotos.size}")
        Log.d(LOG_TAG, "Found total photos: ${visionPhotos.featuredPhotos.size}")

        val providerClient =
            ProviderContract.getProviderClient(
                applicationContext,
                HK_VISION_MUZEI_PROVIDER_AUTHORITY,
            )

        providerClient.addArtwork(
            visionPhotos.featuredPhotos
                .plus(visionPhotos.blogPhotos)
                .map { photo ->
                    Artwork(
                        token = photo.rawSource,
                        title = photo.title,
                        byline = photo.subtitle,
                        persistentUri = photo.rawSource.toUri(),
                        webUri = photo.webUrl.toUri(),
                        attribution = AUTHOR_ATTRIBUTION,
                    )
                },
        )

        return Result.success()
    }

    companion object {
        private const val LOG_TAG = "HkVisionWorker"
        internal const val AUTHOR_ATTRIBUTION = "H.K. Vision (vision.hossainkhan.com)"

        internal fun enqueueLoad(context: Context) {
            WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<HkVisionWorker>()
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    ).build(),
            )
        }
    }
}
