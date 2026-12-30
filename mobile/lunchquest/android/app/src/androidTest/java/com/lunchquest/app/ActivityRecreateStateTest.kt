package com.example.lunchquest

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Rule
import org.junit.Test

/**
 * MOB-620: what an Activity recreate keeps. The BEAM and MobBridge.rootState
 * outlive the Activity, so a recreated one shows the same screen and must show
 * it as the user left it: list positions, uncontrolled text, focus.
 * StateRestorationTester disposes the composition and builds it again from the
 * saved instance state. It runs no Activity lifecycle callbacks, so the list
 * tests call releaseCompositionState() themselves the way onCreate does; the
 * real recreate (fold, split, locale change) was verified on a foldable AVD.
 */
class ActivityRecreateStateTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun anUncontrolledFieldKeepsItsTextAndFocus() {
        val restorer = render { field("recreate-uncontrolled") }
        composeTestRule.onNodeWithTag("recreate-uncontrolled").performClick()
        composeTestRule.onNodeWithTag("recreate-uncontrolled").performTextInput("typed before")

        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("recreate-uncontrolled")
            .assertTextEquals("typed before", includeEditableText = true)
            .assertIsFocused()
    }

    @Test
    fun anUnfocusedFieldStaysUnfocused() {
        val restorer = render { field("recreate-unfocused") }

        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("recreate-unfocused").assertIsNotFocused()
    }

    @Test
    fun aSecureFieldIsNotSaved() {
        val restorer = render { field("recreate-secure", extra = """, "secure": true""") }
        composeTestRule.onNodeWithTag("recreate-secure").performClick()
        composeTestRule.onNodeWithTag("recreate-secure").performTextInput("hunter2")
        // Masked, so not "hunter2": anything but empty proves the typing landed.
        composeTestRule.onNodeWithTag("recreate-secure").assert(editableText("•••••••"))

        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("recreate-secure").assert(editableText(""))
    }

    /** A show/hide-password toggle flips `secure` on a live field; the text stays. */
    @Test
    fun togglingSecureKeepsTheText() {
        var secure by mutableStateOf(true)
        render { field("recreate-toggle", extra = if (secure) """, "secure": true""" else "") }
        composeTestRule.onNodeWithTag("recreate-toggle").performClick()
        composeTestRule.onNodeWithTag("recreate-toggle").performTextInput("hunter2")

        composeTestRule.runOnIdle { secure = false }

        composeTestRule.onNodeWithTag("recreate-toggle").assert(editableText("hunter2"))
    }

    /**
     * A navigation that lands while the Activity is being recreated: the new
     * screen's field sits in the same slot, and must not get the old one's text.
     */
    @Test
    fun aNavigationDuringTheRecreateStartsTheFieldEmpty() {
        var slotEpoch = 1
        val restorer = StateRestorationTester(composeTestRule)
        restorer.setContent {
            CompositionLocalProvider(MobBridge.LocalSlotEpoch provides slotEpoch) {
                Box(Modifier.size(width = 300.dp, height = 400.dp)) { RenderNode(field("recreate-nav")) }
            }
        }
        composeTestRule.onNodeWithTag("recreate-nav").performClick()
        composeTestRule.onNodeWithTag("recreate-nav").performTextInput("old screen")

        slotEpoch = 2
        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("recreate-nav").assert(editableText("")).assertIsNotFocused()
    }

    /** The BEAM's value changed while the Activity was gone: the BEAM wins over the saved text. */
    @Test
    fun aControlledFieldTakesTheBeamsValueOverItsSavedOne() {
        var value = "saved"
        val restorer = render { field("recreate-controlled", extra = """, "value": "$value"""") }

        value = "changed by the BEAM"
        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithTag("recreate-controlled")
            .assertTextEquals("changed by the BEAM", includeEditableText = true)
    }

    /**
     * A list with an :id lives in MobBridge.lazyListStates, which onCreate
     * releases. StateRestorationTester disposes and rebuilds in one call, so
     * the release runs while the first composition is still alive; on a
     * device it runs after the old Activity's composition is disposed.
     */
    @Test
    fun aListWithAnIdKeepsItsPositionAcrossTheRelease() {
        val restorer = render { list(id = "recreate-list") }
        composeTestRule.onNodeWithTag("recreate-list").performScrollToIndex(60)
        val before = composeTestRule.runOnIdle { MobBridge.scrollHandle("recreate-list").lazyState!! }

        composeTestRule.runOnIdle { MobBridge.releaseCompositionState() }
        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.runOnIdle {
            val after = MobBridge.scrollHandle("recreate-list").lazyState!!
            assertNotSame("the released LazyListState was handed back", before, after)
            assertEquals(60, after.firstVisibleItemIndex)
        }
    }

    /** No :id and no on_end_reached: no registry entry, so the saved state carries it. */
    @Test
    fun aListWithoutAnIdKeepsItsPosition() {
        val restorer = render { list(id = null) }
        composeTestRule.onNodeWithText("Row 1").assertIsDisplayed()
        // An id-less list has no test tag; it is the only scrollable here.
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(60)

        composeTestRule.runOnIdle { MobBridge.releaseCompositionState() }
        restorer.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithText("Row 61").assertIsDisplayed()
        composeTestRule.onNodeWithText("Row 1").assertDoesNotExist()
    }

    private fun render(node: () -> MobNode): StateRestorationTester {
        val restorer = StateRestorationTester(composeTestRule)
        restorer.setContent {
            Box(Modifier.size(width = 300.dp, height = 400.dp)) { RenderNode(node()) }
        }
        composeTestRule.waitForIdle()
        return restorer
    }

    private fun editableText(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun field(id: String, extra: String = ""): MobNode =
        MobJson.parseNode("""{"type": "text_field", "props": {"id": "$id"$extra}, "children": []}""")

    private fun list(id: String?): MobNode {
        val rows = (1..200).joinToString(",") { n ->
            """{"type": "text", "props": {"text": "Row $n", "padding": 8}, "children": []}"""
        }
        val idProp = id?.let { """"id": "$it"""" } ?: ""
        return MobJson.parseNode("""{"type": "lazy_list", "props": {$idProp}, "children": [$rows]}""")
    }
}
