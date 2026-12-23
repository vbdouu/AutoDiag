package io.github.vbdouu.autodiag.app;

import io.github.vbdouu.autodiag.infrastructure.elm327.ElmClient;
import io.github.vbdouu.autodiag.infrastructure.elm327.ResponseParser;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdTransport;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdDecoder;
import io.github.vbdouu.autodiag.infrastructure.elm327.TcpTransport;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        ConnectionConfig config;

        // Parse and validate host/port from CLI arguments, or fall back to defaults.
        try {
            config = ConnectionConfig.fromArgs(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid configuration: " + e.getMessage());
            System.err.println("Usage: AutoDiag [host port]");
            return;
        }

        ObdTransport transport = new TcpTransport(config.host(), config.port());
        ResponseParser parser = new ResponseParser();
        ObdDecoder decoder = new ObdDecoder();
        ElmClient client = new ElmClient(transport, parser);

        try {
            client.connect();
            System.out.println("Connection successful!");

            // Join parsed lines into a single readable string.
            System.out.println("Adapter : " + String.join(" ", client.requestAdapterInfo()));

            double rpm = decoder.decodeRpm(client.requestEngineRpm());
            System.out.println("Engine RPM: " + rpm + " rpm");

        } catch (IOException e) {
            System.out.println("Communication failed : " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Decoding failed: " + e.getMessage());
        } finally {
            // Always close the connection, even if an error occurred.
            try {
                client.close();
            } catch (IOException e) {
                System.out.println("Disconnection failed : " + e.getMessage());
            }
        }
    }
}