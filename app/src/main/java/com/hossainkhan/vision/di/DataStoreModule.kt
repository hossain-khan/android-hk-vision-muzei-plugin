package com.hossainkhan.vision.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hk_vision_preferences",
)

@ContributesTo(AppScope::class)
@BindingContainer
object DataStoreModule {
    @Provides
    @SingleIn(AppScope::class)
    fun provideDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.userPreferencesDataStore
}
