const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

function token() {
  return localStorage.getItem('jwt');
}

async function request(method, path, body) {
  const headers = { 'Content-Type': 'application/json' };
  const t = token();
  if (t) headers.Authorization = `Bearer ${t}`;
  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return null;
  const text = await res.text();
  const json = text ? JSON.parse(text) : null;
  if (!res.ok) {
    if (res.status === 401 && path !== '/api/auth/login' && path !== '/api/auth/register') {
      localStorage.removeItem('jwt');
      localStorage.removeItem('user');
      if (location.pathname !== '/login') location.href = '/login';
    }
    const message = json?.detail || json?.title || `HTTP ${res.status}`;
    const err = new Error(message);
    err.status = res.status;
    err.problem = json;
    throw err;
  }
  return json;
}

export const api = {
  register: (payload) => request('POST', '/api/auth/register', payload),
  login:    (payload) => request('POST', '/api/auth/login', payload),
  me:       ()        => request('GET',  '/api/auth/me'),
  slots:    (q = '')  => request('GET',  `/api/slots${q}`),
  book:     (payload) => request('POST', '/api/appointments', payload),
  list:     ()        => request('GET',  '/api/appointments'),
  get:      (id)      => request('GET',  `/api/appointments/${id}`),
  history:  (id)      => request('GET',  `/api/appointments/${id}/history`),
  cancel:   (id)      => request('DELETE', `/api/appointments/${id}`),
  pay:      (id, payload) => request('POST', `/api/appointments/${id}/payment`, payload),
  payment:  (id)      => request('GET',  `/api/appointments/${id}/payment`),
  payments: ()        => request('GET',  '/api/payments'),

  // doctor / admin
  doctors:         ()             => request('GET',    '/api/doctors'),
  doctorSlots:     (id)           => request('GET',    `/api/admin/doctors/${id}/slots`),
  doctorAppts:     (id)           => request('GET',    `/api/admin/doctors/${id}/appointments`),
  createSlot:      (payload)      => request('POST',   '/api/admin/slots', payload),
  deleteSlot:      (id)           => request('DELETE', `/api/admin/slots/${id}`),
};
