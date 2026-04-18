import SwiftUI
import SwiftTerm

struct SessionView: View {
    let tab: SessionManager.Tab
    @EnvironmentObject var sessionManager: SessionManager
    @EnvironmentObject var environment: AppEnvironment
    @StateObject private var viewModel = SessionViewModel()

    var body: some View {
        VStack(spacing: 0) {
            SwiftTermView(
                theme: .constant(environment.settings.theme),
                font: preferredFont,
                onSend: { data in viewModel.handleUserInput(data) },
                onReady: { terminal in viewModel.bind(terminal: terminal) },
                onResize: { rows, cols in viewModel.resize(rows: rows, cols: cols) }
            )
            .background(environment.settings.theme.background.ignoresSafeArea())
        }
        .overlay(alignment: .top) {
            if environment.settings.enableStreamJSONOverlay {
                StreamJSONOverlay(events: viewModel.streamEvents)
                    .padding(.horizontal, 12)
                    .padding(.top, 4)
            }
        }
        .overlay(alignment: .bottomTrailing) {
            cliSwitcher
                .padding(.trailing, 16)
                .padding(.bottom, 16)
        }
        .safeAreaInset(edge: .bottom) {
            KeyboardAccessoryView { data in
                viewModel.handleUserInput(data)
            }
        }
        .task {
            viewModel.attach(
                session: sessionManager.session(for: tab.id),
                streamJSONEnabled: environment.settings.enableStreamJSONOverlay
            )
        }
        .onDisappear { viewModel.detach() }
        .hardwareKeyboardShortcuts(
            onCommandT: { /* handled one level up by SessionsTabView */ },
            onCommandW: { sessionManager.closeTab(id: tab.id) }
        )
    }

    private var preferredFont: UIFont {
        let name: String
        switch environment.settings.fontFamily {
        case .sfMono:        name = "Menlo"
        case .jetBrainsMono: name = "JetBrainsMono-Regular"
        case .firaCode:      name = "FiraCode-Regular"
        }
        return UIFont(name: name, size: environment.settings.fontSize)
            ?? UIFont.monospacedSystemFont(ofSize: environment.settings.fontSize, weight: .regular)
    }

    @ViewBuilder
    private var cliSwitcher: some View {
        GlassCluster {
            ForEach(CLIChoice.allCases) { choice in
                Button {
                    viewModel.switchCLI(choice)
                    Haptics.impact(.soft)
                } label: {
                    Image(systemName: choice.symbol)
                        .font(.title3.weight(.semibold))
                }
                .buttonStyle(.plain)
                .tint(.primary)
            }
        }
    }
}

enum CLIChoice: String, CaseIterable, Identifiable {
    case claude, gemini, codex, aider

    var id: Self { self }

    var symbol: String {
        switch self {
        case .claude: return "sparkle"
        case .gemini: return "diamond"
        case .codex:  return "chevron.left.forwardslash.chevron.right"
        case .aider:  return "hammer"
        }
    }

    var launchCommand: String {
        switch self {
        case .claude: return "claude --output-format stream-json\n"
        case .gemini: return "gemini\n"
        case .codex:  return "codex\n"
        case .aider:  return "aider\n"
        }
    }
}

/// Minimal overlay card that shows the latest structured event from Claude
/// (todo list, tool call, usage tick). Full renderer lands in v1.
struct StreamJSONOverlay: View {
    let events: [StreamJSONEvent]

    var body: some View {
        if let latestTodo = events.reversed().first(where: {
            if case .todoUpdate = $0 { return true } else { return false }
        }) {
            if case .todoUpdate(let todos) = latestTodo, !todos.isEmpty {
                GlassCard {
                    VStack(alignment: .leading, spacing: 8) {
                        Label("Todos", systemImage: "checklist")
                            .font(.caption.weight(.semibold))
                        ForEach(todos) { todo in
                            HStack(spacing: 8) {
                                Image(systemName: symbol(for: todo.status))
                                    .foregroundStyle(color(for: todo.status))
                                Text(todo.content)
                                    .strikethrough(todo.status == .completed)
                                    .font(.caption.monospaced())
                            }
                        }
                    }
                }
                .frame(maxWidth: 420)
            }
        }
    }

    private func symbol(for status: StreamJSONEvent.TodoItem.Status) -> String {
        switch status {
        case .pending:     return "circle"
        case .in_progress: return "circle.lefthalf.filled"
        case .completed:   return "checkmark.circle.fill"
        case .cancelled:   return "xmark.circle"
        }
    }

    private func color(for status: StreamJSONEvent.TodoItem.Status) -> Color {
        switch status {
        case .pending:     return .secondary
        case .in_progress: return .yellow
        case .completed:   return .green
        case .cancelled:   return .red
        }
    }
}
