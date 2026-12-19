# VDS build record: skip-ui

Vindhya Data Science's patches on top of upstream [skiptools/skip-ui](https://github.com/skiptools/skip-ui).
Each port is a branch `vds/<upstream-version>` that MERGES the upstream tag into the previous vds line, so every
earlier patch stays reviewable. Releases are prereleases `<upstream>-vds.N` (never `+vds.N`).

## Port to upstream 1.68.1 (from 1.67.0-vds.3, commit d7ec552)

Merge commit: "Merge upstream skip-ui 1.68.1 into VDS 1.67.0-vds.3" (upstream 1.67.1, 1.67.2 and 1.68.0 come in with it).
Upstream brings ScrollGeometry/onScrollGeometryChange, scroll edge effects, ToggleStyle/ButtonStyle protocols,
NavigationSplitView on the Material 3 list-detail scaffold, dialog saved-state holders and the predictive-back sheet fix.
`origin/vds/1.67.1` is plain upstream 1.67.1 with no VDS patches, and draft fork PR #3 (`rebase/1.67.1`) is superseded
by this branch; neither was used.

Minimum sibling versions in 1.68.1's Package.swift are unchanged from 1.67.0: skip 1.9.6, skip-model 1.7.7,
skip-foundation 1.4.9 (skip-lib and skip-unit are not direct dependencies). The skip 1.9.24-vds.3 tool builds and tests it;
skip 1.9.26 is not required.

### Conflicts and resolutions

| File | Resolution |
| --- | --- |
| `Controls/DatePicker.swift` | Our narrow-window calendar layout (`isCalendar`, horizontal scroll under 360dp) now sits inside upstream's `rememberSaveableStateHolder` provider. |
| `Controls/Toggle.swift` | Our keyboard shortcut registers before upstream's custom-`ToggleStyle` branch, so it works for both. |
| `Layout/Presentation.swift` | Took our side, then added upstream's two `contentState.SaveableStateProvider` wrappers (sheet, confirmation dialog). Keeps #615's Configuration size class and our scrim tap-dismiss. |
| `Containers/ScrollPosition.swift` | Both: our `register`/`holds` next to upstream's `geometry` and Fenwick-tree measurement on each driver. |
| `Containers/ScrollView.swift` | Our registering `register(_:_:)` plus upstream's `set_scrollEdgeEffects(nil)`. `ScrollViewReader` keeps our pending-request logic, now in a `remember`ed proxy that holds both states through `WeakReference`, which is upstream bd024e8's fix for Skip Fuse retaining the layout. |
| `Containers/List.swift`, `LazyVGrid.swift` | Chained our `listKeyboardNavigation` / section counters with upstream's `scrollEdgeEffects` modifier. |
| `Containers/Navigation.swift` | Kept our per-stack link debounce (`permitLinkNavigation`) and added upstream's `navigateInSplitView` forwarding after it. The static `NavigationLink.lastNavigationTime` stays removed. |
| `Tests/XCSnapshotTestCase.swift` | Took upstream (`nativePaint`). |

### Patches

All non-merge patches of `1.67.0..1.67.0-vds.3` are carried by the merge (no patches after the tag on `origin/vds/1.67.0`).
None dropped. Upstream PRs #490, #615, #605, #556 are still open upstream and stay carried.

### New on this line

- 80d59fa: Skip transpiler warnings from the upstream 1.68 code fixed at source. `contentSize` and `contentInsets` declare
  `MutableState` types. Toggle.swift's file-private copy of `bridgedEnvironmentSupports` is gone; the identical Button.swift
  copy is module-internal and serves both styles.
- Fork PR #4 (`fix/drag-cancel-foreach-toggle-nav-insets`, 4 commits) merged after review. None of it is in upstream 1.67.1–1.68.1.
  Its ForEach empty-range hunk is the same code as open upstream PR #651. Navigation's conflict with upstream f764c42
  (`preservesEdgesDuringScale`) was resolved by keeping both.
- 6e5dd40: narrows PR #4's drag-detector early return to a consumed secondary press. A parent `DragGesture(minimumDistance: 0)`
  also consumes the down on the Initial pass, and PR #4's unconditional return stopped nested drags from starting.
- b76cc01: `ForEachEmptyRangeComposeTests` covers PR #4's ForEach fix. The transpiled Kotlin read `indexRange().first`, which is the
  start bound of an empty `IntRange`.
- ForEach unroll narrowing (review follow-up to PR #4): an element whose result is empty (no renderables, or a single
  `EmptyView`) no longer decides to unroll. The decision moves to the next element; once a later element renders a
  single plain row, the loop is again one lazy item factory, so a List ForEach whose first row is hidden keeps lazy
  rendering and its `onDelete` / `onMove` actions. A loop whose every element is empty still unrolls to nothing.
  `ForEachHiddenFirstRowComposeTests` covers index-range and collection loops and a 500-row List; all three fail on 6e94857.
  Tested with skip 1.9.26-vds.1 (5f55d99) and skip-lib 1.4.5-vds.3, skip-foundation 1.5.0-vds.1, skip-unit 1.7.2-vds.5,
  skip-model 1.9.0-vds.1: JUnit 720 tests, 0 failed, 36 skipped; zero Skip warnings. The one XCTest failure,
  `LayoutTests.testDrawTextDefaultFont` (macOS font pixels), fails the same way on 6e94857.
- Returning-environment self-subscription and built-in style stability (`RNABrowser-asce0`):
  - `EnvironmentValues.builtinValue` and `EnvironmentValues.get(key:)` now read through `ReadBridgedEnvironmentValue`,
    matching `bridged(key:)` and `stackedBuiltinValue(key:)`. Previously `Button.shouldRenderListItem` and
    `NavigationLink.shouldRenderListItem` read `_buttonStyle` via `compositionLocal.current` inside
    `ButtonStyleModifier.shouldRenderListItem`'s `setValuesWithReturn`, subscribing `List.RenderItemContent` to its own
    freshly allocated `StackedButtonStyle` and spinning at 60 fps for any top-level `Button(...).buttonStyle(...)` or
    `NavigationLink(...).buttonStyle(...)` inside a `List`.
  - Built-in button styles (`DefaultButtonStyle`, `PlainButtonStyle`, `BorderlessButtonStyle`, `BorderedButtonStyle`,
    `BorderedProminentButtonStyle`, `M3TextButtonStyle`), built-in toggle styles (`DefaultToggleStyle`,
    `SwitchToggleStyle`), `StackedButtonStyle`, and `StackedToggleStyle` now conform to `Equatable` (built-in styles
    never delegate to a parent style and compare structurally equal, preventing parent recompositions from invalidating
    descendant buttons/toggles; custom styles keep reference equality and `parent?.source !== self` re-entry guards).
  - `Image.RenderSymbolImage` now memoizes `symbolToImageVector` with `remember(url, name, symbolInfo.size, tintColor, fitToBounds)`
    and drops the unused per-path `pathParser.toPath().getBounds()` call inside `pathBuilder`.
  - Five Compose regression tests added in `RenderingRegressionTests.kt` (4/4 negative-control failures verified on `13b7bd5b`;
    full JUnit/Robolectric suite with `skip 1.9.26-vds.1` and VDS runtime forks: 727 tests, 0 failed, 0 errors, 36 skipped;
    zero Skip warnings in modified files).

## Port to upstream 1.67.0 (from 1.66.2-vds.15, commit 40d63ca)

Merge commit: "Merge upstream skip-ui 1.67.0 into VDS 1.66.2-vds.15". Upstream 1.67.0 rewrote programmatic scrolling
(`ScrollDriver`, `ScrollPosition`, `registerScrollTarget`) and replaced the nav/preference `rememberSaveable` holders
with `rememberSaveableState`. No upstream PR from the abandoned `rebase/1.66.3` branch (fork PR #2) resolved any
of the 13 conflicted patches, so every resolution here is new; that PR only confirmed which patches conflict.

Minimum sibling versions in 1.67.0's Package.swift are unchanged from 1.66.2: skip 1.9.6, skip-model 1.7.7,
skip-foundation 1.4.9 (skip-lib is not a direct dependency). Upstream's latest resolve to skip 1.9.24,
skip-foundation 1.5.0, skip-model 1.8.1, skip-lib 1.4.5.

### Conflicts and resolutions

| File | Resolution |
| --- | --- |
| `Containers/Navigation.swift`, `PresentationRoot.swift`, `TabView.swift`, `ScrollView.swift` (reader/axis holders), `Environment/PreferenceKey.swift`, `Layout/Presentation.swift` | Took upstream `rememberSaveableState(stateSaver:)`. It covers the preference-holder half of 985f53f (restore non-null holders after process death). |
| `LazyHStack/LazyVStack/LazyHGrid/LazyVGrid/List.swift` scroll hunks | Took upstream `LazyScrollDriver` + `ScrollDriverEffects`, replacing our `ScrollToIDAction`/`ContributeScrollPosition` wiring. Kept our `sectionRowGroup` counters (now with the 3-argument `sectionHeader`), `ListKeyboardEdge`/`listKeyboardNavigation`, and `ListItemModifier.hasInsets` (a nil `listRowInsets` restores defaults) layered on upstream's content-padding wrapper. |
| `Containers/ScrollView.swift` | Upstream driver for scrolling; kept our `intrinsicGridAxes` evaluation. `ScrollViewReader` keeps a request until a live container holds the view (new `ScrollToIDAction.holds`, `ScrollViewDriver.register/holds`, `LazyScrollDriver.holds`; a disposed composition's restored action no longer claims views). |
| `View/AdditionalViewModifiers.swift` (`TagModifier`) | Upstream `registerScrollTarget` for `.id` views, with our `.id` identity key/generation. Our plain-scroll `bringIntoViewRequester` block is dropped, see below. |
| `Layout/Anchor.swift`, `System/PopoverAttachmentAnchor.swift` | Kept our type definitions; dropped the SPDX line to follow upstream's license update. |
| `Grid.swift`, `Tests/.../ForEachOptionalIDComposeTests.kt` | `sectionHeader` takes upstream's third parameter. |
| `Tests/.../ListRowInsetsComposeTests.kt` | Upstream 1.67.0 applies `listRow` minimum height to the whole row (iOS behaviour); the test's expected offsets follow it. Our explicit-insets and RTL assertions are unchanged. |

### Patches

All 47 non-merge patches of `1.66.2..1.66.2-vds.15` are carried. Status:

- Carried unchanged: 67324dd, f0314d3, 2c6deba, 88103dc, c51008b, f27ff5c, b8f54f8, db35f12, 1cb0ff8, 777cd90, 0eec76b, 01f5f43,
  d2e54dd, 675000f, ba90dfe, 8eb5ca2, f5eb953, 276b8f2, 19bcaba, 871f37e, abb7266, 4b8216b, e730cc4, 639feee, 83b91f1, 5709e47,
  5c461e1, e796e4e, 56e6631, 23b91cd, 86a8216, 483a25f, c520382, d92a31f, db7676a, 11d38f4, 02f9176, b0be604, a01d3fd, 447ac74,
  40cdf27, 40d63ca, 94bd3cf (apart from its scroll wiring below).
- Adapted: 985f53f (boolean navigation restoration: `discardUnrestorableViewEntries` and the binding-consumption change stay; its
  holder hunks became upstream `rememberSaveableState`; `BooleanNavigationRestorationTests` passes), 3dc1391 and 6119019 (scroll
  requests wait for targets, now through `ScrollToIDAction.holds` on upstream's driver; `ScrollViewReaderTests` and
  `ScrollViewReaderRegressionTests` pass), 94bd3cf (scroll hunks).
- Dropped with proof: the plain-scroll `bringIntoViewRequester` registration inside `TagModifier` (from 969192e). Upstream 7c5e2a3
  "Register ForEach elements and id views as ScrollView scroll targets" covers it, and 969192e's own test
  (`ScrollViewReaderRegressionTests` retained proxy in a plain VStack) passes against upstream's code.
  `scrollIdentityEquals` (ScrollIdentity.kt) is now only exercised by its test; it needs fork skip-lib's `swiftAnyHashableEquals`.

### Upstream PRs taken

#490 (non-public PreferenceKey/EnvironmentKey reflection), #615 (sheet size from Configuration on rotation),
#605 (title-less root navigation hints), #556 (Toggle label merged into the switch for TalkBack), each its own commit.

### Known failure not ours

`LayoutTests.testDrawTextDefaultFont` fails on macOS 27 on upstream main too (pre-existing, environment).

### Licence and warning clean-up (RNABrowser-58ug phase 2)

- Our patches follow upstream's Apache-2.0 licence: removed the `SPDX-License-Identifier: MPL-2.0` line from the 96 source and test
  files our patches added or changed. The three test files that already carry it upstream at 1.67.0 (`IsPresentedEnvironmentTests`,
  `RememberSaveableStateTests`, `DragReleaseTests.kt`) are upstream's and are untouched.
- Skip transpiler warnings fixed without behaviour change: the "extension will be moved into its extended type" warnings on
  `ScrollPosition.swift` (two) and `SafeArea.swift` came from top-level `private` functions in the same file (`alignedOffset`,
  `userPosition`, `RenderSafeAreaInset`), which make Skip treat the file as having file-private API; they are now module-internal.
  `ScrollViewDriver.targetVersion` and `viewportSize` declare `MutableState<Int>` / `MutableState<IntSize>` explicitly.
  `swift build` shows zero Skip warnings; `swift test` JVM run: 653 tests, 0 failed (macOS `LayoutTests.testDrawTextDefaultFont` as before).
