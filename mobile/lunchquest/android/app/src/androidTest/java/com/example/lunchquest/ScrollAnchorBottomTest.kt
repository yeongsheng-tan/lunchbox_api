package com.example.lunchquest

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * MOB-481: `anchor: "bottom"` on a vertical :scroll opens at the end, keeps
 * following the end while the view is there, and leaves a user who scrolled
 * up where they are. Nodes go through MobJson.parseNode, the setRootJson path.
 */
class ScrollAnchorBottomTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun opensAtTheEnd() {
        val node = scroll("anchor-open", rows = 30)
        val state = renderNode { node }

        composeTestRule.runOnIdle {
            assertTrue("content overflows: max=${state().maxValue}", state().maxValue > 0)
            assertEquals(state().maxValue, state().value)
        }
    }

    @Test
    fun followsGrowthWhileAtTheEnd() {
        var node by mutableStateOf(scroll("anchor-follow", rows = 30))
        val state = renderNode { node }
        val openMax = composeTestRule.runOnIdle { state().maxValue }

        composeTestRule.runOnIdle { node = scroll("anchor-follow", rows = 31) }
        composeTestRule.runOnIdle { node = scroll("anchor-follow", rows = 35) }

        composeTestRule.runOnIdle {
            assertTrue("content grew", state().maxValue > openMax)
            assertEquals(state().maxValue, state().value)
        }
    }

    @Test
    fun leavesAUserWhoScrolledUpWhereTheyAre() {
        var node by mutableStateOf(scroll("anchor-away", rows = 30))
        val state = renderNode { node }

        composeTestRule.onNodeWithTag("anchor-away").performTouchInput { swipeDown() }
        val (offset, max) = composeTestRule.runOnIdle { state().value to state().maxValue }
        assertTrue("swiped away from the end: $offset of $max", max - offset > 100)

        composeTestRule.runOnIdle { node = scroll("anchor-away", rows = 31) }

        composeTestRule.runOnIdle {
            assertTrue("content grew", state().maxValue > max)
            assertEquals(offset, state().value)
        }
    }

    @Test
    fun followsAgainOnceContentShrinksToFit() {
        var node by mutableStateOf(scroll("anchor-shrink", rows = 30))
        val state = renderNode { node }

        composeTestRule.onNodeWithTag("anchor-shrink").performTouchInput { swipeDown() }
        composeTestRule.runOnIdle { node = scroll("anchor-shrink", rows = 2) }
        composeTestRule.runOnIdle { assertEquals(0, state().maxValue) }

        composeTestRule.runOnIdle { node = scroll("anchor-shrink", rows = 30) }

        composeTestRule.runOnIdle {
            assertTrue("content overflows again", state().maxValue > 0)
            assertEquals(state().maxValue, state().value)
        }
    }

    /** The column's padding keeps `lazy: true` on the eager path, so a ScrollState exists to read. */
    @Test
    fun lazyScrollIgnoresTheAnchor() {
        val node = scroll("anchor-lazy", rows = 30, lazy = true, columnProps = """{"padding": 4}""")
        val state = renderNode { node }

        composeTestRule.runOnIdle {
            assertTrue("content overflows: max=${state().maxValue}", state().maxValue > 0)
            assertEquals(0, state().value)
        }
    }

    @Test
    fun switchingTheAnchorOnMovesToTheEnd() {
        var node by mutableStateOf(scroll("anchor-switch", rows = 30, anchor = "top"))
        val state = renderNode { node }
        composeTestRule.runOnIdle { assertEquals(0, state().value) }

        composeTestRule.runOnIdle { node = scroll("anchor-switch", rows = 30) }

        composeTestRule.runOnIdle {
            assertTrue("content overflows", state().maxValue > 0)
            assertEquals(state().maxValue, state().value)
        }
    }

    /** A drag and a growth landing in the same frame: the drag wins. */
    @Test
    fun aDragInTheFrameOfAGrowthIsNotUndone() {
        val id = "anchor-coalesce"
        var node by mutableStateOf(scroll(id, rows = 30))
        var dragInThisFrame = false
        composeTestRule.setContent {
            Box(Modifier.size(width = 300.dp, height = 400.dp)) { RenderNode(node) }
            // After the growth is composed and before it is laid out, so the
            // follower sees the drag and the new extent as one sample.
            SideEffect {
                if (dragInThisFrame) {
                    dragInThisFrame = false
                    MobBridge.scrollHandle(id).scrollState!!.dispatchRawDelta(-300f)
                }
            }
        }
        val state = { MobBridge.scrollHandle(id).scrollState!! }
        val max = composeTestRule.runOnIdle { state().maxValue }

        composeTestRule.runOnIdle {
            dragInThisFrame = true
            node = scroll(id, rows = 31)
        }

        composeTestRule.runOnIdle {
            assertTrue("content grew", state().maxValue > max)
            assertEquals(max - 300, state().value)
        }
    }

    /** Restored into a shorter viewport, so the restored offset falls short of the new end. */
    @Test
    fun aPinnedViewFollowsAcrossStateRestore() {
        val (state, before) = restoreIntoShorterViewport("anchor-restore-pinned", scrollAway = false)

        composeTestRule.runOnIdle {
            assertTrue("restored max grew: ${state().maxValue} > $before", state().maxValue > before)
            assertEquals(state().maxValue, state().value)
        }
    }

    @Test
    fun aViewScrolledAwayStaysAcrossStateRestore() {
        val (state, before) = restoreIntoShorterViewport("anchor-restore-away", scrollAway = true)

        composeTestRule.runOnIdle { assertEquals(before, state().value) }
    }

    /**
     * Returns the ScrollState reader and, before the restore, the max (pinned)
     * or the offset scrolled away to.
     */
    private fun restoreIntoShorterViewport(id: String, scrollAway: Boolean): Pair<() -> ScrollState, Int> {
        val restorer = StateRestorationTester(composeTestRule)
        // A plain var, not state: the shorter viewport must appear only in the
        // restored composition, never as a live resize the follower would see.
        var height = 400
        val node = scroll(id, rows = 30)
        restorer.setContent {
            Box(Modifier.size(width = 300.dp, height = height.dp)) { RenderNode(node) }
        }
        composeTestRule.waitForIdle()
        val state = { MobBridge.scrollHandle(id).scrollState!! }
        if (scrollAway) composeTestRule.onNodeWithTag(id).performTouchInput { swipeDown() }
        val before = composeTestRule.runOnIdle { if (scrollAway) state().value else state().maxValue }

        height = 250
        restorer.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()
        return state to before
    }

    private fun renderNode(node: () -> MobNode): () -> ScrollState {
        composeTestRule.setContent {
            Box(Modifier.size(width = 300.dp, height = 400.dp)) { RenderNode(node()) }
        }
        composeTestRule.waitForIdle()
        val id = node().props["id"] as String
        return { MobBridge.scrollHandle(id).scrollState!! }
    }

    private fun scroll(
        id: String,
        rows: Int,
        anchor: String = "bottom",
        lazy: Boolean = false,
        columnProps: String = """{"fill_width": true}""",
    ): MobNode {
        val texts = (1..rows).joinToString(",") { n ->
            """{"type": "text", "props": {"id": "$id-$n", "text": "Row $n", "padding": 14}, "children": []}"""
        }
        return MobJson.parseNode(
            """
            {
                "type": "scroll",
                "props": {"id": "$id", "anchor": "$anchor", "lazy": $lazy},
                "children": [{"type": "column", "props": $columnProps, "children": [$texts]}]
            }
            """.trimIndent()
        )
    }
}
