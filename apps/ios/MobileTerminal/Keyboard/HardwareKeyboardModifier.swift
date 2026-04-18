import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

/// Registers hardware-keyboard shortcuts at the SwiftUI layer.
/// These are the always-on shortcuts that work in every tab.
/// Per-session shortcuts (tmux prefix, Ctrl+D, etc.) sit on SessionView.
struct HardwareKeyboardModifier: ViewModifier {
    let onCommandT: () -> Void
    let onCommandW: () -> Void
    let onCommandShiftLeft: () -> Void
    let onCommandShiftRight: () -> Void
    let onCommandK: () -> Void

    func body(content: Content) -> some View {
        content
            .focusable()
            .keyboardShortcut("t", modifiers: .command)
            .background(
                KeyCommandHandler(
                    commands: [
                        .init(title: "New Tab",      keys: [.cmd("t")],             action: onCommandT),
                        .init(title: "Close Tab",   keys: [.cmd("w")],             action: onCommandW),
                        .init(title: "Previous Tab", keys: [.cmdShift("[")],       action: onCommandShiftLeft),
                        .init(title: "Next Tab",     keys: [.cmdShift("]")],       action: onCommandShiftRight),
                        .init(title: "Command Palette", keys: [.cmd("k")],         action: onCommandK)
                    ]
                )
            )
    }
}

extension View {
    func hardwareKeyboardShortcuts(
        onCommandT: @escaping () -> Void = {},
        onCommandW: @escaping () -> Void = {},
        onCommandShiftLeft: @escaping () -> Void = {},
        onCommandShiftRight: @escaping () -> Void = {},
        onCommandK: @escaping () -> Void = {}
    ) -> some View {
        modifier(HardwareKeyboardModifier(
            onCommandT: onCommandT,
            onCommandW: onCommandW,
            onCommandShiftLeft: onCommandShiftLeft,
            onCommandShiftRight: onCommandShiftRight,
            onCommandK: onCommandK
        ))
    }
}

// MARK: - UIKeyCommand bridge

private struct KeyCommandHandler: UIViewControllerRepresentable {
    struct CommandSpec {
        let title: String
        let keys: [KeyCombo]
        let action: () -> Void
    }
    struct KeyCombo {
        let input: String
        let modifiers: UIKeyModifierFlags

        static func cmd(_ input: String) -> KeyCombo {
            .init(input: input, modifiers: .command)
        }
        static func cmdShift(_ input: String) -> KeyCombo {
            .init(input: input, modifiers: [.command, .shift])
        }
    }

    let commands: [CommandSpec]

    func makeUIViewController(context: Context) -> KeyCommandHostingController {
        KeyCommandHostingController(commands: commands)
    }

    func updateUIViewController(_ controller: KeyCommandHostingController, context: Context) {
        controller.commands = commands
    }
}

/// UIHostingController-ish receiver that owns the UIKeyCommand table.
/// Using a plain UIViewController keeps the host view hierarchy untouched.
final class KeyCommandHostingController: UIViewController {
    fileprivate var commands: [KeyCommandHandler.CommandSpec]

    init(commands: [KeyCommandHandler.CommandSpec]) {
        self.commands = commands
        super.init(nibName: nil, bundle: nil)
    }

    required init?(coder: NSCoder) { fatalError() }

    override var canBecomeFirstResponder: Bool { true }

    override var keyCommands: [UIKeyCommand]? {
        commands.flatMap { spec in
            spec.keys.map { combo in
                let cmd = UIKeyCommand(
                    title: spec.title,
                    image: nil,
                    action: #selector(handle(_:)),
                    input: combo.input,
                    modifierFlags: combo.modifiers,
                    propertyList: spec.title
                )
                cmd.wantsPriorityOverSystemBehavior = true
                return cmd
            }
        }
    }

    @objc private func handle(_ sender: UIKeyCommand) {
        guard let title = sender.propertyList as? String,
              let spec = commands.first(where: { $0.title == title }) else { return }
        spec.action()
    }
}
