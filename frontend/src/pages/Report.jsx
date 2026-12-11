import { useEffect, useState } from "react";
import { api } from "../api";
import { ErrorNotice, Loading, money, number } from "../shared";

export default function Report() {
  const [from, setFrom] = useState("2026-10-01");
  const [to, setTo] = useState("2026-10-31");
  const [range, setRange] = useState({ from: "2026-10-01", to: "2026-10-31" });
  const [rows, setRows] = useState([]);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    setBusy(true);
    setError(null);

    api(`/reports/operators?${new URLSearchParams(range)}`, {
      signal: controller.signal,
    })
      .then((result) => { if (active) setRows(result); })
      .catch((err) => {
        if (active && err.name !== "AbortError") setError(err);
      })
      .finally(() => { if (active) setBusy(false); });

    return () => { active = false; controller.abort(); };
  }, [range]);

  function submit(event) {
    event.preventDefault();
    if (!from || !to || from > to) {
      setError("Choose an end date on or after the start date.");
      return;
    }
    setRange({ from, to });
  }

  return (
    <>
      <div className="page-heading">
        <div>
          <h1>Operator report</h1>
          <p className="muted">Sessions, energy and revenue by operator.</p>
        </div>
      </div>

      <section className="panel">
        <form className="report-filters" onSubmit={submit}>
          <label>
            From
            <input
              type="date"
              required
              value={from}
              onChange={(event) => setFrom(event.target.value)}
            />
          </label>
          <label>
            To
            <input
              type="date"
              required
              value={to}
              onChange={(event) => setTo(event.target.value)}
            />
          </label>
          <button className="primary" disabled={busy}>Apply dates</button>
        </form>

        <div className="panel-message"><ErrorNotice error={error} /></div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Operator</th>
                <th className="right">Sessions</th>
                <th className="right">Energy (kWh)</th>
                <th className="right">Revenue (INR)</th>
                <th className="right">Average duration (min)</th>
              </tr>
            </thead>
            <tbody>
              {busy ? (
                <tr><td colSpan={5}><Loading /></td></tr>
              ) : rows.length ? (
                rows.map((row) => (
                  <tr className={row.total ? "total-row" : ""} key={`${row.operator}-${row.total}`}>
                    <td>{row.total ? "Total" : row.operator}</td>
                    <td className="right">{number(row.sessions)}</td>
                    <td className="right">{number(row.energyKwh)}</td>
                    <td className="right">{money(row.revenueInr)}</td>
                    <td className="right">{number(row.avgDurationMin)}</td>
                  </tr>
                ))
              ) : (
                <tr><td colSpan={5} className="empty">No sessions in this date range.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </>
  );
}
