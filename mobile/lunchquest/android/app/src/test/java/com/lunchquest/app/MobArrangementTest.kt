package com.example.lunchquest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The `<Arrangement>` fallback's rule (MobArrangement.kt), case by case: the
 * same table mob's iOS fallback is tested against
 * (test/native/arrangement_layout_test.swift), which is what Apple's view did
 * on the iOS 27.3 simulator.
 */
class MobArrangementTest {

    private fun mode(
        style: String? = "split",
        axes: String? = null,
        width: Float,
        height: Float,
        regular: Pair<Boolean, Boolean>,
    ) = mobArrangementMode(style, axes, width, height, regular.first, regular.second)

    private val regularRegular = true to true
    private val regularCompact = true to false
    private val compactRegular = false to true
    private val compactCompact = false to false

    @Test
    fun regularInBothPicksByTheArrangementsShapeAndASquareStacks() {
        assertEquals(MobArrangementMode.SIDE_BY_SIDE, mode(width = 600f, height = 400f, regular = regularRegular))
        assertEquals(MobArrangementMode.STACKED, mode(width = 400f, height = 600f, regular = regularRegular))
        assertEquals(MobArrangementMode.STACKED, mode(width = 400f, height = 400f, regular = regularRegular))
        assertEquals(MobArrangementMode.SIDE_BY_SIDE, mode(width = 401f, height = 400f, regular = regularRegular))
    }

    @Test
    fun oneRegularAxisPicksThatDirectionWhateverTheShape() {
        assertEquals(MobArrangementMode.SIDE_BY_SIDE, mode(width = 400f, height = 600f, regular = regularCompact))
        assertEquals(MobArrangementMode.STACKED, mode(width = 600f, height = 400f, regular = compactRegular))
    }

    @Test
    fun compactInBothShowsThePrimaryOnly() {
        assertEquals(MobArrangementMode.PRIMARY_ONLY, mode(width = 800f, height = 360f, regular = compactCompact))
    }

    @Test
    fun automaticIsSplit() {
        assertEquals(
            MobArrangementMode.SIDE_BY_SIDE,
            mode(style = "automatic", width = 600f, height = 400f, regular = regularRegular)
        )
    }

    @Test
    fun axesRulingOutTheDirectionShowThePrimaryOnlyAndNeverFallBack() {
        assertEquals(
            MobArrangementMode.PRIMARY_ONLY,
            mode(axes = "vertical", width = 600f, height = 400f, regular = regularRegular)
        )
        assertEquals(
            MobArrangementMode.PRIMARY_ONLY,
            mode(axes = "horizontal", width = 600f, height = 400f, regular = compactRegular)
        )
        assertEquals(
            MobArrangementMode.SIDE_BY_SIDE,
            mode(axes = "horizontal", width = 600f, height = 400f, regular = regularRegular)
        )
        assertEquals(
            MobArrangementMode.STACKED,
            mode(axes = "vertical", width = 600f, height = 400f, regular = compactRegular)
        )
        assertEquals(
            MobArrangementMode.SIDE_BY_SIDE,
            mode(axes = "both", width = 600f, height = 400f, regular = regularRegular)
        )
    }

    @Test
    fun overlayLayersWhateverTheSizeClass() {
        for (regular in listOf(regularRegular, compactCompact)) {
            assertEquals(
                MobArrangementMode.OVERLAY,
                mode(style = "overlay", axes = "horizontal", width = 600f, height = 400f, regular = regular)
            )
        }
    }

    // ── At an active fold (MOB-636): what Apple's view did on the half-open
    //    iPhone Duo simulator (the decision record's MOB-203 addendum). Px; a
    //    867 × 635 arrangement, a vertical band at 455..495 or a horizontal
    //    one at 300..340. ─────────────────────────────────────────────────────

    private val vertical = MobFoldBand(false, 455.5f, 495.5f)
    private val horizontal = MobFoldBand(true, 300f, 340f)

    private fun atFold(style: String? = "split", axes: String? = null, band: MobFoldBand) =
        mobArrangementAtFold(style, axes, 867, 635, band)

    @Test
    fun splitPutsThePrimaryBeforeTheFoldAndTheSecondaryAfterIt() {
        assertEquals(
            MobArrangementAtFold(MobPane(0, 0, 455, 635), MobPane(496, 0, 371, 635)),
            atFold(band = vertical),
        )
        assertEquals(
            MobArrangementAtFold(MobPane(0, 0, 867, 300), MobPane(0, 340, 867, 295)),
            atFold(band = horizontal),
        )
        // Automatic is split, at the fold too.
        assertEquals(atFold(band = vertical), atFold(style = "automatic", band = vertical))
    }

    @Test
    fun overlayPutsTheSecondaryBeforeTheFoldAndThePrimaryAfterIt() {
        assertEquals(
            MobArrangementAtFold(MobPane(496, 0, 371, 635), MobPane(0, 0, 455, 635)),
            atFold(style = "overlay", band = vertical),
        )
        assertEquals(
            MobArrangementAtFold(MobPane(0, 340, 867, 295), MobPane(0, 0, 867, 300)),
            atFold(style = "overlay", band = horizontal),
        )
    }

    @Test
    fun axesRulingOutTheFoldsDirectionShowThePrimaryOnlyFillingTheArrangement() {
        val primaryOnly = MobArrangementAtFold(MobPane(0, 0, 867, 635), null)
        assertEquals(primaryOnly, atFold(axes = "vertical", band = vertical))
        assertEquals(primaryOnly, atFold(axes = "horizontal", band = horizontal))
        assertEquals(primaryOnly, atFold(style = "overlay", axes = "vertical", band = vertical))
        assertEquals(atFold(band = vertical), atFold(axes = "horizontal", band = vertical))
        assertEquals(atFold(band = horizontal), atFold(axes = "both", band = horizontal))
    }

    @Test
    fun aFoldThatDoesntCrossTheArrangementLeavesTheSizeClassRule() {
        assertNull(atFold(band = MobFoldBand(false, -40f, 0f)))
        assertNull(atFold(band = MobFoldBand(false, 867f, 907f)))
        assertNull(atFold(band = MobFoldBand(true, -20f, 20f)))
    }
}
