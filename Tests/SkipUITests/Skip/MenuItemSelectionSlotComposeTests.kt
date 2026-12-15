// Copyright 2026 Skip
package skip.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class MenuItemSelectionSlotComposeTests {
    @get:org.junit.Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun waitForText(text: String) {
        rule.waitUntil(5000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * A ForEach-built menu item is not a selection: it gets no empty check-mark slot, so its
     * title starts where a written-out item's does (it was indented and truncated).
     */
    @Test fun forEachMenuItemsHaveNoSelectionSlot() {
        rule.setContent { ForEachMenuProbe().Compose(ComposeContext()) }
        rule.onNodeWithText("Row actions").performClick()
        waitForText("Export Project")
        val forEachLeft = rule.onNodeWithText("Export Project", useUnmergedTree = true).fetchSemanticsNode().positionOnScreen.x
        val writtenLeft = rule.onNodeWithText("Delete Project", useUnmergedTree = true).fetchSemanticsNode().positionOnScreen.x
        assertEquals(writtenLeft, forEachLeft, 1f)
    }

    /** A Picker's menu keeps its check mark on the selected item. */
    @Test fun pickerMenuStillMarksTheSelection() {
        rule.setContent { ForEachPickerProbe().Compose(ComposeContext()) }
        rule.onNodeWithText("Alpha").performClick()
        waitForText("Beta")
        rule.onAllNodesWithContentDescription("selected").assertCountEquals(1)
    }

    /** Section titles inside Menu render as non-clickable headings (RNABrowser-snyn5). */
    @Test fun menuSectionHeadersAreNonClickableHeadings() {
        rule.setContent { SectionedMenuProbe().Compose(ComposeContext()) }
        rule.onNodeWithText("Analyses").performClick()
        waitForText("Cohort overview")
        val headerNode = rule.onNodeWithText("Cohort overview").fetchSemanticsNode()
        assertTrue(headerNode.config.contains(SemanticsProperties.Heading))
        assertFalse(headerNode.config.contains(SemanticsActions.OnClick))
        val itemNode = rule.onNodeWithText("Summary").fetchSemanticsNode()
        assertTrue(itemNode.config.contains(SemanticsActions.OnClick))
        assertTrue(headerNode.size.height < itemNode.size.height)
    }

    /** Segmented Picker keeps all segments uniform height and single-line inside capsule (RNABrowser-kjnmj). */
    @Test fun segmentedPickerKeepsUniformHeightAndSingleLine() {
        rule.setContent { SegmentedCapsulePickerProbe().Compose(ComposeContext()) }
        waitForText("Short")
        val shortBounds = rule.onNodeWithText("Short").fetchSemanticsNode().boundsInRoot
        val longBounds = rule.onNodeWithText("Very Long Segment Title").fetchSemanticsNode().boundsInRoot
        assertEquals(shortBounds.height, longBounds.height, 1.5f)
    }
}
