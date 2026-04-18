package de.schenkei.mobileterminal.claude

/**
 * Kotlin-Spiegel von `packages/shared/src/stream-json.ts`. Parsing-Ergebnis
 * des stream-json-Parsers. Details bewusst minimal — Overlay zeigt nur
 * Sub-Felder.
 */
sealed class ClaudeEvent {
    data class SystemInit(
        val sessionId: String,
        val model: String?,
        val tools: List<String>,
    ) : ClaudeEvent()

    data class AssistantText(val sessionId: String, val text: String) : ClaudeEvent()

    data class AssistantThinking(val sessionId: String, val thinking: String) : ClaudeEvent()

    data class ToolUse(
        val sessionId: String,
        val toolUseId: String,
        val name: String,
        val inputJson: String,
    ) : ClaudeEvent()

    data class ToolResult(
        val sessionId: String,
        val toolUseId: String,
        val content: String,
        val isError: Boolean,
    ) : ClaudeEvent()

    data class Result(
        val sessionId: String,
        val subtype: String,
        val durationMs: Long?,
        val totalCostUsd: Double?,
    ) : ClaudeEvent()

    data class Unknown(val rawType: String, val rawJson: String) : ClaudeEvent()
}

/** Tool-Namen, fuer die wir Native-Widgets haben. Rest -> Generic-Card. */
val WIDGET_TOOLS: Set<String> = setOf(
    "TodoWrite", "Edit", "Write", "Read",
    "Bash", "Grep", "Glob", "WebFetch", "WebSearch",
)
