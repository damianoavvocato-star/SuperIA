package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoImageProcessorInstrumentedTest {
    @Test
    fun cropReturnsOnlySelectedPixelsAndDoesNotMutateSource() {
        val source = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.RED)
        source.setPixel(1, 1, Color.BLUE)

        val result = PhotoImageProcessor.transform(source, crop = Rect(1, 1, 3, 3))

        assertEquals(2, result.width)
        assertEquals(2, result.height)
        assertEquals(Color.BLUE, result.getPixel(0, 0))
        assertEquals(Color.RED, result.getPixel(1, 0))
        assertEquals(Color.RED, source.getPixel(3, 2))
    }

    @Test
    fun rotationChangesOutputDimensions() {
        val source = Bitmap.createBitmap(2, 3, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.GREEN)

        val result = PhotoImageProcessor.transform(source, rotationDegrees = 90f)

        assertEquals(3, result.width)
        assertEquals(2, result.height)
    }

    @Test
    fun horizontalMirrorReversesPixelOrder() {
        val source = Bitmap.createBitmap(2, 1, Bitmap.Config.ARGB_8888)
        source.setPixel(0, 0, Color.RED)
        source.setPixel(1, 0, Color.BLUE)

        val result = PhotoImageProcessor.transform(source, flipHorizontal = true)

        assertEquals(Color.BLUE, result.getPixel(0, 0))
        assertEquals(Color.RED, result.getPixel(1, 0))
    }

    @Test
    fun tonalAdjustmentsProduceIndependentBitmap() {
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        source.setPixel(0, 0, Color.GRAY)

        val result = PhotoImageProcessor.transform(
            source,
            adjustments = PhotoAdjustments(exposure = 1f, contrast = 1f, saturation = 0f)
        )

        assertNotEquals(source.getPixel(0, 0), result.getPixel(0, 0))
        assertEquals(Color.GRAY, source.getPixel(0, 0))
    }

    @Test
    fun rejectsCropOutsideSourceBounds() {
        val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)

        assertThrows(IllegalArgumentException::class.java) {
            PhotoImageProcessor.transform(source, crop = Rect(0, 0, 3, 2))
        }
    }
}
