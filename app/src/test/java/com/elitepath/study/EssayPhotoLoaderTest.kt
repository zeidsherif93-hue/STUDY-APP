package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Test

class EssayPhotoLoaderTest {
    @Test
    fun keepsSmallImagesAtFullResolution() {
        assertEquals(1, EssayPhotoLoader.calculateInSampleSize(800, 600))
    }

    @Test
    fun downsamplesLargeImagesToAtMostTargetDimension() {
        val width = 8_000
        val height = 6_000
        val sample = EssayPhotoLoader.calculateInSampleSize(width, height, 1_600)
        assertEquals(4, sample)
        assertEquals(2_000, width / sample)
        assertEquals(1_500, height / sample)
    }

    @Test
    fun invalidDimensionsUseSafeDefault() {
        assertEquals(1, EssayPhotoLoader.calculateInSampleSize(0, 5_000))
        assertEquals(1, EssayPhotoLoader.calculateInSampleSize(5_000, 5_000, 0))
    }
}
