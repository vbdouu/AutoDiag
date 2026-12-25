package org.obdpeek.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PidDefinitionTest {

    @ParameterizedTest
    @CsvSource({
            "ENGINE_LOAD, 04, %, 1",
            "COOLANT_TEMPERATURE, 05, °C, 1",
            "INTAKE_MANIFOLD_PRESSURE, 0B, kPa, 1",
            "ENGINE_RPM, 0C, rpm, 2",
            "VEHICLE_SPEED, 0D, km/h, 1",
            "INTAKE_AIR_TEMPERATURE, 0F, °C, 1",
            "MASS_AIR_FLOW, 10, g/s, 2",
            "THROTTLE_POSITION, 11, %, 1",
            "FUEL_RAIL_PRESSURE, 23, kPa, 2",
            "CONTROL_MODULE_VOLTAGE, 42, V, 2"
    })
    void shouldDescribeMeasurement(PidDefinition pid, String hexCode,
                                   String unit, int dataBytes) {

        assertEquals(Integer.parseInt(hexCode, 16), pid.code());
        assertEquals(unit, pid.unit());
        assertEquals(dataBytes, pid.dataBytes());
        assertEquals("01" + hexCode, pid.mode01Command());
        assertEquals("41" + hexCode, pid.mode01ResponsePrefix());
        assertEquals(Optional.of(pid), PidDefinition.fromCode(pid.code()));
        assertFalse(pid.displayName().isBlank());
    }

    @Test
    void shouldContainTenUniqueCodes() {
        assertEquals(10, PidDefinition.values().length);

        assertEquals(10L, Arrays.stream(PidDefinition.values())
                .mapToInt(PidDefinition::code)
                .distinct()
                .count());
    }

    @Test
    void shouldNotFindUnknownMeasurement() {
        assertTrue(PidDefinition.fromCode(0xFF).isEmpty());
    }
}