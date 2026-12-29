package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect

/**
 * Deterministic, on-device photo operations.
 *
 * This is an image-processing primitive, not an AI generator or restoration
 * model. The caller owns the returned bitmap and remains responsible for
 * persisting it in the current encrypted chat workspace.
 */
data class PhotoAdjustments(
    /** Exposure in stops, clamped to a practical range. */
    val exposure: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
) {
    init {
        require(exposure.isFinite() && exposure in -2f..2f)
        require(contrast.isFinite() && contrast in 0f..2f)
        require(saturation.isFinite() && saturation in 0f..2f)
    }
}

object PhotoImageProcessor {
    /**
     * Applies crop, quarter-turn/arbitrary rotation, mirroring and tonal
     * adjustments without modifying [source].
     *
     * Coordinates in [crop] refer to the original bitmap. The returned bitmap
     * is independent from the source and uses ARGB_8888.
     */
    fun transform(
        source: Bitmap,
        crop: Rect? = null,
        rotationDegrees: Float = 0f,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        adjustments: PhotoAdjustments = PhotoAdjustments()
    ): Bitmap {
        require(!source.isRecycled) { "L'immagine sorgente non è più disponibile." }
        require(source.width > 0 && source.height > 0)
        require(rotationDegrees.isFinite()) { "Rotazione non valida." }

        val bounds = crop ?: Rect(0, 0, source.width, source.height)
        require(bounds.left >= 0 && bounds.top >= 0 &&
            bounds.right <= source.width && bounds.bottom <= source.height &&
            bounds.width() > 0 && bounds.height() > 0
        ) { "Ritaglio fuori dai limiti dell'immagine." }

        var current = Bitmap.createBitmap(
            source,
            bounds.left,
            bounds.top,
            bounds.width(),
            bounds.height()
        ).copy(Bitmap.Config.ARGB_8888, true)
            ?: throw IllegalStateException("Impossibile preparare l'immagine.")

        val normalizedRotation = ((rotationDegrees % 360f) + 360f) % 360f
        if (normalizedRotation != 0f || flipHorizontal || flipVertical) {
            val matrix = Matrix().apply {
                if (normalizedRotation != 0f) postRotate(normalizedRotation)
                if (flipHorizontal || flipVertical) {
                    postScale(
                        if (flipHorizontal) -1f else 1f,
                        if (flipVertical) -1f else 1f
                    )
                }
            }
            val transformed = Bitmap.createBitmap(
                current, 0, 0, current.width, current.height, matrix, true
            )
            if (transformed !== current) current.recycle()
            current = transformed
        }

        if (adjustments != PhotoAdjustments()) {
            val exposureMultiplier = Math.pow(2.0, adjustments.exposure.toDouble()).toFloat()
            val contrast = adjustments.contrast
            val brightness = (exposureMultiplier - 1f) * 128f + 128f * (1f - contrast)
            val tone = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val color = ColorMatrix().apply {
                setSaturation(adjustments.saturation)
                postConcat(tone)
            }
            val adjusted = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
            Canvas(adjusted).drawBitmap(
                current,
                0f,
                0f,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(color)
                }
            )
            current.recycle()
            current = adjusted
        }
        return current
    }
}
