import Foundation
import Citadel
import NIOCore

/// Pure-Swift SSH session backed by Citadel (which sits on swift-nio-ssh).
///
/// One session per `SSHHost`. The session owns a PTY channel; bytes flowing
/// out of the channel hit `onOutput`, bytes from the UI get pushed in via `send`.
/// For MVP there is no multiplexing — multi-pane arrives in v1 with tmux.
@MainActor
final class SSHSession {
    let host: SSHHost
    private(set) var state: SSHConnectionState = .idle
    var onOutput: ((Data) -> Void)?
    var onStateChange: ((SSHConnectionState) -> Void)?

    private var client: SSHClient?
    private var ptyStream: TTYSTDOutStream?

    init(host: SSHHost) {
        self.host = host
    }

    func connect(keyStore: KeyStore) async {
        setState(.connecting)
        do {
            let auth = try await resolveAuth(keyStore: keyStore)
            let client = try await SSHClient.connect(
                host: host.host,
                port: host.port,
                authenticationMethod: auth,
                hostKeyValidator: .acceptAnything(), // TODO: TOFU host key pinning
                reconnect: .never
            )
            self.client = client
            setState(.authenticating)

            let stream = try await client.requestPTY(
                name: "xterm-256color",
                cols: 80, rows: 24,
                term: "xterm-256color"
            )
            self.ptyStream = stream
            setState(.connected)

            Task { await pumpOutput(stream: stream) }

            if let startup = host.startupCommand, !startup.isEmpty {
                try await stream.write(Data((startup + "\n").utf8))
            }
        } catch {
            setState(.failed(String(describing: error)))
        }
    }

    func send(_ data: Data) {
        guard let stream = ptyStream else { return }
        Task { try? await stream.write(data) }
    }

    func resize(rows: Int, cols: Int) {
        guard let stream = ptyStream else { return }
        Task { try? await stream.resize(cols: cols, rows: rows) }
    }

    func disconnect() async {
        try? await ptyStream?.close()
        try? await client?.close()
        setState(.disconnected(reason: nil))
    }

    private func pumpOutput(stream: TTYSTDOutStream) async {
        for await chunk in stream.stream {
            let data = Data(buffer: chunk)
            await MainActor.run { onOutput?(data) }
        }
        setState(.disconnected(reason: "stream closed"))
    }

    private func resolveAuth(keyStore: KeyStore) async throws -> SSHAuthenticationMethod {
        switch host.auth {
        case .password(let ref):
            let password = try KeychainPasswords.read(reference: ref)
            return .passwordBased(username: host.username, password: password)
        case .publicKey(let keyID):
            // Citadel accepts a signer closure; we delegate to KeyStore which
            // talks to the Secure Enclave if that's where the key lives.
            return .custom(SigningAuth(username: host.username, keyID: keyID, keyStore: keyStore))
        case .agent:
            // TODO: implement ssh-agent bridging; for MVP this resolves to an error
            // forcing the user to pick password or publickey explicitly.
            throw SSHSessionError.agentUnsupported
        }
    }

    private func setState(_ newState: SSHConnectionState) {
        state = newState
        onStateChange?(newState)
    }
}

enum SSHSessionError: Error {
    case agentUnsupported
    case missingCredential
}

// MARK: - Stubs for symbols we reference but don't implement in the skeleton.

/// Placeholder for a publickey auth strategy. The real impl goes through
/// Citadel's `SSHAuthenticationMethod.custom(...)` with a signer.
private struct SigningAuth {
    let username: String
    let keyID: UUID
    let keyStore: KeyStore
}

private extension SSHAuthenticationMethod {
    static func custom(_ auth: SigningAuth) -> SSHAuthenticationMethod {
        // TODO: wire up Citadel's NIOSSHUserAuthenticationOffer.Offer.publicKey path
        // using keyStore.sign(keyID:challenge:) for the signature step.
        .none(username: auth.username)
    }
}

/// Minimal Keychain accessor for plaintext passwords (used as fallback auth).
/// Real impl should chunk-encode with kSecAttrSynchronizable to land on iCloud
/// Keychain when the user opts in.
private enum KeychainPasswords {
    static func read(reference: String) throws -> String {
        // TODO: SecItemCopyMatching with kSecClassGenericPassword, kSecAttrAccount = reference.
        throw SSHSessionError.missingCredential
    }
}
