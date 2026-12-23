package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.net.Socket;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.io.OutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

// Handles TCP socket communication with an ELM327 adapter or simulator.
public class TcpTransport implements ObdTransport {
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
                3000
        );

        // Prevent indefinite blocking while reading.
        socket.setSoTimeout(3000);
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

        int data;

        // Read until the adapter is ready for the next command.
        while ((data = input.read()) != -1) {
            response.append((char) data);

            if (data == '>') {
                return response.toString();
            }
        }

        throw new IOException("Connection closed before ELM327 prompt.");
    }

    @Override
    public String sendAndRead(String command) throws IOException {
        sendCommand(command);
        return readResponse();
    }
}