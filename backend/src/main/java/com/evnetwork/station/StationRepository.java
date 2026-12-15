package com.evnetwork.station;

import static com.evnetwork.station.StationDtos.*;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;

@Repository
public class StationRepository {
  private final NamedParameterJdbcTemplate jdbc;
  private static final String COLS =
      "station_id,name,operator,connector_type,power_kw,latitude,longitude,status,status_changed_at";
  private static final RowMapper<Station> MAPPER =
      (r, n) ->
          new Station(
              r.getString("station_id"),
              r.getString("name"),
              r.getString("operator"),
              r.getString("connector_type"),
              r.getBigDecimal("power_kw"),
              r.getBigDecimal("latitude"),
              r.getBigDecimal("longitude"),
              Status.valueOf(r.getString("status")),
              r.getTimestamp("status_changed_at").toInstant());

  public StationRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<Station> find(String id) {
    return jdbc
        .query("SELECT " + COLS + " FROM stations WHERE station_id=:id", Map.of("id", id), MAPPER)
        .stream()
        .findFirst();
  }

  public boolean connectorExists(String type) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM stations WHERE connector_type=:type)",
            Map.of("type", type),
            Boolean.class));
  }

  public Page list(
      String q,
      String operator,
      String connector,
      BigDecimal minKw,
      String status,
      String sort,
      String dir,
      int page,
      int size) {
    var p =
        new MapSqlParameterSource()
            .addValue("limit", size)
            .addValue("offset", ((long) page - 1) * size);
    var where = new StringBuilder(" WHERE true");
    if (q != null && !q.isBlank()) {
      where.append(" AND position(lower(:q) in lower(name)) > 0");
      p.addValue("q", q.trim());
    }
    if (operator != null && !operator.isBlank()) {
      where.append(" AND operator=:operator");
      p.addValue("operator", operator);
    }
    if (connector != null && !connector.isBlank()) {
      where.append(" AND connector_type=:connector");
      p.addValue("connector", connector);
    }
    if (minKw != null) {
      where.append(" AND power_kw>=:minKw");
      p.addValue("minKw", minKw);
    }
    if (status != null && !status.isBlank()) {
      where.append(" AND status=:status");
      p.addValue("status", status);
    }
    // Fixed fragments only. Raw request values never become SQL identifiers or direction text.
    String column =
        switch (sort) {
          case "name" -> "name";
          case "operator" -> "operator";
          case "powerKw" -> "power_kw";
          default -> "station_id";
        };
    String direction = "desc".equals(dir) ? " DESC" : " ASC";
    long count =
        Objects.requireNonNull(
            jdbc.queryForObject("SELECT count(*) FROM stations" + where, p, Long.class));
    var items =
        jdbc.query(
            "SELECT "
                + COLS
                + " FROM stations"
                + where
                + " ORDER BY "
                + column
                + direction
                + ", station_id ASC LIMIT :limit OFFSET :offset",
            p,
            MAPPER);
    return new Page(items, page, size, count);
  }

  public void create(Input s) {
    jdbc.update(
        "INSERT INTO stations(station_id,name,operator,connector_type,power_kw,latitude,longitude,status)"
            + " VALUES(:id,:name,:operator,:connector,:power,:lat,:lon,:status)",
        params(s));
  }

  public void update(Input s) {
    jdbc.update(
        "UPDATE stations SET"
            + " name=:name,operator=:operator,connector_type=:connector,power_kw=:power,latitude=:lat,longitude=:lon,status=:status,"
            + "status_changed_at=CASE WHEN status<>:status THEN CURRENT_TIMESTAMP ELSE status_changed_at END"
            + " WHERE station_id=:id",
        params(s));
  }

  public void status(String id, Status status) {
    jdbc.update(
        "UPDATE stations SET status=:status,status_changed_at=CURRENT_TIMESTAMP"
            + " WHERE station_id=:id AND status<>:status",
        Map.of("id", id, "status", status.name()));
  }

  public Lookups lookups() {
    return new Lookups(counts("operator"), counts("connector_type"), counts("status"));
  }

  private List<Count> counts(String fixedColumn) {
    return jdbc.query(
        "SELECT "
            + fixedColumn
            + " AS value,count(*) AS n FROM stations GROUP BY "
            + fixedColumn
            + " ORDER BY "
            + fixedColumn,
        Map.of(),
        (r, n) -> new Count(r.getString("value"), r.getLong("n")));
  }

  private MapSqlParameterSource params(Input s) {
    return new MapSqlParameterSource()
        .addValue("id", s.stationId())
        .addValue("name", s.name().trim())
        .addValue("operator", s.operator().trim())
        .addValue("connector", s.connectorType())
        .addValue("power", s.powerKw())
        .addValue("lat", s.latitude())
        .addValue("lon", s.longitude())
        .addValue("status", s.status().name());
  }
}
