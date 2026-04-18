import SwiftUI

/// v2 feature: cross-device Claude / agent dashboard.
/// For MVP we stub the view and surface a coming-soon state so the tab
/// structure is real and the Liquid Glass bar has all four slots.
struct AgentsTabView: View {
    var body: some View {
        NavigationStack {
            ContentUnavailableView {
                Label("Agent Dashboard", systemImage: "sparkle")
            } description: {
                Text("Cross-device Claude sessions land here once QR pairing and the backend bridge are online. See docs/backend-architecture.md.")
            } actions: {
                Button {
                    // TODO: trigger QR-pair flow
                } label: {
                    Label("Pair with Claude", systemImage: "qrcode.viewfinder")
                }
                .buttonStyle(.borderedProminent)
            }
            .navigationTitle("Agents")
        }
    }
}
