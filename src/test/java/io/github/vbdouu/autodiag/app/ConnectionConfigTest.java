package io.github.vbdouu.autodiag.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit tests for ConnectionConfig argument parsing and validation.
class ConnectionConfigTest {

    @Test
    void shouldUseDefaultConfiguration() {
        ConnectionConfig config =
                ConnectionConfig.fromArgs(new String[]{});

        assertEquals("127.0.0.1", config.host());
        assertEquals(35000, config.port());
    }

    @Test
    void shouldUseCustomConfiguration() {
        ConnectionConfig config = ConnectionConfig.fromArgs(
                new String[]{"192.168.0.10", "35001"});

        assertEquals("192.168.0.10", config.host());
        assertEquals(35001, config.port());
    }

    @Test
    void shouldRejectMissingPort() {
        assertThrows(IllegalArgumentException.class,
                () -> ConnectionConfig.fromArgs(
                        new String[]{"localhost"}));
    }

    @Test
    void shouldRejectNonNumericPort() {
        assertThrows(IllegalArgumentException.class,
                () -> ConnectionConfig.fromArgs(
                        new String[]{"localhost", "abc"}));
    }

    // Valid TCP ports range from 1 to 65535.
    @Test
    void shouldRejectPortOutOfRange() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConnectionConfig("localhost", 65536));
    }

    @Test
    void shouldRejectEmptyHost() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConnectionConfig("", 35000));
    }
}