package com.hossainkhan.vision.data.model

import androidx.compose.runtime.Immutable

enum class ContentType(
    val apiValue: String,
) {
    PROJECT("project"),
    POST("post"),
    PAGE("page"),
    ;

    companion object {
        fun fromApi(value: String): ContentType = entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PROJECT
    }
}

enum class SortOrder(
    val apiValue: String,
    val label: String,
) {
    NEWEST("date_desc", "Newest"),
    OLDEST("date_asc", "Oldest"),
    TITLE_ASC("title_asc", "A–Z"),
}

@Immutable
data class ExifInfo(
    val raw: String? = null,
    val aperture: String? = null,
    val shutterSpeed: String? = null,
    val focalLength: String? = null,
    val iso: String? = null,
    val camera: String? = null,
) {
    val isEmpty: Boolean
        get() = listOf(raw, aperture, shutterSpeed, focalLength, iso, camera).all { it.isNullOrBlank() }

    val compactSummary: String?
        get() {
            val parts =
                buildList {
                    camera?.takeIf { it.isNotBlank() }?.let { add(it) }
                    focalLength?.takeIf { it.isNotBlank() }?.let { add(it) }
                    aperture?.takeIf { it.isNotBlank() }?.let { add("f/$it") }
                    shutterSpeed?.takeIf { it.isNotBlank() }?.let { add("${it}s") }
                    iso?.takeIf { it.isNotBlank() }?.let { add("ISO $it") }
                }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: raw?.takeIf { it.isNotBlank() }
        }
}

@Immutable
data class QuoteInfo(
    val raw: String,
    val text: String,
    val author: String? = null,
)

@Immutable
data class ImageAsset(
    val url: String,
    val path: String,
    val alt: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val webp800: String? = null,
    val webp1600: String? = null,
    val exif: ExifInfo? = null,
) {
    /** Best image URL for grids and thumbnails (prefers lightweight 800w WebP). */
    val preferredGridUrl: String
        get() = webp800?.takeIf { it.isNotBlank() } ?: webp1600?.takeIf { it.isNotBlank() } ?: url

    /** Best image URL for full-screen Lightbox / hero display. */
    val preferredDetailUrl: String
        get() = webp1600?.takeIf { it.isNotBlank() } ?: url

    /** Safe aspect ratio (width / height), clamped to avoid extreme distortion. */
    val aspectRatio: Float
        get() {
            val w = width ?: return 4f / 3f
            val h = height ?: return 4f / 3f
            if (w <= 0 || h <= 0) return 4f / 3f
            return (w.toFloat() / h.toFloat()).coerceIn(0.65f, 2.2f)
        }
}

@Immutable
data class Gallery(
    val columns: Int,
    val layout: String,
    val images: List<ImageAsset>,
)

private const val VISION_SITE_ORIGIN = "https://vision.hossainkhan.com"
private val RESIZED_IMAGE_SUFFIX_REGEX = Regex("""-\d+x\d+(?=\.[a-zA-Z0-9]+$)""")

/**
 * Resolves relative image paths returned in API markdown bodies against [VISION_SITE_ORIGIN].
 *
 * Example:
 * `"/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg"`
 * -> `"https://vision.hossainkhan.com/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg"`
 */
internal fun resolveVisionImageUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("/") -> "$VISION_SITE_ORIGIN$trimmed"
        else -> "$VISION_SITE_ORIGIN/$trimmed"
    }
}

/**
 * Strips resized dimension suffixes (e.g. `-1600x1200.jpg` -> `.jpg`) and resolves relative paths
 * so resized featured images deduplicate against their un-resized counterparts in `images` or
 * markdown bodies.
 *
 * Real API example (`project:the-cactus-pot`):
 * - `featured_image.url`:
 *   `"https://vision.hossainkhan.com/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot-1600x1200.jpg"`
 * - `images[0].url`:
 *   `"https://vision.hossainkhan.com/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg"`
 *
 * Without stripping `-1600x1200`, `distinctBy { it.url }` keeps both URLs, producing two identical
 * pager slides and mismatched `ColorPaletteStrip` swatches (because `featured_image` prefers its
 * `webp_800` variant while `images[0]` loads the full-res JPG).
 */
internal fun normalizeImageDedupKey(rawUrl: String): String = resolveVisionImageUrl(rawUrl).replace(RESIZED_IMAGE_SUFFIX_REGEX, "")

@Immutable
data class ContentItem(
    val id: String,
    val type: ContentType,
    val slug: String,
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val date: String? = null,
    val year: Int? = null,
    val url: String,
    val path: String,
    val featuredImage: ImageAsset? = null,
    val exif: ExifInfo? = null,
    val quote: QuoteInfo? = null,
    val excerpt: String = "",
    val bodyMarkdownClean: String = "",
    val bodyHtml: String = "",
    val galleries: List<Gallery> = emptyList(),
    val images: List<ImageAsset> = emptyList(),
    val isFeatured: Boolean = false,
) {
    /**
     * Ordered unique list of images combining featured, galleries, and inline images.
     *
     * Deduplicates via [normalizeImageDedupKey] instead of raw `url` because the Vision API can
     * return a resized `-WxH` URL on `featured_image` alongside the original URL in `images`
     * (for example, `project:the-cactus-pot` returns `...-1600x1200.jpg` with WebP variants in
     * `featured_image` and `....jpg` without variants in `images`). Keeping `featuredImage` first
     * ensures the retained entry carries WebP variants and known dimensions.
     */
    val allImages: List<ImageAsset>
        get() =
            buildList {
                featuredImage?.let { add(it) }
                galleries.forEach { gallery -> addAll(gallery.images) }
                addAll(images)
            }.distinctBy { normalizeImageDedupKey(it.url) }

    val displayExif: ExifInfo?
        get() = exif?.takeUnless { it.isEmpty } ?: featuredImage?.exif?.takeUnless { it.isEmpty }
}

@Immutable
data class NavigationItem(
    val title: String,
    val url: String,
)

@Immutable
data class SocialLink(
    val name: String,
    val url: String,
)

@Immutable
data class SiteCounts(
    val projects: Int,
    val posts: Int,
    val pages: Int,
)

@Immutable
data class SiteInfo(
    val title: String,
    val url: String,
    val tagline: String,
    val favicon: String? = null,
    val navigation: List<NavigationItem> = emptyList(),
    val socials: List<SocialLink> = emptyList(),
    val legacyPhotosFeed: String = "https://vision.hossainkhan.com/photos.json",
    val counts: SiteCounts? = null,
)

@Immutable
data class PaginationInfo(
    val page: Int,
    val limit: Int,
    val total: Int,
    val totalPages: Int,
    val hasNext: Boolean,
)

@Immutable
data class PaginatedResult<T>(
    val items: List<T>,
    val pagination: PaginationInfo,
)

@Immutable
data class FocalPoint(
    val x: Float,
    val y: Float,
)

@Immutable
data class FeaturedExhibition(
    val item: ContentItem,
    val mode: String = "newest",
    val eyebrow: String? = null,
    val ctaLabel: String? = null,
    val focalPoint: FocalPoint? = null,
)

@Immutable
data class HomeData(
    val featured: FeaturedExhibition? = null,
    val virtualRooms: List<ContentItem> = emptyList(),
    val recentPosts: List<ContentItem> = emptyList(),
)

@Immutable
data class GalleryFilter(
    val query: String = "",
    val year: Int? = null,
    val camera: String? = null,
    val bookmarkedOnly: Boolean = false,
    val sort: SortOrder = SortOrder.NEWEST,
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() || year != null || camera != null || bookmarkedOnly || sort != SortOrder.NEWEST
}
