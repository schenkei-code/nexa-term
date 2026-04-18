import XCTest
@testable import MobileTerminal

final class StreamJSONParserTests: XCTestCase {

    func testParsesSystemInit() {
        let parser = StreamJSONParser()
        var events: [StreamJSONEvent] = []
        parser.onEvent = { events.append($0) }

        let line = #"{"type":"system","session_id":"abc123","model":"claude-opus-4-7"}"# + "\n"
        parser.feed(Data(line.utf8))

        XCTAssertEqual(events.count, 1)
        if case .systemInit(let id, let model) = events[0] {
            XCTAssertEqual(id, "abc123")
            XCTAssertEqual(model, "claude-opus-4-7")
        } else {
            XCTFail("expected systemInit, got \(events[0])")
        }
    }

    func testHandlesSplitChunks() {
        let parser = StreamJSONParser()
        var events: [StreamJSONEvent] = []
        parser.onEvent = { events.append($0) }

        let line = #"{"type":"usage","input_tokens":100,"output_tokens":42}"# + "\n"
        let data = Data(line.utf8)
        let mid = data.count / 2

        parser.feed(data.prefix(mid))
        XCTAssertTrue(events.isEmpty, "partial line should not emit yet")

        parser.feed(data.suffix(from: mid))
        XCTAssertEqual(events.count, 1)
        if case .usage(let usage) = events[0] {
            XCTAssertEqual(usage.inputTokens, 100)
            XCTAssertEqual(usage.outputTokens, 42)
        } else {
            XCTFail("expected usage, got \(events[0])")
        }
    }

    func testPassthroughForNonJSON() {
        let parser = StreamJSONParser()
        var passthrough = Data()
        parser.onPassthrough = { passthrough.append($0) }

        parser.feed(Data("hello world\n".utf8))

        XCTAssertEqual(String(data: passthrough, encoding: .utf8), "hello world\n")
    }

    func testParsesTodoUpdate() {
        let parser = StreamJSONParser()
        var events: [StreamJSONEvent] = []
        parser.onEvent = { events.append($0) }

        let line = """
        {"type":"todo_update","todos":[\
        {"content":"write tests","status":"completed"},\
        {"content":"ship it","status":"in_progress"}\
        ]}
        """ + "\n"
        parser.feed(Data(line.utf8))

        XCTAssertEqual(events.count, 1)
        guard case .todoUpdate(let todos) = events[0] else {
            return XCTFail("expected todoUpdate")
        }
        XCTAssertEqual(todos.count, 2)
        XCTAssertEqual(todos[0].status, .completed)
        XCTAssertEqual(todos[1].status, .in_progress)
    }

    func testUnknownTypeSurfaced() {
        let parser = StreamJSONParser()
        var events: [StreamJSONEvent] = []
        parser.onEvent = { events.append($0) }

        let line = #"{"type":"future_event","data":"whatever"}"# + "\n"
        parser.feed(Data(line.utf8))

        XCTAssertEqual(events.count, 1)
        if case .unknown(let type, _) = events[0] {
            XCTAssertEqual(type, "future_event")
        } else {
            XCTFail("expected unknown, got \(events[0])")
        }
    }
}
