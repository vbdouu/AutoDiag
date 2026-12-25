
# AutoDiag

AutoDiag is a Java-based automotive diagnostic tool designed to communicate with ELM327 adapters using the OBD-II standard.

## Current features

- Configurable TCP connection.
- Deterministic ELM327 initialization.
- Strict read-only command whitelist.
- Adapter identification.
- Adapter supply voltage reading.
- Automatic OBD protocol detection and identification.
- OBD-II response parsing.
- Engine RPM reading and decoding.
- Connection and global response timeouts.
- Response size validation.
- Structured OBD-II and ELM327 error handling.
- Negative and incomplete response detection.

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

Automated tests cover connection configuration, TCP communication,
command validation, adapter initialization, response parsing,
RPM decoding and error handling.

See the [validation report](docs/testing/v0.2.0-validation.md)
for manual integration test procedures and results.

## Documentation

- [ELM327 communication profile](docs/elm327-protocol.md)
- [v0.2.0 validation report](docs/testing/v0.2.0-validation.md)

## Project status

**Latest release: v0.1.0 — Console prototype.**

**In development: v0.2.0 — ELM327 protocol and validation.**

AutoDiag is currently tested with an ELM327 simulator.

Real vehicle compatibility has not yet been validated.
The project is designed for read-only automotive diagnostics.

## License

This project is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.