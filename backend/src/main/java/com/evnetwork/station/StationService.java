package com.evnetwork.station;

import static com.evnetwork.station.StationDtos.*;

import com.evnetwork.common.ApiException;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StationService {
  private final StationRepository stations;

  public StationService(StationRepository stations) {
    this.stations = stations;
  }

  @Transactional(
      readOnly = true,
      isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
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
    if (page < 1) throw ApiException.bad("page", "Must be at least 1");
    if (size < 1 || size > 100) throw ApiException.bad("pageSize", "Must be between 1 and 100");
    if (!Set.of("stationId", "name", "operator", "powerKw").contains(sort))
      throw ApiException.bad("sort", "Use stationId, name, operator or powerKw");
    if (!Set.of("asc", "desc").contains(dir)) throw ApiException.bad("dir", "Use asc or desc");
    if (minKw != null && (minKw.signum() < 0 || minKw.compareTo(new BigDecimal("400")) > 0))
      throw ApiException.bad("minKw", "Must be between 0 and 400");
    if (status != null && !status.isBlank()) {
      try {
        Status.valueOf(status);
      } catch (IllegalArgumentException e) {
        throw ApiException.bad("status", "Use AVAILABLE, IN_USE or OFFLINE");
      }
    }
    return stations.list(q, operator, connector, minKw, status, sort, dir, page, size);
  }

  public Station get(String id) {
    return stations.find(id).orElseThrow(ApiException::missing);
  }

  @Transactional
  public Station create(Input input) {
    if (stations.find(input.stationId()).isPresent())
      throw ApiException.conflict("stationId", "Station ID already exists");
    checkConnector(input);
    stations.create(input);
    return get(input.stationId());
  }

  @Transactional
  public Station update(String id, Input input) {
    get(id);
    if (!id.equals(input.stationId()))
      throw ApiException.bad("stationId", "Station ID cannot be changed");
    checkConnector(input);
    stations.update(input);
    return get(id);
  }

  @Transactional
  public Station status(String id, Status status) {
    get(id);
    stations.status(id, status);
    return get(id);
  }

  public Lookups lookups() {
    return stations.lookups();
  }

  private void checkConnector(Input input) {
    if (!stations.connectorExists(input.connectorType()))
      throw ApiException.bad("connectorType", "Choose an existing connector type");
  }
}
