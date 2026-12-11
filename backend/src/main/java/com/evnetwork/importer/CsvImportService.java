package com.evnetwork.importer;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.Timestamp;
import java.time.*;
import java.time.format.*;
import java.util.*;
import org.apache.commons.csv.*;
import org.slf4j.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CsvImportService {
  private static final Logger log = LoggerFactory.getLogger(CsvImportService.class);
  private static final DateTimeFormatter TIME =
      DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);
  private final JdbcTemplate jdbc;

  public CsvImportService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public record Summary(
      String file, int rowsRead, int rowsImported, int rowsSkipped, Map<String, Integer> reasons) {}

  private static class Tally {
    final String file;
    int read, imported;
    final Map<String, Integer> reasons = new LinkedHashMap<>();

    Tally(String file) {
      this.file = file;
    }

    void skip(String id, String reason) {
      reasons.merge(reason, 1, Integer::sum);
      log.warn("IMPORT file={} row={} id={} skipped: {}", file, read, id, reason);
    }

    Summary summary() {
      return new Summary(file, read, imported, read - imported, reasons);
    }
  }

  private static class InvalidRow extends RuntimeException {
    InvalidRow(String reason) {
      super(reason);
    }
  }

  @Transactional(rollbackFor = Exception.class)
  public List<Summary> reload(Path directory) throws IOException {
    // Serialize imports with each other and writes/jobs; readers retain the previous committed
    // snapshot.
    jdbc.execute("LOCK TABLE stations, charging_sessions IN EXCLUSIVE MODE");
    jdbc.update("DELETE FROM charging_sessions");
    jdbc.update("DELETE FROM stations");
    var stations = loadStations(directory.resolve("ev_stations_raw.csv"));
    var sessions = loadSessions(directory.resolve("charging_sessions.csv"));
    var summaries = List.of(stations, sessions);
    summaries.forEach(
        s ->
            log.info(
                "IMPORT SUMMARY {} read={} imported={} skipped={} reasons={}",
                s.file(),
                s.rowsRead(),
                s.rowsImported(),
                s.rowsSkipped(),
                s.reasons()));
    return summaries;
  }

  private Summary loadStations(Path path) throws IOException {
    var t = new Tally(path.getFileName().toString());
    var ids = new HashSet<String>();
    try (var parser =
        open(
            path,
            List.of(
                "station_id",
                "name",
                "operator",
                "connector_type",
                "power_kw",
                "latitude",
                "longitude"))) {
      for (var row : parser) {
        t.read++;
        String id = cell(row, "station_id");
        try {
          if (!id.matches("EV[0-9]{3}")) fail("invalid station_id");
          if (ids.contains(id)) fail("duplicate station_id");
          var lat = number(row, "latitude", 8);
          var lon = number(row, "longitude", 8);
          between(lat, "latitude", -90, 90);
          between(lon, "longitude", -180, 180);
          var power = number(row, "power_kw", 2);
          between(power, "power_kw", 1, 400);
          String name = cell(row, "name");
          if (name.isBlank()) name = "Unnamed Station";
          if (name.length() > 100) fail("name too long");
          String operator = required(row, "operator", 100),
              connector = required(row, "connector_type", 40);
          jdbc.update(
              "INSERT INTO"
                  + " stations(station_id,name,operator,connector_type,power_kw,latitude,longitude)"
                  + " VALUES(?,?,?,?,?,?,?)",
              id,
              name,
              operator,
              connector,
              power,
              lat,
              lon);
          ids.add(id);
          t.imported++;
        } catch (InvalidRow e) {
          t.skip(id, e.getMessage());
        }
      }
    }
    return t.summary();
  }

  private Summary loadSessions(Path path) throws IOException {
    var t = new Tally(path.getFileName().toString());
    var stations =
        new HashSet<>(jdbc.queryForList("SELECT station_id FROM stations", String.class));
    var ids = new HashSet<String>();
    try (var parser =
        open(
            path,
            List.of(
                "session_id",
                "station_id",
                "start_time",
                "end_time",
                "energy_kwh",
                "amount_inr"))) {
      for (var row : parser) {
        t.read++;
        String id = cell(row, "session_id");
        try {
          required(row, "session_id", 40);
          if (ids.contains(id)) fail("duplicate session_id");
          if (!stations.contains(cell(row, "station_id"))) fail("unknown station_id");
          var start = time(row, "start_time");
          var end = time(row, "end_time");
          if (!end.isAfter(start)) fail("end_time must be after start_time");
          var energy = number(row, "energy_kwh", 4);
          if (energy.signum() <= 0) fail("energy_kwh must be positive");
          if (energy.precision() - energy.scale() > 10) fail("energy_kwh too large");
          var amount = number(row, "amount_inr", 2);
          if (amount.signum() < 0) fail("amount_inr must not be negative");
          if (amount.precision() - amount.scale() > 12) fail("amount_inr too large");
          jdbc.update(
              "INSERT INTO"
                  + " charging_sessions(session_id,station_id,start_time,end_time,energy_kwh,amount_inr)"
                  + " VALUES(?,?,?,?,?,?)",
              id,
              cell(row, "station_id"),
              Timestamp.valueOf(start),
              Timestamp.valueOf(end),
              energy,
              amount);
          ids.add(id);
          t.imported++;
        } catch (InvalidRow e) {
          t.skip(id, e.getMessage());
        }
      }
    }
    return t.summary();
  }

  private CSVParser open(Path path, List<String> headers) throws IOException {
    var parser =
        CSVFormat.DEFAULT
            .builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setTrim(true)
            .get()
            .parse(Files.newBufferedReader(path, StandardCharsets.UTF_8));
    if (!parser.getHeaderNames().equals(headers)) {
      parser.close();
      throw new IOException("Unexpected CSV headers in " + path.getFileName());
    }
    return parser;
  }

  private static String cell(CSVRecord row, String field) {
    return row.isSet(field) ? row.get(field).trim() : "";
  }

  private static String required(CSVRecord row, String field, int max) {
    String value = cell(row, field);
    if (value.isEmpty() || value.length() > max) fail("invalid " + field);
    return value;
  }

  private static BigDecimal number(CSVRecord row, String field, int scale) {
    try {
      var value = new BigDecimal(cell(row, field));
      value.setScale(scale, java.math.RoundingMode.UNNECESSARY);
      return value;
    } catch (NumberFormatException | ArithmeticException e) {
      throw new InvalidRow("invalid " + field);
    }
  }

  private static void between(BigDecimal n, String field, int min, int max) {
    if (n.compareTo(BigDecimal.valueOf(min)) < 0 || n.compareTo(BigDecimal.valueOf(max)) > 0)
      fail(field + " out of range");
  }

  private static LocalDateTime time(CSVRecord row, String field) {
    try {
      var date = LocalDateTime.parse(cell(row, field), TIME);
      if (date.getYear() < 1 || date.getYear() > 9998) fail("invalid " + field);
      return date;
    } catch (DateTimeParseException e) {
      throw new InvalidRow("invalid " + field);
    }
  }

  private static void fail(String reason) {
    throw new InvalidRow(reason);
  }
}
