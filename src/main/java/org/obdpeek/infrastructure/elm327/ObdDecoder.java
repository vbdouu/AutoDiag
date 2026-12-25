package org.obdpeek.infrastructure.elm327;

import java.util.List;
import org.obdpeek.domain.PidDefinition;

// Converts parsed OBD-II hexadecimal responses into real measurements.
public class ObdDecoder {

    // Decodes an RPM response (41 0C A B) into revolutions per minute.
    public double decodeRpm(List<String> responseLines) {
        if (responseLines.isEmpty()) {
            throw new IllegalArgumentException("Empty OBD response.");
        }

        if (responseLines.size() != 1) {
            throw new IllegalArgumentException("Expected a single RPM response.");
        }

        String response = responseLines.getFirst().trim();

        if (response.equalsIgnoreCase("NO DATA")) {
            throw new IllegalArgumentException("RPM data is unavailable.");
        }

        String hex = response.replaceAll("\\s+", "");

        PidDefinition pid = PidDefinition.ENGINE_RPM;

        // Each byte is encoded as two hex characters in the OBD-II reply.
        String expectedFormat = "(?i)" + pid.mode01ResponsePrefix()
                + "[0-9A-F]{" + (pid.dataBytes() * 2) + "}";

        if (!hex.matches(expectedFormat)) {
            throw new IllegalArgumentException("Invalid RPM response : " + response);
        }

        int a = Integer.parseInt(hex.substring(4, 6), 16);
        int b = Integer.parseInt(hex.substring(6, 8), 16);

        // Standard OBD-II RPM formula; divide by 4.0 to keep decimal precision.
        return ((a * 256) + b) / 4.0;
    }
}