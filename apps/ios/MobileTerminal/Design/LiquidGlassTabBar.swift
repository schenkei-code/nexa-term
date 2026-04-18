import SwiftUI

/// Wraps the system TabView with iOS 26 Liquid Glass styling.
/// On earlier OS versions (shouldn't ship, but just in case) the modifier
/// is a no-op so previews keep working.
struct LiquidGlassTabBarModifier: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content
                .toolbarBackground(.visible, for: .tabBar)
                .toolbarBackgroundVisibility(.visible, for: .tabBar)
                .tabViewStyle(.sidebarAdaptable)
                .glassEffect(.regular, in: .capsule, isEnabled: true)
        } else {
            content
                .toolbarBackground(.ultraThinMaterial, for: .tabBar)
        }
    }
}

extension View {
    /// Applies the Liquid Glass tab bar treatment on iOS 26+.
    func liquidGlassTabBar() -> some View {
        modifier(LiquidGlassTabBarModifier())
    }
}

/// Reusable glass container for floating controls inside a session
/// (pane switcher, CLI switcher, command palette trigger).
struct GlassCluster<Content: View>: View {
    let content: () -> Content

    init(@ViewBuilder content: @escaping () -> Content) {
        self.content = content
    }

    var body: some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer {
                HStack(spacing: 12, content: content)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
            }
            .glassEffect(.regular, in: .capsule)
        } else {
            HStack(spacing: 12, content: content)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(.ultraThinMaterial, in: .capsule)
        }
    }
}
