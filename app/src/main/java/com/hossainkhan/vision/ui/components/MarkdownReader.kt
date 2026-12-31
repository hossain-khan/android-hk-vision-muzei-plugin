package com.hossainkhan.vision.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hossainkhan.vision.data.model.normalizeImageDedupKey
import com.hossainkhan.vision.data.model.resolveVisionImageUrl
import me.saket.telephoto.zoomable.rememberZoomablePeekOverlayState
import me.saket.telephoto.zoomable.zoomablePeekOverlay

sealed interface MarkdownBlock {
    data class Heading(
        val level: Int,
        val text: String,
    ) : MarkdownBlock

    data class Paragraph(
        val text: String,
    ) : MarkdownBlock

    data class Quote(
        val text: String,
    ) : MarkdownBlock

    data class BulletItem(
        val text: String,
    ) : MarkdownBlock

    data class Image(
        val alt: String,
        val url: String,
    ) : MarkdownBlock

    data object Divider : MarkdownBlock
}

private val IMAGE_REGEX = Regex("""^!\[(.*?)]\((.*?)\)$""")
private val BULLET_REGEX = Regex("""^[-*+]\s+(.*)$""")
private val INLINE_TOKEN_REGEX = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|\[(.+?)]\((.+?)\)""")

/**
 * Parses `body_markdown_clean` into structured blocks suitable for native Compose rendering.
 */
fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    if (markdown.isBlank()) return emptyList()
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            blocks.add(MarkdownBlock.Paragraph(paragraphBuffer.joinToString(" ")))
            paragraphBuffer.clear()
        }
    }

    markdown.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        when {
            line.isEmpty() -> {
                flushParagraph()
            }

            line == "---" || line == "***" -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Divider)
            }

            line.startsWith("#") -> {
                val level = line.takeWhile { it == '#' }.length.coerceIn(1, 3)
                val text = line.drop(level).trim()
                if (text.isNotEmpty()) {
                    flushParagraph()
                    blocks.add(MarkdownBlock.Heading(level = level, text = text))
                }
            }

            line.startsWith(">") -> {
                flushParagraph()
                blocks.add(MarkdownBlock.Quote(line.removePrefix(">").trim()))
            }

            IMAGE_REGEX.matches(line) -> {
                flushParagraph()
                val match = IMAGE_REGEX.matchEntire(line)!!
                blocks.add(
                    MarkdownBlock.Image(
                        alt = match.groupValues[1],
                        url = resolveVisionImageUrl(match.groupValues[2]),
                    ),
                )
            }

            BULLET_REGEX.matches(line) -> {
                flushParagraph()
                val match = BULLET_REGEX.matchEntire(line)!!
                blocks.add(MarkdownBlock.BulletItem(match.groupValues[1]))
            }

            else -> {
                paragraphBuffer.add(line)
            }
        }
    }
    flushParagraph()
    return blocks
}

/**
 * Removes duplicate gallery images and an optional leading heading that repeats the screen title.
 *
 * Heading deduplication runs *after* image filtering because API markdown bodies often place the
 * hero image right before the repeated title heading, e.g. `project:the-cactus-pot`:
 * ```markdown
 * ![](/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg)
 *
 * ## The Cactus Pot 🏖️
 * The iconic red sandstone cliffs of Cavendish Beach...
 * ```
 * Because the detail screen already renders the title in both the top bar and card header,
 * dropping the matching leading heading avoids displaying `"The Cactus Pot 🏖️"` three times.
 */
internal fun filterMarkdownBlocks(
    blocks: List<MarkdownBlock>,
    ignoredImageUrls: Set<String> = emptySet(),
    duplicateTitle: String? = null,
): List<MarkdownBlock> {
    val normalizedIgnored = ignoredImageUrls.map { normalizeImageDedupKey(it) }.toSet()
    val filtered =
        blocks.filterNot { block ->
            block is MarkdownBlock.Image && normalizeImageDedupKey(block.url) in normalizedIgnored
        }
    val normalizedTitle = duplicateTitle?.trim()?.takeIf { it.isNotEmpty() } ?: return filtered
    val first = filtered.firstOrNull()
    return if (first is MarkdownBlock.Heading && first.text.trim().equals(normalizedTitle, ignoreCase = true)) {
        filtered.drop(1)
    } else {
        filtered
    }
}

/**
 * Renders markdown content natively using Material 3 Expressive typography and color tokens.
 */
@Composable
fun MarkdownReader(
    markdown: String,
    modifier: Modifier = Modifier,
    ignoredImageUrls: Set<String> = emptySet(),
    duplicateTitle: String? = null,
) {
    val blocks =
        remember(markdown, ignoredImageUrls, duplicateTitle) {
            filterMarkdownBlocks(
                blocks = parseMarkdownBlocks(markdown),
                ignoredImageUrls = ignoredImageUrls,
                duplicateTitle = duplicateTitle,
            )
        }
    val linkColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style =
                        when (block.level) {
                            1 -> MaterialTheme.typography.headlineMedium
                            2 -> MaterialTheme.typography.headlineSmall
                            else -> MaterialTheme.typography.titleMedium
                        }
                    Text(
                        text = block.text,
                        style = style,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text, linkColor),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                is MarkdownBlock.Quote -> {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                ).padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(2.dp),
                                    ),
                        )
                        Text(
                            text = formatInlineMarkdown(block.text, linkColor),
                            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = formatInlineMarkdown(block.text, linkColor),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                is MarkdownBlock.Image -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdaptiveImage(
                            url = block.url,
                            contentDescription = block.alt.ifBlank { null },
                            contentScale = ContentScale.Fit,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 500.dp)
                                    .zoomablePeekOverlay(rememberZoomablePeekOverlayState())
                                    .clip(RoundedCornerShape(14.dp)),
                        )
                        if (block.alt.isNotBlank()) {
                            Text(
                                text = block.alt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

private fun formatInlineMarkdown(
    text: String,
    linkColor: androidx.compose.ui.graphics.Color,
): AnnotatedString =
    buildAnnotatedString {
        var cursor = 0
        INLINE_TOKEN_REGEX.findAll(text).forEach { match ->
            append(text.substring(cursor, match.range.first))
            when {
                match.groupValues[1].isNotEmpty() -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(match.groupValues[1])
                    pop()
                }

                match.groupValues[2].isNotEmpty() -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(match.groupValues[2])
                    pop()
                }

                match.groupValues[3].isNotEmpty() -> {
                    pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    append(match.groupValues[3])
                    pop()
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
