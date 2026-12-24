package io.github.vbdouu.autodiag.infrastructure.elm327;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TcpTransportTest {

    private ServerSocket server;
    private TcpTransport transport;
    private Socket peer;

    @BeforeEach
    void setUp() throws IOException {
        server = new ServerSocket(
                0, 1, InetAddress.getLoopbackAddress());

        transport = new TcpTransport(
                server.getInetAddress().getHostAddress(),
                server.getLocalPort());

        transport.connect();
        peer = server.accept();
    }

    @AfterEach
    void tearDown() throws IOException {
        try {
            if (transport != null) {
                transport.close();
            }
        } finally {
            try {
                if (peer != null) {
                    peer.close();
                }
            } finally {
                if (server != null) {
                    server.close();
                }
            }
        }
    }

    private void sendResponse(String response) throws IOException {
        peer.getOutputStream().write(
                response.getBytes(StandardCharsets.US_ASCII));

        peer.getOutputStream().flush();
    }

    @Test
    void shouldReadResponseUntilPrompt() throws IOException {
        sendResponse("41 0C 14 5F\r>");

        String result = transport.sendAndRead("010C");

        assertEquals("41 0C 14 5F\r>", result);
    }

    @Test
    void shouldRejectResponseWithoutPrompt() throws IOException {
        sendResponse("41 0C 14 5F");
        peer.shutdownOutput();

        IOException exception = assertThrows(
                IOException.class,
                () -> transport.sendAndRead("010C"));

        assertEquals(
                "Connection closed before ELM327 prompt.",
                exception.getMessage());
    }

    @Test
    void shouldRejectOversizedResponse() throws IOException {
        sendResponse("A".repeat(4096));

        IOException exception = assertThrows(
                IOException.class,
                () -> transport.sendAndRead("010C"));

        assertEquals(
                "ELM327 response exceeds maximum length.",
                exception.getMessage());
    }

    @Test
    void shouldTimeoutWhenPromptIsMissing() throws IOException {
        sendResponse("41 0C 14 5F");

        assertThrows(
                SocketTimeoutException.class,
                () -> transport.sendAndRead("010C"));
    }

    @Test
    void shouldEnforceGlobalResponseTimeout() throws Exception {
        peer.setSoTimeout(5000);

        try (var executor = Executors.newSingleThreadExecutor()) {

            var sender = executor.submit(() -> {
                peer.getInputStream().readNBytes(5);

                for (int i = 0; i < 8; i++) {
                    sendResponse("A");
                    Thread.sleep(500);
                }

                sendResponse(">");
                return null;
            });

            assertThrows(
                    SocketTimeoutException.class,
                    () -> transport.sendAndRead("010C"));

            sender.get(6, TimeUnit.SECONDS);
        }
    }
}