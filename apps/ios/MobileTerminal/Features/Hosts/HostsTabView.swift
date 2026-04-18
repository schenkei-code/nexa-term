import SwiftUI

struct HostsTabView: View {
    @EnvironmentObject var hostStore: HostStore
    @State private var editing: SSHHost?

    var body: some View {
        NavigationStack {
            List {
                ForEach(hostStore.hosts) { host in
                    Button {
                        editing = host
                    } label: {
                        HostRow(host: host)
                    }
                    .buttonStyle(.plain)
                    .swipeActions {
                        Button(role: .destructive) {
                            hostStore.delete(id: host.id)
                        } label: {
                            Label("Delete", systemImage: "trash")
                        }
                    }
                }
            }
            .navigationTitle("Hosts")
            .overlay {
                if hostStore.hosts.isEmpty {
                    ContentUnavailableView(
                        "No Hosts",
                        systemImage: "server.rack",
                        description: Text("Tap + to add your first SSH host.")
                    )
                }
            }
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        editing = SSHHost.new()
                    } label: {
                        Image(systemName: "plus")
                    }
                }
            }
            .sheet(item: $editing) { host in
                HostEditView(host: host) { updated in
                    hostStore.upsert(updated)
                    editing = nil
                }
            }
        }
    }
}

private struct HostRow: View {
    let host: SSHHost

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    Text(host.name).font(.headline)
                    if host.tailnetName != nil {
                        TerminalStatusBadge(label: "TAIL", tint: .blue)
                    }
                    if host.claudeCodeAware {
                        TerminalStatusBadge(label: "CC", tint: .purple)
                    }
                }
                Text("\(host.username)@\(host.host):\(host.port)")
                    .font(.caption.monospaced())
                    .foregroundStyle(.secondary)
            }
            Spacer()
            Image(systemName: "chevron.right")
                .foregroundStyle(.tertiary)
        }
        .padding(.vertical, 4)
    }
}
