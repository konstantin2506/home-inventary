// Страница поиска.

async function renderSearchPage(el, q) {
  const text = (q.get('q') || '').trim();
  const archived = q.get('archived') === '1';
  const box = document.getElementById('q');
  if (box) box.value = text;

  el.innerHTML = `<div class="page-head"><h2>Поиск</h2>
      <label class="check"><input type="checkbox" id="s-archived"${archived ? ' checked' : ''}> Показывать списанные</label></div>
    <div id="s-body"></div>`;
  el.querySelector('#s-archived').onchange = e =>
    (location.hash = `#/search?q=${encodeURIComponent(text)}${e.target.checked ? '&archived=1' : ''}`);

  const body = el.querySelector('#s-body');
  if (!text) {
    body.innerHTML = '<div class="card muted">Введите запрос в строке сверху. Например: <b>GU10</b>, <b>35 мм</b>, <b>HEPA</b>, <b>M24</b>, название места или комнаты.</div>';
    return;
  }
  const r = await api.get(`/search?q=${encodeURIComponent(text)}&includeArchived=${archived}`);
  const items = r.items.length ? `<table class="table"><thead><tr><th>Вещь</th><th>Статус</th><th>Где лежит</th><th>Характеристики</th></tr></thead><tbody>
      ${r.items.map(i => `<tr><td><a href="#/item/${i.id}">${esc(i.name)}</a><div class="muted">${esc(itemTitle(i))}</div></td>
        <td>${badge(i.status)}</td><td>${esc(itemPlace(i)) || '<span class="muted">без места</span>'}</td>
        <td class="muted">${esc(Object.entries(i.specs || {}).map(([k, v]) => k + ': ' + v).join('; '))}</td></tr>`).join('')}
      </tbody></table>` : '<p class="muted">Вещей не найдено.</p>';
  const places = r.places.length ? `<ul class="plain">${r.places.map(p => `<li class="node">
      <span>${typeIcon(p.type)} <b>${esc(p.name)}</b> <span class="muted">${esc(typeLabel(p.type))} · ${esc(p.roomName)} › ${esc(p.path)}${p.note ? ' — ' + esc(p.note) : ''}</span></span>
      <a href="#/items?roomId=${p.roomId}">вещи комнаты →</a></li>`).join('')}</ul>` : '<p class="muted">Мест хранения не найдено.</p>';

  body.innerHTML = `<div class="card"><h3>Вещи (${r.items.length})</h3>${items}</div>
    <div class="card"><h3>Места хранения (${r.places.length})</h3>${places}</div>`;
}
