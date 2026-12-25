package org.obdpeek.infrastructure.elm327;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.OptionalDouble;
import java.util.ArrayList;
import java.util.Locale;
import org.obdpeek.infrastructure.elm327.ObdResponseException.Reason;
import org.obdpeek.domain.PidDefinition;

// High-level client that sends ELM327 commands and returns parsed responses.
public class ElmClient {

    // Whitelist of read-only commands allowed to reach the adapter.
    private static final Set<String> ALLOWED_COMMANDS = Set.of(
            "ATZ", "ATE0", "ATL0", "ATS0",
            "ATH0", "ATCAF1", "ATM0", "ATTP0",
            "ATI", PidDefinition.ENGINE_RPM.mode01Command(),
            "ATDP", "ATDPN", "ATRV"
    );

    private final ObdTransport transport;
    private final ResponseParser parser;

    public ElmClient(ObdTransport transport, ResponseParser parser) {
        this.transport = transport;
        this.parser = parser;
    }

    public void connect() throws IOException {
        transport.connect();
    }

    public void close() throws IOException {
        transport.close();
    }

    // Send the command and return the cleaned response lines.
    // Package-private so tests can verify blocked commands directly.
    List<String> executeCommand(String command) throws IOException {
        // Reject strictly without normalizing input; check null first because Set.of rejects it.
        if (command == null || !ALLOWED_COMMANDS.contains(command)) {
            throw new IllegalArgumentException("Command not allowed: " + command);
        }

        String rawResponse = transport.sendAndRead(command);
        return parser.parse(rawResponse, command);
    }

    // Ensure a configuration command returns exactly one "OK" line.
    private void requireOk(String command) throws IOException {
        List<String> response = executeCommand(command);

        if (!response.equals(List.of("OK"))) {
            throw new IOException("Initialization failed for " + command + ": " + response);
        }
    }

    // Reset the adapter and set a predictable response format before querying the vehicle.
    public void initialize() throws IOException {
        requireAdapterIdentity("ATZ");
        requireOk("ATE0");   // Disable command echo.
        requireOk("ATL0");   // Disable extra linefeeds.
        requireOk("ATS0");   // Omit spaces in OBD hex responses.
        requireOk("ATH0");   // Hide protocol headers.
        requireOk("ATCAF1"); // Enable automatic CAN formatting.
        requireOk("ATM0");   // Disable automatic protocol memory saving.
        requireOk("ATTP0");  // Try automatic protocol detection without persisting it.
    }

    // Fetch a command whose response must contain exactly one useful line.
    private String requireSingleLine(String command) throws IOException {
        List<String> response = executeCommand(command);

        if (response.size() != 1) {
            throw new IOException("Unexpected response for " + command + ": " + response);
        }

        return response.getFirst();
    }

    // Read the human-readable OBD protocol description (ATDP).
    public String requestProtocolDescription() throws IOException {
        String description = requireSingleLine("ATDP");

        // Filter out error replies such as "?" by checking known protocol prefixes.
        if (!description.matches("(?i)(?:AUTO,\\s*)?(?:ISO|SAE|USER).+")) {
            throw new IOException("Invalid protocol description: " + description);
        }

        return description;
    }

    // Read the protocol code, e.g. "A6" for auto-detected CAN 11/500 (ATDPN).
    public String requestProtocolNumber() throws IOException {
        String number = requireSingleLine("ATDPN");

        // Accept optional "A" (auto) and codes 1-9 or A-C; reject 0/A0 (undetected).
        if (!number.matches("(?i)A?[1-9A-C]")) {
            throw new IOException("Invalid or unidentified protocol: " + number);
        }

        return number;
    }

    // Read supply voltage measured by the adapter at the OBD port (ATRV).
    public OptionalDouble requestAdapterVoltage() throws IOException {
        String response = requireSingleLine("ATRV");

        // Return empty instead of 0.0 when voltage is explicitly unavailable.
        if (response.equals("?") || response.equalsIgnoreCase("NO DATA")) {
            return OptionalDouble.empty();
        }

        if (!response.matches("[0-9]+(?:\\.[0-9]+)?\\s*[Vv]")) {
            throw new IOException("Invalid voltage response: " + response);
        }

        // Drop the trailing 'V' unit and any whitespace before parsing.
        double voltage = Double.parseDouble(
                response.substring(0, response.length() - 1).trim());

        // Guard against overflow to Infinity on overly long numeric strings.
        if (!Double.isFinite(voltage)) {
            throw new IOException("Invalid voltage value");
        }

        return OptionalDouble.of(voltage);
    }

    // Request adapter identification (ATI).
    public String requestAdapterInfo() throws IOException {
        return requireAdapterIdentity("ATI");
    }

    // Request engine speed in RPM (mode 01, PID 0C).
    public List<String> requestEngineRpm() throws IOException {
        return executeObdCommand(PidDefinition.ENGINE_RPM.mode01Command());
    }

    // Ensure ATZ/ATI returns a single line starting with the ELM327 prefix.
    private String requireAdapterIdentity(String command) throws IOException {
        String identity = requireSingleLine(command);

        if (!identity.startsWith("ELM327")) {
            throw new IOException("Invalid adapter identity: " + identity);
        }

        return identity;
    }

    // Execute an OBD-II request and classify ELM327 status messages or 7F rejections.
    private List<String> executeObdCommand(String command) throws IOException {
        List<String> response = executeCommand(command);
        List<String> data = new ArrayList<>();

        for (String line : response) {
            // Use Locale.ROOT so case folding does not depend on the OS locale.
            String status = line.toUpperCase(Locale.ROOT);

            switch (status) {
                case "SEARCHING..." -> {
                    // Normal status printed during auto protocol detection; wait for actual data.
                    continue;
                }
                case "NO DATA" ->
                        throw new ObdResponseException(Reason.NO_DATA, command + ": " + line);
                case "UNABLE TO CONNECT" ->
                        throw new ObdResponseException(Reason.UNABLE_TO_CONNECT, command + ": " + line);
                case "CAN ERROR" ->
                        throw new ObdResponseException(Reason.CAN_ERROR, command + ": " + line);
                case "STOPPED" ->
                        throw new ObdResponseException(Reason.STOPPED, command + ": " + line);
                case "?", "BUS ERROR", "DATA ERROR", "BUFFER FULL", "ERROR" ->
                        throw new ObdResponseException(Reason.ADAPTER_ERROR, command + ": " + line);
                default -> {
                    String hex = line.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);

                    // 0x7F marks a negative ECU response: 7F <service> <NRC>.
                    if (hex.startsWith("7F")) {
                        if (!hex.matches("7F[0-9A-F]{4}") || !hex.substring(2, 4).equals(command.substring(0, 2))) {
                            throw new ObdResponseException(
                                    Reason.INVALID_RESPONSE,
                                    "Invalid negative response: " + line);
                        }

                        String nrc = hex.substring(4, 6);
                        throw new ObdResponseException(
                                Reason.NEGATIVE_RESPONSE,
                                "ECU rejected " + command + " (NRC 0x" + nrc + ")");
                    }

                    data.add(line);
                }
            }
        }

        // Catch empty responses or lone "SEARCHING..." lines with no trailing data.
        if (data.isEmpty()) {
            throw new ObdResponseException(Reason.INCOMPLETE_RESPONSE, "No OBD data received for " + command);
        }

        return data;
    }
}