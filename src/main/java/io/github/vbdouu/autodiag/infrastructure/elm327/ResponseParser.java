package io.github.vbdouu.autodiag.infrastructure.elm327;

import java.util.ArrayList;
import java.util.List;

// Cleans raw ELM327 text output into a list of useful response lines.
public class ResponseParser {

    // Extracts meaningful response lines from a raw ELM327 output.
    public List<String> parse(String rawResponse, String command) {
        String response = rawResponse.trim();

        // Remove the trailing ELM327 prompt character ('>').
        if (response.endsWith(">")) {
            response = response.substring(0, response.length() - 1);
        }

        // Normalize line endings to '\n' before splitting.
        response = response.replace("\r\n", "\n")
                .replace("\r", "\n");

        List<String> lines = new ArrayList<>();

        for (String line : response.split("\n")) {
            String cleaned = line.trim();

            // Skip empty lines and the echoed command.
            if (cleaned.isEmpty() || cleaned.equalsIgnoreCase(command.trim())) {
                continue;
            }

            lines.add(cleaned);
        }

        return lines;
    }
}