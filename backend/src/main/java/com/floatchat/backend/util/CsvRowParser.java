package com.floatchat.backend.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Parser + validator for the FloatChat ARGO import format (one measurement level per line):
 *
 *   wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu
 *
 * pressure_dbar is optional (derived from depth when absent). Quoted fields are supported.
 * Physical-range checks reject corrupt rows instead of silently importing them.
 */
public final class CsvRowParser {

    private CsvRowParser() {}

    public record Row(String wmoId, int cycle, LocalDate date, double lat, double lon,
                      double depth, double pressure, double temperature, double salinity) {}

    public record Header(Map<String, Integer> index) {}

    private static final Set<String> REQUIRED = Set.of(
            "wmo_id", "cycle", "date", "latitude", "longitude", "depth_m", "temperature_c", "salinity_psu");

    public static Header parseHeader(String line) {
        if (line == null || line.isBlank()) throw new IllegalArgumentException("The file is empty.");
        List<String> cols = split(stripBom(line));
        Map<String, Integer> idx = new HashMap<>();
        for (int i = 0; i < cols.size(); i++) idx.put(cols.get(i).trim().toLowerCase(Locale.ROOT), i);
        List<String> missing = REQUIRED.stream().filter(c -> !idx.containsKey(c)).sorted().toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Missing required column(s): " + String.join(", ", missing)
                    + ". Expected header: wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu");
        }
        return new Header(idx);
    }

    /** @throws IllegalArgumentException with a human-readable reason when the row is invalid. */
    public static Row parseRow(Header h, String line) {
        List<String> f = split(line);
        try {
            String wmo = get(h, f, "wmo_id");
            if (wmo.isEmpty() || wmo.length() > 20) throw new IllegalArgumentException("wmo_id is empty or too long");
            int cycle = Integer.parseInt(get(h, f, "cycle"));
            if (cycle < 0) throw new IllegalArgumentException("cycle must be >= 0");
            LocalDate date = LocalDate.parse(get(h, f, "date"));
            double lat = num(h, f, "latitude");
            double lon = num(h, f, "longitude");
            double depth = num(h, f, "depth_m");
            double temp = num(h, f, "temperature_c");
            double sal = num(h, f, "salinity_psu");
            double pressure = h.index().containsKey("pressure_dbar") && !get(h, f, "pressure_dbar").isEmpty()
                    ? num(h, f, "pressure_dbar") : Math.round(depth * 1.019 * 10.0) / 10.0;

            range("latitude", lat, -90, 90);
            range("longitude", lon, -180, 180);
            range("depth_m", depth, 0, 7000);
            range("pressure_dbar", pressure, 0, 7500);
            range("temperature_c", temp, -3, 45);
            range("salinity_psu", sal, 0, 45);
            return new Row(wmo, cycle, date, lat, lon, depth, pressure, temp, sal);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a valid number (" + e.getMessage() + ")");
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("date must be ISO yyyy-MM-dd");
        }
    }

    private static String get(Header h, List<String> f, String col) {
        Integer i = h.index().get(col);
        if (i == null || i >= f.size()) throw new IllegalArgumentException("missing value for " + col);
        return f.get(i).trim();
    }

    private static double num(Header h, List<String> f, String col) {
        String v = get(h, f, col);
        if (v.isEmpty()) throw new IllegalArgumentException("missing value for " + col);
        double d = Double.parseDouble(v);
        if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException(col + " is not finite");
        return d;
    }

    private static void range(String name, double v, double lo, double hi) {
        if (v < lo || v > hi) throw new IllegalArgumentException(name + " " + v + " outside [" + lo + ", " + hi + "]");
    }

    private static String stripBom(String s) {
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    /** Splits one CSV line, honouring double-quoted fields and "" escapes. */
    static List<String> split(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else quoted = false;
                } else cur.append(c);
            } else if (c == '"') quoted = true;
            else if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        out.add(cur.toString());
        return out;
    }
}
