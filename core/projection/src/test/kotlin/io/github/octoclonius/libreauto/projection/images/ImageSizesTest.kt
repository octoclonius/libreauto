package io.github.octoclonius.libreauto.projection.images

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ImageSizesTest {

    @Test
    fun fittingScalesTheLongSideToTheLimit() {
        assertEquals(ImageSize(256, 192), fitWithin(ImageSize(400, 300), CAR_IMAGE_SIZE))
        assertEquals(ImageSize(192, 256), fitWithin(ImageSize(96, 128), CAR_IMAGE_SIZE))
    }

    @Test
    fun fittingNeverMakesASideEmpty() {
        assertEquals(ImageSize(256, 1), fitWithin(ImageSize(4000, 1), CAR_IMAGE_SIZE))
    }

    @Test
    fun shrinkingFitsWhatIsTooLarge() {
        assertEquals(ImageSize(256, 256), shrinkWithin(ImageSize(1000, 1000), CAR_IMAGE_SIZE))
        assertEquals(ImageSize(256, 128), shrinkWithin(ImageSize(400, 200), CAR_IMAGE_SIZE))
        assertEquals(ImageSize(256, 144), shrinkWithin(ImageSize(1920, 1080), CAR_IMAGE_SIZE))
    }

    @Test
    fun shrinkingKeepsWhatFits() {
        assertEquals(ImageSize(200, 100), shrinkWithin(ImageSize(200, 100), CAR_IMAGE_SIZE))
        assertEquals(ImageSize(256, 100), shrinkWithin(ImageSize(256, 100), CAR_IMAGE_SIZE))
    }
}
