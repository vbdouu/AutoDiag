package org.obdpeek.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

// Metadata for the Mode 01 measurements selected for OBDPeek.
public enum PidDefinition {

    ENGINE_LOAD(0x04, "Calculated engine load", "%", 1),
    COOLANT_TEMPERATURE(0x05, "Engine coolant temperature", "°C", 1),
    INTAKE_MANIFOLD_PRESSURE(0x0B, "Intake manifold absolute pressure", "kPa", 1),
    ENGINE_RPM(0x0C, "Engine RPM", "rpm", 2),
    VEHICLE_SPEED(0x0D, "Vehicle speed", "km/h", 1),
    INTAKE_AIR_TEMPERATURE(0x0F, "Intake air temperature", "°C", 1),
    MASS_AIR_FLOW(0x10, "Mass air flow", "g/s", 2),
    THROTTLE_POSITION(0x11, "Absolute throttle position", "%", 1),
    FUEL_RAIL_PRESSURE(0x23, "Fuel rail gauge pressure", "kPa", 2),
    CONTROL_MODULE_VOLTAGE(0x42, "Control module voltage", "V", 2);

    private final int code;
    private final String displayName;
    private final String unit;
    private final int dataBytes;

    PidDefinition(int code, String displayName, String unit, int dataBytes) {
        this.code = code;
        this.displayName = displayName;
        this.unit = unit;
        this.dataBytes = dataBytes;
    }

    public int code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public String unit() {
        return unit;
    }

    public int dataBytes() {
        return dataBytes;
    }

    public String mode01Command() {
        // Use Locale.ROOT so protocol formatting never depends on OS locale settings.
        return String.format(Locale.ROOT, "01%02X", code);
    }

    public String mode01ResponsePrefix() {
        return String.format(Locale.ROOT, "41%02X", code);
    }

    public static Optional<PidDefinition> fromCode(int code) {
        // Empty means OBDPeek does not catalog this PID, not that the vehicle lacks it.
        return Arrays.stream(values())
                .filter(pid -> pid.code == code)
                .findFirst();
    }
}