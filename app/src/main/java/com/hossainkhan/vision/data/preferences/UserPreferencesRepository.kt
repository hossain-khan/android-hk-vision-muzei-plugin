package com.hossainkhan.vision.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(
    val label: String,
) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

interface UserPreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val bookmarkedIds: Flow<Set<String>>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun toggleBookmark(itemId: String)
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class UserPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BOOKMARKED_IDS = stringSetPreferencesKey("bookmarked_ids")
    }

    override val themeMode: Flow<ThemeMode> =
        dataStore.data.map { preferences ->
            when (preferences[Keys.THEME_MODE]) {
                ThemeMode.LIGHT.name -> ThemeMode.LIGHT
                ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
                ThemeMode.DARK.name -> ThemeMode.DARK
                else -> ThemeMode.DARK // Warm gallery dark theme is the default.
            }
        }

    override val bookmarkedIds: Flow<Set<String>> =
        dataStore.data.map { preferences ->
            preferences[Keys.BOOKMARKED_IDS] ?: emptySet()
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun toggleBookmark(itemId: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.BOOKMARKED_IDS] ?: emptySet()
            preferences[Keys.BOOKMARKED_IDS] =
                if (itemId in current) current - itemId else current + itemId
        }
    }
}
