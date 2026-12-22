package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;

public interface ObdTransport {
    void connect() throws IOException;
    String sendAndRead(String command) throws IOException;
    void close() throws IOException;
}
