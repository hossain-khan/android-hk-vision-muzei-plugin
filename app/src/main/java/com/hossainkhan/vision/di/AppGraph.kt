package com.hossainkhan.vision.di

import android.content.Context
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import com.slack.circuit.foundation.Circuit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.android.MetroAppComponentProviders

@DependencyGraph(scope = AppScope::class)
interface AppGraph : MetroAppComponentProviders {
    val circuit: Circuit
    val workManager: WorkManager
    val workerFactory: WorkerFactory

    @Provides
    fun providesWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @ApplicationContext @Provides context: Context,
        ): AppGraph
    }
}
