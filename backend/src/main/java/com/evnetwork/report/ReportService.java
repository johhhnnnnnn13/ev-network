package com.evnetwork.report;

import com.evnetwork.common.ApiException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
  private final ReportRepository repository;

  public ReportService(ReportRepository repository) {
    this.repository = repository;
  }

  public List<ReportRepository.Row> operators(LocalDate from, LocalDate to) {
    if (from.isAfter(to)) throw ApiException.bad("to", "Must be on or after from");
    if (from.getYear() < 1 || to.getYear() > 9998)
      throw ApiException.bad("to", "Dates must be between years 0001 and 9998");
    return repository.operators(from, to);
  }
}
