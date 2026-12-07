const API_BASE = import.meta.env.VITE_API_BASE || '';

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
    ...options,
  });
  if (!res.ok) {
    const text = await res.text().catch(() => '');
    throw new Error(text || `HTTP ${res.status} on ${path}`);
  }
  const contentType = res.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    return res.json();
  }
  return res.text();
}

export const api = {
  getDashboard: () => request('/api/dashboard'),
  getSuites: () => request('/api/tests'),
  startRun: (payload) => request('/api/tests/run', { method: 'POST', body: JSON.stringify(payload) }),
  getRunStatus: (id) => request(`/api/tests/status/${encodeURIComponent(id)}`),
  stopRun: (id) => request(`/api/tests/stop/${encodeURIComponent(id)}`, { method: 'POST' }),
  getHealings: () => request('/api/healing'),
  getHealingById: (id) => request(`/api/healing/${encodeURIComponent(id)}`),
  approveHealing: (id) => request(`/api/healing/${encodeURIComponent(id)}/approve`, { method: 'POST' }),
  rejectHealing: (id) => request(`/api/healing/${encodeURIComponent(id)}/reject`, { method: 'POST' }),
  getReports: () => request('/api/reports'),
  getReportById: (id) => request(`/api/reports/${encodeURIComponent(id)}`),
  getSettings: () => request('/api/settings'),
  updateSettings: (settings) => request('/api/settings', { method: 'PUT', body: JSON.stringify(settings) }),
  getRecentEvents: () => request('/api/events/recent'),
  screenshotUrl: (fileName) => fileName ? `${API_BASE}/files/screenshots/${encodeURIComponent(fileName)}` : '',
  htmlReportUrl: (runId) => `${API_BASE}/api/reports/${encodeURIComponent(runId)}/html`,
  sseUrl: () => `${API_BASE}/api/events`,
};
