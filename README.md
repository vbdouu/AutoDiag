
# AutoDiag

AutoDiag is a Java-based automotive diagnostic tool designed to communicate with ELM327 adapters using the OBD-II standard.

## Current features

- Configurable TCP connection.
- ELM327 adapter identification.
- OBD-II response parsing.
- Engine RPM reading and decoding (PID 010C).
- Connection and global response timeouts.
- Response size validation.
- Communication error handling.

## Requirements

- Java 21
- Maven
- ELM327 emulator or compatible TCP adapter

## Build

```bash
mvn clean package
```

## Run

Start the ELM327 emulator on port 35000 before running AutoDiag.

```bash
java -cp target/autodiag-0.1.0.jar io.github.vbdouu.autodiag.app.Main
```

The default connection is `127.0.0.1:35000`.

A custom host and port can be specified:

```bash
java -cp target/autodiag-0.1.0.jar io.github.vbdouu.autodiag.app.Main 127.0.0.1 35000
```

## Tests

```bash
mvn test
```

Tests cover connection configuration, response parsing, RPM decoding and TCP communication.

## Project status

**Version 0.1.0 — Console prototype.**

AutoDiag is currently tested with an ELM327 simulator.

Real vehicle compatibility has not yet been validated. The project is designed for read-only automotive diagnostics.

## License

This project is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.