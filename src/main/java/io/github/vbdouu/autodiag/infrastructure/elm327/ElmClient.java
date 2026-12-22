package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;
import java.util.List;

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

    public List<String> requestAdapterInfo() throws IOException {
        return executeCommand("ATI");
    }

    public List<String> requestEngineRpm() throws IOException {
        return executeCommand("010C");
    }

    private List<String> executeCommand(String command) throws IOException {
        String rawResponse = transport.sendAndRead(command);
        return parser.parse(rawResponse, command);
    }
}
