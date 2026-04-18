import SwiftUI

struct SettingsTabView: View {
    @EnvironmentObject var environment: AppEnvironment

    var body: some View {
        NavigationStack {
            Form {
                Section("Appearance") {
                    Picker("Color Scheme", selection: $environment.settings.colorSchemePreference) {
                        ForEach(AppSettings.ColorSchemePreference.allCases) { option in
                            Text(option.rawValue.capitalized).tag(option)
                        }
                    }
                    Picker("Theme", selection: Binding(
                        get: { environment.settings.theme.id },
                        set: { id in
                            if let theme = TerminalTheme.all.first(where: { $0.id == id }) {
                                environment.settings.theme = theme
                            }
                        }
                    )) {
                        ForEach(TerminalTheme.all, id: \.id) { theme in
                            Text(theme.name).tag(theme.id)
                        }
                    }
                }
                Section("Font") {
                    Picker("Family", selection: $environment.settings.fontFamily) {
                        ForEach(AppSettings.TerminalFont.allCases) { font in
                            Text(font.rawValue).tag(font)
                        }
                    }
                    Stepper(
                        value: $environment.settings.fontSize,
                        in: 10...24,
                        step: 1
                    ) {
                        Text("Size: \(Int(environment.settings.fontSize)) pt")
                    }
                }
                Section("Claude") {
                    Toggle("Stream-JSON overlay", isOn: $environment.settings.enableStreamJSONOverlay)
                    Text("When enabled we auto-detect `claude --output-format stream-json` and render native widgets for todos, tool calls and usage.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Section("Input") {
                    Toggle("Haptics", isOn: $environment.settings.hapticsEnabled)
                    LabeledContent("tmux prefix", value: environment.settings.tmuxPrefix.display)
                }
                Section("About") {
                    LabeledContent("Version", value: Bundle.main.shortVersion)
                    Link("Concept doc", destination: URL(string: "https://github.com/schenkei/mobile-terminal/blob/main/docs/concept-2026-04-18.md")!)
                }
            }
            .navigationTitle("Settings")
        }
    }
}

private extension Bundle {
    var shortVersion: String {
        let short = infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
        let build = infoDictionary?["CFBundleVersion"] as? String ?? "?"
        return "\(short) (\(build))"
    }
}
