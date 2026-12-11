import { useContext, useState } from "react";
import { Navigate } from "react-router-dom";
import { api, setSession } from "../api";
import { Auth } from "../auth";
import { ErrorNotice } from "../shared";

export default function Login() {
  const session = useContext(Auth);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  if (session) return <Navigate to="/stations" replace />;

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      setSession(await api("/auth/login", {
        method: "POST",
        body: { username, password },
      }));
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login-page">
      <form className="login-form" onSubmit={submit}>
        <h1>EV Network Operations</h1>
        <p>Sign in to view and manage charging stations.</p>
        <ErrorNotice error={error} />
        <label>
          Username
          <input autoComplete="username" required maxLength={50} value={username} onChange={(event) => setUsername(event.target.value)} />
        </label>
        <label>
          Password
          <input type="password" autoComplete="current-password" required maxLength={100} value={password} onChange={(event) => setPassword(event.target.value)} />
        </label>
        <button className="primary wide" disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
        <p className="demo-logins">
          Demo accounts: <code>viewer / Viewer@123</code> and <code>operator / Operator@123</code>.
        </p>
      </form>
    </main>
  );
}
