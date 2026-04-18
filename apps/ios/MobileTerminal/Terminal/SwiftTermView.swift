import SwiftUI
import SwiftTerm

/// Bridges SwiftTerm's `TerminalView` (UIKit) into SwiftUI.
/// The view owns the terminal buffer; the `SessionViewModel` feeds bytes in
/// and the bound `send` closure receives user input back out.
struct SwiftTermView: UIViewRepresentable {
    @Binding var theme: TerminalTheme
    let font: UIFont
    /// Closure invoked whenever the user types / pastes. Gets raw bytes to forward over SSH.
    let onSend: (Data) -> Void
    /// Exposes the underlying terminal so the view model can write remote output.
    let onReady: (TerminalView) -> Void
    /// Resize events (rows, cols) so we can forward window-change to the remote shell.
    let onResize: (Int, Int) -> Void

    func makeUIView(context: Context) -> TerminalView {
        let terminal = TerminalView(frame: .zero)
        terminal.terminalDelegate = context.coordinator
        terminal.font = font
        applyTheme(to: terminal)
        onReady(terminal)
        return terminal
    }

    func updateUIView(_ terminal: TerminalView, context: Context) {
        terminal.font = font
        applyTheme(to: terminal)
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(onSend: onSend, onResize: onResize)
    }

    private func applyTheme(to view: TerminalView) {
        view.nativeBackgroundColor = UIColor(theme.background)
        view.nativeForegroundColor = UIColor(theme.foreground)
        view.installColors(theme.ansiUIColors)
    }

    final class Coordinator: NSObject, TerminalViewDelegate {
        let onSend: (Data) -> Void
        let onResize: (Int, Int) -> Void

        init(onSend: @escaping (Data) -> Void, onResize: @escaping (Int, Int) -> Void) {
            self.onSend = onSend
            self.onResize = onResize
        }

        func send(source: TerminalView, data: ArraySlice<UInt8>) {
            onSend(Data(data))
        }

        func sizeChanged(source: TerminalView, newCols: Int, newRows: Int) {
            onResize(newRows, newCols)
        }

        func setTerminalTitle(source: TerminalView, title: String) {}
        func hostCurrentDirectoryUpdate(source: TerminalView, directory: String?) {}
        func scrolled(source: TerminalView, position: Double) {}
        func requestOpenLink(source: TerminalView, link: String, params: [String: String]) {}
        func rangeChanged(source: TerminalView, startY: Int, endY: Int) {}
        func clipboardCopy(source: TerminalView, content: Data) {
            if let string = String(data: content, encoding: .utf8) {
                UIPasteboard.general.string = string
            }
        }
        func iTermContent(source: TerminalView, content: ArraySlice<UInt8>) {}
        func bell(source: TerminalView) {
            Haptics.impact(.soft)
        }
    }
}
