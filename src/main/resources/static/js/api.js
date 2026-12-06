// Тонкий клиент для REST API. Ошибки приходят в формате ApiError.
const api = {
  async request(method, url, body) {
    const opts = { method, headers: {} };
    if (body !== undefined) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(body);
    }
    const res = await fetch('/api' + url, opts);
    if (res.status === 204) return null;
    const data = await res.json().catch(() => null);
    if (!res.ok) {
      const err = new Error((data && data.message) || 'Ошибка ' + res.status);
      err.status = res.status;
      err.fieldErrors = (data && data.fieldErrors) || {};
      throw err;
    }
    return data;
  },
  get:  (url)       => api.request('GET', url),
  post: (url, body) => api.request('POST', url, body ?? {}),
  put:  (url, body) => api.request('PUT', url, body ?? {}),
  del:  (url)       => api.request('DELETE', url),
};

function toast(message, isError = false) {
  const el = document.getElementById('toast');
  el.textContent = message;
  el.className = 'toast' + (isError ? ' error' : '');
  el.hidden = false;
  clearTimeout(toast._t);
  toast._t = setTimeout(() => (el.hidden = true), 3500);
}

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g,
    c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
