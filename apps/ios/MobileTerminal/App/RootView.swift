import SwiftUI

/// Top-level Liquid Glass tab shell. iOS 26 gives us `.glassEffect()` on toolbars
/// and tab bars for free; we just need the container to opt in and scope
/// our content underneath so glass blending behaves.
struct RootView: View {
    @State private var selection: AppTab = .sessions

    var body: some View {
        TabView(selection: $selection) {
            SessionsTabView()
                .tabItem {
                    Label("Sessions", systemImage: "terminal.fill")
                }
                .tag(AppTab.sessions)

            HostsTabView()
                .tabItem {
                    Label("Hosts", systemImage: "server.rack")
                }
                .tag(AppTab.hosts)

            AgentsTabView()
                .tabItem {
                    Label("Agents", systemImage: "sparkle")
                }
                .tag(AppTab.agents)

            SettingsTabView()
                .tabItem {
                    Label("Settings", systemImage: "gearshape.fill")
                }
                .tag(AppTab.settings)
        }
        .tint(.accentColor)
        .liquidGlassTabBar()
    }
}

enum AppTab: Hashable {
    case sessions, hosts, agents, settings
}

#Preview {
    RootView()
        .environmentObject(AppEnvironment())
}
