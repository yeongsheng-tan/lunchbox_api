package com.example.lunchquest

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

// `<Arrangement>` on Android (mob MOB-203): two views, children[0] the primary
// and children[1] the secondary. Android has no counterpart to Apple's
// ArrangementView, so this follows the rule Apple's view was seen to follow on
// the iOS 27.3 simulator with no fold (mob's
// decisions/2026-10-01-fold-aware-layouts.md, decision 2), the same rule iOS
// uses before 27.1:
//
// - overlay: the primary over the secondary, both filling the arrangement;
// - split (and automatic, which behaves as split): the window's size class
//   picks the direction. Regular in both: side by side when the arrangement
//   is wider than it is tall, stacked otherwise (a square stacks). Regular
//   width only: side by side. Regular height only: stacked. Compact in both:
//   the primary view only. When `axes` rules out the direction picked, the
//   primary view only; it never falls back to the other direction.
//
// Each view of a split gets an equal half, its content at the half's top start
// corner. The size class is the one `assigns.size_class` reports: the
// activity's Configuration.screenWidthDp / screenHeightDp against 600dp and
// 480dp (mob's android/jni/mob_nif.zig, readSizeClass).
//
// An active fold across the arrangement (mob MOB-636) decides instead, as
// Apple's view does on a half-open iPhone Duo (the decision record's MOB-203
// addendum): split puts the primary before the fold and the secondary after
// it, overlay the secondary before and the primary after, each in the region
// on its side of the band (the division's frame, margins included; see
// MobFoldLayout.kt). A vertical fold places them side by side, a horizontal one
// stacked; `axes` ruling that direction out shows the primary only, filling
// the arrangement. "Before" follows the layout direction: right to left, the
// region right of a vertical fold. A fold that doesn't cross the arrangement,
// or none, leaves the size-class rule above.

internal enum class MobArrangementMode { SIDE_BY_SIDE, STACKED, PRIMARY_ONLY, OVERLAY }

/** mob's size-class breakpoints: regular from 600dp wide, from 480dp tall. */
internal const val MOB_REGULAR_WIDTH_DP = 600
internal const val MOB_REGULAR_HEIGHT_DP = 480

/**
 * Where the two views of an arrangement `widthDp` × `heightDp` go. `style` and
 * `axes` are the renderer's strings; null `axes` is both.
 */
internal fun mobArrangementMode(
    style: String?,
    axes: String?,
    widthDp: Float,
    heightDp: Float,
    horizontalRegular: Boolean,
    verticalRegular: Boolean,
): MobArrangementMode {
    if (style == "overlay") return MobArrangementMode.OVERLAY
    val sideBySide = when {
        horizontalRegular && verticalRegular -> widthDp > heightDp
        horizontalRegular -> true
        verticalRegular -> false
        else -> return MobArrangementMode.PRIMARY_ONLY
    }
    return if (sideBySide) {
        if (axes == null || axes == "horizontal" || axes == "both") MobArrangementMode.SIDE_BY_SIDE
        else MobArrangementMode.PRIMARY_ONLY
    } else {
        if (axes == null || axes == "vertical" || axes == "both") MobArrangementMode.STACKED
        else MobArrangementMode.PRIMARY_ONLY
    }
}

/** A pane of an arrangement at the fold, px, x in flow coordinates. */
internal data class MobPane(val x: Int, val y: Int, val width: Int, val height: Int)

/** Where an arrangement at the fold puts its views; `secondary` null for the primary only. */
internal data class MobArrangementAtFold(val primary: MobPane, val secondary: MobPane?)

/**
 * The panes of an arrangement `width` × `height` px whose own coordinates hold
 * an active `band`, or null when the band doesn't cross it (a region either
 * side has no room) and the size-class rule applies.
 */
internal fun mobArrangementAtFold(
    style: String?,
    axes: String?,
    width: Int,
    height: Int,
    band: MobFoldBand,
): MobArrangementAtFold? {
    val length = if (band.ofY) height else width
    val beforeEnd = kotlin.math.floor(band.lower).toInt()
    val afterStart = kotlin.math.ceil(band.upper).toInt()
    if (beforeEnd <= 0 || afterStart >= length) return null
    val permitted = if (band.ofY) axes != "horizontal" else axes != "vertical"
    if (!permitted) return MobArrangementAtFold(MobPane(0, 0, width, height), null)
    val before: MobPane
    val after: MobPane
    if (band.ofY) {
        before = MobPane(0, 0, width, beforeEnd)
        after = MobPane(0, afterStart, width, length - afterStart)
    } else {
        before = MobPane(0, 0, beforeEnd, height)
        after = MobPane(afterStart, 0, length - afterStart, height)
    }
    return if (style == "overlay") MobArrangementAtFold(after, before) else MobArrangementAtFold(before, after)
}

/**
 * Fills the space it is offered, as Apple's view does. The primary is always
 * the first child at the same place in the composition, so it keeps its state
 * across every change of mode; the secondary leaves the composition while
 * only the primary shows.
 */
@Composable
internal fun MobArrangement(node: MobNode, modifier: Modifier) {
    // Mob.Renderer sends exactly two children.
    val primary = node.children.getOrNull(0)
    val secondary = node.children.getOrNull(1)
    if (primary == null || secondary == null) return

    val cfg = LocalConfiguration.current
    val fold = LocalMobScreenFold.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Where the arrangement sits in the screen slot, while there is an active
    // fold: the band follows from the first placement, as for the root.
    // onGloballyPositioned, not onPlaced: an arrangement inside a root child
    // that the fold layout moves is moved by an ancestor, which onPlaced
    // doesn't report. Writing an equal rect is a no-op. A fresh frame when the
    // fold comes or goes, so a returning fold never uses a stale rect.
    var frame by remember(fold != null) { mutableStateOf<MobFoldRect?>(null) }
    val tracking = if (fold == null) Modifier else Modifier.onGloballyPositioned { frame = fold.rectOf(it) }
    BoxWithConstraints(modifier = modifier.fillMaxSize().then(tracking)) {
        val style = node.props["style"] as? String
        val axes = node.props["axes"] as? String
        val band = fold?.let { f -> frame?.let { MobFoldBand.of(f.division, it, rtl) } }
        val atFold = band?.let { mobArrangementAtFold(style, axes, constraints.maxWidth, constraints.maxHeight, it) }
        // Each view's offset (flow-relative: `offset` follows the layout
        // direction, so right to left a secondary placed after the primary
        // goes to its left, as a SwiftUI HStack puts it) and size; no
        // secondary while only the primary shows.
        val primaryPane: Array<Dp>
        val secondaryPane: Array<Dp>?
        if (atFold != null) {
            val density = LocalDensity.current
            primaryPane = with(density) { atFold.primary.let { arrayOf(it.x.toDp(), it.y.toDp(), it.width.toDp(), it.height.toDp()) } }
            secondaryPane = with(density) { atFold.secondary?.let { arrayOf(it.x.toDp(), it.y.toDp(), it.width.toDp(), it.height.toDp()) } }
        } else {
            val mode = mobArrangementMode(
                style = style,
                axes = axes,
                widthDp = maxWidth.value,
                heightDp = maxHeight.value,
                horizontalRegular = cfg.screenWidthDp >= MOB_REGULAR_WIDTH_DP,
                verticalRegular = cfg.screenHeightDp >= MOB_REGULAR_HEIGHT_DP,
            )
            val paneWidth = if (mode == MobArrangementMode.SIDE_BY_SIDE) maxWidth / 2 else maxWidth
            val paneHeight = if (mode == MobArrangementMode.STACKED) maxHeight / 2 else maxHeight
            primaryPane = arrayOf(0.dp, 0.dp, paneWidth, paneHeight)
            secondaryPane = if (mode == MobArrangementMode.PRIMARY_ONLY) {
                null
            } else {
                val x = if (mode == MobArrangementMode.SIDE_BY_SIDE) paneWidth else 0.dp
                val y = if (mode == MobArrangementMode.STACKED) paneHeight else 0.dp
                arrayOf(x, y, paneWidth, paneHeight)
            }
        }

        // zIndex puts the primary over the secondary in an overlay; a split
        // never overlaps them.
        Box(modifier = Modifier.offset(primaryPane[0], primaryPane[1]).size(primaryPane[2], primaryPane[3]).zIndex(1f)) {
            RenderNode(primary)
        }
        if (secondaryPane != null) {
            Box(modifier = Modifier.offset(secondaryPane[0], secondaryPane[1]).size(secondaryPane[2], secondaryPane[3])) {
                RenderNode(secondary)
            }
        }
    }
}
