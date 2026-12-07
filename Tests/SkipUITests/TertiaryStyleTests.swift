// Copyright 2026 Skip
import SwiftUI
import XCTest

final class TertiaryStyleTests: SkipUITestCase {
    func testPublicForegroundStyleAPI() {
        _ = TertiaryStyleProbe()
    }
}

struct TertiaryStyleProbe: View {
    var body: some View {
        Text("Tertiary content")
            .foregroundStyle(.tertiary)
            .accessibilityIdentifier("tertiary-content")
    }
}
