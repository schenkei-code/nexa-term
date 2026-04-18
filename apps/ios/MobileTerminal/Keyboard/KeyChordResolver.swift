import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

/// Represents a single keyboard chord (e.g. Ctrl+A).
struct KeyChord: Equatable, Hashable, Codable {
    var modifiers: EventModifiers
    var key: String

    var display: String {
        var parts: [String] = []
        if modifiers.contains(.control) { parts.append("Ctrl") }
        if modifiers.contains(.option)  { parts.append("Opt") }
        if modifiers.contains(.shift)   { parts.append("Shift") }
        if modifiers.contains(.command) { parts.append("Cmd") }
        parts.append(key.uppercased())
        return parts.joined(separator: "+")
    }
}

// EventModifiers is not Codable out of the box on iOS — we encode the raw bitfield.
extension EventModifiers: Codable {
    public init(from decoder: Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(Int.self)
        self = EventModifiers(rawValue: raw)
    }
    public func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }
}

/// Multi-key chord resolver for tmux-style prefixes. UIKit only delivers one
/// `keyDown` event per press, so we model chord completion as a small state machine:
///
///   - User presses `Ctrl+A` -> we enter `.armed` and swallow the event.
///   - Next press (within `timeout`) is interpreted as the secondary key and
///     forwarded as the bound action. If it misses the timeout or the binding
///     we fall back to passing both keys straight through.
final class KeyChordResolver {
    enum State { case idle, armed(since: Date) }

    struct Binding {
        /// Secondary key after the prefix (e.g. "c" for `tmux new window`).
        let secondary: String
        /// Bytes to send over the wire when this chord triggers.
        let payload: Data
    }

    var prefix: KeyChord
    var bindings: [Binding]
    var timeout: TimeInterval = 1.5
    private(set) var state: State = .idle

    init(prefix: KeyChord, bindings: [Binding] = []) {
        self.prefix = prefix
        self.bindings = bindings
    }

    /// Feed a keypress. Returns `.swallow` if we consumed it (still waiting on
    /// secondary), `.forward(Data)` if we resolved a chord, `.passthrough` if
    /// the key is unrelated.
    func feed(modifiers: EventModifiers, key: String) -> Outcome {
        switch state {
        case .idle:
            if modifiers == prefix.modifiers && key == prefix.key {
                state = .armed(since: .now)
                return .swallow
            }
            return .passthrough

        case .armed(let since):
            if Date().timeIntervalSince(since) > timeout {
                state = .idle
                return .passthrough
            }
            state = .idle
            if let binding = bindings.first(where: { $0.secondary == key }) {
                return .forward(binding.payload)
            }
            return .passthrough
        }
    }

    enum Outcome: Equatable {
        case swallow
        case forward(Data)
        case passthrough
    }
}
