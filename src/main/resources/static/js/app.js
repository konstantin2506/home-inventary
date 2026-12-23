// Роутер по хэшу. Каждый маршрут: [регулярка пути, обработчик(el, query, [совпадения])].
const UUID_RE = '([0-9a-fA-F-]{36})';
const routes = [
  [/^\/$/,                          el => renderHome(el)],
  [new RegExp(`^/place/${UUID_RE}$`),     (el, q, m) => renderPlacePage(el, m[1])],
  [new RegExp(`^/group/${UUID_RE}$`),     (el, q, m) => renderGroupPage(el, m[1])],
  [/^\/backup$/,                    el => renderBackupPage(el)],
  [/^\/items$/,                     (el, q) => renderItemsPage(el, q)],
  [new RegExp(`^/item/${UUID_RE}$`),      (el, q, m) => renderItemCard(el, m[1])],
  [new RegExp(`^/item/${UUID_RE}/edit$`), (el, q, m) => renderItemForm(el, m[1])],
  [/^\/add$/,                       (el, q) => renderAddPage(el, q)],
  [/^\/search$/,                    (el, q) => renderSearchPage(el, q)],
];

async function render() {
  const el = document.getElementById('app');
  const [path, query = ''] = (location.hash.replace(/^#/, '') || '/').split('?');
  document.querySelectorAll('.topbar nav a').forEach(l => {
    const to = l.getAttribute('href').slice(1);
    l.classList.toggle('active', to === '/' ? path === '/' : path.startsWith(to.replace(/s$/, '')));
  });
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
  document.getElementById('search-form').addEventListener('submit', e => {
    e.preventDefault();
    const text = document.getElementById('q').value.trim();
    location.hash = '#/search' + (text ? '?q=' + encodeURIComponent(text) : '');
  });
  render();
  try { await api.get('/ping'); } catch { toast('Нет связи с сервером', true); }
});
