// Copyright 2026 Skip
package skip.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ForEachEmptyRangeComposeTests {
    @get:org.junit.Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /// Kotlin's IntRange.first is the start bound even for an empty range, so a Picker's tag lookup over
    /// ForEach(0..<0) must not run the content closure for index 0, which would index past the user's data.
    @Test fun tagLookupOverAnEmptyRangeNeverRunsTheContent() {
        var calls = 0
        val loop = ForEach(indexRange = { 0 until 0 }, indexedContent = { index -> calls += 1; Text(verbatim = "row $index") })
        var result: Renderable? = Text(verbatim = "unset")
        rule.setContent { result = loop.untaggedRenderable(forTag = 0, context = ComposeContext()) }
        rule.waitForIdle()
        assertEquals(0, calls)
        assertNull(result)
    }
}
