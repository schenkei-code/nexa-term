import SwiftUI

struct SessionsTabView: View {
    @EnvironmentObject var sessionManager: SessionManager
    @EnvironmentObject var hostStore: HostStore
    @State private var showingNewSessionSheet = false

    var body: some View {
        NavigationStack {
            Group {
                if sessionManager.tabs.isEmpty {
                    ContentUnavailableView(
                        "No Sessions",
                        systemImage: "terminal",
                        description: Text("Connect to a host to start a shell.")
                    )
                } else {
                    sessionSwitcher
                }
            }
            .navigationTitle("Sessions")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showingNewSessionSheet = true
                    } label: {
                        Image(systemName: "plus.circle.fill")
                    }
                }
            }
            .sheet(isPresented: $showingNewSessionSheet) {
                NewSessionSheet { host in
                    sessionManager.openTab(for: host)
                    showingNewSessionSheet = false
                }
            }
        }
    }

    @ViewBuilder
    private var sessionSwitcher: some View {
        if let activeID = sessionManager.activeTabID,
           let tab = sessionManager.tabs.first(where: { $0.id == activeID }) {
            SessionView(tab: tab)
                .id(activeID)
                .safeAreaInset(edge: .top) {
                    sessionTabStrip
                }
        } else {
            EmptyView()
        }
    }

    private var sessionTabStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(sessionManager.tabs) { tab in
                    Button {
                        sessionManager.activeTabID = tab.id
                        Haptics.selection()
                    } label: {
                        HStack(spacing: 8) {
                            TerminalStatusBadge(
                                label: tab.state.label,
                                tint: statusTint(tab.state)
                            )
                            Text(tab.title)
                                .font(.callout.weight(.medium))
                            Button {
                                sessionManager.closeTab(id: tab.id)
                            } label: {
                                Image(systemName: "xmark.circle.fill")
                                    .foregroundStyle(.secondary)
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .background(
                            tab.id == sessionManager.activeTabID
                                ? AnyShapeStyle(.tint.opacity(0.15))
                                : AnyShapeStyle(.ultraThinMaterial),
                            in: .capsule
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
        }
    }

    private func statusTint(_ state: SSHConnectionState) -> Color {
        switch state {
        case .connected:        return .green
        case .connecting,
             .authenticating:   return .yellow
        case .idle:             return .secondary
        case .disconnected,
             .failed:           return .red
        }
    }
}

struct NewSessionSheet: View {
    @EnvironmentObject var hostStore: HostStore
    let onSelect: (SSHHost) -> Void

    var body: some View {
        NavigationStack {
            List(hostStore.hosts) { host in
                Button {
                    onSelect(host)
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(host.name).font(.headline)
                            Text("\(host.username)@\(host.host):\(host.port)")
                                .font(.caption.monospaced())
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Image(systemName: "chevron.right")
                            .foregroundStyle(.tertiary)
                    }
                }
                .buttonStyle(.plain)
            }
            .navigationTitle("Connect")
            .overlay {
                if hostStore.hosts.isEmpty {
                    ContentUnavailableView(
                        "No Hosts Yet",
                        systemImage: "server.rack",
                        description: Text("Add a host on the Hosts tab first.")
                    )
                }
            }
        }
    }
}
