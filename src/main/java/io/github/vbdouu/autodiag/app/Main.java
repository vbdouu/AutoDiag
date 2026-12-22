package io.github.vbdouu.autodiag.app;

import io.github.vbdouu.autodiag.infrastructure.elm327.Client;
import io.github.vbdouu.autodiag.infrastructure.elm327.ResponseParser;
import io.github.vbdouu.autodiag.infrastructure.elm327.ObdTransport;
import io.github.vbdouu.autodiag.infrastructure.elm327.Transport;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        ObdTransport transport = new Transport("127.0.0.1", 35000);
        ResponseParser parser = new ResponseParser();
        Client client = new Client(transport, parser);

        try {
            client.connect();
            System.out.println("Connection successful!");

            System.out.println("Adapter : " + String.join(" ", client.requestAdapterInfo()));
            System.out.println("RPM response: " + String.join(" ", client.requestEngineRpm()));

        } catch (IOException e) {
            System.out.println("Communication failed : " + e.getMessage());
        } finally {
            try {
                client.close();
            } catch (IOException e) {
                System.out.println("Disconnection failed." + e.getMessage());
            }
        }
    }
}