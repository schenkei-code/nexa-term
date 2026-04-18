import XCTest
import SwiftUI
@testable import MobileTerminal

final class KeyChordResolverTests: XCTestCase {

    func testPrefixAloneIsSwallowed() {
        let resolver = KeyChordResolver(
            prefix: KeyChord(modifiers: .control, key: "a")
        )
        let outcome = resolver.feed(modifiers: .control, key: "a")
        XCTAssertEqual(outcome, .swallow)
    }

    func testSecondaryAfterPrefixForwardsPayload() {
        let resolver = KeyChordResolver(
            prefix: KeyChord(modifiers: .control, key: "a"),
            bindings: [
                .init(secondary: "c", payload: Data([0x01, 0x63])) // Ctrl+A then c
            ]
        )
        _ = resolver.feed(modifiers: .control, key: "a")
        let outcome = resolver.feed(modifiers: [], key: "c")

        if case .forward(let data) = outcome {
            XCTAssertEqual(data, Data([0x01, 0x63]))
        } else {
            XCTFail("expected forward, got \(outcome)")
        }
    }

    func testUnboundSecondaryPasses() {
        let resolver = KeyChordResolver(
            prefix: KeyChord(modifiers: .control, key: "a")
        )
        _ = resolver.feed(modifiers: .control, key: "a")
        let outcome = resolver.feed(modifiers: [], key: "x")
        XCTAssertEqual(outcome, .passthrough)
    }

    func testUnrelatedKeyAlwaysPasses() {
        let resolver = KeyChordResolver(
            prefix: KeyChord(modifiers: .control, key: "a")
        )
        let outcome = resolver.feed(modifiers: [], key: "q")
        XCTAssertEqual(outcome, .passthrough)
    }
}
