// Copyright 2026 Vindhya Data Science
package skip.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/// A stack keeps its entries' states until one second after its back stack last changed, then
/// drops those of popped entries. That sync used the back stack as it was when the second began,
/// so an entry pushed in the frame before it ran lost its state and the next composition
/// discarded it as unrestorable. The pushing view had to compose again to push it a second time,
/// as a new entry; when it did not, the destination was gone. GeneFox (RNABrowser-ghim): the
/// expression screen pushed from a GEO dataset that had just loaded was rebuilt on a layout
/// switch, and sometimes dropped.
@RunWith(AndroidJUnit4::class)
class NavigationDelayedSyncComposeTests {
    @get:Rule val rule = createComposeRule()

    @Test fun anEntryPushedJustBeforeTheDelayedSyncKeepsItsPlace() {
        val count = 16
        val items = List(count) { mutableStateOf<String?>(null) }
        val navigators = arrayOfNulls<Navigator>(count)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val context = remember { ComposeContext() }
            Column {
                items.forEachIndexed { index, item ->
                    Box(Modifier.height(24.dp)) {
                        NavigationStack(root = {
                            ComposeView(content = { _ -> navigators[index] = LocalNavigator.current })
                                .navigationDestination(
                                    item = Binding(get = { item.value }, set = { item.value = it }),
                                    destination = { value: String -> Text(verbatim = "Pushed $value") })
                        }).Compose(context = context)
                    }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        // Every stack schedules its sync on its first composition. Push one stack's item per
        // frame across the end of that second, so one push lands in the frame before the sync.
        rule.mainClock.advanceTimeBy(1000L - 8L * 16L)
        for (index in 0 until count) {
            items[index].value = "$index"
            Snapshot.sendApplyNotifications()
            rule.mainClock.advanceTimeByFrame()
        }
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(3000L)
        rule.waitForIdle()
        val firstPush = Navigator.route(for_ = Navigator.destinationCount - 1, valueString = "0")
        val kept = (0 until count).map { navigators[it]?.isViewPresented(id = firstPush, asTop = true) == true }
        assertEquals("A stack discarded its first push and pushed the destination again", List(count) { true }, kept)
        for (index in 0 until count) {
            rule.onNodeWithText("Pushed $index").assertExists()
        }
    }

    /// A popped entry keeps its state through its exit animation, then loses it to the delayed
    /// sync, so keeping live entries (above) never keeps a popped one. Each write is followed by
    /// `Snapshot.sendApplyNotifications()`: on an idle test clock, `advanceTimeBy` does not apply a
    /// write made in `runOnIdle`, so without it the pop composes only in the trailing
    /// `waitForIdle()`, whose clock never reaches the sync's one-second delay.
    @Test fun aPoppedEntryLosesItsStateAfterTheDelayedSync() {
        val item = mutableStateOf<String?>(null)
        var navigator: Navigator? = null
        rule.setContent {
            val context = remember { ComposeContext() }
            NavigationStack(root = {
                ComposeView(content = { _ -> navigator = LocalNavigator.current })
                    .navigationDestination(
                        item = Binding(get = { item.value }, set = { item.value = it }),
                        destination = { value: String -> Text(verbatim = "Pushed $value") })
            }).Compose(context = context)
        }
        rule.runOnIdle { item.value = "0"; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(3000L)
        rule.waitForIdle()
        val key = SkipNavigationStackPushKey(destinationIndex = Navigator.destinationCount - 1, identifier = "0")
        val route = Navigator.route(for_ = Navigator.destinationCount - 1, valueString = "0")
        rule.runOnIdle { assertNotNull(checkNotNull(navigator).state(forPushKey = key)) }
        rule.runOnIdle { item.value = null; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(100L)
        rule.runOnIdle {
            assertFalse(checkNotNull(navigator).isViewPresented(id = route))
            assertNotNull("A popped entry lost its state during its exit animation", checkNotNull(navigator).state(forPushKey = key))
        }
        rule.mainClock.advanceTimeBy(3000L)
        rule.waitForIdle()
        rule.runOnIdle { assertNull(checkNotNull(navigator).state(forPushKey = key)) }
        rule.onNodeWithText("Pushed 0").assertDoesNotExist()
    }

    private class SameRouteValue(val routeKey: String, val version: Int) {
        override fun toString(): String = routeKey
    }

    /// Re-pushing a value destination with the same route within the 1 s delayed-sync window must
    /// install a fresh BackStackState instead of reusing the popped entry's stale targetValue and
    /// closure (RNABrowser-sqka).
    @Test fun aRepushedValueDestinationWithinSyncWindowGetsFreshState() {
        val path = mutableStateOf(listOf<SameRouteValue>())
        var navigator: Navigator? = null
        rule.setContent {
            val context = remember { ComposeContext() }
            NavigationStack(
                path = Binding(
                    get = { skip.lib.Array(path.value) },
                    set = { updated -> path.value = updated.toList().map { it as SameRouteValue } }
                ),
                root = {
                    ComposeView(content = { _ -> navigator = LocalNavigator.current })
                        .navigationDestination(for_ = SameRouteValue::class) { value: SameRouteValue ->
                            Text(verbatim = "Dest ${value.routeKey} v=${value.version}")
                        }
                }
            ).Compose(context = context)
        }
        rule.runOnIdle { path.value = listOf(SameRouteValue("same", 1)); Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(500L)
        rule.onNodeWithText("Dest same v=1").assertExists()
        val key = SkipNavigationStackPushKey(destinationIndex = 0, identifier = "same")
        var firstState: Navigator.BackStackState? = null
        rule.runOnIdle {
            firstState = checkNotNull(navigator).state(forPushKey = key)
            assertNotNull(firstState)
            assertEquals(1, (firstState?.targetValue as? SameRouteValue)?.version)
        }
        // Pop and re-push the same route within 100 ms (before the 1 s delayed sync clears it).
        rule.runOnIdle {
            path.value = emptyList()
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(100L)
        rule.runOnIdle {
            path.value = listOf(SameRouteValue("same", 2))
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(500L)
        rule.runOnIdle {
            val secondState = checkNotNull(navigator).state(forPushKey = key)
            assertNotNull(secondState)
            assertFalse("Re-push within 1 s reused popped BackStackState", secondState === firstState)
            assertEquals(2, (secondState?.targetValue as? SameRouteValue)?.version)
        }
        rule.onNodeWithText("Dest same v=2").assertExists()
        rule.mainClock.advanceTimeBy(2000L)
        rule.waitForIdle()
        rule.onNodeWithText("Dest same v=2").assertExists()
    }

    /// Ongoing stack mutations must not reset the 1 s eviction window of an earlier popped entry
    /// (RNABrowser-sqka).
    @Test fun continuousStackChangesStillEvictEarlierPoppedEntry() {
        val itemA = mutableStateOf<String?>(null)
        val itemB = mutableStateOf<String?>(null)
        var navigator: Navigator? = null
        rule.setContent {
            val context = remember { ComposeContext() }
            NavigationStack(root = {
                ComposeView(content = { _ -> navigator = LocalNavigator.current })
                    .navigationDestination(
                        item = Binding(get = { itemA.value }, set = { itemA.value = it }),
                        destination = { value: String -> Text(verbatim = "A $value") })
                    .navigationDestination(
                        item = Binding(get = { itemB.value }, set = { itemB.value = it }),
                        destination = { value: String -> Text(verbatim = "B $value") })
            }).Compose(context = context)
        }
        rule.runOnIdle { itemA.value = "1"; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(200L)
        val keyA = SkipNavigationStackPushKey(destinationIndex = Navigator.destinationCount - 1, identifier = "0")
        rule.runOnIdle { assertNotNull(checkNotNull(navigator).state(forPushKey = keyA)) }
        // Pop A at t=0, then keep pushing B every 400 ms across 1.2 s so a naive stackEffectKey
        // LaunchedEffect would keep cancelling and never evict A.
        rule.runOnIdle { itemA.value = null; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(400L)
        rule.runOnIdle { itemB.value = "b1"; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(400L)
        rule.runOnIdle { itemB.value = null; Snapshot.sendApplyNotifications() }
        rule.mainClock.advanceTimeBy(400L)
        rule.runOnIdle {
            assertNull("Earlier popped entry A was not evicted despite >1 s elapsing", checkNotNull(navigator).state(forPushKey = keyA))
        }
    }
}
