package com.hossainkhan.vision.circuit

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.circuit.info.InfoPresenter
import com.hossainkhan.vision.circuit.info.InfoScreen
import com.hossainkhan.vision.circuit.journal.EssayReaderScreen
import com.hossainkhan.vision.data.preferences.ThemeMode
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Test

class InfoPresenterTest {
    @Test
    fun `loads site info, pages, updates theme, and opens page`() =
        runTest {
            val navigator = FakeNavigator(InfoScreen)
            val repo = FakeVisionRepository()
            val prefs = FakeUserPreferencesRepository()
            val presenter = InfoPresenter(navigator, repo, prefs)

            presenter.test {
                val state = expectMostRecentItem()
                assertThat(state.siteInfo?.title).isEqualTo("H.K. Vision")
                assertThat(state.pages.map { it.slug }).containsExactly("about")
                assertThat(state.themeMode).isEqualTo(ThemeMode.DARK)

                state.eventSink(InfoScreen.Event.SetThemeMode(ThemeMode.LIGHT))
                assertThat(expectMostRecentItem().themeMode).isEqualTo(ThemeMode.LIGHT)

                state.eventSink(InfoScreen.Event.OpenPage("about"))
                assertThat(navigator.awaitNextScreen()).isEqualTo(EssayReaderScreen(slug = "about", isPage = true))

                cancelAndIgnoreRemainingEvents()
            }
        }
}
