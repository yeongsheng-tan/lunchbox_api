package com.example.lunchquest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MultiMeasureLayout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

// ── The screen root keeps its children off an active fold (mob MOB-636) ─────
//
// The Android port of mob's ios/MobFoldLayout.swift (MOB-202), whose rules are
// decision 4 of mob's decisions/2026-10-01-fold-aware-layouts.md:
//
// * Only the screen's root, only when it is a Column, Row or Box, and only its
//   direct children. `respect_fold: false` on the root turns it off. Only an
//   active division counts: mob_active_division (mob's fold_mapping.zig) has
//   none while the device is flat.
// * Nothing moves unless some child would straddle the band. A Spacer may (it
//   paints nothing), and so may a Scroll, a list or an `<Arrangement>`, which
//   places its own views around the fold.
// * A band across the stack's main axis (a Column under a horizontal fold, a
//   Row under a vertical one) splits the stack at the first child that would
//   straddle it: the children before it are laid out as a stack in the region
//   before the band, that child and every later one as a stack in the region
//   after it, starting at the band's far edge. Weighted children (`weight`, a
//   Spacer) fill the region they end up in. Order never changes. When the
//   children from the straddling one on don't fit after the band at their own
//   sizes, nothing moves: moving them would push the last ones off the screen.
// * A band along the main axis can't be cleared by moving along it, so the
//   whole stack is laid out in the larger region beside the band (the leading
//   or top one when they are equal), as in a narrower or shorter window.
// * A Box moves each child that would straddle the band into the larger region
//   beside it, aligned there as it was in the whole Box.
// * A child with a fixed `width`/`height` bigger than the region keeps it: it
//   stays where it was (a Box child, a stack's straddling group) or straddles
//   the band in the region (a stack along it), as on iOS.
//
// Two differences from iOS, both from how Compose lays the root out: the root
// fills the screen (minus the system bars), so the room after the band is the
// root's own, not the screen slot's, and content moved there never runs into
// the bottom bar; and Compose narrows every child to what it is offered, so a
// child "keeps a fixed size" only when the node sets `width`/`height`.
//
// The band is the division's `frame`, margins included, exactly as screens see
// it in `assigns.reserved_regions`: MobFold.kt reads it from mob after every
// report (MobBridge.activeDivision). An Android fold is a line, and mob reports
// it as the band 20 dp either side of the line, the shape iPhone Duo reports.
//
// The undisplaced path is Compose's own Column/Row/Box arithmetic (foundation
// 1.6.1, RowColumnMeasurementHelper and Arrangement.spacedBy), ported so a
// root on a phone without a fold, or a flat foldable, lays out exactly as it
// did before. Pure functions (mobFoldStack, mobFoldBox) so MobFoldLayoutTest
// runs them on the JVM; the composables below only feed them.

/** Compose's Constraints.Infinity: no bound. */
internal const val MOB_UNBOUNDED = Int.MAX_VALUE

/** A rect in px: left, top, right, bottom. */
@Immutable
internal data class MobFoldRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * An active division in a container's own coordinates, px: the interval
 * `lower..upper` of y when `ofY` (a horizontal fold), else of x. An interval
 * of x is in flow coordinates: right to left it runs from the container's
 * right edge leftwards, so "after the band" is towards the left.
 */
@Immutable
internal data class MobFoldBand(val ofY: Boolean, val lower: Float, val upper: Float) {

    /** Whether `start..end` along the band's axis overlaps it. */
    fun overlaps(start: Float, end: Float): Boolean = start < upper && end > lower

    /**
     * The larger of the two regions of `0..length` beside the band, in whole
     * px clear of it, the first one when they are equal; null when neither
     * has room.
     */
    fun largerRegion(length: Int): IntArray? {
        val beforeEnd = floor(lower).toInt().coerceIn(0, length)
        val afterStart = ceil(upper).toInt().coerceIn(0, length)
        val before = beforeEnd
        val after = length - afterStart
        if (before <= 0 && after <= 0) return null
        return if (after > before) intArrayOf(afterStart, length) else intArrayOf(0, beforeEnd)
    }

    companion object {
        /**
         * The band of `division` for a container at `container`, both in the
         * screen slot's coordinates (px). A fold runs across the whole window,
         * so its short side is the one it divides. Null for a division with no
         * area.
         */
        fun of(division: MobFoldRect, container: MobFoldRect, rtl: Boolean): MobFoldBand? {
            if (division.width <= 0f || division.height <= 0f) return null
            return when {
                division.width > division.height ->
                    MobFoldBand(true, division.top - container.top, division.bottom - container.top)
                rtl -> MobFoldBand(false, container.right - division.right, container.right - division.left)
                else -> MobFoldBand(false, division.left - container.left, division.right - container.left)
            }
        }
    }
}

/** A child of a fold root, as the layout needs it. Fixed sizes in px. */
internal class MobFoldChild(
    val weight: Float = 0f,
    val exempt: Boolean = false,
    val fixedWidth: Int? = null,
    val fixedHeight: Int? = null,
)

/** A measured child's size, px. */
internal data class MobSize(val width: Int, val height: Int)

/**
 * Measures child `index` under the given constraints (px, MOB_UNBOUNDED for
 * none). May be called again for the same child: the last call is the size
 * the child is placed at.
 */
internal fun interface MobMeasureChild {
    fun measure(index: Int, minWidth: Int, maxWidth: Int, minHeight: Int, maxHeight: Int): MobSize
}

/** Where a fold root puts its children: its own size and each child's top-left, px. */
internal class MobFoldPlacement(val width: Int, val height: Int, val x: IntArray, val y: IntArray)

// ── Stacks ───────────────────────────────────────────────────────────────────

/**
 * A root Column (`vertical`) or Row: `spacing` between children (Compose's
 * Arrangement.spacedBy), `crossBias` the cross-axis alignment's bias (-1
 * start/top, 0 centre, 1 end/bottom; a Column's is Start), laid out under the
 * given constraints and kept off `band` (null: no active division, or
 * `respect_fold: false`).
 */
internal fun mobFoldStack(
    vertical: Boolean,
    children: List<MobFoldChild>,
    minWidth: Int,
    maxWidth: Int,
    minHeight: Int,
    maxHeight: Int,
    spacing: Int,
    crossBias: Float,
    rtl: Boolean,
    band: MobFoldBand?,
    measure: MobMeasureChild,
): MobFoldPlacement {
    val s = MobStackPass(vertical, children, spacing, measure)
    val n = children.size
    val mainMin = if (vertical) minHeight else minWidth
    val mainMax = if (vertical) maxHeight else maxWidth
    val crossMin = if (vertical) minWidth else minHeight
    val crossMax = if (vertical) maxWidth else maxHeight
    // Main-axis positions run right to left in a right-to-left Row; the cross
    // axis is horizontal, and mirrored, in a right-to-left Column.
    val mainRtl = rtl && !vertical
    val crossRtl = rtl && vertical

    s.run(0, n, mainMin, mainMax, crossMax)
    val mainSize = s.mainSize
    val crossSize = max(s.crossSpace, crossMin)
    val main = IntArray(n)
    s.arrange(0, n, mainSize, mainRtl, main)
    val cross = IntArray(n) { mobAlign(crossSize - s.cross[it], crossBias, crossRtl) }

    fun result(): MobFoldPlacement {
        val w = if (vertical) crossSize else mainSize
        val h = if (vertical) mainSize else crossSize
        return if (vertical) MobFoldPlacement(w, h, cross, main) else MobFoldPlacement(w, h, main, cross)
    }

    if (band == null || n == 0) return result()
    // Main-axis start of child `i` in flow coordinates.
    fun flowMain(i: Int) = if (mainRtl) mainSize - main[i] - s.main[i] else main[i]

    if (band.ofY == vertical) {
        // ── Across: split at the first child that would straddle the band.
        val split = (0 until n).firstOrNull {
            !children[it].exempt && band.overlaps(flowMain(it).toFloat(), (flowMain(it) + s.main[it]).toFloat())
        } ?: return result()
        val beforeEnd = floor(band.lower).toInt().coerceIn(0, mainSize)
        val afterStart = ceil(band.upper).toInt().coerceIn(0, mainSize)
        val afterRoom = mainSize - afterStart
        // Everything from the straddling child on has to fit after the band at
        // its own size (weighted children can shrink to nothing), or moving it
        // would push content off the screen: then nothing moves.
        var needed = spacing.toLong() * (n - split - 1)
        for (i in split until n) if (children[i].weight <= 0f) needed += s.main[i]
        if (afterRoom <= 0 || needed > afterRoom) return result()

        // Re-lay each group out as a stack in its region. Only the weighted
        // children's sizes change: the others keep the size they have.
        for (i in 0 until n) s.measured[i] = children[i].weight <= 0f
        val flow = IntArray(n)
        if (split > 0) {
            s.run(0, split, 0, beforeEnd, crossMax)
            s.arrange(0, split, s.mainSize, false, flow)
        }
        s.run(split, n, 0, afterRoom, crossMax)
        s.arrange(split, n, s.mainSize, false, flow)
        for (i in split until n) flow[i] += afterStart
        for (i in 0 until n) {
            main[i] = if (mainRtl) mainSize - flow[i] - s.main[i] else flow[i]
            cross[i] = mobAlign(crossSize - s.cross[i], crossBias, crossRtl)
        }
        return result()
    }

    // ── Along: the whole stack in the larger region beside the band.
    val straddles = (0 until n).any {
        val from = if (crossRtl) crossSize - cross[it] - s.cross[it] else cross[it]
        !children[it].exempt && band.overlaps(from.toFloat(), (from + s.cross[it]).toFloat())
    }
    if (!straddles) return result()
    val region = band.largerRegion(crossSize) ?: return result()
    val room = region[1] - region[0]
    for (i in 0 until n) s.measured[i] = false
    // A child with a fixed cross size bigger than the region keeps it.
    s.crossMaxFor = { i ->
        val fixed = if (vertical) children[i].fixedWidth else children[i].fixedHeight
        if (fixed != null && fixed > room) fixed else room
    }
    s.run(0, n, mainMin, mainMax, room)
    s.arrange(0, n, s.mainSize, mainRtl, main)
    val regionStart = if (crossRtl) crossSize - region[1] else region[0]
    for (i in 0 until n) cross[i] = regionStart + mobAlign(room - s.cross[i], crossBias, crossRtl)
    return result()
}

/**
 * Compose's measurement of a Row or Column (RowColumnMeasurementHelper,
 * foundation 1.6.1) over a range of children, keeping each child's last
 * size. A child whose `measured` flag is set keeps the size it has.
 */
private class MobStackPass(
    val vertical: Boolean,
    val children: List<MobFoldChild>,
    val spacing: Int,
    val measurer: MobMeasureChild,
) {
    val main = IntArray(children.size)
    val cross = IntArray(children.size)
    val measured = BooleanArray(children.size)
    var crossMaxFor: ((Int) -> Int)? = null
    var mainSize = 0
    var crossSpace = 0

    private fun measure(i: Int, mainMin: Int, mainMax: Int, crossMax: Int) {
        val cMax = crossMaxFor?.invoke(i) ?: crossMax
        val size = if (vertical) {
            measurer.measure(i, 0, cMax, mainMin, mainMax)
        } else {
            measurer.measure(i, mainMin, mainMax, 0, cMax)
        }
        main[i] = if (vertical) size.height else size.width
        cross[i] = if (vertical) size.width else size.height
        measured[i] = true
    }

    fun run(from: Int, to: Int, mainMin: Int, mainMax: Int, crossMax: Int) {
        var totalWeight = 0f
        var fixedSpace = 0L
        var weightCount = 0
        var spaceAfterLastNoWeight = 0
        crossSpace = 0
        for (i in from until to) {
            val weight = children[i].weight
            if (weight > 0f) {
                totalWeight += weight
                ++weightCount
            } else {
                if (!measured[i]) {
                    val remaining = if (mainMax == MOB_UNBOUNDED) {
                        MOB_UNBOUNDED
                    } else {
                        (mainMax - fixedSpace).coerceAtLeast(0).toInt()
                    }
                    measure(i, 0, remaining, crossMax)
                }
                spaceAfterLastNoWeight = min(spacing.toLong(), (mainMax - fixedSpace - main[i]).coerceAtLeast(0)).toInt()
                fixedSpace += main[i] + spaceAfterLastNoWeight
                crossSpace = max(crossSpace, cross[i])
            }
        }
        var weightedSpace = 0
        if (weightCount == 0) {
            fixedSpace -= spaceAfterLastNoWeight
        } else {
            val targetSpace = if (totalWeight > 0f && mainMax != MOB_UNBOUNDED) mainMax else mainMin
            val spacingTotal = spacing.toLong() * (weightCount - 1)
            val remainingToTarget = (targetSpace - fixedSpace - spacingTotal).coerceAtLeast(0)
            val unit = if (totalWeight > 0) remainingToTarget / totalWeight else 0f
            var remainder = remainingToTarget - (from until to).sumOf { (unit * children[it].weight).roundToInt() }
            for (i in from until to) {
                val weight = children[i].weight
                if (weight <= 0f) continue
                val remainderUnit = remainder.sign
                remainder -= remainderUnit
                val size = max(0, (unit * weight).roundToInt() + remainderUnit)
                // Modifier.weight's default fill: exactly its share.
                measure(i, size, size, crossMax)
                weightedSpace += main[i]
                crossSpace = max(crossSpace, cross[i])
            }
            // Compose's Column never has fixedSpace past mainMax. A group re-laid
            // out after a fold split can: children it keeps at their size (an
            // exempt Spacer or Scroll crossing the band's near edge) may exceed
            // the region. The weighted children then get nothing, as in an
            // overflowing iOS stack, rather than an empty range.
            weightedSpace = (weightedSpace + spacingTotal).coerceIn(0, (mainMax - fixedSpace).coerceAtLeast(0)).toInt()
        }
        mainSize = max((fixedSpace + weightedSpace).coerceAtLeast(0).toInt(), mainMin)
    }

    /** Arrangement.spacedBy(spacing) over `from until to`, in `total`. */
    fun arrange(from: Int, to: Int, total: Int, reversed: Boolean, out: IntArray) {
        if (from >= to) return
        var occupied = 0
        var lastSpace = 0
        val order = if (reversed) (to - 1 downTo from) else (from until to)
        for (i in order) {
            out[i] = min(occupied, total - main[i])
            lastSpace = min(spacing, total - out[i] - main[i])
            occupied = out[i] + main[i] + lastSpace
        }
        occupied -= lastSpace
        // spacedBy aligns the group to the start: the right edge right to left.
        if (reversed && occupied < total) for (i in from until to) out[i] += total - occupied
    }
}

/**
 * Compose's BiasAlignment along one axis: where a child goes in `free` px of
 * spare room. Right to left (`mirror`) a horizontal bias is reversed.
 */
internal fun mobAlign(free: Int, bias: Float, mirror: Boolean): Int {
    val resolved = if (mirror) -bias else bias
    return (free.toFloat() / 2f * (1 + resolved)).roundToInt()
}

// ── Box ──────────────────────────────────────────────────────────────────────

/**
 * A root Box: Compose's Box under the given constraints, every child aligned by
 * (`horizontalBias`, `verticalBias`), and each child that would straddle
 * `band` measured again in the larger region beside it and aligned there.
 */
internal fun mobFoldBox(
    children: List<MobFoldChild>,
    minWidth: Int,
    maxWidth: Int,
    minHeight: Int,
    maxHeight: Int,
    horizontalBias: Float,
    verticalBias: Float,
    rtl: Boolean,
    band: MobFoldBand?,
    measure: MobMeasureChild,
): MobFoldPlacement {
    val n = children.size
    val sizes = Array(n) { measure.measure(it, 0, maxWidth, 0, maxHeight) }
    var width = minWidth
    var height = minHeight
    for (s in sizes) {
        width = max(width, s.width)
        height = max(height, s.height)
    }
    val x = IntArray(n) { mobAlign(width - sizes[it].width, horizontalBias, rtl) }
    val y = IntArray(n) { mobAlign(height - sizes[it].height, verticalBias, false) }
    if (band == null) return MobFoldPlacement(width, height, x, y)

    for (i in 0 until n) {
        if (children[i].exempt) continue
        val size = sizes[i]
        val along = if (band.ofY) size.height else size.width
        val from = if (band.ofY) y[i] else if (rtl) width - x[i] - size.width else x[i]
        if (!band.overlaps(from.toFloat(), (from + along).toFloat())) continue
        val length = if (band.ofY) height else width
        val region = band.largerRegion(length) ?: continue
        val room = region[1] - region[0]
        // A fixed size bigger than the region can't move beside the band.
        val fixed = if (band.ofY) children[i].fixedHeight else children[i].fixedWidth
        if (fixed != null && fixed > room) continue
        val fitted = if (band.ofY) {
            measure.measure(i, 0, maxWidth, 0, room)
        } else {
            measure.measure(i, 0, room, 0, maxHeight)
        }
        if (band.ofY) {
            x[i] = mobAlign(width - fitted.width, horizontalBias, rtl)
            y[i] = region[0] + mobAlign(room - fitted.height, verticalBias, false)
        } else {
            val start = if (rtl) width - region[1] else region[0]
            x[i] = start + mobAlign(room - fitted.width, horizontalBias, rtl)
            y[i] = mobAlign(height - fitted.height, verticalBias, false)
        }
    }
    return MobFoldPlacement(width, height, x, y)
}

// ── The renderer's side ──────────────────────────────────────────────────────

/** Whether a root's child may straddle an active fold (ios/MobFoldRoot.swift's mobFoldExempt). */
internal fun mobFoldExempt(type: String): Boolean =
    type == "spacer" || type == "scroll" || type == "lazy_list" || type == "arrangement"

/** Whether a root keeps its children off the fold: unless `respect_fold: false`. */
internal fun mobRespectsFold(props: Map<String, Any?>): Boolean = props["respect_fold"] != false

/**
 * The screen slot's coordinates, set by MobNavHost on each placement of the
 * slot's content, inside the transition's graphicsLayer: a root measured
 * against it is where it rests, wherever the slide has it.
 */
internal class MobScreenSlot {
    var coordinates: LayoutCoordinates? = null
}

/** The window's active division, in the screen slot's coordinates (px). */
@Immutable
internal class MobScreenFold(val division: MobFoldRect, val slot: MobScreenSlot) {
    /**
     * Where `coordinates` sit in the slot, or null before either is placed and
     * for a layout in another window (a sheet, a popup), which the slot's band
     * says nothing about; Compose can't relate two hierarchies anyway.
     */
    fun rectOf(coordinates: LayoutCoordinates): MobFoldRect? {
        val slot = slot.coordinates ?: return null
        if (!slot.isAttached || !coordinates.isAttached) return null
        if (slot.findRootCoordinates() !== coordinates.findRootCoordinates()) return null
        val at = slot.localPositionOf(coordinates, Offset.Zero)
        return MobFoldRect(at.x, at.y, at.x + coordinates.size.width, at.y + coordinates.size.height)
    }
}

/** The active division a screen root and an `<Arrangement>` keep clear of; null when none. */
internal val LocalMobScreenFold = compositionLocalOf<MobScreenFold?> { null }

/**
 * The division `MobBridge.activeDivision` holds (window dp: x, y, width,
 * height) in the slot's coordinates: px, less the slot's window origin.
 */
internal fun mobSlotDivision(division: DoubleArray, density: Float, slotLeft: Float, slotTop: Float) = MobFoldRect(
    (division[0] * density).toFloat() - slotLeft,
    (division[1] * density).toFloat() - slotTop,
    ((division[0] + division[2]) * density).toFloat() - slotLeft,
    ((division[1] + division[3]) * density).toFloat() - slotTop,
)

/** A fold root's child: its weight, whether it may straddle, its fixed size (dp). */
private data class MobFoldChildData(
    val weight: Float,
    val exempt: Boolean,
    val fixedWidth: Float?,
    val fixedHeight: Float?,
) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = this@MobFoldChildData

    fun child(density: Density) = with(density) {
        MobFoldChild(weight, exempt, fixedWidth?.dp?.roundToPx(), fixedHeight?.dp?.roundToPx())
    }
}

/** What a fold root needs to know of `child`; `weight` as the renderer resolves it. */
internal fun Modifier.mobFoldChild(child: MobNode, weight: Float?): Modifier = then(
    MobFoldChildData(
        weight ?: 0f,
        mobFoldExempt(child.type),
        mobPositiveDp(child.props["width"]),
        mobPositiveDp(child.props["height"]),
    )
)

private fun mobPositiveDp(value: Any?): Float? = (value as? Number)?.toFloat()?.takeIf { it > 0f }

/**
 * The band of the slot's active division for a root placed at `frame`: none
 * without both, or when the root opts out.
 */
private fun mobRootBand(fold: MobScreenFold?, frame: MutableState<MobFoldRect?>, rtl: Boolean): MobFoldBand? {
    val f = fold ?: return null
    val at = frame.value ?: return null
    return MobFoldBand.of(f.division, at, rtl)
}

/**
 * Tracks where the root's content box sits in the slot (two passes, as
 * MobFoldHost does on iOS: the band follows from the first placement). Only
 * while there is an active division, so a phone without a fold does nothing.
 */
@Composable
private fun mobRootFrame(fold: MobScreenFold?): Pair<MutableState<MobFoldRect?>, Modifier> {
    // A fresh frame when the fold comes or goes, so a returning fold never
    // pairs with the rect from before it went (a rotation in between).
    val frame = remember(fold != null) { mutableStateOf<MobFoldRect?>(null) }
    val tracking = if (fold == null) Modifier else Modifier.onPlaced { frame.value = fold.rectOf(it) }
    return frame to tracking
}

/**
 * A screen root Column (`vertical`) or Row. Children carry
 * Modifier.mobFoldChild instead of Modifier.weight. MultiMeasureLayout: a
 * child that moves is measured again for the region it moves to, as iOS's
 * layout proposes it again; with no active division every child is measured
 * once, as in a Column.
 */
@Suppress("DEPRECATION")
@Composable
internal fun MobFoldStack(
    vertical: Boolean,
    spacingDp: Float,
    crossBias: Float,
    respectsFold: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val fold = if (respectsFold) LocalMobScreenFold.current else null
    val (frame, tracking) = mobRootFrame(fold)
    val policy = remember(vertical, spacingDp, crossBias, fold) {
        MeasurePolicy { measurables, constraints ->
            val rtl = layoutDirection == LayoutDirection.Rtl
            val children = measurables.map { (it.parentData as? MobFoldChildData)?.child(this) ?: MobFoldChild() }
            val placeables = arrayOfNulls<Placeable>(measurables.size)
            val placement = mobFoldStack(
                vertical, children,
                constraints.minWidth, constraints.maxWidth, constraints.minHeight, constraints.maxHeight,
                spacingDp.dp.roundToPx(), crossBias, rtl, mobRootBand(fold, frame, rtl),
            ) { i, minW, maxW, minH, maxH ->
                val p = measurables[i].measure(Constraints(minW, maxW, minH, maxH))
                placeables[i] = p
                MobSize(p.width, p.height)
            }
            layout(placement.width, placement.height) {
                placeables.forEachIndexed { i, p -> p?.place(placement.x[i], placement.y[i]) }
            }
        }
    }
    MultiMeasureLayout(modifier = modifier.then(tracking), content = content, measurePolicy = policy)
}

/** A screen root Box; see MobFoldStack. */
@Suppress("DEPRECATION")
@Composable
internal fun MobFoldBox(
    horizontalBias: Float,
    verticalBias: Float,
    respectsFold: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val fold = if (respectsFold) LocalMobScreenFold.current else null
    val (frame, tracking) = mobRootFrame(fold)
    val policy = remember(horizontalBias, verticalBias, fold) {
        MeasurePolicy { measurables, constraints ->
            val rtl = layoutDirection == LayoutDirection.Rtl
            val children = measurables.map { (it.parentData as? MobFoldChildData)?.child(this) ?: MobFoldChild() }
            val placeables = arrayOfNulls<Placeable>(measurables.size)
            val placement = mobFoldBox(
                children,
                constraints.minWidth, constraints.maxWidth, constraints.minHeight, constraints.maxHeight,
                horizontalBias, verticalBias, rtl, mobRootBand(fold, frame, rtl),
            ) { i, minW, maxW, minH, maxH ->
                val p = measurables[i].measure(Constraints(minW, maxW, minH, maxH))
                placeables[i] = p
                MobSize(p.width, p.height)
            }
            layout(placement.width, placement.height) {
                placeables.forEachIndexed { i, p -> p?.place(placement.x[i], placement.y[i]) }
            }
        }
    }
    MultiMeasureLayout(modifier = modifier.then(tracking), content = content, measurePolicy = policy)
}
