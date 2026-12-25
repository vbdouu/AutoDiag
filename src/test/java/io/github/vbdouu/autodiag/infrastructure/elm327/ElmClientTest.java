package io.github.vbdouu.autodiag.infrastructure.elm327;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class ElmClientTest {

    private final SpyTransport transport = new SpyTransport();

    private final ElmClient client =
            new ElmClient(transport, new ResponseParser());

    @Test
    void shouldAllowAdapterInfoCommand() throws IOException {
        assertEquals(
                List.of("ELM327 v1.5"),
                client.requestAdapterInfo());

        assertEquals(List.of("ATI"), transport.commands);
    }

    @Test
    void shouldAllowEngineRpmCommand() throws IOException {
        assertEquals(
                List.of("41 0C 14 5F"),
                client.requestEngineRpm());

        assertEquals(List.of("010C"), transport.commands);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "",
            " ",
            "04",
            "08",
            "ATXYZ",
            "ati",
            "ATI\r",
            "ATI\n",
            "ATI\r010C",
            "010C ",
            " 010C",
            "010C\nATI"
    })
    void shouldRejectUnauthorizedCommand(String command) {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.executeCommand(command));

        assertTrue(transport.commands.isEmpty());
    }

    @Test
    void shouldInitializeAdapter() throws IOException {
        client.initialize();

        assertEquals(
                List.of("ATZ", "ATE0", "ATL0", "ATS0",
                        "ATH0", "ATCAF1", "ATM0", "ATTP0"),
                transport.commands);
    }

    @Test
    void shouldStopWhenAdapterResetFails() {
        transport.customResponses.put("ATZ", "?\r>");

        assertThrows(IOException.class, client::initialize);

        assertEquals(List.of("ATZ"), transport.commands);
    }

    @Test
    void shouldStopWhenConfigurationFails() {
        transport.customResponses.put("ATL0", "?\r>");

        assertThrows(IOException.class, client::initialize);

        assertEquals(
                List.of("ATZ", "ATE0", "ATL0"),
                transport.commands);
    }

    @Test
    void shouldReadProtocolInformation() throws IOException {
        assertEquals(
                "AUTO, ISO 15765-4 (CAN 11/500)",
                client.requestProtocolDescription());

        assertEquals("A6", client.requestProtocolNumber());

        assertEquals(
                List.of("ATDP", "ATDPN"),
                transport.commands);
    }

    @Test
    void shouldReadAdapterVoltage() throws IOException {
        var voltage = client.requestAdapterVoltage();

        assertTrue(voltage.isPresent());
        assertEquals(13.4, voltage.getAsDouble());
        assertEquals(List.of("ATRV"), transport.commands);
    }

    @ParameterizedTest
    @ValueSource(strings = {"?", "NO DATA"})
    void shouldHandleUnavailableVoltage(String response)
            throws IOException {

        transport.customResponses.put("ATRV", response + "\r>");

        assertTrue(client.requestAdapterVoltage().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abcV", "12", ""})
    void shouldRejectInvalidVoltage(String response) {
        transport.customResponses.put("ATRV", response + "\r>");

        assertThrows(
                IOException.class,
                client::requestAdapterVoltage);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "A0", "ZZ"})
    void shouldRejectInvalidProtocolNumber(String response) {
        transport.customResponses.put("ATDPN", response + "\r>");

        assertThrows(
                IOException.class,
                client::requestProtocolNumber);
    }

    @Test
    void shouldRejectInvalidProtocolDescription() {
        transport.customResponses.put("ATDP", "?\r>");

        assertThrows(
                IOException.class,
                client::requestProtocolDescription);
    }

    private static class SpyTransport implements ObdTransport {

        private final List<String> commands = new ArrayList<>();
        private final Map<String, String> customResponses = new HashMap<>();

        @Override
        public void connect() {
        }

        @Override
        public void close() {
        }

        @Override
        public String sendAndRead(String command) {
            commands.add(command);

            if (customResponses.containsKey(command)) {
                return customResponses.get(command);
            }

            return switch (command) {
                case "ATZ", "ATI" -> "ELM327 v1.5\r>";
                case "ATE0", "ATL0", "ATS0", "ATH0",
                     "ATCAF1", "ATM0", "ATTP0" -> "OK\r>";
                case "010C" -> "41 0C 14 5F\r>";
                case "ATDP" -> "AUTO, ISO 15765-4 (CAN 11/500)\r>";
                case "ATDPN" -> "A6\r>";
                case "ATRV" -> "13.4V\r>";

                default -> "?\r>";
            };
        }
    }
}