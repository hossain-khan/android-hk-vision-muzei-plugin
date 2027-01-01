package com.hossainkhan.vision.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiCountsDto(
    @SerialName("projects") val projects: Int = 0,
    @SerialName("posts") val posts: Int = 0,
    @SerialName("pages") val pages: Int = 0,
    @SerialName("excluded") val excluded: Int = 0,
)

@Serializable
data class SnapshotMetaDto(
    @SerialName("schema_version") val schemaVersion: String = "",
    @SerialName("api_version") val apiVersion: String = "",
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("source_commit") val sourceCommit: String? = null,
    @SerialName("counts") val counts: ApiCountsDto? = null,
)

@Serializable
data class PaginationDto(
    @SerialName("page") val page: Int = 1,
    @SerialName("limit") val limit: Int = 20,
    @SerialName("total") val total: Int = 0,
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("next") val next: String? = null,
    @SerialName("prev") val prev: String? = null,
)

@Serializable
data class NavigationItemDto(
    @SerialName("title") val title: String = "",
    @SerialName("url") val url: String = "",
)

@Serializable
data class SocialLinkDto(
    @SerialName("name") val name: String = "",
    @SerialName("url") val url: String = "",
)

@Serializable
data class SiteInfoDto(
    @SerialName("title") val title: String = "",
    @SerialName("url") val url: String = "",
    @SerialName("tagline") val tagline: String = "",
    @SerialName("favicon") val favicon: String? = null,
    @SerialName("navigation") val navigation: List<NavigationItemDto> = emptyList(),
    @SerialName("socials") val socials: List<SocialLinkDto> = emptyList(),
    @SerialName("legacy_photos_feed") val legacyPhotosFeed: String = "https://vision.hossainkhan.com/photos.json",
)

@Serializable
data class SiteResponseDto(
    @SerialName("meta") val meta: SnapshotMetaDto? = null,
    @SerialName("site") val site: SiteInfoDto,
)

@Serializable
data class ImageVariantsDto(
    @SerialName("webp_800") val webp800: String? = null,
    @SerialName("webp_1600") val webp1600: String? = null,
)

@Serializable
data class ExifInfoDto(
    @SerialName("raw") val raw: String? = null,
    @SerialName("aperture") val aperture: String? = null,
    @SerialName("shutter_speed") val shutterSpeed: String? = null,
    @SerialName("focal_length") val focalLength: String? = null,
    @SerialName("iso") val iso: String? = null,
    @SerialName("camera") val camera: String? = null,
)

@Serializable
data class QuoteInfoDto(
    @SerialName("raw") val raw: String = "",
    @SerialName("text") val text: String = "",
    @SerialName("author") val author: String? = null,
)

@Serializable
data class ImageAssetDto(
    @SerialName("url") val url: String = "",
    @SerialName("path") val path: String = "",
    @SerialName("alt") val alt: String = "",
    @SerialName("width") val width: Int? = null,
    @SerialName("height") val height: Int? = null,
    @SerialName("variants") val variants: ImageVariantsDto? = null,
    @SerialName("exif") val exif: ExifInfoDto? = null,
)

@Serializable
data class GalleryDto(
    @SerialName("columns") val columns: Int = 2,
    @SerialName("layout") val layout: String = "grid",
    @SerialName("images") val images: List<ImageAssetDto> = emptyList(),
)

@Serializable
data class ContentItemDto(
    @SerialName("id") val id: String = "",
    @SerialName("type") val type: String = "project",
    @SerialName("slug") val slug: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("year") val year: Int? = null,
    @SerialName("url") val url: String = "",
    @SerialName("path") val path: String = "",
    @SerialName("featured_image") val featuredImage: ImageAssetDto? = null,
    @SerialName("exif") val exif: ExifInfoDto? = null,
    @SerialName("quote") val quote: QuoteInfoDto? = null,
    @SerialName("excerpt") val excerpt: String = "",
    @SerialName("body_markdown") val bodyMarkdown: String = "",
    @SerialName("body_markdown_clean") val bodyMarkdownClean: String = "",
    @SerialName("body_html") val bodyHtml: String = "",
    @SerialName("galleries") val galleries: List<GalleryDto> = emptyList(),
    @SerialName("images") val images: List<ImageAssetDto> = emptyList(),
    @SerialName("is_featured") val isFeatured: Boolean = false,
)

@Serializable
data class PaginatedItemsResponseDto(
    @SerialName("meta") val meta: SnapshotMetaDto? = null,
    @SerialName("pagination") val pagination: PaginationDto = PaginationDto(),
    @SerialName("items") val items: List<ContentItemDto> = emptyList(),
)

@Serializable
data class ItemDetailResponseDto(
    @SerialName("data") val data: ContentItemDto,
)

@Serializable
data class FocalPointDto(
    @SerialName("x") val x: Float,
    @SerialName("y") val y: Float,
)

@Serializable
data class HomeMetaDto(
    @SerialName("schema_version") val schemaVersion: String = "",
    @SerialName("api_version") val apiVersion: String = "",
    @SerialName("generated_at") val generatedAt: String = "",
)

@Serializable
data class FeaturedSectionDto(
    @SerialName("mode") val mode: String = "newest",
    @SerialName("eyebrow") val eyebrow: String? = null,
    @SerialName("cta_label") val ctaLabel: String? = null,
    @SerialName("focal_point") val focalPoint: FocalPointDto? = null,
    @SerialName("item") val item: ContentItemDto? = null,
)

@Serializable
data class HomeResponseDto(
    @SerialName("meta") val meta: HomeMetaDto? = null,
    @SerialName("featured") val featured: FeaturedSectionDto? = null,
    @SerialName("virtual_rooms") val virtualRooms: List<ContentItemDto> = emptyList(),
    @SerialName("recent_posts") val recentPosts: List<ContentItemDto> = emptyList(),
)
