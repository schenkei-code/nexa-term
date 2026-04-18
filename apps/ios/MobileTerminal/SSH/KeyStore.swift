import Foundation
import Security

/// Stores SSH private keys in the iOS Keychain. For ED25519 we can opt in to
/// Secure Enclave when hardware-backed generation is requested.
/// This is the public surface; implementations hit SecItemAdd/Copy at call time.
final class KeyStore {
    struct KeyRecord: Identifiable, Hashable {
        let id: UUID
        let label: String
        let algorithm: Algorithm
        let publicKeyOpenSSH: String
        let secureEnclaveBacked: Bool
        let createdAt: Date
    }

    enum Algorithm: String, Codable, CaseIterable {
        case ed25519
        case ecdsaP256 = "ecdsa-p256"
        case rsa4096
    }

    enum KeyStoreError: Error {
        case notImplemented
        case keychainFailure(OSStatus)
        case notFound
    }

    /// List known key references (metadata only — the private key bytes never leave the Keychain).
    func listKeys() throws -> [KeyRecord] {
        // TODO: query SecItemCopyMatching for kSecClassKey with label prefix "mobileterminal.".
        return []
    }

    /// Generate a new ED25519 keypair. If `secureEnclave == true` we store the
    /// private reference with `kSecAttrTokenID = kSecAttrTokenIDSecureEnclave`
    /// and only ECDSA-P256 is supported.
    func generateKey(label: String, algorithm: Algorithm, secureEnclave: Bool) throws -> KeyRecord {
        throw KeyStoreError.notImplemented
    }

    func deleteKey(id: UUID) throws {
        throw KeyStoreError.notImplemented
    }

    /// Import an existing OpenSSH private key string (for migration from `~/.ssh/id_ed25519`).
    func importPrivateKey(openSSH: String, label: String) throws -> KeyRecord {
        throw KeyStoreError.notImplemented
    }

    /// Signs a challenge with the stored key; used by the SSH layer during publickey auth.
    /// Returning `nil` lets Citadel fall back to the next auth method.
    func sign(keyID: UUID, challenge: Data) async throws -> Data {
        throw KeyStoreError.notImplemented
    }
}
