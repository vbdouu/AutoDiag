package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;
import java.util.List;
import java.util.Set;

// High-level client that sends ELM327 commands and returns parsed responses.
public class ElmClient {
    private static final Set<String> ALLOWED_COMMANDS = Set.of(
            "ATZ", "ATE0", "ATL0", "ATS0",
            "ATH0", "ATCAF1", "ATM0", "ATTP0",
            "ATI", "010C"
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
    List<String> executeCommand(String command) throws IOException {
        if (command == null || !ALLOWED_COMMANDS.contains(command)) {
            throw new IllegalArgumentException("Command not allowed: " + command);
        }

        String rawResponse = transport.sendAndRead(command);
        return parser.parse(rawResponse, command);
    }

    private void requireOk(String command) throws IOException {
        List<String> response = executeCommand(command);

        if (!response.equals(List.of("OK"))) {
            throw new IOException("Initialization failed for " + command + ": " + response);
        }
    }

    public void initialize() throws IOException {
        List<String> resetResponse = executeCommand("ATZ");

        if (resetResponse.size() != 1 || !resetResponse.getFirst().startsWith("ELM327")) {
            throw new IOException("Adapter reset failed: " + resetResponse);
        }

        requireOk("ATE0");
        requireOk("ATL0");
        requireOk("ATS0");
        requireOk("ATH0");
        requireOk("ATCAF1");
        requireOk("ATM0");
        requireOk("ATTP0");
    }
}