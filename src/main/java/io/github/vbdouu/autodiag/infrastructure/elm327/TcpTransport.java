package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.net.Socket;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.io.OutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

// Handles TCP socket communication with an ELM327 adapter or simulator.
public class TcpTransport implements ObdTransport {
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int RESPONSE_TIMEOUT_MS = 3000;
    private static final int MAX_RESPONSE_LENGTH = 4096;

    private final String host;
    private final int port;
    private Socket socket;

    public TcpTransport(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // Establish a TCP connection with the adapter.
    @Override
    public void connect() throws IOException {
        socket = new Socket();

        socket.connect(
                new InetSocketAddress(host, port),
                CONNECT_TIMEOUT_MS
        );

        // Prevent indefinite blocking while reading.
        socket.setSoTimeout(RESPONSE_TIMEOUT_MS);
    }

    // Release network resources.
    @Override
    public void close() throws IOException {
        if (socket != null) {
            socket.close();
        }
    }

    private void sendCommand(String command) throws IOException {
        OutputStream output = socket.getOutputStream();

        // Send the ASCII command terminated with '\r' (required by ELM327) and flush immediately.
        output.write((command + "\r").getBytes(StandardCharsets.US_ASCII));
        output.flush();
    }

    private String readResponse() throws IOException {
        InputStream input = socket.getInputStream();
        StringBuilder response = new StringBuilder();

        long startTime = System.nanoTime();

        long timeoutNanos = TimeUnit.MILLISECONDS.toNanos(RESPONSE_TIMEOUT_MS);

        while (true) {

            // Calculate the remaining time for the entire response.
            long elapsedNanos = System.nanoTime() - startTime;
            long remainingNanos = timeoutNanos - elapsedNanos;

            if (remainingNanos <= 0) {
                throw new SocketTimeoutException("ELM327 response timed out.");
            }

            // Round up to avoid accidentally setting an unlimited timeout.
            int remainingMillis = (int) ((remainingNanos + 999_999) / 1_000_000);
            socket.setSoTimeout(remainingMillis);

            // Read until the adapter is ready for the next command.
            int data = input.read();

            if (data == -1) {
                throw new IOException(
                        "Connection closed before ELM327 prompt.");
            }

            response.append((char) data);

            if (data == '>') {
                return response.toString();
            }

            // Prevent unbounded accumulation of incoming data.
            if (response.length() >= MAX_RESPONSE_LENGTH) {
                throw new IOException("ELM327 response exceeds maximum length.");
            }
        }
    }

    @Override
    public String sendAndRead(String command) throws IOException {
        sendCommand(command);
        return readResponse();
    }
}