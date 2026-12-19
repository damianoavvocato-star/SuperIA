package it.superiaprivata.app.editor

/** Normalized controls supported by the current Media3 effect chain. */
internal data class EditorMedia3ColorParameters(
    val brightness: Float,
    val contrast: Float,
    val saturationAdjustment: Float,
    val redScale: Float,
    val greenScale: Float,
    val blueScale: Float
)

/**
 * Maps the editor's neutral-centered controls to Media3's documented ranges.
 * Temperature/tint use bounded RGB channel scales; this is a practical tint
 * approximation, not a photographic white-balance or selective tone curve.
 */
internal fun EditorColorGrade.toMedia3ColorParameters(): EditorMedia3ColorParameters {
    val temperature = temperature / 100.0
    val tintOffset = tint / 300.0
    return EditorMedia3ColorParameters(
        brightness = (exposure / 5.0).toFloat().coerceIn(-1.0f, 1.0f),
        contrast = (contrast - 1.0).toFloat().coerceIn(-1.0f, 1.0f),
        saturationAdjustment = ((saturation - 1.0) * 100.0).toFloat().coerceIn(-100.0f, 100.0f),
        redScale = (1.0 + temperature / 2.0 + tintOffset).coerceAtLeast(0.0).toFloat(),
        greenScale = (1.0 - tint / 150.0).coerceAtLeast(0.0).toFloat(),
        blueScale = (1.0 - temperature / 2.0 + tintOffset).coerceAtLeast(0.0).toFloat()
    )
}
