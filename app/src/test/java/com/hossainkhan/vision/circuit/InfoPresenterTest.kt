package com.hossainkhan.vision.circuit

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.circuit.info.InfoPresenter
import com.hossainkhan.vision.circuit.info.InfoScreen
import com.hossainkhan.vision.circuit.journal.EssayReaderScreen
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.ContentType
import com.hossainkhan.vision.data.model.SiteInfo
import com.hossainkhan.vision.data.model.SocialLink
import com.hossainkhan.vision.data.preferences.ThemeMode
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Test

class InfoPresenterTest {
    @Test
    fun `loads filtered pages and socials, updates theme, and opens page`() =
        runTest {
            val navigator = FakeNavigator(InfoScreen)
            val repo =
                FakeVisionRepository(
                    pages =
                        listOf(
                            page("about", "About H.K."),
                            page("contact", "Contact H.K."),
                            page("thank-you", "Thank you"),
                        ),
                    siteInfo =
                        SiteInfo(
                            title = "H.K. Vision",
                            url = "https://vision.hossainkhan.com",
                            tagline = "Vision through H.K.'s \uD83D\uDC41\uFE0F",
                            socials =
                                listOf(
                                    SocialLink("facebook", "https://facebook.com/test"),
                                    SocialLink("instagram", "https://instagram.com/test"),
                                    SocialLink("google-play", "https://play.google.com/store/apps/details?id=com.hossainkhan.vision"),
                                    SocialLink("couch", "https://example.com/couch"),
                                    SocialLink("pen-nib", "https://example.com/blog"),
                                    SocialLink("connectdevelop", "https://example.com/dev"),
                                ),
                        ),
                )
            val prefs = FakeUserPreferencesRepository()
            val presenter = InfoPresenter(navigator, repo, prefs)

            presenter.test {
                val state = expectMostRecentItem()
                assertThat(state.siteInfo?.title).isEqualTo("H.K. Vision")
                assertThat(state.siteInfo?.tagline).isEqualTo("Vision through H.K.'s \uD83D\uDC41\uFE0F")
                assertThat(state.pages.map { it.slug }).containsExactly("about")
                assertThat(state.siteInfo?.socials?.map { it.name })
                    .containsExactly("facebook", "instagram", "google-play")
                    .inOrder()
                assertThat(state.themeMode).isEqualTo(ThemeMode.DARK)

                state.eventSink(InfoScreen.Event.SetThemeMode(ThemeMode.LIGHT))
                assertThat(expectMostRecentItem().themeMode).isEqualTo(ThemeMode.LIGHT)

                state.eventSink(InfoScreen.Event.OpenPage("about"))
                assertThat(navigator.awaitNextScreen()).isEqualTo(EssayReaderScreen(slug = "about", isPage = true))

                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun page(
        slug: String,
        title: String,
    ) = ContentItem(
        id = "page:$slug",
        type = ContentType.PAGE,
        slug = slug,
        title = title,
        url = "https://vision.hossainkhan.com/$slug",
        path = "/$slug",
    )
}
