package com.lunchquest.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix

/**
 * The colour matrix for `grayscale` and `tint` on :image, or null when neither
 * is set and the picture is drawn as it is.
 *
 * Grey first, then the tint multiplied over it, so the two together draw the
 * picture in shades of the tint: white leaves it as it is, black blackens it.
 * In the other order the tint would lose its colour too.
 *
 * In its own file, with no Android dependency, so the JVM unit test can call it.
 */
internal fun mobImageColorMatrix(grayscale: Boolean, tint: Color?): ColorMatrix? {
    if (!grayscale && tint == null) return null

    val matrix = ColorMatrix()
    tint?.let { matrix.setToScale(it.red, it.green, it.blue, it.alpha) }
    if (grayscale) matrix *= ColorMatrix().apply { setToSaturation(0f) }
    return matrix
}
