package com.hossainkhan.vision.ui.components

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.data.model.QuoteInfo
import org.junit.Test

class QuoteCardTest {
    @Test
    fun `formatQuoteForClipboard includes author when present`() {
        val quote =
            QuoteInfo(
                raw = "\"In every walk with nature...\" - John Muir",
                text = "In every walk with nature, one receives far more than he seeks.",
                author = "John Muir",
            )

        assertThat(formatQuoteForClipboard(quote))
            .isEqualTo("“In every walk with nature, one receives far more than he seeks.” — John Muir")
    }

    @Test
    fun `formatQuoteForClipboard omits em dash when author is blank or missing`() {
        val quote = QuoteInfo(raw = "Fallback raw quote", text = "", author = "   ")

        assertThat(formatQuoteForClipboard(quote)).isEqualTo("“Fallback raw quote”")
    }
}
