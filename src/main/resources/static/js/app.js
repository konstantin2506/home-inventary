// Роутер по хэшу. Новые страницы регистрируются в `routes`.
const routes = {
  '/':       async el => { el.innerHTML = '<div class="card"><h2>Квартира</h2><p class="muted">Комнаты появятся на Этапе 2.</p></div>'; },
  '/add':    async el => { el.innerHTML = '<div class="card"><h2>Добавить вещь</h2><p class="muted">Этап 3 и 7.</p></div>'; },
  '/search': async el => { el.innerHTML = '<div class="card"><h2>Поиск</h2><p class="muted">Этап 6.</p></div>'; },
};

async function render() {
  const el = document.getElementById('app');
  const path = (location.hash.replace(/^#/, '') || '/').split('?')[0];
  const page = routes[path];
  if (!page) {
    el.innerHTML = '<div class="card">Страница не найдена</div>';
    return;
  }
  try {
    await page(el);
  } catch (e) {
    el.innerHTML = `<div class="card">Ошибка: ${esc(e.message)}</div>`;
  }
}

window.addEventListener('hashchange', render);
window.addEventListener('DOMContentLoaded', async () => {
  render();
  try { await api.get('/ping'); } catch { toast('Нет связи с сервером', true); }
});
