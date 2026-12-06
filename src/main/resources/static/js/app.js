// Роутер по хэшу. Каждый маршрут: [регулярка пути, обработчик(el, query, [совпадения])].
const UUID_RE = '([0-9a-fA-F-]{36})';
const routes = [
  [/^\/$/,                          el => renderHome(el)],
  [/^\/items$/,                     (el, q) => renderItemsPage(el, q)],
  [new RegExp(`^/item/${UUID_RE}$`),      (el, q, m) => renderItemCard(el, m[1])],
  [new RegExp(`^/item/${UUID_RE}/edit$`), (el, q, m) => renderItemForm(el, m[1])],
  [/^\/add$/,                       el => renderItemForm(el, null)],
  [/^\/search$/,                    async el => { el.innerHTML = '<div class="card"><h2>Поиск</h2><p class="muted">Этап 6.</p></div>'; }],
];

async function render() {
  const el = document.getElementById('app');
  const [path, query = ''] = (location.hash.replace(/^#/, '') || '/').split('?');
  for (const [re, handler] of routes) {
    const m = path.match(re);
    if (!m) continue;
    try {
      await handler(el, new URLSearchParams(query), m);
    } catch (e) {
      el.innerHTML = `<div class="card">Ошибка: ${esc(e.message)}</div>`;
    }
    return;
  }
  el.innerHTML = '<div class="card">Страница не найдена</div>';
}

window.addEventListener('hashchange', render);
window.addEventListener('DOMContentLoaded', async () => {
  render();
  try { await api.get('/ping'); } catch { toast('Нет связи с сервером', true); }
});
