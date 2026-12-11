import { useContext } from "react";
import { Link, NavLink, Navigate, Outlet } from "react-router-dom";
import { setSession } from "../api";
import { Auth } from "../auth";
import { pretty } from "../shared";

export default function Shell() {
  const session = useContext(Auth);
  if (!session) return <Navigate to="/login" replace />;

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link className="brand" to="/stations">EV Network Operations</Link>
        <nav>
          <NavLink to="/stations">Stations</NavLink>
          {session.role === "OPERATOR" && <NavLink to="/reports">Operator report</NavLink>}
        </nav>
        <div className="account">
          <span>{pretty(session.role)}</span>
          <button onClick={() => setSession(null)}>Sign out</button>
        </div>
      </header>
      <main className="content"><Outlet /></main>
    </div>
  );
}
