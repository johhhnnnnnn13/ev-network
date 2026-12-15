package com.evnetwork.station;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class StationDtos {
  private StationDtos() {}

  public enum Status {
    AVAILABLE,
    IN_USE,
    OFFLINE
  }

  public record Station(
      String stationId,
      String name,
      String operator,
      String connectorType,
      BigDecimal powerKw,
      BigDecimal latitude,
      BigDecimal longitude,
      Status status,
      Instant statusChangedAt) {}

  public record Input(
      @NotBlank @Pattern(regexp = "EV[0-9]{3}", message = "Use EV followed by exactly 3 digits")
          String stationId,
      @NotBlank @Size(max = 100) String name,
      @NotBlank @Size(max = 100) String operator,
      @NotBlank @Size(max = 40) String connectorType,
      @NotNull @DecimalMin("1") @DecimalMax("400") @Digits(integer = 3, fraction = 2)
          BigDecimal powerKw,
      @NotNull @DecimalMin("-90") @DecimalMax("90") @Digits(integer = 3, fraction = 8)
          BigDecimal latitude,
      @NotNull @DecimalMin("-180") @DecimalMax("180") @Digits(integer = 3, fraction = 8)
          BigDecimal longitude,
      @NotNull Status status) {}

  public record StatusInput(@NotNull Status status) {}

  public record Page(List<Station> items, int page, int pageSize, long totalCount) {}

  public record Count(String value, long count) {}

  public record Lookups(List<Count> operators, List<Count> connectors, List<Count> statuses) {}
}
