# VDS build record: skip-ui

Vindhya Data Science's patches on top of upstream [skiptools/skip-ui](https://github.com/skiptools/skip-ui).
Each port is a branch `vds/<upstream-version>` that MERGES the upstream tag into the previous vds line, so every
earlier patch stays reviewable. Releases are prereleases `<upstream>-vds.N` (never `+vds.N`).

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
