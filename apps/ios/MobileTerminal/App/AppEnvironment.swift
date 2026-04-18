import Foundation
import SwiftUI
import Combine

/// DI container. Single instance lives for the process lifetime.
/// Per concept doc: all heavy services (SSH, session manager) live here
/// so views stay cheap and the preview simulators don't spin them up.
@MainActor
final class AppEnvironment: ObservableObject {
    let hostStore: HostStore
    let sessionManager: SessionManager
    let keyStore: KeyStore

    @Published var settings: AppSettings = .default

    init() {
        let keyStore = KeyStore()
        let hostStore = HostStore()
        self.keyStore = keyStore
        self.hostStore = hostStore
        self.sessionManager = SessionManager(hostStore: hostStore, keyStore: keyStore)
    }
}

struct AppSettings: Equatable {
    var theme: TerminalTheme
    var colorSchemePreference: ColorSchemePreference
    var fontFamily: TerminalFont
    var fontSize: CGFloat
    var tmuxPrefix: KeyChord
    var enableStreamJSONOverlay: Bool
    var hapticsEnabled: Bool

    enum ColorSchemePreference: String, CaseIterable, Identifiable, Codable {
        case system, light, dark
        var id: Self { self }
    }

    enum TerminalFont: String, CaseIterable, Identifiable, Codable {
        case sfMono = "SF Mono"
        case jetBrainsMono = "JetBrains Mono"
        case firaCode = "Fira Code"
        var id: Self { self }
    }

    static let `default` = AppSettings(
        theme: .tokyoNight,
        colorSchemePreference: .system,
        fontFamily: .sfMono,
        fontSize: 14,
        tmuxPrefix: KeyChord(modifiers: .control, key: "a"),
        enableStreamJSONOverlay: true,
        hapticsEnabled: true
    )
}

extension AppSettings {
    var colorScheme: ColorScheme? {
        switch colorSchemePreference {
        case .system: return nil
        case .light:  return .light
        case .dark:   return .dark
        }
    }
}
