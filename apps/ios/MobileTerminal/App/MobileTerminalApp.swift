import SwiftUI

@main
struct MobileTerminalApp: App {
    @StateObject private var environment = AppEnvironment()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(environment)
                .environmentObject(environment.hostStore)
                .environmentObject(environment.sessionManager)
                .preferredColorScheme(environment.settings.colorScheme)
        }
    }
}
