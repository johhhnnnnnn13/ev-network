import { useContext, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api";
import { Auth } from "../auth";
import { ErrorNotice, Loading, LookupSelect, number, pretty, STATUSES } from "../shared";

const emptyFilters = { q: "", operator: "", connector: "", minKw: "", status: "" };

export default function Stations() {
  const session = useContext(Auth);
  const canEdit = session.role === "OPERATOR";
  const [filters, setFilters] = useState(emptyFilters);
  const [search, setSearch] = useState("");
  const [lookups, setLookups] = useState(null);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [sort, setSort] = useState("stationId");
  const [dir, setDir] = useState("asc");
  const [data, setData] = useState(null);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState(null);
  const [revision, setRevision] = useState(0);
  const [changing, setChanging] = useState(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setSearch(filters.q);
      setPage(1);
    }, 350);
    return () => clearTimeout(timer);
  }, [filters.q]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    api("/lookups", { signal: controller.signal })
      .then((result) => { if (active) setLookups(result); })
      .catch((err) => { if (active && err.name !== "AbortError") setError(err); });
    return () => { active = false; controller.abort(); };
  }, [revision]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    const params = new URLSearchParams({ page, pageSize, sort, dir });
    const selectedFilters = { ...filters, q: search };
    Object.entries(selectedFilters).forEach(([key, value]) => {
      if (value !== "") params.set(key, value);
    });

    setBusy(true);
    setError(null);
    api(`/stations?${params}`, { signal: controller.signal })
      .then((result) => { if (active) setData(result); })
      .catch((err) => { if (active && err.name !== "AbortError") setError(err); })
      .finally(() => { if (active) setBusy(false); });

    return () => { active = false; controller.abort(); };
  }, [search, filters.operator, filters.connector, filters.minKw, filters.status, page, pageSize, sort, dir, revision]);

  function updateFilter(key, value) {
    setFilters((current) => ({ ...current, [key]: value }));
    if (key !== "q") setPage(1);
  }

  function sortBy(key) {
    setDir(sort === key && dir === "asc" ? "desc" : "asc");
    setSort(key);
    setPage(1);
  }

  async function changeStatus(station, status) {
    setChanging(station.stationId);
    setError(null);
    try {
      await api(`/stations/${station.stationId}/status`, {
        method: "PATCH",
        body: { status },
      });
      setRevision((value) => value + 1);
    } catch (err) {
      setError(err);
    } finally {
      setChanging(null);
    }
  }

  function resetFilters() {
    setFilters(emptyFilters);
    setSearch("");
    setPage(1);
    setSort("stationId");
    setDir("asc");
  }

  const totalPages = Math.max(1, Math.ceil((data?.totalCount || 0) / pageSize));

  return (
    <>
      <div className="page-heading">
        <div>
          <h1>Charging stations</h1>
          <p className="muted">Search stations and check their status.</p>
        </div>
        {canEdit && <Link className="button primary" to="/stations/new">Add station</Link>}
      </div>

      <section className="panel">
        <div className="panel-heading">
          <h2>Station directory ({data?.totalCount ?? "…"})</h2>
          <button className="text-button" onClick={resetFilters}>Clear filters</button>
        </div>

        <div className="filters">
          <label>
            Name
            <input
              placeholder="Search by station name"
              maxLength={100}
              value={filters.q}
              onChange={(event) => updateFilter("q", event.target.value)}
            />
          </label>
          <LookupSelect label="Operator" values={lookups?.operators} value={filters.operator} onChange={(event) => updateFilter("operator", event.target.value)} />
          <LookupSelect label="Connector" values={lookups?.connectors} value={filters.connector} onChange={(event) => updateFilter("connector", event.target.value)} />
          <label>
            Minimum kW
            <input type="number" min="0" max="400" step="any" value={filters.minKw} onChange={(event) => updateFilter("minKw", event.target.value)} />
          </label>
          <LookupSelect label="Status" values={lookups?.statuses} value={filters.status} onChange={(event) => updateFilter("status", event.target.value)} />
        </div>

        <div className="panel-message"><ErrorNotice error={error} /></div>
        <div className="table-scroll" aria-busy={busy}>
          <table>
            <thead>
              <tr>
                {[["stationId", "Station ID"], ["name", "Name"], ["operator", "Operator"]].map(([key, label]) => (
                  <th key={key}>
                    <button onClick={() => sortBy(key)}>{label}{sort === key ? (dir === "asc" ? " ↑" : " ↓") : ""}</button>
                  </th>
                ))}
                <th>Connector</th>
                <th><button onClick={() => sortBy("powerKw")}>Power{sort === "powerKw" ? (dir === "asc" ? " ↑" : " ↓") : ""}</button></th>
                <th>Status</th>
                {canEdit && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {busy ? (
                <tr><td colSpan={canEdit ? 7 : 6}><Loading /></td></tr>
              ) : data?.items.length ? (
                data.items.map((station) => (
                  <tr key={station.stationId}>
                    <td>{station.stationId}</td>
                    <td>
                      {station.name}
                      <small className="coordinates">{station.latitude}, {station.longitude}</small>
                    </td>
                    <td>{station.operator}</td>
                    <td>{station.connectorType}</td>
                    <td>{number(station.powerKw)} kW</td>
                    <td>
                      {canEdit ? (
                        <select aria-label={`Status of ${station.stationId}`} value={station.status} disabled={changing === station.stationId} onChange={(event) => changeStatus(station, event.target.value)}>
                          {STATUSES.map((status) => <option key={status} value={status}>{pretty(status)}</option>)}
                        </select>
                      ) : pretty(station.status)}
                    </td>
                    {canEdit && <td><Link to={`/stations/${station.stationId}/edit`}>Edit</Link></td>}
                  </tr>
                ))
              ) : (
                <tr><td colSpan={canEdit ? 7 : 6} className="empty">No stations found.</td></tr>
              )}
            </tbody>
          </table>
        </div>

        <div className="pagination">
          <span>{data?.totalCount ? `${(page - 1) * pageSize + 1}–${Math.min(page * pageSize, data.totalCount)} of ${data.totalCount}` : "0 stations"}</span>
          <div>
            <label>Rows
              <select value={pageSize} onChange={(event) => { setPageSize(Number(event.target.value)); setPage(1); }}>
                {[10, 20, 50, 100].map((size) => <option key={size} value={size}>{size}</option>)}
              </select>
            </label>
            <button disabled={page <= 1 || busy} onClick={() => setPage((current) => current - 1)}>Previous</button>
            <span>Page {page} of {totalPages}</span>
            <button disabled={page >= totalPages || busy} onClick={() => setPage((current) => current + 1)}>Next</button>
          </div>
        </div>
      </section>
    </>
  );
}
