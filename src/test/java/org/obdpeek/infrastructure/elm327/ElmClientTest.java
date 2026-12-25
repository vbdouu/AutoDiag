package org.obdpeek.infrastructure.elm327;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import org.obdpeek.infrastructure.elm327.ObdResponseException.Reason;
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
                "ELM327 v1.5",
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
            "010C\nATI",
            "0104", "0105", "010B", "010D", "010F",
            "0110", "0111", "0123", "0142",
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

    @Test
    void shouldReadRpmAfterSearching() throws IOException {
        transport.customResponses.put(
                "010C", "SEARCHING...\r410C145F\r>");

        assertEquals(
                List.of("410C145F"),
                client.requestEngineRpm());
    }

    @ParameterizedTest
    @CsvSource({
            "NO DATA, NO_DATA",
            "UNABLE TO CONNECT, UNABLE_TO_CONNECT",
            "CAN ERROR, CAN_ERROR",
            "STOPPED, STOPPED",
            "?, ADAPTER_ERROR",
            "BUS ERROR, ADAPTER_ERROR"
    })
    void shouldIdentifyObdErrors(String response, Reason reason) {

        transport.customResponses.put("010C", response + "\r>");

        ObdResponseException exception = assertThrows(
                ObdResponseException.class,
                client::requestEngineRpm);

        assertEquals(reason, exception.getReason());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "SEARCHING..."})
    void shouldRejectIncompleteObdResponse(String response) {

        transport.customResponses.put("010C", response + "\r>");

        ObdResponseException exception = assertThrows(
                ObdResponseException.class,
                client::requestEngineRpm);

        assertEquals(
                Reason.INCOMPLETE_RESPONSE,
                exception.getReason());
    }

    @Test
    void shouldRejectIncompleteRpmData() {

        transport.customResponses.put("010C", "410C14\r>");

        ObdDecoder decoder = new ObdDecoder();

        assertThrows(
                IllegalArgumentException.class,
                () -> decoder.decodeRpm(client.requestEngineRpm()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"7F 01", "7F 02 11"})
    void shouldRejectInvalidNegativeResponse(String response) {

        transport.customResponses.put("010C", response + "\r>");

        ObdResponseException exception = assertThrows(
                ObdResponseException.class,
                client::requestEngineRpm);

        assertEquals(
                Reason.INVALID_RESPONSE,
                exception.getReason());
    }

    @ParameterizedTest
    @ValueSource(strings = {"7F 01 11", "7F0111"})
    void shouldIdentifyNegativeObdResponse(String response) {

        transport.customResponses.put("010C", response + "\r>");

        ObdResponseException exception = assertThrows(
                ObdResponseException.class,
                client::requestEngineRpm);

        assertEquals(
                Reason.NEGATIVE_RESPONSE,
                exception.getReason());

        assertTrue(exception.getMessage().contains("NRC 0x11"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?", "NO DATA"})
    void shouldRejectInvalidAdapterInfo(String response) {

        transport.customResponses.put("ATI", response + "\r>");

        assertThrows(
                IOException.class,
                client::requestAdapterInfo);
    }

    @Test
    void shouldHandleNoDataAfterSearching() {

        transport.customResponses.put(
                "010C", "SEARCHING...\rNO DATA\r>");

        ObdResponseException exception = assertThrows(
                ObdResponseException.class,
                client::requestEngineRpm);

        assertEquals(Reason.NO_DATA, exception.getReason());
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