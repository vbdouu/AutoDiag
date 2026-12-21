package io.github.vbdouu.autodiag.app;

import io.github.vbdouu.autodiag.infrastructure.elm327.TcpElm327Transport;
import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        TcpElm327Transport transport = new TcpElm327Transport("127.0.0.1", 35000);

        try {
            transport.connect();
            System.out.println("Connection successful!");

            String response = transport.sendAndRead("ATI");
            printResponse(response);

            String rpmResponse = transport.sendAndRead("010C");
            printResponse(rpmResponse);
        } catch (IOException e) {
            System.out.println("Communication failed : " + e.getMessage());
        } finally {
            try {
                transport.close();
            } catch (IOException e) {
                System.out.println("Disconnection failed.");
            }
        }
    }

    private static void printResponse(String response) {
        // Replace CR/CRLF line endings with '\n' for readable console output.
        String formatted = response.replace("\r\n", "\n").replace("\r", "\n");
        System.out.println(formatted);
    }
}