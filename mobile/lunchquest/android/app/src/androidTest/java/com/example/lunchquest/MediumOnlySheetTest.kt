package com.example.lunchquest

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test

/**
 * mob_new-e30-5: Material 3 ModalBottomSheet can omit the PartiallyExpanded
 * anchor when sheet content measures shorter than half the viewport height.
 * A medium-only sheet (detents == ["medium"]) rejects Expanded via
 * confirmValueChange in MobSheet — without the BoxWithConstraints fix in
 * MobBridge.kt, a short-content medium-only sheet has no valid anchor to
 * land on and stays hidden forever.
 *
 * Deliberately short content (a single short Text) — the regression this
 * guards against only reproduces when content is under half the viewport.
 *
 * Built via JSONObject(...).toMobNode() — the real BEAM-to-native parsing
 * path — rather than constructing MobNode directly. detents arrives as
 * org.json.JSONArray through that path, not a Kotlin List; a hand-built
 * MobNode with a literal listOf(...) would pass even if detentsProp's
 * JSONArray branch were broken, which is exactly the gap that let the
 * detents-parsing regression (mob_new-e30-6) ship undetected.
 */
class MediumOnlySheetTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun shortContentMediumOnlySheetBecomesDisplayed() {
        val json = """
            {
                "type": "sheet",
                "props": {"detents": ["medium"], "background": 4294967295},
                "children": [
                    {"type": "text", "props": {"text": "Short content"}, "children": []}
                ]
            }
        """.trimIndent()
        val sheetNode = JSONObject(json).toMobNode()

        composeTestRule.setContent {
            RenderNode(sheetNode)
        }

        // Sheet presentation is asynchronous (LaunchedEffect -> sheetState.show()) —
        // wait for the content to actually appear rather than asserting immediately.
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Short content")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.onNodeWithText("Short content").assertIsDisplayed()
    }
}
