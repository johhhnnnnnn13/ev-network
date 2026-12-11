import React from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { AuthProvider, OperatorOnly } from "./auth";
import "./styles.css";
import Login from "./pages/Login";
import Shell from "./pages/Shell";
import Stations from "./pages/Stations";
import StationForm from "./pages/StationForm";
import Report from "./pages/Report";
function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route element={<Shell />}>
            <Route path="/stations" element={<Stations />} />
            <Route element={<OperatorOnly />}>
              <Route path="/stations/new" element={<StationForm />} />
              <Route path="/stations/:id/edit" element={<StationForm />} />
              <Route path="/reports" element={<Report />} />
            </Route>
          </Route>
          <Route path="*" element={<Navigate to="/stations" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
