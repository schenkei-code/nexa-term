import Foundation
import Combine

/// Owns live `SSHSession` instances keyed by tab UUID. SwiftUI tabs are light;
/// the heavy network state lives here so the view hierarchy can come and go
/// without tearing the PTY down.
@MainActor
final class SessionManager: ObservableObject {
    struct Tab: Identifiable, Equatable {
        let id: UUID
        var title: String
        let hostID: SSHHost.ID
        var state: SSHConnectionState
    }

    @Published private(set) var tabs: [Tab] = []
    @Published var activeTabID: UUID?

    private let hostStore: HostStore
    private let keyStore: KeyStore
    private var sessions: [UUID: SSHSession] = [:]

    init(hostStore: HostStore, keyStore: KeyStore) {
        self.hostStore = hostStore
        self.keyStore = keyStore
    }

    /// Opens a new tab connected to `host`. Returns the tab id; caller typically
    /// sets `activeTabID` to focus it.
    @discardableResult
    func openTab(for host: SSHHost) -> UUID {
        let tab = Tab(id: UUID(), title: host.name, hostID: host.id, state: .idle)
        tabs.append(tab)
        activeTabID = tab.id

        let session = SSHSession(host: host)
        session.onStateChange = { [weak self] state in
            Task { @MainActor in self?.updateState(tabID: tab.id, state: state) }
        }
        sessions[tab.id] = session

        Task { await session.connect(keyStore: keyStore) }
        return tab.id
    }

    func closeTab(id: UUID) {
        tabs.removeAll { $0.id == id }
        if let session = sessions.removeValue(forKey: id) {
            Task { await session.disconnect() }
        }
        if activeTabID == id {
            activeTabID = tabs.last?.id
        }
    }

    func session(for tabID: UUID) -> SSHSession? {
        sessions[tabID]
    }

    private func updateState(tabID: UUID, state: SSHConnectionState) {
        guard let idx = tabs.firstIndex(where: { $0.id == tabID }) else { return }
        tabs[idx].state = state
    }
}
