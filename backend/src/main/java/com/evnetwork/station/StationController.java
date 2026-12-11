package com.evnetwork.station;

import static com.evnetwork.station.StationDtos.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StationController {
  private final StationService stations;

  public StationController(StationService stations) {
    this.stations = stations;
  }

  @GetMapping("/stations")
  public Page list(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String operator,
      @RequestParam(required = false) String connector,
      @RequestParam(required = false) BigDecimal minKw,
      @RequestParam(required = false) String status,
      @RequestParam(defaultValue = "stationId") String sort,
      @RequestParam(defaultValue = "asc") String dir,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {
    return stations.list(q, operator, connector, minKw, status, sort, dir, page, pageSize);
  }

  @GetMapping("/stations/{id}")
  public Station get(@PathVariable String id) {
    return stations.get(id);
  }

  @GetMapping("/lookups")
  public Lookups lookups() {
    return stations.lookups();
  }

  @PostMapping("/stations")
  public ResponseEntity<Station> create(@Valid @RequestBody Input input) {
    var station = stations.create(input);
    return ResponseEntity.created(URI.create("/api/stations/" + station.stationId())).body(station);
  }

  @PutMapping("/stations/{id}")
  public Station update(@PathVariable String id, @Valid @RequestBody Input input) {
    return stations.update(id, input);
  }

  @PatchMapping("/stations/{id}/status")
  public Station status(@PathVariable String id, @Valid @RequestBody StatusInput input) {
    return stations.status(id, input.status());
  }
}
