package com.hossainkhan.vision.model

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Before
import org.junit.Test

class PhotoTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var sut: Photo

    @Before
    fun setUp() {
        val readText = PhotoTest::class.java.getResource("/photo.json")!!.readText()
        sut = json.decodeFromString<Photo>(readText)
    }

    @Test
    fun `given photo json - parses photo metadata`() {
        assertThat(sut.title).isEqualTo("⛰ Mountain Falls")
        assertThat(sut.subtitle).isEqualTo("f: 4.5, t: 1/100s, l: 28mm, Sony RX-100")
        assertThat(sut.date).isEqualTo("2017-12-28 13:34:11")
        assertThat(sut.webUrl).isEqualTo("https://vision.hossainkhan.com/project/jamaica-mountain-falls")
        assertThat(sut.imageSource)
            .isEqualTo("https://vision.hossainkhan.com/images/front-page/DSC_20171228_04001-jamaica-mountain-falls-1600x1100.jpg")
        assertThat(sut.rawSource)
            .isEqualTo("https://vision.hossainkhan.com/images/front-page/DSC_20171228_04001-jamaica-mountain-falls.jpg")
    }
}
