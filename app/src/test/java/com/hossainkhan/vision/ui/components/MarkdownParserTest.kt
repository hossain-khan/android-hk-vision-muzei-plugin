package com.hossainkhan.vision.ui.components

import com.google.common.truth.Truth.assertThat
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
    fun `returns empty list for blank markdown`() {
        assertThat(parseMarkdownBlocks("   \n  ")).isEmpty()
    }
}
