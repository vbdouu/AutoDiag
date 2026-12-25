# ELM327 Communication Profile

Introduced in AutoDiag v0.2.0.

## Overview

AutoDiag communicates with an ELM327-compatible adapter
over TCP to perform read-only OBD-II diagnostics.

The adapter acts as an intermediary between the application
and the vehicle's electronic control units (ECUs).

## Transport

- Default host: `127.0.0.1`
- Default port: `35000`
- Command encoding: ASCII
- Command terminator: carriage return (`\r`)
- Response terminator: ELM327 prompt (`>`)
- Connection timeout: 3000 ms
- Global response timeout: 3000 ms
- Maximum response length: 4096 characters

Commands are sent sequentially. The application waits for
the response prompt before issuing another command.

## Initialization sequence

The adapter is configured before any OBD-II request.

| Command | Purpose | Expected response |
| --- | --- | --- |
| ATZ | Restart the adapter | ELM327 identification |
| ATE0 | Disable command echo | OK |
| ATL0 | Disable extra line feeds | OK |
| ATS0 | Remove spaces from hexadecimal output | OK |
| ATH0 | Hide message headers | OK |
| ATCAF1 | Enable automatic CAN formatting | OK |
| ATM0 | Disable automatic protocol memory saving | OK |
| ATTP0 | Select automatic protocol detection without saving the selection | OK |

Initialization stops immediately if an unexpected
response is received.

## Supported diagnostic commands

| Command | Purpose |
| --- | --- |
| ATI | Read the reported adapter identification |
| 010C | Read engine speed |
| ATDP | Read the selected protocol description |
| ATDPN | Read the selected protocol identifier |
| ATRV | Read the voltage measured by the adapter |

Protocol information is requested after a successful
OBD-II reading.

The adapter voltage is distinct from the ECU supply
voltage. Unavailable voltage is not represented as zero.

## Read-only policy

ElmClient maintains a strict command whitelist.

Only the initialization and diagnostic commands documented
above are authorized.

Unauthorized, malformed or concatenated commands are rejected
before reaching the transport.

DTC clearing, actuator control, ECU programming and arbitrary
command execution are not supported.

Initialization commands configure the adapter rather than
modify vehicle ECU settings.

## Response format

The current profile uses disabled headers (ATH0)
and automatic CAN formatting (ATCAF1).

Example exchange:

```text
TX: 010C\r
RX: 410C145F\r\r>
```

After parsing:

```text
410C145F
```

The response parser removes the prompt, command echo
and empty lines.

## Engine RPM decoding

Expected response format:

```text
41 0C A B
```

- `41`: positive response to service 01
- `0C`: engine speed PID
- `A`, `B`: measurement bytes

Formula:

```text
RPM = (256 * A + B) / 4.0
```

Example:

```text
410C145F = 1303.75 rpm
410C0000 = 0.0 rpm
```

A zero measurement is different from an unavailable
or invalid response.

## Error handling

| Response | Application behavior |
| --- | --- |
| NO DATA | Report unavailable OBD data |
| UNABLE TO CONNECT | Report vehicle communication failure |
| CAN ERROR | Report CAN communication failure |
| STOPPED | Report interrupted operation |
| SEARCHING... | Ignore status if valid data follows |
| SEARCHING... without data | Report an incomplete response |
| 7F followed by service and NRC | Report negative ECU response |
| Invalid or truncated data | Reject the measurement |
| Missing prompt or timeout | Report transport failure |

The console exits with code 1 when an error prevents
successful completion of the diagnostic session.

An unavailable adapter voltage alone does not cause
a session failure.

## Current limitations

- Only engine RPM is decoded.
- Only a single RPM response is accepted.
- ECU identification and multi-ECU decoding are not supported.
- Multi-frame response assembly is not implemented.
- The current profile has been validated on a simulator only.
- Real vehicle and adapter compatibility remains unverified.

## References

- [ELM Electronics — ELM327 Datasheet](https://www.elmelectronics.com/wp-content/uploads/2017/01/ELM327DS.pdf)
  - AT commands, response formatting and adapter behavior.
- [SAE International — J1979 Diagnostic Test Modes](https://saemobilus.sae.org/standards/j1979_202505-e-e-diagnostic-test-modes)
  - Standard reference for emissions-related OBD diagnostics.
- [Senquip — Reading OBD from a Light Vehicle](https://cdn.senquip.com/wp-content/uploads/2024/08/13083857/APN0035-Rev-1.0-Reading-OBD-from-a-Light-Vehicle.pdf)
  - Public reference for standard PID examples and RPM decoding.
- [Ircama — ELM327 Emulator](https://github.com/Ircama/ELM327-emulator)
  - Simulator used for development and integration testing.