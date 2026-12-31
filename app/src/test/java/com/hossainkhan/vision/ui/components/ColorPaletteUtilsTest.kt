package com.hossainkhan.vision.ui.components

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.ui.theme.GalleryIvory
import com.hossainkhan.vision.ui.theme.GalleryObsidian
import org.junit.Test

class ColorPaletteUtilsTest {
    @Test
    fun `toHexString formats RGB uppercase without alpha channel`() {
        assertThat(Color(0xFF9FD2FF).toHexString()).isEqualTo("#9FD2FF")
        assertThat(Color(0xFF141311).toHexString()).isEqualTo("#141311")
        assertThat(Color(0x8000FF0A).toHexString()).isEqualTo("#00FF0A")
    }

    @Test
    fun `contrastingInkColor picks ink with higher WCAG contrast ratio`() {
        assertThat(contrastingInkColor(Color(0xFF98D0F8))).isEqualTo(GalleryObsidian)
        assertThat(contrastingInkColor(Color(0xFF8898B8))).isEqualTo(GalleryObsidian)
        assertThat(contrastingInkColor(Color(0xFF906058))).isEqualTo(GalleryIvory)
        assertThat(contrastingInkColor(Color(0xFF484048))).isEqualTo(GalleryIvory)
        assertThat(contrastingInkColor(Color(0xFF603028))).isEqualTo(GalleryIvory)
    }

    @Test
    fun `buildMeshColors cycles swatches to fill requested vertex count`() {
        val c1 = Color(0xFF111111)
        val c2 = Color(0xFF222222)
        val c3 = Color(0xFF333333)

        val result = buildMeshColors(listOf(c1, c2, c3), vertexCount = 9)

        assertThat(result).containsExactly(c1, c2, c3, c1, c2, c3, c1, c2, c3).inOrder()
        assertThat(buildMeshColors(emptyList(), vertexCount = 9)).isEmpty()
    }

    @Test
    fun `buildMeshColors shuffles deterministically with seed and keeps all swatches`() {
        val colors =
            listOf(
                Color(0xFF98D0F8),
                Color(0xFF906058),
                Color(0xFF484048),
                Color(0xFF8898B8),
                Color(0xFF603028),
            )

        val seededA1 = buildMeshColors(colors, vertexCount = 9, seed = 42)
        val seededA2 = buildMeshColors(colors, vertexCount = 9, seed = 42)
        val seededB = buildMeshColors(colors, vertexCount = 9, seed = 99)

        assertThat(seededA1).isEqualTo(seededA2)
        assertThat(seededA1).isNotEqualTo(seededB)
        assertThat(seededA1.toSet()).containsAtLeastElementsIn(colors)
    }
}
