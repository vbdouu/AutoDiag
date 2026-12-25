package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.OptionalDouble;

// High-level client that sends ELM327 commands and returns parsed responses.
public class ElmClient {
    // Whitelist of read-only commands allowed to reach the adapter.
    private static final Set<String> ALLOWED_COMMANDS = Set.of(
            "ATZ", "ATE0", "ATL0", "ATS0",
            "ATH0", "ATCAF1", "ATM0", "ATTP0",
            "ATI", "010C",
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

    // Request adapter identification (ATI).
    public List<String> requestAdapterInfo() throws IOException {
        return executeCommand("ATI");
    }

    // Request engine speed in RPM (mode 01, PID 0C).
    public List<String> requestEngineRpm() throws IOException {
        return executeCommand("010C");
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
        List<String> resetResponse = executeCommand("ATZ");

        // Match the ELM327 prefix so different firmware versions stay supported.
        if (resetResponse.size() != 1 || !resetResponse.getFirst().startsWith("ELM327")) {
            throw new IOException("Adapter reset failed: " + resetResponse);
        }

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
}