package com.hossainkhan.vision.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesRepositoryImplTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepo() =
        UserPreferencesRepositoryImpl(
            PreferenceDataStoreFactory.create(
                produceFile = { tempFolder.newFile("test_prefs.preferences_pb") },
            ),
        )

    @Test
    fun `defaults to dark gallery theme and empty bookmarks`() =
        runTest {
            val repo = createRepo()

            assertThat(repo.themeMode.first()).isEqualTo(ThemeMode.DARK)
            assertThat(repo.bookmarkedIds.first()).isEmpty()
        }

    @Test
    fun `persists theme mode changes`() =
        runTest {
            val repo = createRepo()

            repo.setThemeMode(ThemeMode.LIGHT)
            assertThat(repo.themeMode.first()).isEqualTo(ThemeMode.LIGHT)

            repo.setThemeMode(ThemeMode.SYSTEM)
            assertThat(repo.themeMode.first()).isEqualTo(ThemeMode.SYSTEM)
        }

    @Test
    fun `toggles bookmarks on and off`() =
        runTest {
            val repo = createRepo()

            repo.toggleBookmark("project:crimson-carpet")
            assertThat(repo.bookmarkedIds.first()).containsExactly("project:crimson-carpet")

            repo.toggleBookmark("project:crimson-carpet")
            assertThat(repo.bookmarkedIds.first()).isEmpty()
        }
}
