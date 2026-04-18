import SwiftUI

enum GlassRadius {
    static let card: CGFloat = 18
    static let pill: CGFloat = 999
}

struct GlassCard<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        if #available(iOS 26.0, *) {
            content()
                .padding(16)
                .glassEffect(.regular, in: .rect(cornerRadius: GlassRadius.card))
        } else {
            content()
                .padding(16)
                .background(.ultraThinMaterial, in: .rect(cornerRadius: GlassRadius.card))
        }
    }
}

struct TerminalStatusBadge: View {
    let label: String
    let tint: Color

    var body: some View {
        Text(label)
            .font(.caption2.monospaced().weight(.semibold))
            .foregroundStyle(tint)
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(tint.opacity(0.18), in: .capsule)
            .overlay(
                Capsule().strokeBorder(tint.opacity(0.4), lineWidth: 0.5)
            )
    }
}
