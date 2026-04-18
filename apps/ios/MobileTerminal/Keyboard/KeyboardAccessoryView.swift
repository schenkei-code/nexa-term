import SwiftUI

/// On-screen row shown above the software keyboard when no hardware keyboard is
/// attached. Gives the user Ctrl / Tab / Esc / Pipe / Arrow keys, which are
/// missing from the iOS keyboard and essential for shell use.
///
/// Mount it via `.safeAreaInset(edge: .bottom) { KeyboardAccessoryView(send:) }`
/// on the `SessionView`.
struct KeyboardAccessoryView: View {
    let send: (Data) -> Void
    @State private var controlLatched: Bool = false

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                accessoryKey("esc",   bytes: Data([0x1B]))
                accessoryKey("tab",   bytes: Data([0x09]))
                toggleKey("ctrl", isOn: $controlLatched)
                accessoryKey("|",     bytes: Data("|".utf8))
                accessoryKey("/",     bytes: Data("/".utf8))
                accessoryKey("~",     bytes: Data("~".utf8))
                accessoryKey("-",     bytes: Data("-".utf8))
                Divider().frame(height: 22)
                accessoryKey("↑", bytes: Data([0x1B, 0x5B, 0x41]))
                accessoryKey("↓", bytes: Data([0x1B, 0x5B, 0x42]))
                accessoryKey("←", bytes: Data([0x1B, 0x5B, 0x44]))
                accessoryKey("→", bytes: Data([0x1B, 0x5B, 0x43]))
                Divider().frame(height: 22)
                accessoryKey("⌃C", bytes: Data([0x03]))
                accessoryKey("⌃D", bytes: Data([0x04]))
                accessoryKey("⌃L", bytes: Data([0x0C]))
                accessoryKey("⌃Z", bytes: Data([0x1A]))
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
        }
        .background(.ultraThinMaterial)
    }

    @ViewBuilder
    private func accessoryKey(_ label: String, bytes: Data) -> some View {
        Button {
            if controlLatched, let first = String(data: bytes, encoding: .utf8)?.first {
                send(controlByte(for: first))
                controlLatched = false
            } else {
                send(bytes)
            }
            Haptics.selection()
        } label: {
            Text(label)
                .font(.system(.callout, design: .monospaced))
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(.regularMaterial, in: .rect(cornerRadius: 8))
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private func toggleKey(_ label: String, isOn: Binding<Bool>) -> some View {
        Button {
            isOn.wrappedValue.toggle()
            Haptics.selection()
        } label: {
            Text(label)
                .font(.system(.callout, design: .monospaced).weight(.semibold))
                .foregroundStyle(isOn.wrappedValue ? .black : .primary)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(
                    isOn.wrappedValue ? Color.accentColor : Color.clear,
                    in: .rect(cornerRadius: 8)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .strokeBorder(Color.accentColor.opacity(isOn.wrappedValue ? 0 : 0.6))
                )
        }
        .buttonStyle(.plain)
    }

    /// Given an ASCII character, return its control-code equivalent.
    /// "a" -> 0x01, "c" -> 0x03, etc.
    private func controlByte(for character: Character) -> Data {
        guard let ascii = character.asciiValue else { return Data() }
        let lower = ascii >= 0x61 ? ascii - 0x60 : ascii - 0x40
        return Data([lower])
    }
}

#Preview {
    KeyboardAccessoryView { _ in }
        .frame(height: 48)
}
