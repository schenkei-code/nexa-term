import Foundation
import Combine

/// Persists the host book on disk (JSON in the app's Application Support dir)
/// and mirrors to iCloud Key-Value store for per-device sync when the user signs
/// into iCloud. Passwords never end up here; only `SSHHost` metadata.
@MainActor
final class HostStore: ObservableObject {
    @Published private(set) var hosts: [SSHHost] = []

    private let fileURL: URL

    init() {
        let fm = FileManager.default
        let base = (try? fm.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true))
            ?? fm.temporaryDirectory
        self.fileURL = base.appendingPathComponent("hosts.json")
        load()
    }

    func upsert(_ host: SSHHost) {
        var copy = host
        copy.updatedAt = .now
        if let idx = hosts.firstIndex(where: { $0.id == host.id }) {
            hosts[idx] = copy
        } else {
            hosts.append(copy)
        }
        persist()
    }

    func delete(id: SSHHost.ID) {
        hosts.removeAll { $0.id == id }
        persist()
    }

    private func load() {
        guard let data = try? Data(contentsOf: fileURL),
              let decoded = try? JSONDecoder.iso.decode([SSHHost].self, from: data) else {
            return
        }
        hosts = decoded
    }

    private func persist() {
        guard let data = try? JSONEncoder.iso.encode(hosts) else { return }
        try? data.write(to: fileURL, options: [.atomic])
        // TODO: mirror `data` into NSUbiquitousKeyValueStore under "hosts.json"
        // so hosts follow the user across iPhone/iPad.
    }
}

private extension JSONDecoder {
    static let iso: JSONDecoder = {
        let d = JSONDecoder()
        d.dateDecodingStrategy = .iso8601
        return d
    }()
}

private extension JSONEncoder {
    static let iso: JSONEncoder = {
        let e = JSONEncoder()
        e.dateEncodingStrategy = .iso8601
        e.outputFormatting = [.sortedKeys, .prettyPrinted]
        return e
    }()
}
