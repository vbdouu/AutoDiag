package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;
import java.util.List;

// High-level client that sends ELM327 commands and returns parsed responses.
public class ElmClient {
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
    private List<String> executeCommand(String command) throws IOException {
        String rawResponse = transport.sendAndRead(command);
        return parser.parse(rawResponse, command);
    }
}