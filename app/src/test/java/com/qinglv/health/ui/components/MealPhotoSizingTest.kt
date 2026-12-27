package com.qinglv.health.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MealPhotoSizingTest {
    @Test fun normalCameraImageIsSampledAndScaledWithoutDistortion() {
        assertEquals(800 to 600, MealPhotoSizing.target(4000, 3000))
        assertEquals(600 to 800, MealPhotoSizing.target(3000, 4000))
        assertEquals(4, MealPhotoSizing.sampleSize(4000, 3000))
    }

    @Test fun smallImageDoesNotUpscale() {
        assertEquals(300 to 200, MealPhotoSizing.target(300, 200))
        assertEquals(1, MealPhotoSizing.sampleSize(300, 200))
    }

    @Test fun panoramicImageKeepsAtLeastOnePixelAndRejectsExtremeHeaders() {
        assertEquals(800 to 1, MealPhotoSizing.target(20_000, 2))
        assertThrows(IllegalArgumentException::class.java) { MealPhotoSizing.target(50_001, 2) }
        assertThrows(IllegalArgumentException::class.java) { MealPhotoSizing.target(30_000, 30_000) }
    }

    @Test fun invalidBoundsAreRejectedBeforeDecoding() {
        assertThrows(IllegalArgumentException::class.java) { MealPhotoSizing.target(-1, -1) }
        assertThrows(IllegalArgumentException::class.java) { MealPhotoSizing.sampleSize(0, 800) }
    }
}
