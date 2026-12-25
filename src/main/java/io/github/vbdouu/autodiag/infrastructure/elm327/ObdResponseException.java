package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.io.IOException;

// Specialized communication error carrying a structured OBD/ELM327 failure reason.
public class ObdResponseException extends IOException {

    public enum Reason {
        NO_DATA,
        UNABLE_TO_CONNECT,
        CAN_ERROR,
        STOPPED,
        ADAPTER_ERROR,
        NEGATIVE_RESPONSE,
        INCOMPLETE_RESPONSE,
        INVALID_RESPONSE
    }

    private final Reason reason;

    public ObdResponseException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}