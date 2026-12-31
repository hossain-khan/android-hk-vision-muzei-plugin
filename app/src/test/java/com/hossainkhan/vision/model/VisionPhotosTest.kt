package com.hossainkhan.vision.model

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Before
import org.junit.Test

class VisionPhotosTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var sut: VisionPhotos

    @Before
    fun setUp() {
        val readText = VisionPhotosTest::class.java.getResource("/photos.json")!!.readText()
        sut = json.decodeFromString<VisionPhotos>(readText)
    }

    @Test
    fun `given photos json - parses author information`() {
        assertThat(sut.source).isEqualTo("https://vision.hossainkhan.com/")
        assertThat(sut.author).isEqualTo("Hossain Khan")
        assertThat(sut.copyright).isEqualTo("All rights reserved.")
    }

    @Test
    fun `given photos json - parses featured photos`() {
        assertThat(sut.featuredPhotos).hasSize(20)
    }

    @Test
    fun `given photos json - parses blog photos`() {
        assertThat(sut.blogPhotos).hasSize(17)
    }

    @Test
    fun `given photos json - parses fourth feature photo metadata`() {
        val photo = sut.featuredPhotos[3]

        assertThat(photo.title).isEqualTo("⛰ Mountain Falls")
        assertThat(photo.subtitle).isEqualTo("f: 4.5, t: 1/100s, l: 28mm, Sony RX-100")
        assertThat(photo.date).isEqualTo("2017-12-28 13:34:11")
        assertThat(photo.webUrl).isEqualTo("https://vision.hossainkhan.com/project/jamaica-mountain-falls")
        assertThat(photo.imageSource)
            .isEqualTo("https://vision.hossainkhan.com/images/front-page/DSC_20171228_04001-jamaica-mountain-falls-1600x1100.jpg")
        assertThat(photo.rawSource)
            .isEqualTo("https://vision.hossainkhan.com/images/front-page/DSC_20171228_04001-jamaica-mountain-falls.jpg")
    }

    @Test
    fun `given photos json - parses first feature photo metadata`() {
        val photo = sut.featuredPhotos[0]

        assertThat(photo.title).isEqualTo("Love ❤ meter")
        assertThat(photo.subtitle).isEqualTo("f: 5.6, t: 1/320s, l: 47mm, Canon REBEL XTi")
        assertThat(photo.date).isEqualTo("2010-09-05 14:20:56")
        assertThat(photo.webUrl).isEqualTo("https://vision.hossainkhan.com/project/love-meter")
        assertThat(photo.imageSource)
            .isEqualTo(
                "https://vision.hossainkhan.com/images/front-page/IMG_20100905_1857-love-meter-montreal-landscape-cropped-1600x1100.jpg",
            )
        assertThat(photo.rawSource)
            .isEqualTo(
                "https://vision.hossainkhan.com/images/front-page/IMG_20100905_1857-love-meter-montreal-landscape-cropped-1600x1100.jpg",
            )
    }

    @Test
    fun `given first blog photo - parses metadata`() {
        val photo = sut.blogPhotos[0]

        assertThat(photo.title).isEqualTo("Cusco City")
        assertThat(photo.subtitle).isEmpty()
        assertThat(photo.date).isEqualTo("2020-01-21 13:48:00")
        assertThat(photo.webUrl).isEqualTo("https://vision.hossainkhan.com/blog/exploring-small-town")
        assertThat(photo.imageSource)
            .isEqualTo("https://vision.hossainkhan.com/images/2020-01/IMG_20200121_163328-PANO-01-cusco-hdr-1600x1100.jpg")
        assertThat(photo.rawSource)
            .isEqualTo("https://vision.hossainkhan.com/images/2020-01/IMG_20200121_163328-PANO-01-cusco-hdr.jpg")
    }
}
