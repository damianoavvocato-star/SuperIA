package it.superiaprivata.app.editor

/** Convert editor pixel offsets from frame center to Media3 normalized device coordinates. */
internal fun editorPositionToNdcX(positionPixels: Double, frameWidth: Int): Float {
    require(positionPixels.isFinite() && frameWidth > 0)
    return (2.0 * positionPixels / frameWidth.toDouble()).toFloat()
}

/** Screen Y grows downward; normalized device-coordinate Y grows upward. */
internal fun editorPositionToNdcY(positionPixels: Double, frameHeight: Int): Float {
    require(positionPixels.isFinite() && frameHeight > 0)
    return (-2.0 * positionPixels / frameHeight.toDouble()).toFloat()
}
