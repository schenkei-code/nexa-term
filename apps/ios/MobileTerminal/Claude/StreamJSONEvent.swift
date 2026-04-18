import Foundation

/// Shape of the JSON events that `claude --output-format stream-json` emits.
/// Keep this tolerant — when Anthropic adds a field we ignore it; when they
/// add a new top-level `type` we surface it as `.unknown(raw:)` so the UI can
/// still render something useful.
enum StreamJSONEvent: Equatable {
    case systemInit(sessionID: String, model: String)
    case assistantText(String)
    case assistantThinking(String)
    case toolUse(ToolUse)
    case toolResult(ToolResult)
    case todoUpdate([TodoItem])
    case usage(Usage)
    case result(ResultSummary)
    case unknown(type: String, raw: Data)

    struct ToolUse: Equatable {
        let id: String
        let name: String
        let input: [String: AnyJSON]
    }

    struct ToolResult: Equatable {
        let toolUseID: String
        let content: String
        let isError: Bool
    }

    struct TodoItem: Equatable, Identifiable {
        let id = UUID()
        let content: String
        let status: Status

        enum Status: String, Codable { case pending, in_progress, completed, cancelled }
    }

    struct Usage: Equatable {
        let inputTokens: Int
        let outputTokens: Int
        let cacheReadTokens: Int?
        let cacheWriteTokens: Int?
    }

    struct ResultSummary: Equatable {
        let durationMs: Int
        let numTurns: Int
        let totalCostUSD: Double?
    }
}

/// Minimal JSON value type; good enough to round-trip tool-use inputs without
/// needing a dedicated schema per tool.
indirect enum AnyJSON: Equatable {
    case string(String)
    case number(Double)
    case bool(Bool)
    case null
    case array([AnyJSON])
    case object([String: AnyJSON])
}
