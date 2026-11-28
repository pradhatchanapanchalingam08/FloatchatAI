package com.floatchat.backend.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvRowParserTest {

    private static final String HEADER = "wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu";

    @Test
    void parsesValidRowAndBomHeader() {
        var h = CsvRowParser.parseHeader("\uFEFF" + HEADER);
        var r = CsvRowParser.parseRow(h, "2900007,3,2025-04-12,13.1,80.4,50,51.0,28.4,33.9");
        assertThat(r.wmoId()).isEqualTo("2900007");
        assertThat(r.temperature()).isEqualTo(28.4);
    }

    @Test
    void derivesPressureWhenColumnAbsent() {
        var h = CsvRowParser.parseHeader("wmo_id,cycle,date,latitude,longitude,depth_m,temperature_c,salinity_psu");
        assertThat(CsvRowParser.parseRow(h, "1,1,2025-01-01,10,80,100,20,34").pressure()).isEqualTo(101.9);
    }

    @Test
    void rejectsOutOfRangeAndMalformedRows() {
        var h = CsvRowParser.parseHeader(HEADER);
        assertThatThrownBy(() -> CsvRowParser.parseRow(h, "1,1,2025-01-01,13,80,10,10,99,34")).hasMessageContaining("temperature_c");
        assertThatThrownBy(() -> CsvRowParser.parseRow(h, "1,1,01/02/2025,13,80,10,10,20,34")).hasMessageContaining("ISO");
        assertThatThrownBy(() -> CsvRowParser.parseRow(h, "1,x,2025-01-01,13,80,10,10,20,34")).hasMessageContaining("not a valid number");
    }

    @Test
    void rejectsHeaderMissingRequiredColumns() {
        assertThatThrownBy(() -> CsvRowParser.parseHeader("wmo_id,date")).hasMessageContaining("Missing required");
    }
}
