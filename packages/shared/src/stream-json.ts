// Claude Code stream-json event types.
// Source: `claude --output-format stream-json` — observed events.
// Keep in sync with Anthropic docs. Unknown events should be rendered as raw text
// (graceful degradation) and logged for future schema updates.

export type ClaudeStreamEvent =
  | SystemInitEvent
  | AssistantMessageEvent
  | UserMessageEvent
  | ToolUseEvent
  | ToolResultEvent
  | ResultEvent
  | UnknownEvent;

export interface SystemInitEvent {
  type: "system";
  subtype: "init";
  session_id: string;
  tools?: string[];
  mcp_servers?: { name: string; status: string }[];
  model?: string;
}

export interface AssistantMessageEvent {
  type: "assistant";
  message: {
    id: string;
    role: "assistant";
    content: Array<
      | { type: "text"; text: string }
      | { type: "tool_use"; id: string; name: string; input: unknown }
      | { type: "thinking"; thinking: string }
    >;
    stop_reason?: string;
    usage?: {
      input_tokens: number;
      output_tokens: number;
      cache_creation_input_tokens?: number;
      cache_read_input_tokens?: number;
    };
  };
  session_id: string;
}

export interface UserMessageEvent {
  type: "user";
  message: {
    role: "user";
    content: Array<
      | { type: "text"; text: string }
      | { type: "tool_result"; tool_use_id: string; content: string; is_error?: boolean }
    >;
  };
  session_id: string;
}

export interface ToolUseEvent {
  type: "tool_use";
  name: string;
  input: unknown;
  id: string;
}

export interface ToolResultEvent {
  type: "tool_result";
  tool_use_id: string;
  content: string;
  is_error?: boolean;
}

export interface ResultEvent {
  type: "result";
  subtype: "success" | "error";
  session_id: string;
  duration_ms?: number;
  num_turns?: number;
  total_cost_usd?: number;
  usage?: {
    input_tokens: number;
    output_tokens: number;
  };
}

export interface UnknownEvent {
  type: string;
  [key: string]: unknown;
}

/**
 * Parse a single stream-json line. Returns UnknownEvent on unknown type,
 * null on malformed JSON (caller should render as raw text).
 */
export function parseStreamLine(line: string): ClaudeStreamEvent | null {
  const trimmed = line.trim();
  if (!trimmed) return null;
  try {
    const obj = JSON.parse(trimmed);
    if (obj && typeof obj === "object" && typeof obj.type === "string") {
      return obj as ClaudeStreamEvent;
    }
    return null;
  } catch {
    return null;
  }
}

/**
 * Tool names the mobile terminal knows how to render as native widgets.
 * Unknown tools fall back to a generic tool-call card.
 */
export const WIDGET_TOOLS = new Set([
  "TodoWrite",
  "Edit",
  "Write",
  "Read",
  "Bash",
  "Grep",
  "Glob",
  "WebFetch",
  "WebSearch",
]);
