import Foundation
import SwiftUI
import SwiftTerm

/// View model that glues `SSHSession` to `SwiftTermView`.
/// Lives one-per-tab. Keeps the stream-json buffer locally so flipping the
/// tab back into focus replays the last N events.
@MainActor
final class SessionViewModel: ObservableObject {
    @Published private(set) var streamEvents: [StreamJSONEvent] = []

    private weak var session: SSHSession?
    private weak var terminal: TerminalView?
    private let parser = StreamJSONParser()
    private let chordResolver = KeyChordResolver(
        prefix: KeyChord(modifiers: .control, key: "a")
    )

    init() {
        parser.onEvent = { [weak self] event in
            self?.streamEvents.append(event)
            if self?.streamEvents.count ?? 0 > 200 {
                self?.streamEvents.removeFirst()
            }
        }
        parser.onPassthrough = { [weak self] data in
            self?.writeToTerminal(data)
        }
    }

    func bind(terminal: TerminalView) {
        self.terminal = terminal
    }

    func attach(session: SSHSession?, streamJSONEnabled: Bool) {
        guard let session else { return }
        self.session = session
        session.onOutput = { [weak self] data in
            guard let self else { return }
            if streamJSONEnabled {
                self.parser.feed(data)
            } else {
                self.writeToTerminal(data)
            }
        }
    }

    func detach() {
        session?.onOutput = nil
        session = nil
    }

    func handleUserInput(_ data: Data) {
        session?.send(data)
    }

    func resize(rows: Int, cols: Int) {
        session?.resize(rows: rows, cols: cols)
    }

    func switchCLI(_ choice: CLIChoice) {
        guard let session else { return }
        // Send Ctrl+C first to break whatever's running, then the new command.
        session.send(Data([0x03]))
        session.send(Data(choice.launchCommand.utf8))
    }

    private func writeToTerminal(_ data: Data) {
        guard let terminal else { return }
        let bytes = [UInt8](data)
        terminal.feed(byteArray: bytes)
    }
}
