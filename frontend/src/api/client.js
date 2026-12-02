// Access token lives only in memory. Refresh cookie is managed by the browser.
let accessToken = null;
let refreshPromise = null;

export class ApiError extends Error {
  constructor(status, data) {
    super(data.message || `Ошибка запроса (${status})`);
    this.status = status;
    this.fields = data.fields || {};
  }
}

async function readResponse(response, blob = false) {
  if (!response.ok) {
    const data = await response.json().catch(() => ({}));
    throw new ApiError(response.status, data);
  }
  if (response.status === 204) return null;
  return blob ? response.blob() : response.json();
}

async function authRequest(path, body) {
  const csrf = await fetch('/api/auth/csrf', { credentials: 'include' }).then(readResponse);
  const response = await fetch(`/api/auth/${path}`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
    body: body ? JSON.stringify(body) : undefined,
  });
  return readResponse(response);
}

export async function refresh() {
  // Several expired requests share one refresh, so rotation happens only once.
  if (!refreshPromise) {
    refreshPromise = authRequest('refresh')
      .then((data) => {
        accessToken = data.accessToken;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

export async function login(username, password) {
  const data = await authRequest('login', { username, password });
  accessToken = data.accessToken;
  return api('/auth/me');
}

export async function logout() {
  await authRequest('logout');
  accessToken = null;
}

export function clearSession() {
  accessToken = null;
}

export async function api(path, { method = 'GET', body, blob = false } = {}, retry = true) {
  const headers = {};
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  const multipart = body instanceof FormData;
  if (body && !multipart) headers['Content-Type'] = 'application/json';
  const response = await fetch(`/api${path}`, {
    method,
    headers,
    credentials: 'include',
    body: body ? (multipart ? body : JSON.stringify(body)) : undefined,
  });
  if (response.status === 401 && retry) {
    try {
      await refresh();
    } catch (error) {
      accessToken = null;
      window.dispatchEvent(new Event('session-expired'));
      throw error;
    }
    return api(path, { method, body, blob }, false);
  }
  return readResponse(response, blob);
}

export function query(values) {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== '' && value !== null && value !== undefined) params.set(key, value);
  }
  return params.toString();
}

export async function download(path, filename) {
  const blob = await api(path, { blob: true });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
