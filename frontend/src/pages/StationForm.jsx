import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api } from "../api";
import { ErrorNotice, Loading, pretty, STATUSES } from "../shared";
export default function StationForm() {
  const { id } = useParams(),
    navigate = useNavigate(),
    editing = Boolean(id);
  const [values, setValues] = useState({
      stationId: "",
      name: "",
      operator: "",
      connectorType: "",
      powerKw: "",
      latitude: "",
      longitude: "",
      status: "AVAILABLE",
    }),
    [lookups, setLookups] = useState(null),
    [loading, setLoading] = useState(true),
    [saving, setSaving] = useState(false),
    [error, setError] = useState(null),
    [fields, setFields] = useState({});
  useEffect(() => {
    const c = new AbortController();
    Promise.all([
      api("/lookups", { signal: c.signal }),
      editing
        ? api(`/stations/${id}`, { signal: c.signal })
        : Promise.resolve(null),
    ])
      .then(([l, s]) => {
        setLookups(l);
        if (s)
          setValues({
            stationId: s.stationId,
            name: s.name,
            operator: s.operator,
            connectorType: s.connectorType,
            powerKw: s.powerKw,
            latitude: s.latitude,
            longitude: s.longitude,
            status: s.status,
          });
        setLoading(false);
      })
      .catch((e) => {
        if (e.name !== "AbortError") {
          setError(e);
          setLoading(false);
        }
      });
    return () => c.abort();
  }, [id, editing]);
  function change(key, value) {
    setValues((v) => ({ ...v, [key]: value }));
    setFields((f) => ({ ...f, [key]: undefined }));
  }
  function validate() {
    const f = {};
    if (!/^EV[0-9]{3}$/.test(values.stationId))
      f.stationId = "Use EV followed by exactly 3 digits";
    for (const [key, max] of [
      ["name", 100],
      ["operator", 100],
    ])
      if (!values[key].trim() || values[key].length > max)
        f[key] = `Required; maximum ${max} characters`;
    if (!lookups?.connectors.some((x) => x.value === values.connectorType))
      f.connectorType = "Choose an existing connector type";
    if (!STATUSES.includes(values.status)) f.status = "Choose a valid status";
    for (const [key, min, max, places] of [
      ["powerKw", 1, 400, 2],
      ["latitude", -90, 90, 8],
      ["longitude", -180, 180, 8],
    ]) {
      const v = String(values[key]);
      if (
        v.trim() === "" ||
        !Number.isFinite(Number(v)) ||
        Number(v) < min ||
        Number(v) > max
      )
        f[key] = `Enter a number from ${min} to ${max}`;
      else if ((v.split(".")[1] || "").length > places)
        f[key] = `Maximum ${places} decimal places`;
    }
    return f;
  }
  async function submit(e) {
    e.preventDefault();
    const f = validate();
    setFields(f);
    if (Object.keys(f).length) return;
    setSaving(true);
    setError(null);
    try {
      const body = {
        ...values,
        powerKw: Number(values.powerKw),
        latitude: Number(values.latitude),
        longitude: Number(values.longitude),
      };
      await api(editing ? `/stations/${id}` : "/stations", {
        method: editing ? "PUT" : "POST",
        body,
      });
      navigate("/stations");
    } catch (e) {
      setError(e);
      setFields(e.fields || {});
    } finally {
      setSaving(false);
    }
  }
  function field(key, label, props = {}) {
    return (
      <label>
        {label}
        <input
          {...props}
          value={values[key]}
          aria-invalid={!!fields[key]}
          aria-describedby={fields[key] ? `${key}-error` : undefined}
          onChange={(e) => change(key, e.target.value)}
        />
        {fields[key] && (
          <small id={`${key}-error`} className="field-error">
            {fields[key]}
          </small>
        )}
      </label>
    );
  }
  return (
    <>
      <Link className="back-link" to="/stations">
        ← Back to stations
      </Link>
      <div className="page-heading">
        <div>
          <h1>{editing ? "Edit station" : "Add a charging station"}</h1>
        </div>
      </div>
      <section className="panel form-panel">
        <ErrorNotice error={error} />
        {loading ? (
          <Loading />
        ) : !lookups ? (
          <p>
            Station details could not be loaded. Return to the directory and try
            again.
          </p>
        ) : (
          <form onSubmit={submit} noValidate>
            <h2>Station details</h2>
            <div className="form-grid">
              {field("stationId", "Station ID", {
                placeholder: "EV081",
                readOnly: editing,
              })}
              {field("name", "Station name", {
                maxLength: 100,
                placeholder: "e.g. Chennai Central Hub",
              })}
              {field("operator", "Operator", {
                maxLength: 100,
                placeholder: "Operator name",
                list: "operator-options",
              })}
              <datalist id="operator-options">
                {lookups.operators.map((o) => (
                  <option key={o.value} value={o.value} />
                ))}
              </datalist>
              <label>
                Connector type
                <select
                  aria-label="Connector type"
                  value={values.connectorType}
                  aria-invalid={!!fields.connectorType}
                  onChange={(e) => change("connectorType", e.target.value)}
                >
                  <option value="">Choose connector</option>
                  {lookups.connectors.map((x) => (
                    <option key={x.value}>{x.value}</option>
                  ))}
                </select>
                {fields.connectorType && (
                  <small className="field-error">{fields.connectorType}</small>
                )}
              </label>
              <label>
                Status
                <select
                  aria-label="Status"
                  value={values.status}
                  aria-invalid={!!fields.status}
                  onChange={(e) => change("status", e.target.value)}
                >
                  <option value="">Choose status</option>
                  {STATUSES.map((status) => (
                    <option key={status} value={status}>{pretty(status)}</option>
                  ))}
                </select>
                {fields.status && (
                  <small className="field-error">{fields.status}</small>
                )}
              </label>
              {field("powerKw", "Power (kW)", {
                type: "number",
                min: 1,
                max: 400,
                step: "0.01",
              })}
              <div className="form-spacer" />
              {field("latitude", "Latitude", {
                type: "number",
                min: -90,
                max: 90,
                step: "any",
              })}
              {field("longitude", "Longitude", {
                type: "number",
                min: -180,
                max: 180,
                step: "any",
              })}
            </div>
            <div className="form-actions">
              <Link className="button" to="/stations">
                Cancel
              </Link>
              <button className="primary" disabled={saving}>
                {saving
                  ? "Saving…"
                  : editing
                    ? "Save changes"
                    : "Create station"}
              </button>
            </div>
          </form>
        )}
      </section>
    </>
  );
}
