package it.superiaprivata.app.multimedia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiHordeImageProviderInstrumentedTest {

    @Test
    fun convertsPhotoToBoundedWebpForImageToImageRequest() {
        val bitmap = Bitmap.createBitmap(96, 64, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(android.graphics.Color.rgb(90, 130, 170))
            val source = ByteArrayOutputStream().also {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()

            val encoded = AiHordeImageProvider().encodeSourceImageAsWebp(source)

            assertTrue(encoded.isNotEmpty())
            assertTrue(encoded.size <= AiHordeImageProvider.MAX_SOURCE_IMAGE_BYTES)
            assertEquals("RIFF", String(encoded, 0, 4, Charsets.US_ASCII))
            assertEquals("WEBP", String(encoded, 8, 4, Charsets.US_ASCII))
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
            assertEquals(96, bounds.outWidth)
            assertEquals(64, bounds.outHeight)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    @Test
    fun downsamplesModernHighResolutionCameraPhotoBeforeEncoding() {
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(android.graphics.Color.rgb(90, 130, 170))
            val source = ByteArrayOutputStream().also {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it))
            }.toByteArray()

            val encoded = AiHordeImageProvider().encodeSourceImageAsWebp(source)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)

            assertTrue(encoded.size <= AiHordeImageProvider.MAX_SOURCE_IMAGE_BYTES)
            assertEquals(2000, bounds.outWidth)
            assertEquals(1500, bounds.outHeight)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    @Test
    fun rejectsNonImageSourceBytes() {
        val result = runCatching {
            AiHordeImageProvider().encodeSourceImageAsWebp(byteArrayOf(1, 2, 3, 4))
        }
        assertTrue(result.isFailure)
    }
}
