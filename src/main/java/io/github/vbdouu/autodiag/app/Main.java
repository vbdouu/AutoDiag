package io.github.vbdouu.autodiag.app;

import io.github.vbdouu.autodiag.infrastructure.elm327.ElmClient;
import io.github.vbdouu.autodiag.infrastructure.elm327.ResponseParser;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdTransport;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdDecoder;
import io.github.vbdouu.autodiag.infrastructure.elm327.TcpTransport;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdResponseException;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        int exitCode = run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static int run(String[] args) {
        ConnectionConfig config;

        // Parse and validate host/port from CLI arguments, or fall back to defaults.
        try {
            config = ConnectionConfig.fromArgs(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid configuration: " + e.getMessage());
            System.err.println("Usage: AutoDiag [host port]");
            return 1;
        }

        ObdTransport transport = new TcpTransport(config.host(), config.port());
        ResponseParser parser = new ResponseParser();
        ObdDecoder decoder = new ObdDecoder();
        ElmClient client = new ElmClient(transport, parser);
        int exitCode = 0;

        try {
            client.connect();
            System.out.println("Connection successful!");

            // Reset and configure the adapter before sending diagnostic requests.
            client.initialize();
            System.out.println("Adapter initialized!");

            System.out.println("Adapter : " + client.requestAdapterInfo());

            double rpm = decoder.decodeRpm(client.requestEngineRpm());
            System.out.println("Engine RPM: " + rpm + " rpm");

            // Query protocol after a valid OBD response so auto-detection has settled.
            System.out.println("Protocol: " + client.requestProtocolDescription());
            System.out.println("Protocol number: " + client.requestProtocolNumber());

            var voltage = client.requestAdapterVoltage();

            if (voltage.isPresent()) {
                System.out.println("Adapter voltage: " + voltage.getAsDouble() + " V");
            } else {
                System.out.println("Adapter voltage: unavailable");
            }

        } catch (ObdResponseException e) {
            System.err.println("OBD response [" + e.getReason() + "]: " + e.getMessage());
            exitCode = 1;
        } catch (IOException e) {
            System.err.println("Communication failed : " + e.getMessage());
            exitCode = 1;
        } catch (IllegalArgumentException e) {
            System.err.println("Decoding failed: " + e.getMessage());
            exitCode = 1;
        } finally {
            // Always close the connection, even if an error occurred.
            try {
                client.close();
            } catch (IOException e) {
                System.err.println("Disconnection failed : " + e.getMessage());
                exitCode = 1;
            }
        }

        return exitCode;
    }
}