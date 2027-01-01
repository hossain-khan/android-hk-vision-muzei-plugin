package com.hossainkhan.vision.data.network.dto

import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.ContentType
import com.hossainkhan.vision.data.model.ExifInfo
import com.hossainkhan.vision.data.model.FeaturedExhibition
import com.hossainkhan.vision.data.model.FocalPoint
import com.hossainkhan.vision.data.model.Gallery
import com.hossainkhan.vision.data.model.HomeData
import com.hossainkhan.vision.data.model.ImageAsset
import com.hossainkhan.vision.data.model.NavigationItem
import com.hossainkhan.vision.data.model.PaginatedResult
import com.hossainkhan.vision.data.model.PaginationInfo
import com.hossainkhan.vision.data.model.QuoteInfo
import com.hossainkhan.vision.data.model.SiteCounts
import com.hossainkhan.vision.data.model.SiteInfo
import com.hossainkhan.vision.data.model.SocialLink

fun ExifInfoDto.toDomain(): ExifInfo =
    ExifInfo(
        raw = raw,
        aperture = aperture,
        shutterSpeed = shutterSpeed,
        focalLength = focalLength,
        iso = iso,
        camera = camera,
    )

fun QuoteInfoDto.toDomain(): QuoteInfo =
    QuoteInfo(
        raw = raw,
        text = text,
        author = author,
    )

fun ImageAssetDto.toDomain(): ImageAsset =
    ImageAsset(
        url = url,
        path = path,
        alt = alt,
        width = width,
        height = height,
        webp800 = variants?.webp800,
        webp1600 = variants?.webp1600,
        exif = exif?.toDomain(),
    )

fun GalleryDto.toDomain(): Gallery =
    Gallery(
        columns = columns,
        layout = layout,
        images = images.map { it.toDomain() },
    )

fun ContentItemDto.toDomain(): ContentItem =
    ContentItem(
        id = id.ifBlank { "$type:$slug" },
        type = ContentType.fromApi(type),
        slug = slug,
        title = title,
        subtitle = subtitle,
        description = description,
        date = date,
        year = year,
        url = url,
        path = path,
        featuredImage = featuredImage?.toDomain(),
        exif = exif?.toDomain(),
        quote = quote?.toDomain(),
        excerpt = excerpt,
        bodyMarkdownClean = bodyMarkdownClean.ifBlank { bodyMarkdown },
        bodyHtml = bodyHtml,
        galleries = galleries.map { it.toDomain() },
        images = images.map { it.toDomain() },
        isFeatured = isFeatured,
    )

fun PaginationDto.toDomain(): PaginationInfo =
    PaginationInfo(
        page = page,
        limit = limit,
        total = total,
        totalPages = totalPages,
        hasNext = next != null || page < totalPages,
    )

fun PaginatedItemsResponseDto.toDomain(): PaginatedResult<ContentItem> =
    PaginatedResult(
        items = items.map { it.toDomain() },
        pagination = pagination.toDomain(),
    )

fun SiteResponseDto.toDomain(): SiteInfo =
    SiteInfo(
        title = site.title,
        url = site.url,
        tagline = site.tagline,
        favicon = site.favicon,
        navigation = site.navigation.map { NavigationItem(title = it.title, url = it.url) },
        socials = site.socials.map { SocialLink(name = it.name, url = it.url) },
        legacyPhotosFeed = site.legacyPhotosFeed,
        counts =
            meta?.counts?.let {
                SiteCounts(
                    projects = it.projects,
                    posts = it.posts,
                    pages = it.pages,
                )
            },
    )

fun FocalPointDto.toDomain(): FocalPoint =
    FocalPoint(
        x = x.coerceIn(0f, 1f),
        y = y.coerceIn(0f, 1f),
    )

fun FeaturedSectionDto.toDomain(): FeaturedExhibition? =
    item?.let { featuredItem ->
        FeaturedExhibition(
            item = featuredItem.toDomain(),
            mode = mode,
            eyebrow = eyebrow?.takeIf { it.isNotBlank() },
            ctaLabel = ctaLabel?.takeIf { it.isNotBlank() },
            focalPoint = focalPoint?.toDomain(),
        )
    }

fun HomeResponseDto.toDomain(): HomeData =
    HomeData(
        featured = featured?.toDomain(),
        virtualRooms = virtualRooms.map { it.toDomain() },
        recentPosts = recentPosts.map { it.toDomain() },
    )
