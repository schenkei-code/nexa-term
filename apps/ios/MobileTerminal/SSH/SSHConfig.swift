import Foundation

/// Persisted host book entry. Passwords are NOT stored here — only a key reference
/// into `KeyStore` (Secure Enclave / Keychain).
struct SSHHost: Identifiable, Codable, Hashable {
    var id: UUID
    var name: String
    var host: String
    var port: Int
    var username: String
    var auth: Auth
    /// Optional path on Tailscale tailnet — if present we show a Tailnet badge.
    var tailnetName: String?
    /// Claude-Code-aware hint: if true, sessions on this host launch
    /// `claude --output-format stream-json` so we can render the overlay.
    var claudeCodeAware: Bool
    /// Shell command run after connecting (typically `tmux new -As main`).
    var startupCommand: String?
    var theme: String
    var createdAt: Date
    var updatedAt: Date

    enum Auth: Codable, Hashable {
        case password(keychainReference: String)
        case publicKey(keyID: UUID)
        case agent
    }

    static func new(name: String = "New Host") -> SSHHost {
        SSHHost(
            id: UUID(),
            name: name,
            host: "",
            port: 22,
            username: "",
            auth: .agent,
            tailnetName: nil,
            claudeCodeAware: true,
            startupCommand: "tmux new -As main",
            theme: "tokyo-night",
            createdAt: .now,
            updatedAt: .now
        )
    }
}

/// Lightweight runtime status per host.
enum SSHConnectionState: Equatable {
    case idle
    case connecting
    case authenticating
    case connected
    case disconnected(reason: String?)
    case failed(String)

    var label: String {
        switch self {
        case .idle:               return "Idle"
        case .connecting:         return "Connecting"
        case .authenticating:     return "Auth"
        case .connected:          return "Connected"
        case .disconnected:       return "Disconnected"
        case .failed:             return "Failed"
        }
    }
}
