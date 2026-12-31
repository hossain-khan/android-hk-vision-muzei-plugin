package com.hossainkhan.vision.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Root object for legacy HK Vision photos feed (`https://vision.hossainkhan.com/photos.json`).
 */
@Serializable
data class VisionPhotos(
    @SerialName("source")
    val source: String = "",
    @SerialName("author")
    val author: String = "",
    @SerialName("copyright")
    val copyright: String = "",
    @SerialName("featured_photos")
    val featuredPhotos: List<Photo> = emptyList(),
    @SerialName("blog_photos")
    val blogPhotos: List<Photo> = emptyList(),
)
