package io.github.vbdouu.autodiag.app;

import io.github.vbdouu.autodiag.infrastructure.elm327.ElmClient;
import io.github.vbdouu.autodiag.infrastructure.elm327.ResponseParser;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdTransport;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdDecoder;
import io.github.vbdouu.autodiag.infrastructure.elm327.TcpTransport;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        ObdTransport transport = new TcpTransport("127.0.0.1", 35000);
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