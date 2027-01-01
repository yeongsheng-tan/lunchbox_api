package com.lunchquest.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Runs pixels through the matrix the way Android's ColorMatrixColorFilter does. */
class MobImageColorTest {

    /** RGBA in 0..255 to RGBA in 0..255. */
    private fun ColorMatrix.draw(vararg rgba: Float): FloatArray =
        FloatArray(4) { row ->
            (0..3).sumOf { col -> (this[row, col] * rgba[col]).toDouble() }.toFloat() + this[row, 4]
        }

    private fun assertPixel(expected: FloatArray, actual: FloatArray) =
        assertArrayEquals(expected, actual, 0.5f)

    private val orange = floatArrayOf(255f, 128f, 0f, 255f)

    @Test
    fun anImageWithNeitherPropHasNoMatrix() {
        assertNull(mobImageColorMatrix(false, null))
    }

    @Test
    fun grayscaleMakesTheChannelsEqualAndKeepsWhiteAndAlpha() {
        val matrix = mobImageColorMatrix(true, null)!!
        val (r, g, b, a) = matrix.draw(*orange).toList()
        assertEquals(r, g, 0.5f)
        assertEquals(g, b, 0.5f)
        assertEquals(255f, a, 0.5f)
        assertPixel(floatArrayOf(255f, 255f, 255f, 128f), matrix.draw(255f, 255f, 255f, 128f))
    }

    @Test
    fun aTintIsMultipliedOverThePicture() {
        val half = mobImageColorMatrix(false, Color(0xFFFF0080))!!
        assertPixel(floatArrayOf(255f, 0f, 0f, 255f), half.draw(*orange))
        assertPixel(floatArrayOf(255f, 0f, 128f, 255f), half.draw(255f, 255f, 255f, 255f))
        assertPixel(orange, mobImageColorMatrix(false, Color.White)!!.draw(*orange))
        assertPixel(floatArrayOf(0f, 0f, 0f, 255f), mobImageColorMatrix(false, Color.Black)!!.draw(*orange))
    }

    @Test
    fun bothDrawThePictureInShadesOfTheTint() {
        val tint = Color(0xFFC2200E)
        val matrix = mobImageColorMatrix(true, tint)!!
        val grey = mobImageColorMatrix(true, null)!!.draw(*orange)[0]
        assertPixel(
            floatArrayOf(grey * tint.red, grey * tint.green, grey * tint.blue, 255f),
            matrix.draw(*orange),
        )
    }
}
