package com.hossainkhan.vision.ui.components

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.data.model.normalizeImageDedupKey
import org.junit.Test

class MarkdownParserTest {
    @Test
    fun `parses headings, paragraphs, quotes, bullets, images, and dividers`() {
        val markdown =
            """
            # Exhibition Title

            First line of paragraph
            continues on the next line.

            > Light reveals what shadow hides.

            - Pixel 9 Pro XL
            - 6.9mm lens

            ![Crimson Carpet](https://vision.hossainkhan.com/photo.jpg)

            ---

            ## Closing Notes
            """.trimIndent()

        val blocks = parseMarkdownBlocks(markdown)

        assertThat(blocks)
            .containsExactly(
                MarkdownBlock.Heading(level = 1, text = "Exhibition Title"),
                MarkdownBlock.Paragraph("First line of paragraph continues on the next line."),
                MarkdownBlock.Quote("Light reveals what shadow hides."),
                MarkdownBlock.BulletItem("Pixel 9 Pro XL"),
                MarkdownBlock.BulletItem("6.9mm lens"),
                MarkdownBlock.Image(alt = "Crimson Carpet", url = "https://vision.hossainkhan.com/photo.jpg"),
                MarkdownBlock.Divider,
                MarkdownBlock.Heading(level = 2, text = "Closing Notes"),
            ).inOrder()
    }

    @Test
    fun `resolves relative image paths against vision site origin`() {
        val blocks = parseMarkdownBlocks("![Crimson Carpet](/images/front-page/crimson.jpg)")

        assertThat(blocks).containsExactly(
            MarkdownBlock.Image(
                alt = "Crimson Carpet",
                url = "https://vision.hossainkhan.com/images/front-page/crimson.jpg",
            ),
        )
    }

    @Test
    fun `normalizes resized image suffixes for deduplication`() {
        val resized = normalizeImageDedupKey("https://vision.hossainkhan.com/images/2025-10/beacon-1700x1000.jpg")
        val rawRelative = normalizeImageDedupKey("/images/2025-10/beacon.jpg")

        assertThat(resized).isEqualTo(rawRelative)
    }

    @Test
    fun `filters duplicate gallery image and leading heading matching item title`() {
        val markdown =
            """
            ![](/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg)

            ## The Cactus Pot 🏖️
            The iconic red sandstone cliffs of Cavendish Beach.
            """.trimIndent()

        val blocks =
            filterMarkdownBlocks(
                blocks = parseMarkdownBlocks(markdown),
                ignoredImageUrls =
                    setOf(
                        "https://vision.hossainkhan.com/images/front-page/" +
                            "PXL_20251015_181046619.NIGHT-the-cactus-pot-1600x1200.jpg",
                    ),
                duplicateTitle = "The Cactus Pot 🏖️",
            )

        assertThat(blocks).containsExactly(
            MarkdownBlock.Paragraph("The iconic red sandstone cliffs of Cavendish Beach."),
        )
    }

    @Test
    fun `keeps leading heading when it differs from item title`() {
        val markdown =
            """
            ## Behind the Lens
            Some story text.
            """.trimIndent()

        val blocks =
            filterMarkdownBlocks(
                blocks = parseMarkdownBlocks(markdown),
                duplicateTitle = "The Cactus Pot 🏖️",
            )

        assertThat(blocks)
            .containsExactly(
                MarkdownBlock.Heading(level = 2, text = "Behind the Lens"),
                MarkdownBlock.Paragraph("Some story text."),
            ).inOrder()
    }

    @Test
    fun `returns empty list for blank markdown`() {
        assertThat(parseMarkdownBlocks("   \n  ")).isEmpty()
    }
}
