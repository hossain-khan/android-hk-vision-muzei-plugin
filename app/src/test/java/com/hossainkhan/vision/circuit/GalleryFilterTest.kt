package com.hossainkhan.vision.circuit

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.circuit.gallery.applyGalleryFilter
import com.hossainkhan.vision.data.model.GalleryFilter
import com.hossainkhan.vision.data.model.SortOrder
import org.junit.Test

class GalleryFilterTest {
    private val items = FakeVisionRepository.defaultProjects()

    @Test
    fun `filters by query, year, camera, and bookmarks`() {
        assertThat(applyGalleryFilter(items, GalleryFilter(query = "crimson"), emptySet()))
            .hasSize(1)
        assertThat(applyGalleryFilter(items, GalleryFilter(year = 2017), emptySet()).first().slug)
            .isEqualTo("mountain-falls")
        assertThat(applyGalleryFilter(items, GalleryFilter(camera = "Sony RX-100"), emptySet()).first().slug)
            .isEqualTo("mountain-falls")
        assertThat(
            applyGalleryFilter(
                items,
                GalleryFilter(bookmarkedOnly = true),
                setOf("project:crimson-carpet"),
            ).map { it.slug },
        ).containsExactly("crimson-carpet")
    }

    @Test
    fun `sorts newest, oldest, and alphabetically`() {
        assertThat(applyGalleryFilter(items, GalleryFilter(sort = SortOrder.NEWEST), emptySet()).map { it.slug })
            .containsExactly("crimson-carpet", "mountain-falls")
            .inOrder()
        assertThat(applyGalleryFilter(items, GalleryFilter(sort = SortOrder.OLDEST), emptySet()).map { it.slug })
            .containsExactly("mountain-falls", "crimson-carpet")
            .inOrder()
        assertThat(applyGalleryFilter(items, GalleryFilter(sort = SortOrder.TITLE_ASC), emptySet()).map { it.slug })
            .containsExactly("crimson-carpet", "mountain-falls")
            .inOrder()
    }
}
