package io.github.vbdouu.autodiag.infrastructure.elm327;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit tests for ObdDecoder RPM parsing and input validation.
class ObdDecoderTest {

    private final ObdDecoder decoder = new ObdDecoder();

    // 41 0C 14 5F -> A=20, B=95 -> ((20 * 256) + 95) / 4.0 = 1303.75 rpm
    @Test
    void shouldDecodeRpm() {
        assertEquals(1303.75,
                decoder.decodeRpm(List.of("41 0C 14 5F")));
    }

    @Test
    void shouldDecodeResponseWithoutSpaces() {
        assertEquals(1303.75,
                decoder.decodeRpm(List.of("410c145f")));
    }

    @Test
    void shouldDecodeZeroRpm() {
        assertEquals(0.0,
                decoder.decodeRpm(List.of("41 0C 00 00")));
    }

    @Test
    void shouldRejectEmptyResponse() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(List.of()));
    }

    @Test
    void shouldRejectNoData() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(List.of("NO DATA")));
    }

    @Test
    void shouldRejectIncorrectPid() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(
                        List.of("41 0D 14 5F")));
    }

    @Test
    void shouldRejectInvalidHexadecimal() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(
                        List.of("41 0C ZZ 5F")));
    }

    @Test
    void shouldRejectIncompleteResponse() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(
                        List.of("41 0C 14")));
    }

    @Test
    void shouldRejectMultipleResponses() {
        assertThrows(IllegalArgumentException.class,
                () -> decoder.decodeRpm(List.of(
                        "41 0C 14 5F",
                        "41 0C 15 20")));
    }
}