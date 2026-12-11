package com.evnetwork.report;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportRepository {
  public record Row(
      String operator,
      long sessions,
      BigDecimal energyKwh,
      BigDecimal revenueInr,
      BigDecimal avgDurationMin,
      boolean total) {}

  private final JdbcTemplate jdbc;

  public ReportRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Row> operators(LocalDate from, LocalDate to) {
    // The total average is computed from all sessions, never by averaging operator averages.
    return jdbc.query(
        """
SELECT CASE WHEN GROUPING(s.operator)=1 THEN 'TOTAL' ELSE s.operator END AS operator,
       COUNT(*) AS sessions, COALESCE(SUM(c.energy_kwh),0) AS energy_kwh,
       COALESCE(SUM(c.amount_inr),0) AS revenue_inr,
       ROUND(COALESCE(AVG(EXTRACT(EPOCH FROM (c.end_time-c.start_time))/60),0),2) AS avg_duration,
       GROUPING(s.operator)=1 AS is_total
FROM charging_sessions c JOIN stations s ON s.station_id=c.station_id
WHERE c.start_time >= ? AND c.start_time < ?
GROUP BY GROUPING SETS ((s.operator),())
ORDER BY is_total, operator
""",
        (r, n) ->
            new Row(
                r.getString("operator"),
                r.getLong("sessions"),
                r.getBigDecimal("energy_kwh"),
                r.getBigDecimal("revenue_inr"),
                r.getBigDecimal("avg_duration"),
                r.getBoolean("is_total")),
        Timestamp.valueOf(from.atStartOfDay()),
        Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
  }
}
