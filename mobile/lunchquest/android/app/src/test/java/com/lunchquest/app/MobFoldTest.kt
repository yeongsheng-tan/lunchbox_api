package com.example.lunchquest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What MobFold.kt hands mob (MOB-635). The array's layout is the contract
 * with mob's android/jni/fold_mapping.zig `unpack`: six ints a fold, in this
 * order. mob turns them into reserved regions and the hinge status.
 */
class MobFoldTest {

    private val flat = MobFoldFeature(1038, 0, 1038, 2152, separating = false, halfOpened = false)
    private val half = MobFoldFeature(1038, 0, 1038, 2152, separating = true, halfOpened = true)

    @Test
    fun `each fold is its bounds, then isSeparating and HALF_OPENED as 0 or 1`() {
        assertArrayEquals(intArrayOf(1038, 0, 1038, 2152, 0, 0), mobFoldInts(listOf(flat)))
        assertArrayEquals(intArrayOf(1038, 0, 1038, 2152, 1, 1), mobFoldInts(listOf(half)))
    }

    @Test
    fun `folds follow each other, and no fold is an empty array`() {
        val hinge = MobFoldFeature(1350, 0, 1434, 1800, separating = true, halfOpened = false)
        assertArrayEquals(
            intArrayOf(1038, 0, 1038, 2152, 0, 0, 1350, 0, 1434, 1800, 1, 0),
            mobFoldInts(listOf(flat, hinge)),
        )
        assertArrayEquals(intArrayOf(), mobFoldInts(emptyList()))
    }

    @Test
    fun `a window fills the display only when it covers all of the default display`() {
        val display = intArrayOf(0, 0, 1080, 2092)
        assertTrue(mobFillsDisplay(intArrayOf(0, 0, 1080, 2092), display, onDefaultDisplay = true))
        // Split screen or letterboxed: a part of the display.
        assertFalse(mobFillsDisplay(intArrayOf(0, 0, 1080, 1040), display, onDefaultDisplay = true))
        assertFalse(mobFillsDisplay(intArrayOf(0, 1052, 1080, 2092), display, onDefaultDisplay = true))
        // An external display.
        assertFalse(mobFillsDisplay(display.copyOf(), display, onDefaultDisplay = false))
    }
}
