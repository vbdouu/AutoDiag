package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;

// Common contract for communicating with an OBD-II adapter (TCP, serial, Bluetooth).
public interface ObdTransport {
    void connect() throws IOException;
    String sendAndRead(String command) throws IOException;
    void close() throws IOException;
}