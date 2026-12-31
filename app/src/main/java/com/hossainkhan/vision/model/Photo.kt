package com.hossainkhan.vision.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Single photo object from the legacy `photos.json` feed used by the Muzei plugin.
 */
@Serializable
data class Photo(
    @SerialName("title")
    val title: String = "",
    @SerialName("subtitle")
    val subtitle: String = "",
    @SerialName("date")
    val date: String = "",
    @SerialName("web_uri")
    val webUrl: String = "",
    @SerialName("image_src")
    val imageSource: String = "",
    @SerialName("raw_src")
    val rawSource: String = "",
)
