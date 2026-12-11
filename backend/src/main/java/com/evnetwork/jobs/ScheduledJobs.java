package com.evnetwork.jobs;

import java.time.Instant;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class ScheduledJobs {
  private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);
  private final StuckChargerService service;

  public ScheduledJobs(StuckChargerService service) {
    this.service = service;
  }

  @Scheduled(cron = "0 */5 * * * *", zone = "Asia/Kolkata")
  public void run() {
    var start = Instant.now();
    try {
      int changed = service.runOnce();
      if (changed >= 0) log.info("Stuck charger job changed {} stations", changed);
    } catch (Exception e) {
      log.error("Stuck charger job failed", e);
      try {
        service.recordFailure(start);
      } catch (Exception audit) {
        log.error("Could not record failed job", audit);
      }
    }
  }
}
