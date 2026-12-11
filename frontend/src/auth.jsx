import React, { useEffect, useState, useContext, createContext } from "react";
import { Navigate, Outlet } from "react-router-dom";
import { getSession, setSession } from "./api";
export const Auth = createContext(null);
export function AuthProvider({ children }) {
  const [session, update] = useState(getSession);
  useEffect(() => {
    const listener = () => update(getSession());
    window.addEventListener("auth-changed", listener);
    return () => window.removeEventListener("auth-changed", listener);
  }, []);
  useEffect(() => {
    if (!session) return;
    const timer = setTimeout(
      () => setSession(null),
      Math.max(0, new Date(session.expiresAt) - Date.now()),
    );
    return () => clearTimeout(timer);
  }, [session]);
  return <Auth.Provider value={session}>{children}</Auth.Provider>;
}
export function OperatorOnly() {
  return useContext(Auth)?.role === "OPERATOR" ? (
    <Outlet />
  ) : (
    <Navigate to="/stations" replace />
  );
}
