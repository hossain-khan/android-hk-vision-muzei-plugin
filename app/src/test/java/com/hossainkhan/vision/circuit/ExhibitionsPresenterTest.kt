package com.hossainkhan.vision.circuit

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.circuit.detail.PhotoDetailScreen
import com.hossainkhan.vision.circuit.exhibitions.ExhibitionsPresenter
import com.hossainkhan.vision.circuit.exhibitions.ExhibitionsScreen
import com.hossainkhan.vision.circuit.gallery.GalleryScreen
import com.hossainkhan.vision.circuit.journal.EssayReaderScreen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExhibitionsPresenterTest {
    @Test
    fun `loads featured, curated, recent stories, and navigates on events`() =
        runTest {
            val navigator = FakeNavigator(ExhibitionsScreen)
            val repo = FakeVisionRepository()
            val prefs = FakeUserPreferencesRepository(initialBookmarks = setOf("project:mountain-falls"))
            val presenter = ExhibitionsPresenter(navigator, repo, prefs)

            presenter.test {
                val state = expectMostRecentItem()
                assertThat(state.isLoading).isFalse()
                assertThat(state.featuredProject?.slug).isEqualTo("crimson-carpet")
                assertThat(state.featuredEyebrow).isEqualTo("FEATURED EXHIBITION • 2026")
                assertThat(state.featuredCtaLabel).isEqualTo("Enter Exhibition")
                assertThat(state.featuredFocalPoint?.y).isEqualTo(0.65f)
                assertThat(state.curatedProjects.map { it.slug }).containsExactly("mountain-falls")
                assertThat(state.recentPosts.map { it.slug }).containsExactly("exploring-small-town")
                assertThat(state.savedItems.map { it.slug }).containsExactly("mountain-falls")

                state.eventSink(ExhibitionsScreen.Event.OpenProject("crimson-carpet"))
                assertThat(navigator.awaitNextScreen()).isEqualTo(PhotoDetailScreen("crimson-carpet"))

                state.eventSink(ExhibitionsScreen.Event.OpenPost("exploring-small-town"))
                assertThat(navigator.awaitNextScreen()).isEqualTo(EssayReaderScreen("exploring-small-town"))

                state.eventSink(ExhibitionsScreen.Event.OpenGallery)
                assertThat(navigator.awaitResetRoot().newRoot).isEqualTo(GalleryScreen)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `falls back to projects and posts when home endpoint fails`() =
        runTest {
            val navigator = FakeNavigator(ExhibitionsScreen)
            val repo = FakeVisionRepository(homeShouldFail = true)
            val prefs = FakeUserPreferencesRepository()
            val presenter = ExhibitionsPresenter(navigator, repo, prefs)

            presenter.test {
                val state = expectMostRecentItem()
                assertThat(state.isLoading).isFalse()
                assertThat(state.errorMessage).isNull()
                assertThat(state.featuredProject?.slug).isEqualTo("crimson-carpet")
                assertThat(state.featuredEyebrow).isNull()
                assertThat(state.curatedProjects.map { it.slug }).containsExactly("mountain-falls")
                assertThat(state.recentPosts.map { it.slug }).containsExactly("exploring-small-town")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `exposes error message when loading fails`() =
        runTest {
            val navigator = FakeNavigator(ExhibitionsScreen)
            val repo = FakeVisionRepository(shouldFail = true)
            val prefs = FakeUserPreferencesRepository()
            val presenter = ExhibitionsPresenter(navigator, repo, prefs)

            presenter.test {
                val state = expectMostRecentItem()
                assertThat(state.isLoading).isFalse()
                assertThat(state.errorMessage).isNotNull()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
