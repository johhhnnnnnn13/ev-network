const KEY = "ev-network-session";
export function getSession() {
  try {
    const data = JSON.parse(sessionStorage.getItem(KEY));
    if (data?.token && new Date(data.expiresAt) > new Date()) return data;
  } catch {}
  sessionStorage.removeItem(KEY);
  return null;
}
export function setSession(value) {
  if (value) sessionStorage.setItem(KEY, JSON.stringify(value));
  else sessionStorage.removeItem(KEY);
  window.dispatchEvent(new Event("auth-changed"));
}
export class ApiError extends Error {
  constructor(message, status, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}
export async function api(path, { body, ...options } = {}) {
  const session = getSession();
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: {
      ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
      ...(session ? { Authorization: `Bearer ${session.token}` } : {}),
    },
    ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
  });
  const data = await response
    .json()
    .catch(() => ({ message: "The server returned an unreadable response" }));
  if (!response.ok) {
    if (response.status === 401 && path !== "/auth/login") setSession(null);
    throw new ApiError(
      data.message || "Request failed",
      response.status,
      data.fields,
    );
  }
  return data;
}
