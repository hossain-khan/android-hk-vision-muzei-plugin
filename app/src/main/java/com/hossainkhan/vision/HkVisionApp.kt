package com.hossainkhan.vision

import android.app.Application
import androidx.work.Configuration
import com.hossainkhan.vision.di.AppGraph
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.android.MetroApplication

/**
 * Application class wiring the Metro dependency graph and custom WorkManager configuration.
 */
class HkVisionApp :
    Application(),
    MetroApplication,
    Configuration.Provider {
    val appGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }

    override val appComponentProviders: MetroAppComponentProviders
        get() = appGraph

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(appGraph.workerFactory).build()
}
