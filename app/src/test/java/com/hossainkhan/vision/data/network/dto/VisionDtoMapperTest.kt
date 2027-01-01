package com.hossainkhan.vision.data.network.dto

import com.google.common.truth.Truth.assertThat
import com.hossainkhan.vision.data.model.ContentType
import org.junit.Test

class VisionDtoMapperTest {
    @Test
    fun `maps ContentItemDto with variants, exif, quote, and gallery`() {
        val dto =
            ContentItemDto(
                id = "project:crimson-carpet",
                type = "project",
                slug = "crimson-carpet",
                title = "Crimson Carpet",
                year = 2025,
                url = "https://vision.hossainkhan.com/project/crimson-carpet",
                path = "/project/crimson-carpet",
                featuredImage =
                    ImageAssetDto(
                        url = "https://vision.hossainkhan.com/full.jpg",
                        path = "/full.jpg",
                        width = 2600,
                        height = 1200,
                        variants =
                            ImageVariantsDto(
                                webp800 = "https://vision.hossainkhan.com/800.webp",
                                webp1600 = "https://vision.hossainkhan.com/1600.webp",
                            ),
                    ),
                exif =
                    ExifInfoDto(
                        camera = "Pixel 9 Pro XL",
                        focalLength = "6.9mm",
                        aperture = "1.68",
                        shutterSpeed = "1/507",
                        iso = "22",
                    ),
                quote =
                    QuoteInfoDto(
                        raw = "\"Autumn carries more gold...\" - Jim Bishop",
                        text = "Autumn carries more gold...",
                        author = "Jim Bishop",
                    ),
                bodyMarkdown = "Fallback markdown",
                bodyMarkdownClean = "Clean markdown",
                galleries =
                    listOf(
                        GalleryDto(
                            columns = 2,
                            layout = "grid",
                            images =
                                listOf(
                                    ImageAssetDto(url = "https://vision.hossainkhan.com/full.jpg", path = "/full.jpg"),
                                    ImageAssetDto(url = "https://vision.hossainkhan.com/g2.jpg", path = "/g2.jpg"),
                                ),
                        ),
                    ),
            )

        val domain = dto.toDomain()

        assertThat(domain.type).isEqualTo(ContentType.PROJECT)
        assertThat(domain.bodyMarkdownClean).isEqualTo("Clean markdown")
        assertThat(domain.featuredImage?.preferredGridUrl).isEqualTo("https://vision.hossainkhan.com/800.webp")
        assertThat(domain.featuredImage?.preferredDetailUrl).isEqualTo("https://vision.hossainkhan.com/1600.webp")
        assertThat(domain.allImages).hasSize(2) // deduplicates featured image URL
        assertThat(domain.displayExif?.compactSummary)
            .isEqualTo("Pixel 9 Pro XL · 6.9mm · f/1.68 · 1/507s · ISO 22")
        assertThat(domain.quote?.author).isEqualTo("Jim Bishop")
    }

    @Test
    fun `allImages deduplicates resized featured image against raw image entry`() {
        // Real payload shape from project:the-cactus-pot
        val featuredUrl =
            "https://vision.hossainkhan.com/images/front-page/" +
                "PXL_20251015_181046619.NIGHT-the-cactus-pot-1600x1200.jpg"
        val rawUrl =
            "https://vision.hossainkhan.com/images/front-page/" +
                "PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg"
        val webp800 =
            "https://vision.hossainkhan.com/images/webp/front-page/" +
                "PXL_20251015_181046619.NIGHT-the-cactus-pot-1600x1200-800w.webp"

        val dto =
            ContentItemDto(
                id = "project:the-cactus-pot",
                type = "project",
                slug = "the-cactus-pot",
                title = "The Cactus Pot 🏖️",
                url = "https://vision.hossainkhan.com/project/the-cactus-pot",
                path = "/project/the-cactus-pot",
                featuredImage =
                    ImageAssetDto(
                        url = featuredUrl,
                        path = "/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot-1600x1200.jpg",
                        width = 1600,
                        height = 1205,
                        variants = ImageVariantsDto(webp800 = webp800),
                    ),
                images =
                    listOf(
                        ImageAssetDto(
                            url = rawUrl,
                            path = "/images/front-page/PXL_20251015_181046619.NIGHT-the-cactus-pot.jpg",
                        ),
                    ),
            )

        val domain = dto.toDomain()

        assertThat(domain.allImages).hasSize(1)
        assertThat(domain.allImages.first().preferredGridUrl).isEqualTo(webp800)
    }

    @Test
    fun `falls back to url when webp variants are missing and clamps aspect ratio`() {
        val image =
            ImageAssetDto(
                url = "https://vision.hossainkhan.com/raw.jpg",
                path = "/raw.jpg",
                width = 10000,
                height = 100,
            ).toDomain()

        assertThat(image.preferredGridUrl).isEqualTo("https://vision.hossainkhan.com/raw.jpg")
        assertThat(image.preferredDetailUrl).isEqualTo("https://vision.hossainkhan.com/raw.jpg")
        assertThat(image.aspectRatio).isEqualTo(2.2f)
    }

    @Test
    fun `maps HomeResponseDto clamping focal point and filtering blank overrides`() {
        val dto =
            HomeResponseDto(
                featured =
                    FeaturedSectionDto(
                        mode = "pinned",
                        eyebrow = "  ",
                        ctaLabel = "View Story",
                        focalPoint = FocalPointDto(x = -0.2f, y = 1.4f),
                        item =
                            ContentItemDto(
                                id = "project:take-the-windy-road",
                                type = "project",
                                slug = "take-the-windy-road",
                                title = "Take the windy road",
                                url = "https://vision.hossainkhan.com/project/take-the-windy-road",
                                path = "/project/take-the-windy-road",
                                isFeatured = true,
                            ),
                    ),
                virtualRooms =
                    listOf(
                        ContentItemDto(
                            id = "project:crimson-carpet",
                            type = "project",
                            slug = "crimson-carpet",
                            title = "Crimson Carpet",
                            url = "https://vision.hossainkhan.com/project/crimson-carpet",
                            path = "/project/crimson-carpet",
                        ),
                    ),
            )

        val home = dto.toDomain()

        assertThat(home.featured?.item?.slug).isEqualTo("take-the-windy-road")
        assertThat(home.featured?.item?.isFeatured).isTrue()
        assertThat(home.featured?.eyebrow).isNull()
        assertThat(home.featured?.ctaLabel).isEqualTo("View Story")
        assertThat(home.featured?.focalPoint?.x).isEqualTo(0f)
        assertThat(home.featured?.focalPoint?.y).isEqualTo(1f)
        assertThat(home.virtualRooms.map { it.slug }).containsExactly("crimson-carpet")
    }

    @Test
    fun `maps SiteResponseDto with counts and socials`() {
        val dto =
            SiteResponseDto(
                meta = SnapshotMetaDto(counts = ApiCountsDto(projects = 33, posts = 29, pages = 3)),
                site =
                    SiteInfoDto(
                        title = "H.K. Vision",
                        url = "https://vision.hossainkhan.com",
                        tagline = "Vision through H.K.'s eye",
                        socials = listOf(SocialLinkDto(name = "instagram", url = "https://instagram.com/hossainkhan")),
                    ),
            )

        val site = dto.toDomain()

        assertThat(site.title).isEqualTo("H.K. Vision")
        assertThat(site.counts?.projects).isEqualTo(33)
        assertThat(site.counts?.posts).isEqualTo(29)
        assertThat(site.socials).hasSize(1)
    }
}
