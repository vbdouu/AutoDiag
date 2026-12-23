package io.github.vbdouu.autodiag.app;

// Holds validated TCP connection parameters (defaults to the local ELM327 simulator).
public record ConnectionConfig(String host, int port) {

    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 35000;

    // Compact constructor: validate fields before the record is initialized.
    public ConnectionConfig {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Host cannot be empty.");
        }

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }
    }

    // Build a config from command-line arguments: none for defaults, or [host, port].
    public static ConnectionConfig fromArgs(String[] args) {
        if (args.length == 0) {
            return new ConnectionConfig(DEFAULT_HOST, DEFAULT_PORT);
        }

        if (args.length != 2) {
            throw new IllegalArgumentException("Expected a host and a port.");
        }

        try {
            int port = Integer.parseInt(args[1]);
            return new ConnectionConfig(args[0], port);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port must be an integer.", e);
        }
    }
}