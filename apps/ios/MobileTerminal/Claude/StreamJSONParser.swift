import Foundation

/// Line-delimited JSON parser for `claude --output-format stream-json`.
///
/// SSH byte streams don't respect message boundaries, so we buffer bytes, split
/// on `\n`, and try to decode each line. Non-JSON lines (regular shell output
/// interleaved before/after the claude invocation) are passed through to the
/// `onPassthrough` callback so they still reach the terminal.
final class StreamJSONParser {
    var onEvent: ((StreamJSONEvent) -> Void)?
    var onPassthrough: ((Data) -> Void)?

    private var buffer = Data()
    /// Ring of recent events so the UI can re-render on tab focus.
    private(set) var recent: [StreamJSONEvent] = []
    private let maxRecent: Int

    init(maxRecent: Int = 200) {
        self.maxRecent = maxRecent
    }

    func feed(_ data: Data) {
        buffer.append(data)
        while let newline = buffer.firstIndex(of: 0x0A) {
            let line = buffer[buffer.startIndex..<newline]
            buffer.removeSubrange(buffer.startIndex...newline)
            parse(Data(line))
        }
    }

    func reset() {
        buffer.removeAll()
        recent.removeAll()
    }

    private func parse(_ line: Data) {
        guard let object = try? JSONSerialization.jsonObject(with: line) as? [String: Any],
              let type = object["type"] as? String else {
            // Not JSON — forward raw bytes + newline back to terminal output.
            onPassthrough?(line + Data([0x0A]))
            return
        }

        let event: StreamJSONEvent
        switch type {
        case "system":
            let session = object["session_id"] as? String ?? ""
            let model   = object["model"] as? String ?? ""
            event = .systemInit(sessionID: session, model: model)
        case "assistant":
            if let text = extractText(object) {
                event = .assistantText(text)
            } else if let thinking = extractThinking(object) {
                event = .assistantThinking(thinking)
            } else {
                event = .unknown(type: type, raw: line)
            }
        case "tool_use":
            if let id = object["id"] as? String,
               let name = object["name"] as? String {
                let input = (object["input"] as? [String: Any]).map(convertJSON) ?? [:]
                event = .toolUse(.init(id: id, name: name, input: input))
            } else {
                event = .unknown(type: type, raw: line)
            }
        case "tool_result":
            if let id = object["tool_use_id"] as? String {
                let content = object["content"] as? String ?? ""
                let isError = object["is_error"] as? Bool ?? false
                event = .toolResult(.init(toolUseID: id, content: content, isError: isError))
            } else {
                event = .unknown(type: type, raw: line)
            }
        case "todo_update":
            let items = (object["todos"] as? [[String: Any]]).map { list in
                list.compactMap { dict -> StreamJSONEvent.TodoItem? in
                    guard let content = dict["content"] as? String,
                          let rawStatus = dict["status"] as? String,
                          let status = StreamJSONEvent.TodoItem.Status(rawValue: rawStatus) else {
                        return nil
                    }
                    return StreamJSONEvent.TodoItem(content: content, status: status)
                }
            } ?? []
            event = .todoUpdate(items)
        case "usage":
            let input  = object["input_tokens"]  as? Int ?? 0
            let output = object["output_tokens"] as? Int ?? 0
            event = .usage(.init(
                inputTokens: input,
                outputTokens: output,
                cacheReadTokens:  object["cache_read_input_tokens"]   as? Int,
                cacheWriteTokens: object["cache_creation_input_tokens"] as? Int
            ))
        case "result":
            let duration = object["duration_ms"] as? Int ?? 0
            let turns = object["num_turns"] as? Int ?? 0
            event = .result(.init(
                durationMs: duration,
                numTurns: turns,
                totalCostUSD: object["total_cost_usd"] as? Double
            ))
        default:
            event = .unknown(type: type, raw: line)
        }

        recent.append(event)
        if recent.count > maxRecent {
            recent.removeFirst(recent.count - maxRecent)
        }
        onEvent?(event)
    }

    private func extractText(_ object: [String: Any]) -> String? {
        guard let message = object["message"] as? [String: Any],
              let content = message["content"] as? [[String: Any]] else { return nil }
        let texts = content.compactMap { item -> String? in
            guard let type = item["type"] as? String, type == "text" else { return nil }
            return item["text"] as? String
        }
        return texts.isEmpty ? nil : texts.joined()
    }

    private func extractThinking(_ object: [String: Any]) -> String? {
        guard let message = object["message"] as? [String: Any],
              let content = message["content"] as? [[String: Any]] else { return nil }
        for item in content where (item["type"] as? String) == "thinking" {
            if let text = item["thinking"] as? String { return text }
        }
        return nil
    }

    private func convertJSON(_ value: Any) -> AnyJSON {
        switch value {
        case let s as String: return .string(s)
        case let n as Double: return .number(n)
        case let n as Int:    return .number(Double(n))
        case let b as Bool:   return .bool(b)
        case is NSNull:       return .null
        case let a as [Any]:  return .array(a.map(convertJSON))
        case let d as [String: Any]:
            return .object(d.mapValues(convertJSON))
        default:
            return .null
        }
    }

    private func convertJSON(_ dict: [String: Any]) -> [String: AnyJSON] {
        dict.mapValues(convertJSON)
    }
}
