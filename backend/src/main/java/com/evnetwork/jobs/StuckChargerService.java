package com.evnetwork.jobs;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StuckChargerService {
  private final JdbcTemplate jdbc;

  public StuckChargerService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Transactional
  public int runOnce() {
    // The database connection holds this transaction-scoped lock through commit/rollback.
    // Every API replica uses the same lock ID. A crashed process releases it automatically.
    if (!Boolean.TRUE.equals(
        jdbc.queryForObject("SELECT pg_try_advisory_xact_lock(724019031)", Boolean.class)))
      return -1;
    // Also suppress a second replica arriving just after the first run has committed.
    if (Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM job_runs WHERE started_at > CURRENT_TIMESTAMP - INTERVAL"
                + " '5 minutes' AND outcome='SUCCESS')",
            Boolean.class))) return -1;
    Instant start = Instant.now();
    int count =
        jdbc.update(
            "UPDATE stations SET"
                + " status='OFFLINE',status_changed_at=CURRENT_TIMESTAMP WHERE"
                + " status='IN_USE' AND status_changed_at < CURRENT_TIMESTAMP - INTERVAL '4"
                + " hours'");
    jdbc.update(
        "INSERT INTO job_runs(started_at,ended_at,stations_changed,outcome)"
            + " VALUES(?,?,?,'SUCCESS')",
        Timestamp.from(start),
        Timestamp.from(Instant.now()),
        count);
    return count;
  }

  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
  public void recordFailure(Instant start) {
    jdbc.update(
        "INSERT INTO job_runs(started_at,ended_at,stations_changed,outcome) VALUES(?,?,0,'FAILED')",
        Timestamp.from(start),
        Timestamp.from(Instant.now()));
  }
}
