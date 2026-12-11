export function apiBase() {
  if (import.meta.env.VITE_API_URL) return import.meta.env.VITE_API_URL.replace(/\/$/, '');
  const host = window.location.hostname;
  if (host === 'localhost' || host === '127.0.0.1') return '';
  return `http://${host}:8080`;
}

export function media(path) {
  if (!path) return '';
  if (path.startsWith('http')) return path;
  return `${apiBase()}${path}`;
}

export function money(value) {
  const number = Number(value || 0);
  return `${new Intl.NumberFormat('bs-BA', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(number)} KM`;
}

export function nameOf(entity, lang) {
  if (!entity) return '';
  if (lang === 'en' && entity.nameEn) return entity.nameEn;
  return entity.nameBs || '';
}

export function textOf(entity, lang, field) {
  if (!entity) return '';
  if (lang === 'en' && entity[`${field}En`]) return entity[`${field}En`];
  return entity[`${field}Bs`] || '';
}

export async function api(path, options = {}) {
  const headers = { ...(options.headers || {}) };
  const token = localStorage.getItem('token');
  if (token && options.auth !== false) headers.Authorization = `Bearer ${token}`;
  let body = options.body;
  if (body && !(body instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(body);
  }
  const response = await fetch(`${apiBase()}${path}`, { method: options.method || 'GET', headers, body });
  const text = await response.text();
  let data = null;
  if (text) {
    try { data = JSON.parse(text); } catch { data = { message: text }; }
  }
  if (response.status === 401 && options.auth !== false) {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.dispatchEvent(new Event('auth-lost'));
  }
  if (!response.ok) {
    const error = new Error(data?.message || 'Greška');
    error.code = data?.code;
    error.status = response.status;
    throw error;
  }
  return data;
}
