package com.example.lunchquest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The screen root keeping its children off an active fold (MobFoldLayout.kt,
 * mob MOB-636), case for case with mob's test/native/fold_layout_test.swift,
 * which pins the iOS layout the Android one ports, plus the weighted and
 * right-to-left cases MOB-202's review found on iOS. Px throughout: a 400 ×
 * 600 root, the folds of that test (a horizontal band at y 280..320, a
 * vertical one at x 180..220).
 */
class MobFoldLayoutTest {

    /** A child: what the root knows of it, and how it sizes under constraints. */
    private class Spec(val child: MobFoldChild, val size: (Int, Int, Int, Int) -> MobSize) {
        var measures = 0
    }

    /** Fills the width it is offered, `height` tall (a full-width button). */
    private fun block(height: Int, exempt: Boolean = false) =
        Spec(MobFoldChild(exempt = exempt)) { _, maxW, minH, maxH -> MobSize(maxW, height.coerceIn(minH, maxH)) }

    /** A node with `width:` and `height:` set. */
    private fun fixed(width: Int, height: Int) =
        Spec(MobFoldChild(fixedWidth = width, fixedHeight = height)) { minW, maxW, minH, maxH ->
            MobSize(width.coerceIn(minW, maxW), height.coerceIn(minH, maxH))
        }

    /** A Spacer without a size: weight 1, may straddle. */
    private fun spacer() = Spec(MobFoldChild(weight = 1f, exempt = true)) { minW, _, minH, _ -> MobSize(minW, minH) }

    /** A full-width child with `weight`. */
    private fun weighted(weight: Float = 1f) =
        Spec(MobFoldChild(weight = weight)) { _, maxW, minH, _ -> MobSize(maxW, minH) }

    private val container = MobFoldRect(0f, 0f, 400f, 600f)
    private val horizontalFold = band(MobFoldRect(0f, 280f, 400f, 320f))
    private val verticalFold = band(MobFoldRect(180f, 0f, 220f, 600f))

    private fun band(division: MobFoldRect, rtl: Boolean = false) = MobFoldBand.of(division, container, rtl)

    private fun stack(
        vertical: Boolean,
        specs: List<Spec>,
        band: MobFoldBand?,
        spacing: Int = 0,
        crossBias: Float = -1f,
        rtl: Boolean = false,
    ) = mobFoldStack(vertical, specs.map { it.child }, 400, 400, 600, 600, spacing, crossBias, rtl, band) { i, a, b, c, d ->
        specs[i].measures++
        specs[i].size(a, b, c, d)
    }

    private fun column(vararg specs: Spec, band: MobFoldBand?, spacing: Int = 0) =
        stack(true, specs.toList(), band, spacing)

    private fun row(vararg specs: Spec, band: MobFoldBand?, rtl: Boolean = false) =
        stack(false, specs.toList(), band, crossBias = -1f, rtl = rtl)

    private fun box(vararg specs: Spec, band: MobFoldBand?, rtl: Boolean = false) =
        mobFoldBox(specs.map { it.child }, 400, 400, 600, 600, 0f, 0f, rtl, band) { i, a, b, c, d ->
            specs[i].measures++
            specs[i].size(a, b, c, d)
        }

    // ── A band across a Column ───────────────────────────────────────────────

    @Test
    fun `a band across a Column moves the straddling child and every later one past it`() {
        // c (200..300) straddles 280..320: it and d start at the band's far edge.
        val p = column(block(100), block(100), block(100), block(100), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 100, 320, 420), p.y)
    }

    @Test
    fun `with no active division the Column is a plain Column`() {
        val specs = arrayOf(block(100), block(100), block(100))
        val p = column(*specs, band = null)
        assertArrayEquals(intArrayOf(0, 100, 200), p.y)
        // The path every phone without a fold takes: each child measured once.
        assertTrue(specs.all { it.measures == 1 })
    }

    @Test
    fun `nothing straddles, nothing moves`() {
        val p = column(block(80), block(80), block(80), band = horizontalFold, spacing = 10)
        assertArrayEquals(intArrayOf(0, 90, 180), p.y)
    }

    @Test
    fun `a Spacer may straddle, and nothing after it moves`() {
        val p = column(block(100), spacer(), block(100), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 100, 500), p.y)
    }

    @Test
    fun `a straddling group that doesn't fit after the band moves nothing`() {
        // body (100..350) straddles; body and footer (350) don't fit in 280.
        val p = column(block(100), block(250), block(100), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 100, 350), p.y)
    }

    @Test
    fun `a Spacer above a group too long for the room after the band moves nothing`() {
        val p = column(block(100), spacer(), block(250), block(100), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 100, 250, 500), p.y)
    }

    @Test
    fun `a child longer than the room after the band can't clear it`() {
        val p = column(block(150), block(300), block(50), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 150, 450), p.y)
    }

    @Test
    fun `the band is taken in the root's own coordinates`() {
        // A root 50 below the slot's top sees the 280..320 band at 230..270.
        val offset = MobFoldBand.of(MobFoldRect(0f, 280f, 400f, 320f), MobFoldRect(0f, 50f, 400f, 650f), false)
        val p = column(block(100), block(100), block(100), band = offset)
        assertArrayEquals(intArrayOf(0, 100, 270), p.y)
    }

    // ── Weighted (MOB-202's review: the straddling child is found by the
    //    weighted sizes, and weights fill the region they end up in) ─────────

    @Test
    fun `a weighted child that straddles moves, and shrinks to the room after the band`() {
        // The weighted child is 100..500; it and the footer move past the band,
        // where it takes what the footer leaves.
        val w = weighted()
        val p = column(block(100), w, block(100), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 320, 500), p.y)
        assertEquals(2, w.measures)
    }

    @Test
    fun `weighted children fill the region they end up in, either side of the band`() {
        // 0..200 weighted, 200..300 b (straddles), 300..500 weighted, 500..600 c.
        val p = column(weighted(), block(100), weighted(), block(100), band = horizontalFold)
        // Before: the weighted child fills 0..280. After: b 320..420, the
        // weighted one 420..500, c 500..600.
        assertArrayEquals(intArrayOf(0, 320, 420, 500), p.y)
    }

    @Test
    fun `the straddling child is found among the weighted sizes, not the natural ones`() {
        // Naturally a 0..100, weighted 100..200, b 200..400 (straddles), c
        // 400..600: b and c (400) don't fit in 280, so nothing moves. Taken
        // without the weight, b would sit at 100..300 and also straddle, but
        // the answer would be at the wrong offsets.
        val p = column(block(100), weighted(), block(200), block(200), band = horizontalFold)
        assertArrayEquals(intArrayOf(0, 100, 200, 400), p.y)
    }

    @Test
    fun `kept sizes past the band's near edge leave the weighted child before it nothing, no crash`() {
        // [weight, Spacer 250, block 240, weight, block 50] under a band at
        // 245..285: the block (250..490) straddles and moves with what follows
        // (290 of 315). Re-laid out before the band, the Spacer keeps its 250
        // in a 245 region, so the weighted child before it gets 0.
        val sized = Spec(MobFoldChild(exempt = true)) { minW, _, _, _ -> MobSize(minW, 250) }
        val p = column(
            weighted(), sized, block(240), weighted(), block(50),
            band = band(MobFoldRect(0f, 245f, 400f, 285f)),
        )
        assertArrayEquals(intArrayOf(0, 0, 285, 525, 550), p.y)
    }

    @Test
    fun `weights share the rest as Compose's Column does, the rounding remainder to the first`() {
        val p = stack(true, listOf(weighted(), weighted(), weighted(), block(500)), band = null)
        // 100 px between three: 34, 33, 33.
        assertArrayEquals(intArrayOf(0, 34, 67, 100), p.y)
    }

    // ── A band along a Column ────────────────────────────────────────────────

    @Test
    fun `a band along a Column puts the whole stack in the larger region, the leading one when equal`() {
        val wide = block(100)
        val p = column(wide, fixed(100, 100), band = verticalFold)
        assertArrayEquals(intArrayOf(0, 0), p.x)
        // The wide child was measured again, for the leading 180.
        assertEquals(2, wide.measures)
    }

    @Test
    fun `a band along a Column offers the stack the region's width`() {
        var width = -1
        val wide = Spec(MobFoldChild()) { _, maxW, _, _ -> MobSize(maxW, 100).also { width = it.width } }
        column(wide, band = verticalFold)
        assertEquals(180, width)
    }

    @Test
    fun `the trailing region, when it is larger`() {
        var width = -1
        val wide = Spec(MobFoldChild()) { _, maxW, _, _ -> MobSize(maxW, 100).also { width = it.width } }
        val p = column(wide, band = band(MobFoldRect(150f, 0f, 190f, 600f)))
        assertEquals(190, p.x[0])
        assertEquals(210, width)
    }

    @Test
    fun `narrow children don't reach a band along the Column`() {
        val narrow = fixed(150, 100)
        val p = column(narrow, band = verticalFold)
        assertEquals(0, p.x[0])
        assertEquals(1, narrow.measures)
    }

    @Test
    fun `a scrolling child may straddle a band along the Column`() {
        val scroll = block(100, exempt = true)
        column(scroll, band = verticalFold)
        assertEquals(1, scroll.measures)
    }

    @Test
    fun `a fixed width wider than either region keeps it`() {
        var width = -1
        val fixedWide = Spec(MobFoldChild(fixedWidth = 300, fixedHeight = 100)) { minW, maxW, _, _ ->
            MobSize(300.coerceIn(minW, maxW), 100).also { width = it.width }
        }
        val p = column(fixedWide, band = verticalFold)
        assertEquals(300, width)
        assertEquals(0, p.x[0])
    }

    @Test
    fun `right to left, a Column along a band goes to the leading region on the right`() {
        // A fold at x 150..190: flow-relative (from the right) 210..250, so
        // the larger region is the leading one, 0..210 from the right edge.
        val rtlBand = band(MobFoldRect(150f, 0f, 190f, 600f), rtl = true)
        val p = stack(true, listOf(block(100)), rtlBand, rtl = true)
        assertEquals(190, p.x[0])
    }

    @Test
    fun `a band clipped at the window's edge still keeps the stack clear of it`() {
        // A fold line 5 px from the left edge: mob reports the band clipped to
        // 0..25. The Column moves into the larger region after it.
        var width = -1
        val wide = Spec(MobFoldChild()) { _, maxW, _, _ -> MobSize(maxW, 100).also { width = it.width } }
        val p = column(wide, band = band(MobFoldRect(0f, 0f, 25f, 600f)))
        assertEquals(25, p.x[0])
        assertEquals(375, width)
    }

    // ── A band across a Row ──────────────────────────────────────────────────

    @Test
    fun `a band across a Row moves the straddling child past it`() {
        val p = row(fixed(80, 50), fixed(80, 50), fixed(80, 50), band = verticalFold)
        // c (160..240) straddles 180..220.
        assertArrayEquals(intArrayOf(0, 80, 220), p.x)
    }

    @Test
    fun `right to left, the Row's children that move go left of the band`() {
        // Right to left the Row starts at the right edge: a 320..400, b
        // 240..320, c 160..240. A fold at 220..260 is straddled by b, which
        // moves (with c) to end at the band's left edge.
        val rtlBand = band(MobFoldRect(220f, 0f, 260f, 600f), rtl = true)
        val p = row(fixed(80, 50), fixed(80, 50), fixed(80, 50), band = rtlBand, rtl = true)
        assertArrayEquals(intArrayOf(320, 140, 60), p.x)
    }

    @Test
    fun `right to left with no band, the Row is Compose's, right-aligned with the first child rightmost`() {
        val p = row(fixed(80, 50), fixed(80, 50), band = null, rtl = true)
        assertArrayEquals(intArrayOf(320, 240), p.x)
    }

    // ── A Box ────────────────────────────────────────────────────────────────

    @Test
    fun `a centred Box child that straddles moves into the leading region, centred there`() {
        val p = box(fixed(100, 100), band = verticalFold)
        assertEquals(40, p.x[0])
        assertEquals(250, p.y[0])
    }

    @Test
    fun `under a horizontal fold the larger region is below it`() {
        val p = box(fixed(100, 100), band = band(MobFoldRect(0f, 260f, 400f, 300f)))
        assertEquals(400, p.y[0])
    }

    @Test
    fun `a Box child that can't fit beside the band stays where it was`() {
        val p = box(fixed(300, 100), band = verticalFold)
        assertEquals(50, p.x[0])
    }

    @Test
    fun `a Box child that fills the width moves into the region, as wide as it`() {
        var width = -1
        val full = Spec(MobFoldChild()) { _, maxW, _, _ -> MobSize(maxW, 100).also { width = it.width } }
        val p = box(full, band = verticalFold)
        assertEquals(0, p.x[0])
        assertEquals(180, width)
    }

    @Test
    fun `no band, a plain centred Box`() {
        val p = box(fixed(100, 100), band = null)
        assertEquals(150, p.x[0])
    }

    @Test
    fun `right to left, a Box child moves into the leading region on the right`() {
        // A fold at x 150..190: 210..250 from the right, so the leading
        // region (0..210 from the right) is the larger: x 190..400.
        val p = box(fixed(100, 100), band = band(MobFoldRect(150f, 0f, 190f, 600f), rtl = true), rtl = true)
        assertEquals(245, p.x[0])
    }

    // ── The band ─────────────────────────────────────────────────────────────

    @Test
    fun `a fold's short side is the one it divides, in the container's coordinates`() {
        assertEquals(MobFoldBand(true, 280f, 320f), horizontalFold)
        assertEquals(MobFoldBand(false, 180f, 220f), verticalFold)
        // Right to left, a vertical band is measured from the right edge.
        assertEquals(MobFoldBand(false, 140f, 180f), band(MobFoldRect(220f, 0f, 260f, 600f), rtl = true))
        // A fold with no area (a line with no margins) is no band.
        assertNull(band(MobFoldRect(200f, 0f, 200f, 600f)))
    }

    @Test
    fun `the division mob reports, window dp, lands in the slot in px`() {
        // The Pixel 9 Pro Fold's half-open fold, 20 dp either side of the line.
        val r = mobSlotDivision(doubleArrayOf(405.84615384615387, 0.0, 40.0, 882.8717948717949), 2.4375f, 0f, 0f)
        assertEquals(989.25f, r.left, 0.01f)
        assertEquals(1086.75f, r.right, 0.01f)
        assertEquals(2152f, r.bottom, 0.01f)
        assertEquals(MobFoldRect(-10f, -20f, 30f, 580f), mobSlotDivision(doubleArrayOf(0.0, 0.0, 40.0, 600.0), 1f, 10f, 20f))
    }

    @Test
    fun `Spacers, scrolls, lists and arrangements may straddle, and respect_fold false opts out`() {
        for (type in listOf("spacer", "scroll", "lazy_list", "arrangement")) assertTrue(type, mobFoldExempt(type))
        for (type in listOf("text", "button", "column", "box", "image")) assertFalse(type, mobFoldExempt(type))
        assertTrue(mobRespectsFold(emptyMap()))
        assertTrue(mobRespectsFold(mapOf("respect_fold" to true)))
        assertFalse(mobRespectsFold(mapOf("respect_fold" to false)))
    }
}
