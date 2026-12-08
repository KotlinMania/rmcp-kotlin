// port-lint: tests transport/async_rw.rs
package io.github.kotlinmania.rmcp.transport.asyncrw

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public fun <T : DeserializeOwned, R : AsyncRead> fromAsyncRead(reader: R): Stream<T> =
    FramedRead.new(reader, JsonRpcMessageCodec.default()).mapNotNull({ result ->
        if (result is Result.Err<*, *>) {
            val e = result.errValue()
            error("Error reading from stream: {}", e)
        }
        ready(result.ok())
    })

public fun <T : Serialize, W : AsyncWrite> fromAsyncWrite(writer: W): Sink<T, Error> = FramedWrite.new(writer, JsonRpcMessageCodec.default()).sinkMapErr(Into::into)

public class AsyncRwInlineTests {
    @kotlin.test.Test
    public fun testDecode() {
        val data = "{\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[42,23],\"id\":1}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[23,42],\"id\":2}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[42,23],\"id\":3}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[23,42],\"id\":4}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[42,23],\"id\":5}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[23,42],\"id\":6}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[42,23],\"id\":7}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[23,42],\"id\":8}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[42,23],\"id\":9}\n    {\"jsonrpc\":\"2.0\",\"method\":\"subtract\",\"params\":[23,42],\"id\":10}\n\n    "
        val cursor = BufReader.new(data.encodeToByteArray().map { it.toUByte() })
        val stream = fromAsyncRead<Value>(cursor)
        for (i in 1..10) {
            val item = stream.next()!!
            check(item == json("jsonrpc", "2.0", "method", "subtract", "params", i, 2, 0, 42, 23, 23, 42, "id", i))
        }
    }

    @kotlin.test.Test
    public fun testEncode() {
        val testMessages = mutableListOf(json("jsonrpc", "2.0", "method", "subtract", "params", 42, 23, "id", 1), json("jsonrpc", "2.0", "method", "subtract", "params", 23, 42, "id", 2))
        // Create a buffer to write to
        val buffer = mutableListOf()
        val writer = fromAsyncWrite(buffer)
        // Write the test messages
        for (message in ArrayDeque(testMessages)) {
            writer.send(message.clone()).unwrap()
        }
        writer.close().unwrap()
        (writer).let { }
        // Parse the buffer back into lines and check each one
        val output = String.fromUtf8Lossy(buffer)
        val lines = output.lines()
        for (expectedMessage in testMessages) {
            val line = lines.next()!!
            val parsedMessage: Value = fromStr(line).unwrap()
            check(parsedMessage == expectedMessage)
        }
        // Make sure there are no extra lines
        check(lines.next() == null)
    }

    @kotlin.test.Test
    public fun testStandardNotificationCheck() {
        // Test that all standard notifications are recognized
        check(isStandardNotification("notifications/cancelled"))
        check(isStandardNotification("notifications/initialized"))
        check(isStandardNotification("notifications/progress"))
        check(isStandardNotification("notifications/resources/list_changed"))
        check(isStandardNotification("notifications/resources/updated"))
        check(isStandardNotification("notifications/prompts/list_changed"))
        check(isStandardNotification("notifications/tools/list_changed"))
        check(isStandardNotification("notifications/message"))
        check(isStandardNotification("notifications/roots/list_changed"))
        // Test that non-standard notifications are not recognized
        check(!isStandardNotification("notifications/stderr"))
        check(!isStandardNotification("notifications/custom"))
        check(!isStandardNotification("notifications/debug"))
        check(!isStandardNotification("some/other/method"))
    }

    @kotlin.test.Test
    public fun testCompatibilityFunction() {
        // Test the compatibility function directly
        val stderrMessage = "{\"method\":\"notifications/stderr\",\"params\":{\"content\":\"stderr message\"}}"
        val customMessage = "{\"method\":\"notifications/custom\",\"params\":{\"data\":\"custom\"}}"
        val standardMessage = "{\"method\":\"notifications/message\",\"params\":{\"level\":\"info\",\"data\":\"standard\"}}"
        val progressMessage = "{\"method\":\"notifications/progress\",\"params\":{\"progressToken\":\"token\",\"progress\":50}}"
        // Test with valid JSON - all should parse successfully
        val result1 = tryParseWithCompatibility<Value>(stderrMessage.encodeToByteArray().map { it.toUByte() }, "test")
        val result2 = tryParseWithCompatibility<Value>(customMessage.encodeToByteArray().map { it.toUByte() }, "test")
        val result3 = tryParseWithCompatibility<Value>(standardMessage.encodeToByteArray().map { it.toUByte() }, "test")
        val result4 = tryParseWithCompatibility<Value>(progressMessage.encodeToByteArray().map { it.toUByte() }, "test")
        // All should parse successfully since they're valid JSON
        check(result1.isOk())
        check(result2.isOk())
        check(result3.isOk())
        check(result4.isOk())
        // Standard notifications should return Some(value)
        check(result3.unwrap() != null)
        check(result4.unwrap() != null)
        println("Standard notifications are preserved, non-standard are handled gracefully")
    }
}
