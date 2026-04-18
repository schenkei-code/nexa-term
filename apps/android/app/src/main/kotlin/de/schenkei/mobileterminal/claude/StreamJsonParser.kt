package de.schenkei.mobileterminal.claude

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Zeilen-basierter Parser fuer `claude --output-format stream-json`.
 *
 * Nutzung:
 * ```
 * val parser = StreamJsonParser()
 * ssh.output().collect { bytes ->
 *     parser.feed(bytes).forEach { evt -> handleEvent(evt) }
 * }
 * ```
 *
 * Der Parser haelt einen internen Buffer fuer halbe Zeilen und emittiert
 * [ClaudeEvent] pro vollstaendiger JSON-Zeile. Nicht-JSON-Zeilen werden
 * ignoriert (Terminal-Canvas rendert sie normal). Robust gegen:
 *  - ANSI-Escape-Codes zwischen JSON (faellt auf "keine Events" zurueck)
 *  - gemischte stdout (claude in tmux) — Text zwischen Events bleibt
 *    Text
 *  - Teil-Bytes (Socket-Chunking)
 */
class StreamJsonParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val buffer = StringBuilder()

    fun feed(chunk: ByteArray): List<ClaudeEvent> {
        if (chunk.isEmpty()) return emptyList()
        buffer.append(chunk.toString(Charsets.UTF_8))
        return drain()
    }

    fun feed(line: String): List<ClaudeEvent> {
        buffer.append(line)
        return drain()
    }

    private fun drain(): List<ClaudeEvent> {
        val out = mutableListOf<ClaudeEvent>()
        while (true) {
            val idx = buffer.indexOf('\n')
            if (idx < 0) break
            val line = buffer.substring(0, idx)
            buffer.delete(0, idx + 1)
            parseLine(line)?.let(out::add)
        }
        return out
    }

    private fun parseLine(raw: String): ClaudeEvent? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return null
        if (root !is JsonObject) return null
        val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return null
        val sessionId = root["session_id"]?.jsonPrimitive?.contentOrNull ?: ""
        return when (type) {
            "system" -> parseSystem(root, sessionId, trimmed)
            "assistant" -> parseAssistant(root, sessionId)
            "user" -> parseUser(root, sessionId)
            "tool_use" -> parseToolUse(root, sessionId)
            "tool_result" -> parseToolResult(root, sessionId)
            "result" -> parseResult(root, sessionId)
            else -> ClaudeEvent.Unknown(type, trimmed)
        }
    }

    private fun parseSystem(root: JsonObject, sessionId: String, raw: String): ClaudeEvent {
        if (root["subtype"]?.jsonPrimitive?.contentOrNull != "init") {
            return ClaudeEvent.Unknown("system", raw)
        }
        val model = root["model"]?.jsonPrimitive?.contentOrNull
        val tools = (root["tools"] as? JsonArray)?.mapNotNull {
            it.jsonPrimitive.contentOrNull
        } ?: emptyList()
        return ClaudeEvent.SystemInit(sessionId, model, tools)
    }

    private fun parseAssistant(root: JsonObject, sessionId: String): ClaudeEvent? {
        val content = root["message"]?.jsonObject?.get("content") as? JsonArray ?: return null
        // Wir emittieren EIN Event pro content-Item — mehrere moeglich bei
        // einem Nachrichtenblock. Hier: erstes gewinnt fuer MVP-Einfachheit.
        // In v1 ueberarbeiten: mehrere Events zurueckgeben.
        val first = content.firstOrNull() as? JsonObject ?: return null
        return when (first["type"]?.jsonPrimitive?.contentOrNull) {
            "text" -> ClaudeEvent.AssistantText(
                sessionId,
                first["text"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "thinking" -> ClaudeEvent.AssistantThinking(
                sessionId,
                first["thinking"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "tool_use" -> ClaudeEvent.ToolUse(
                sessionId = sessionId,
                toolUseId = first["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                name = first["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                inputJson = (first["input"] as? JsonElement)?.toString().orEmpty(),
            )
            else -> null
        }
    }

    private fun parseUser(root: JsonObject, sessionId: String): ClaudeEvent? {
        val content = root["message"]?.jsonObject?.get("content") as? JsonArray ?: return null
        val first = content.firstOrNull() as? JsonObject ?: return null
        if (first["type"]?.jsonPrimitive?.contentOrNull != "tool_result") return null
        return ClaudeEvent.ToolResult(
            sessionId = sessionId,
            toolUseId = first["tool_use_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            content = first["content"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            isError = first["is_error"]?.jsonPrimitive?.contentOrNull == "true",
        )
    }

    private fun parseToolUse(root: JsonObject, sessionId: String): ClaudeEvent =
        ClaudeEvent.ToolUse(
            sessionId = sessionId,
            toolUseId = root["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            name = root["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            inputJson = (root["input"] as? JsonElement)?.toString().orEmpty(),
        )

    private fun parseToolResult(root: JsonObject, sessionId: String): ClaudeEvent =
        ClaudeEvent.ToolResult(
            sessionId = sessionId,
            toolUseId = root["tool_use_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            content = root["content"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            isError = root["is_error"]?.jsonPrimitive?.contentOrNull == "true",
        )

    private fun parseResult(root: JsonObject, sessionId: String): ClaudeEvent =
        ClaudeEvent.Result(
            sessionId = sessionId,
            subtype = root["subtype"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            durationMs = root["duration_ms"]?.jsonPrimitive?.longOrNull,
            totalCostUsd = root["total_cost_usd"]?.jsonPrimitive?.doubleOrNull,
        )
}
