// Copyright 2026 Skip
import SwiftUI
import Foundation
import XCTest

#if SKIP
@testable import SkipUI
#endif

final class MenuItemSelectionSlotTests: SkipUITestCase {
    func testProbesBuildOnEveryPlatform() {
        _ = ForEachMenuProbe()
        _ = ForEachPickerProbe()
        _ = SectionedMenuProbe()
        _ = SegmentedCapsulePickerProbe()
    }
}

/// A Menu whose first item comes from a `ForEach` (which tags it with its id) and whose second
/// is written out: both are plain actions, so their titles start at the same x.
struct ForEachMenuProbe: View {
    var body: some View {
        Menu("Row actions") {
            ForEach(["Export Project"], id: \.self) { title in
                Button(title) {}
            }
            Button("Delete Project") {}
        }
    }
}

/// A menu-style Picker still marks its selected item.
struct ForEachPickerProbe: View {
    @State private var choice = "Alpha"

    var body: some View {
        Picker("Choice", selection: $choice) {
            ForEach(["Alpha", "Beta"], id: \.self) { title in
                Text(title).tag(title)
            }
        }
        .pickerStyle(.menu)
    }
}

/// A Menu with Sections whose headers must render as non-clickable headings (RNABrowser-snyn5).
struct SectionedMenuProbe: View {
    var body: some View {
        Menu("Analyses") {
            Section("Cohort overview") {
                Button("Summary") {}
            }
            Section("Gene analyses") {
                Button("Expression") {}
            }
        }
    }
}

/// A narrow segmented Picker with a long label that must stay uniform height and single-line
/// inside its capsule (RNABrowser-kjnmj).
struct SegmentedCapsulePickerProbe: View {
    @State private var choice = "A"

    var body: some View {
        Picker("Source", selection: $choice) {
            Text("Short").tag("A")
            Text("Very Long Segment Title").tag("B")
        }
        .pickerStyle(.segmented)
        .frame(width: 220)
    }
}
