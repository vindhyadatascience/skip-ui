// Copyright 2026 Skip
package skip.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import skip.foundation.IndexSet

/// A ForEach element that renders nothing cannot decide whether the loop unrolls. The decision moves to the next
/// element, so a List ForEach whose first row is hidden stays lazy and keeps its onDelete / onMove actions.
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ForEachHiddenFirstRowComposeTests {
    @get:org.junit.Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private class Edits {
        var deleted: IndexSet? = null
        var moved: Int? = null
    }

    private fun editable(loop: ForEach, edits: Edits): ForEach =
        loop.onDelete { edits.deleted = it }.onMove { _, to -> edits.moved = to }

    @Test fun rangeWithAnEmptyViewFirstRowStaysLazyAndEditable() {
        val calls = mutableListOf<Int>()
        val edits = Edits()
        val loop = editable(ForEach(indexRange = { 0 until 500 }, indexedContent = { index ->
            calls.add(index)
            if (index == 0) EmptyView() else Text(verbatim = "row $index")
        }), edits)
        assertLazy(loop, calls, edits)
    }

    @Test fun objectsWithAZeroRenderableFirstRowStaysLazyAndEditable() {
        val calls = mutableListOf<Int>()
        val edits = Edits()
        val objects: skip.lib.Array<Any> = skip.lib.Array((0 until 500).toList())
        val loop = editable(ForEach(identifier = { it as Int }, objects = objects, objectContent = { obj ->
            val index = obj as Int
            calls.add(index)
            // An empty nested loop evaluates to no renderables at all
            if (index == 0) ForEach(indexRange = { 0 until 0 }, indexedContent = { Text(verbatim = "never") })
            else Text(verbatim = "row $index")
        }), edits)
        assertLazy(loop, calls, edits)
    }

    @Test fun listWithAHiddenFirstRowComposesOnlyVisibleRows() {
        val calls = mutableSetOf<Int>()
        val loop = ForEach(indexRange = { 0 until 500 }, indexedContent = { index ->
            calls.add(index)
            if (index == 0) EmptyView() else Text(verbatim = "row $index")
        }).onDelete { }
        rule.setContent { List(fixedContent = loop).Compose(ComposeContext()) }
        rule.onNodeWithText("row 1").assertIsDisplayed()
        assertTrue("rows must be composed lazily, evaluated ${calls.size}", calls.size < 100)
    }

    private fun assertLazy(loop: ForEach, calls: MutableList<Int>, edits: Edits) {
        var result: kotlin.collections.List<Renderable> = emptyList()
        rule.setContent { result = loop.Evaluate(ComposeContext(), EvaluateOptions(lazyItemLevel = 0).value) }
        rule.waitForIdle()
        assertEquals("the loop itself is the lazy item factory", 1, result.size)
        assertSame(loop, result[0])
        assertEquals("only the hidden row and the deciding row are evaluated", listOf(0, 1), calls.distinct())

        var onDelete: ((IndexSet) -> Unit)? = null
        var onMove: ((IndexSet, Int) -> Unit)? = null
        var count = 0
        val collector = LazyItemCollector()
        collector.initialize(
            startItemIndex = 0,
            item = { _, _ -> },
            indexedItems = { range, _, _, delete, move, _, _ -> count += range.count(); onDelete = delete; onMove = move },
            objectItems = { objects, _, _, delete, move, _, _ -> count += objects.count; onDelete = delete; onMove = move },
            objectBindingItems = { _, _, _, _, _, _, _, _ -> },
            sectionHeader = { _, _, _ -> 1 },
            sectionFooter = { _, _, _ -> 1 }
        )
        loop.produceLazyItems(collector, emptyList(), 0)
        assertEquals("every element, hidden ones included, is a lazy item", 500, count)
        assertNotNull(onDelete)
        assertNotNull(onMove)
        onDelete!!(IndexSet(integer = 0))
        onMove!!(IndexSet(integer = 1), 3)
        assertEquals(IndexSet(integer = 0), edits.deleted)
        assertEquals(3, edits.moved)
    }
}
