// Вещи: список, карточка, форма. Единицы: размеры — мм, мощность — Вт, цена — ₽.

const CATEGORIES = [
  ['FURNITURE', 'Мебель'],
  ['APPLIANCE', 'Бытовая техника'],
  ['PLUMBING_FIXTURE', 'Сантехника'],
  ['LIGHTING', 'Освещение'],
  ['GADGET', 'Электроника и гаджеты'],
  ['CHARGER_PSU', 'Зарядки и блоки питания'],
  ['POWER_STRIP', 'Сетевые фильтры, удлинители'],
  ['CONSUMABLE_PART', 'Расходники и запчасти'],
  ['OTHER', 'Прочее'],
];
const STATUSES = [
  ['ACTIVE', 'Используется', 'ok'],
  ['SPARE', 'В запасе', 'accent'],
  ['BROKEN', 'Сломано', 'danger'],
  ['ARCHIVED', 'Списано', 'gray'],
];
// быстрые подсказки параметров под категорию
const SPEC_HINTS = {
  PLUMBING_FIXTURE: ['Картридж', 'Аэратор', 'Подводка', 'Резьба'],
  LIGHTING: ['Цоколь', 'Цветовая температура', 'Число ламп', 'Форма лампы'],
  CONSUMABLE_PART: ['Цоколь', 'Цветовая температура', 'Картридж', 'Фильтр', 'Батарейки', 'Резьба'],
  APPLIANCE: ['Фильтр', 'Батарейки', 'Напряжение'],
  GADGET: ['Батарейки', 'Разъём', 'Напряжение'],
  CHARGER_PSU: ['Разъём', 'Напряжение', 'Ток'],
  POWER_STRIP: ['Число розеток', 'Длина кабеля'],
  FURNITURE: ['Материал', 'Цвет'],
  OTHER: [],
};

const catLabel = c => (CATEGORIES.find(x => x[0] === c) || [c, c])[1];
const statusInfo = s => STATUSES.find(x => x[0] === s) || [s, s, 'gray'];
const badge = s => { const [, label, cls] = statusInfo(s); return `<span class="badge ${cls}">${esc(label)}</span>`; };
const fmtMoney = v => (v == null ? '' : Number(v).toLocaleString('ru-RU', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' ₽');
const fmtDims = i => ([i.widthMm, i.heightMm, i.depthMm].some(v => v != null)
  ? [i.widthMm, i.heightMm, i.depthMm].map(v => v ?? '—').join(' × ') + ' мм' : '');
const fmtDate = d => (d ? new Date(d + 'T00:00:00').toLocaleDateString('ru-RU') : '');
const itemPlace = i => [i.roomName, i.storagePath].filter(Boolean).join(' › ');
const itemTitle = i => [i.brand, i.model].filter(Boolean).join(' ');

// Комнаты и плоский список мест хранения (для выпадающих списков).
async function loadPlaces() {
  const rooms = await api.get('/rooms');
  const trees = await Promise.all(rooms.map(r => api.get(`/rooms/${r.id}/storage-tree`)));
  const units = [];
  rooms.forEach((r, idx) => {
    const walk = (nodes, path) => {
      for (const n of nodes) {
        const p = [...path, n.name];
        units.push({ id: n.id, roomId: r.id, roomName: r.name, type: n.type, name: n.name, path: p.join(' › ') });
        walk(n.children, p);
      }
    };
    walk(trees[idx], []);
  });
  return { rooms, units };
}
const placeLabel = u => `${u.roomName} › ${u.path}`;

// ------------------------------------------------------------------ список

async function renderItemsPage(el, q) {
  const rooms = await api.get('/rooms');
  const f = {
    roomId: q.get('roomId') || '', category: q.get('category') || '', status: q.get('status') || '',
    unplaced: q.get('unplaced') === '1', archived: q.get('archived') === '1',
  };
  const page = Number(q.get('page') || 0);
  const p = new URLSearchParams({ page, size: 20 });
  if (f.roomId) p.set('roomId', f.roomId);
  if (f.category) p.set('category', f.category);
  if (f.status) p.set('status', f.status);
  if (f.unplaced) p.set('unplaced', 'true');
  if (f.archived) p.set('includeArchived', 'true');
  const data = await api.get('/items?' + p);

  const opts = (list, sel, all) => `<option value="">${all}</option>` +
    list.map(([v, l]) => `<option value="${esc(v)}"${v === sel ? ' selected' : ''}>${esc(l)}</option>`).join('');

  el.innerHTML = `
    <div class="page-head"><h2>Вещи</h2><a class="btn primary" href="#/add">+ Добавить вещь</a></div>
    <div class="card filters">
      <select data-f="roomId">${opts(rooms.map(r => [r.id, r.name]), f.roomId, 'Все комнаты')}</select>
      <select data-f="category">${opts(CATEGORIES, f.category, 'Все категории')}</select>
      <select data-f="status">${opts(STATUSES.map(s => [s[0], s[1]]), f.status, 'Все статусы')}</select>
      <label class="check"><input type="checkbox" data-f="unplaced"${f.unplaced ? ' checked' : ''}> Без места</label>
      <label class="check"><input type="checkbox" data-f="archived"${f.archived ? ' checked' : ''}> Показывать списанные</label>
    </div>
    <div class="card">${data.content.length ? `
      <table class="table"><thead><tr><th>Вещь</th><th>Категория</th><th>Статус</th><th>Где лежит</th><th>Мощность</th></tr></thead><tbody>
      ${data.content.map(i => `<tr>
        <td><a href="#/item/${i.id}">${esc(i.name)}</a><div class="muted">${esc(itemTitle(i))}</div></td>
        <td>${esc(catLabel(i.category))}</td><td>${badge(i.status)}</td>
        <td>${esc(itemPlace(i)) || '<span class="muted">без места</span>'}</td>
        <td>${i.powerWatts != null ? i.powerWatts + ' Вт' : ''}</td></tr>`).join('')}
      </tbody></table>` : '<p class="muted">Ничего не найдено.</p>'}
      <div class="pager">
        <span class="muted">Всего: ${data.totalElements}</span>
        ${data.totalPages > 1 ? `<span>
          <button class="btn" data-page="${page - 1}"${page <= 0 ? ' disabled' : ''}>←</button>
          ${page + 1} / ${data.totalPages}
          <button class="btn" data-page="${page + 1}"${page + 1 >= data.totalPages ? ' disabled' : ''}>→</button></span>` : ''}
      </div>
    </div>`;

  const go = extra => {
    const n = new URLSearchParams();
    el.querySelectorAll('[data-f]').forEach(c => {
      if (c.type === 'checkbox') { if (c.checked) n.set(c.dataset.f, '1'); }
      else if (c.value) n.set(c.dataset.f, c.value);
    });
    Object.entries(extra || {}).forEach(([k, v]) => n.set(k, v));
    location.hash = '#/items' + (n.toString() ? '?' + n : '');
  };
  el.querySelectorAll('[data-f]').forEach(c => (c.onchange = () => go()));
  el.querySelectorAll('[data-page]').forEach(b => (b.onclick = () => go({ page: b.dataset.page })));
}

// ------------------------------------------------------------------ карточка

async function renderItemCard(el, id) {
  const i = await api.get('/items/' + id);
  const row = (label, value) => (value ? `<tr><th>${esc(label)}</th><td>${value}</td></tr>` : '');
  const specs = Object.entries(i.specs || {});

  el.innerHTML = `
    <div class="page-head">
      <div><a href="#/items" class="muted">← Все вещи</a><h2>${esc(i.name)}</h2>
        <span class="muted">${esc(itemTitle(i))}</span></div>
      <div class="node-actions">
        <a class="btn" href="#/item/${i.id}/edit">Изменить</a>
        <button class="btn danger" data-act="del">Удалить</button>
      </div>
    </div>
    ${i.detachedFromName ? `<div class="card notice">Осталось от: <b>${esc(i.detachedFromName)}</b></div>` : ''}
    <div class="card">
      <div class="status-row">${badge(i.status)}
        <label>Статус:
          <select data-act="status">${STATUSES.map(s => `<option value="${s[0]}"${s[0] === i.status ? ' selected' : ''}>${esc(s[1])}</option>`).join('')}</select>
        </label></div>
      <table class="kv">
        ${row('Категория', esc(catLabel(i.category)))}
        ${row('Где лежит', esc(itemPlace(i)))}
        ${row('Точное положение', esc(i.locationNote))}
        ${row('Габариты (Ш × В × Г)', esc(fmtDims(i)))}
        ${row('Мощность', i.powerWatts != null ? i.powerWatts + ' Вт' : '')}
        ${row('Подключено к', esc(i.powerUnitName))}
        ${row('Дата покупки', esc(fmtDate(i.purchaseDate)))}
        ${row('Цена', esc(fmtMoney(i.price)))}
        ${row('Магазин', esc(i.store))}
        ${row('Гарантия до', esc(fmtDate(i.warrantyUntil)))}
        ${row('Ссылка', i.productUrl ? `<a href="${esc(i.productUrl)}" target="_blank" rel="noopener noreferrer">${esc(i.productUrl)}</a>` : '')}
      </table>
    </div>
    <div class="card"><h3>Характеристики</h3>
      ${specs.length ? `<table class="kv">${specs.map(([k, v]) => `<tr><th>${esc(k)}</th><td>${esc(v)}</td></tr>`).join('')}</table>`
        : '<p class="muted">Параметры не заданы.</p>'}
    </div>`;

  el.querySelector('[data-act="status"]').onchange = async e => {
    try {
      await api.post(`/items/${id}/status`, { status: e.target.value });
      toast('Статус изменён');
      renderItemCard(el, id);
    } catch (err) { toast(err.message, true); }
  };
  el.querySelector('[data-act="del"]').onclick = async () => {
    const ok = await confirmModal({
      title: `Удалить «${i.name}»?`,
      html: '<p>Вещь будет удалена безвозвратно. Если она больше не нужна, но память о ней полезна, лучше сменить статус на «Списано».</p>',
    });
    if (!ok) return;
    try { await api.del('/items/' + id); toast('Вещь удалена'); location.hash = '#/items'; }
    catch (err) { toast(err.message, true); }
  };
}

// ------------------------------------------------------------------ форма

const num = v => (v === '' ? null : Number(v));
const txt = v => (v.trim() === '' ? null : v.trim());
const fld = (label, name, control, hint) =>
  `<label class="field"><span>${esc(label)}</span>${control}` +
  (hint ? `<small class="muted">${esc(hint)}</small>` : '') +
  `<small class="field-error" data-err="${name}" hidden></small></label>`;
const inp = (name, val, type = 'text', extra = '') =>
  `<input name="${name}" type="${type}" value="${esc(val ?? '')}" ${extra}>`;
const specRow = (k = '', v = '') =>
  `<div class="spec-row"><input class="spec-k" list="spec-hints" placeholder="Параметр" value="${esc(k)}">` +
  `<input class="spec-v" placeholder="Значение" value="${esc(v)}">` +
  `<button type="button" class="icon-btn" data-spec-del title="Убрать">✕</button></div>`;

async function renderItemForm(el, id) {
  const [item, places] = await Promise.all([id ? api.get('/items/' + id) : null, loadPlaces()]);
  const i = item || { category: 'OTHER', status: 'ACTIVE', specs: {} };
  const selOpts = (list, sel) => list.map(([v, l]) => `<option value="${esc(v)}"${v === sel ? ' selected' : ''}>${esc(l)}</option>`).join('');
  const powerUnits = places.units.filter(u => u.type === 'POWER_STRIP');

  el.innerHTML = `
    <div class="page-head"><div><a href="#/items" class="muted">← Все вещи</a>
      <h2>${id ? 'Изменить вещь' : 'Новая вещь'}</h2></div></div>
    <form id="item-form" class="card form-grid">
      <p class="form-error wide" hidden></p>
      ${fld('Название', 'name', inp('name', i.name, 'text', 'required'))}
      ${fld('Бренд', 'brand', inp('brand', i.brand))}
      ${fld('Модель', 'model', inp('model', i.model))}
      ${fld('Категория', 'category', `<select name="category">${selOpts(CATEGORIES, i.category)}</select>`)}
      ${fld('Статус', 'status', `<select name="status">${selOpts(STATUSES.map(s => [s[0], s[1]]), i.status)}</select>`)}
      ${fld('Комната', 'roomId', `<select name="roomId"><option value="">— не указана —</option>${selOpts(places.rooms.map(r => [r.id, r.name]), i.roomId)}</select>`)}
      ${fld('Место хранения', 'storageUnitId', '<select name="storageUnitId"></select>')}
      ${fld('Точное положение', 'locationNote', inp('locationNote', i.locationNote), 'Например: «лежит в дальнем углу»')}
      ${fld('Ширина, мм', 'widthMm', inp('widthMm', i.widthMm, 'number', 'min="0"'))}
      ${fld('Высота, мм', 'heightMm', inp('heightMm', i.heightMm, 'number', 'min="0"'))}
      ${fld('Глубина, мм', 'depthMm', inp('depthMm', i.depthMm, 'number', 'min="0"'))}
      ${fld('Мощность, Вт', 'powerWatts', inp('powerWatts', i.powerWatts, 'number', 'min="0"'))}
      ${fld('Подключено к (узел питания)', 'powerUnitId',
        `<select name="powerUnitId"><option value="">— не подключено —</option>${selOpts(powerUnits.map(u => [u.id, placeLabel(u)]), i.powerUnitId)}</select>`,
        powerUnits.length ? '' : 'Сначала создайте место типа «Узел питания» (пилот, розетка, цоколь).')}
      ${fld('Дата покупки', 'purchaseDate', inp('purchaseDate', i.purchaseDate, 'date'))}
      ${fld('Цена, ₽', 'price', inp('price', i.price, 'number', 'min="0" step="0.01"'))}
      ${fld('Магазин', 'store', inp('store', i.store))}
      ${fld('Гарантия до', 'warrantyUntil', inp('warrantyUntil', i.warrantyUntil, 'date'))}
      <div class="wide">${fld('Ссылка на товар', 'productUrl', inp('productUrl', i.productUrl, 'url'))}</div>

      <div class="wide"><h3>Характеристики</h3>
        <datalist id="spec-hints"></datalist>
        <div id="spec-rows"></div>
        <div class="chips" id="spec-chips"></div>
        <button type="button" class="btn" id="spec-add">+ Параметр</button>
        <small class="field-error" data-err="specs" hidden></small>
      </div>
      <div class="actions wide">
        <a class="btn" href="${id ? '#/item/' + id : '#/items'}">Отмена</a>
        <button class="btn primary">${id ? 'Сохранить' : 'Добавить'}</button>
      </div>
    </form>`;

  const form = el.querySelector('#item-form');
  const roomSel = form.elements.roomId, placeSel = form.elements.storageUnitId, catSel = form.elements.category;

  const refreshPlaces = (keep) => {
    const list = places.units.filter(u => !roomSel.value || u.roomId === roomSel.value);
    placeSel.innerHTML = '<option value="">— без места —</option>' +
      list.map(u => `<option value="${u.id}">${esc(roomSel.value ? u.path : placeLabel(u))}</option>`).join('');
    if (keep && list.some(u => u.id === keep)) placeSel.value = keep;
  };
  refreshPlaces(i.storageUnitId);
  roomSel.onchange = () => refreshPlaces(placeSel.value);
  placeSel.onchange = () => {
    const u = places.units.find(x => x.id === placeSel.value);
    if (u && roomSel.value !== u.roomId) { roomSel.value = u.roomId; refreshPlaces(u.id); }
  };

  const rows = form.querySelector('#spec-rows');
  const entries = Object.entries(i.specs || {});
  rows.innerHTML = entries.map(([k, v]) => specRow(k, v)).join('');
  const refreshHints = () => {
    const hints = SPEC_HINTS[catSel.value] || [];
    form.querySelector('#spec-hints').innerHTML = hints.map(h => `<option value="${esc(h)}">`).join('');
    form.querySelector('#spec-chips').innerHTML = hints.map(h =>
      `<button type="button" class="chip" data-hint="${esc(h)}">+ ${esc(h)}</button>`).join('');
  };
  refreshHints();
  catSel.onchange = refreshHints;
  const addSpec = (k = '') => {
    rows.insertAdjacentHTML('beforeend', specRow(k, ''));
    rows.lastElementChild.querySelector(k ? '.spec-v' : '.spec-k').focus();
  };
  form.querySelector('#spec-add').onclick = () => addSpec();
  form.onclick = e => {
    const del = e.target.closest('[data-spec-del]');
    if (del) del.closest('.spec-row').remove();
    const chip = e.target.closest('[data-hint]');
    if (chip) addSpec(chip.dataset.hint);
  };

  form.onsubmit = async e => {
    e.preventDefault();
    form.querySelectorAll('.field-error').forEach(x => (x.hidden = true));
    const general = form.querySelector('.form-error');
    general.hidden = true;
    const v = n => form.elements[n].value;
    const specs = {};
    rows.querySelectorAll('.spec-row').forEach(r => {
      const k = r.querySelector('.spec-k').value.trim(), val = r.querySelector('.spec-v').value.trim();
      if (k && val) specs[k] = val;
    });
    const payload = {
      name: v('name').trim(), brand: txt(v('brand')), model: txt(v('model')),
      category: v('category'), status: v('status'),
      roomId: txt(v('roomId')), storageUnitId: txt(v('storageUnitId')), locationNote: txt(v('locationNote')),
      widthMm: num(v('widthMm')), heightMm: num(v('heightMm')), depthMm: num(v('depthMm')),
      powerWatts: num(v('powerWatts')), powerUnitId: txt(v('powerUnitId')),
      purchaseDate: txt(v('purchaseDate')), price: num(v('price')), store: txt(v('store')),
      warrantyUntil: txt(v('warrantyUntil')), productUrl: txt(v('productUrl')), specs,
    };
    try {
      const saved = id ? await api.put('/items/' + id, payload) : await api.post('/items', payload);
      toast(id ? 'Вещь сохранена' : 'Вещь добавлена');
      location.hash = '#/item/' + saved.id;
    } catch (err) {
      let shown = false;
      for (const [name, msg] of Object.entries(err.fieldErrors || {})) {
        const t = form.querySelector(`[data-err="${name}"]`);
        if (t) { t.textContent = msg; t.hidden = false; shown = true; }
      }
      if (!shown) { general.textContent = err.message; general.hidden = false; }
      form.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  };
}
