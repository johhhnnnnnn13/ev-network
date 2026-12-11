export const STATUSES = ["AVAILABLE", "IN_USE", "OFFLINE"];
export const pretty = (s) =>
  s
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/^./, (x) => x.toUpperCase());
export const number = (n) =>
  Number(n).toLocaleString("en-IN", { maximumFractionDigits: 2 });
export const money = (n) =>
  new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" }).format(
    n,
  );

export function ErrorNotice({ error }) {
  return error ? (
    <div className="notice error" role="alert">
      {error.message || error}
    </div>
  ) : null;
}

export function Loading() {
  return (
    <div className="loading" role="status">
      Loading network data…
    </div>
  );
}
export function LookupSelect({
  label,
  values = [],
  value,
  onChange,
  all = "All",
}) {
  return (
    <label>
      {label}
      <select aria-label={label} value={value} onChange={onChange}>
        <option value="">{all}</option>
        {values.map((x) => (
          <option key={x.value} value={x.value}>
            {pretty(x.value)} ({x.count})
          </option>
        ))}
      </select>
    </label>
  );
}
