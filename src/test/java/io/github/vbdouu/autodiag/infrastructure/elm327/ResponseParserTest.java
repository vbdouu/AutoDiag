package io.github.vbdouu.autodiag.infrastructure.elm327;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Unit tests for ResponseParser (no network or simulator required).
class ResponseParserTest {
    private final ResponseParser parser = new ResponseParser();

    @Test
    void shouldRemoveEchoAndPrompt() {
        String rawResponse = "010C\r41 0C 14 5F\r\r>";
        List<String> result = parser.parse(rawResponse, "010C");
        assertEquals(List.of("41 0C 14 5F"), result);
    }

    @Test
    void shouldParseResponseWithoutEcho() {
        List<String> result = parser.parse("41 0C 00 00\r>", "010C");
        assertEquals(List.of("41 0C 00 00"), result);
    }

    @Test
    void shouldParseAdapterInfo() {
        List<String> result = parser.parse("ATI\rELM327 v1.5\r\r>", "ATI");
        assertEquals(List.of("ELM327 v1.5"), result);
    }

    @Test
    void shouldPreserveMultipleResponseLines() {
        String rawResponse = "010C\r41 0C 14 5F\r41 0C 15 20\r>";
        List<String> result = parser.parse(rawResponse, "010C");
        assertEquals(List.of("41 0C 14 5F", "41 0C 15 20"), result);
    }

    @Test
    void shouldReturnEmptyListWhenNoContent() {
        List<String> result = parser.parse("010C\r\r>", "010C");
        assertEquals(List.of(), result);
    }

    // Keep error messages so the decoder can handle them instead of ignoring them.
    @Test
    void shouldPreserveNoDataMessage() {
        List<String> result = parser.parse("010C\rNO DATA\r>", "010C");
        assertEquals(List.of("NO DATA"), result);
    }
}