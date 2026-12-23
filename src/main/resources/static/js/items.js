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
        units.push({ id: n.id, roomId: r.id, roomName: r.name, type: n.type, name: n.name, path: p.join(' › '), note: n.note, max: n.maxPowerWatts });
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
  const match = i => (!f.roomId || i.roomId === f.roomId) && (!f.category || i.category === f.category)
    && (!f.status || i.status === f.status) && (!f.unplaced || !i.storageUnitId)
    && (f.archived || f.status === 'ARCHIVED' || i.status !== 'ARCHIVED');
  const groups = groupItems(await allItems('&includeArchived=true')).filter(g => g.some(match));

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
    <div class="card">${groups.length ? `
      <table class="table"><thead><tr><th>Вещь</th><th>Категория</th><th>Сколько и в каком статусе</th><th>Где лежит</th></tr></thead><tbody>
      ${groups.map(g => {
        const i = g.find(match);
        const places = [...new Set(g.filter(u => u.status !== 'ARCHIVED').map(u => itemPlace(u) || 'без места'))];
        return `<tr><td><a href="#/${g.length > 1 ? 'group' : 'item'}/${i.id}">${esc(i.name)}</a>${g.length > 1 ? ` <b>× ${g.length}</b>` : ''}
          <div class="muted">${esc(itemTitle(i))}</div></td><td>${esc(catLabel(i.category))}</td>
          <td>${countsHtml(g)}</td><td>${esc(places.join('; '))}</td></tr>`;
      }).join('')}
      </tbody></table>` : '<p class="muted">Ничего не найдено.</p>'}</div>`;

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
}

// ------------------------------------------------------------------ карточка

const isOut = s => s === 'BROKEN' || s === 'ARCHIVED';
const LINK_LABELS = { BUNDLE_ACCESSORY: 'Комплектный аксессуар', COMPATIBLE_PART: 'Совместимый расходник/деталь' };

function briefSpecs(specs) {
  return Object.entries(specs || {}).slice(0, 3).map(([k, v]) => `${k}: ${v}`).join(', ');
}

function linkListHtml(list, empty, kind, specs) {
  if (!list.length) return `<p class="muted">${esc(empty)}</p>`;
  return `<ul class="plain">${list.map(l => `<li class="node">
    <span>${kind === 'usedBy' ? esc(LINK_LABELS[l.type]) + ': ' : ''}<a href="#/item/${l.item.id}">${esc(l.item.name)}</a>
      <span class="muted">${esc(itemTitle(l.item))}${briefSpecs(l.item.specs) ? ' · ' + esc(briefSpecs(l.item.specs)) : ''}</span>
      ${badge(l.item.status)}${specs ? compatCheck(specs, l.item.specs).bad.map(w => ` <span class="tag">⚠ ${esc(w)}</span>`).join('') : ''}</span>
    <button class="icon-btn" title="Отвязать" data-link-del="${l.id}">✕</button></li>`).join('')}</ul>`;
}

// Описание того, что произошло с зависимыми вещами при списании или удалении.
function outcomeHtml(res, powerName) {
  const out = [];
  if (powerName) out.push(`<p>Привязка к узлу питания «${esc(powerName)}» снята, нагрузка пересчитана.</p>`);
  if (res.releasedAccessories.length) {
    out.push('<p><b>Комплектные аксессуары переведены в свободный резерв:</b></p><ul>' +
      res.releasedAccessories.map(a => `<li><a href="#/item/${a.id}">${esc(a.name)}</a>` +
        `${a.detachedFromName ? ` — осталось от «${esc(a.detachedFromName)}»` : ''}</li>`).join('') + '</ul>');
  }
  if (res.spareParts.length) {
    out.push('<p><b>В резерве есть расходники для этого устройства.</b> Оставьте их или спишите:</p><ul>' +
      res.spareParts.map(a => `<li><a href="#/item/${a.id}">${esc(a.name)}</a> <span class="muted">${esc(itemTitle(a))}</span></li>`).join('') + '</ul>');
  }
  if (!res.releasedAccessories.length && !res.spareParts.length) {
    out.push('<p class="muted">Связанных аксессуаров и запасных расходников не было.</p>');
  }
  return out.join('');
}

async function renderItemCard(el, id) {
  const [i, links] = await Promise.all([api.get('/items/' + id), api.get(`/items/${id}/links`)]);
  const out = isOut(i.status);
  const row = (label, value) => (value ? `<tr><th>${esc(label)}</th><td>${value}</td></tr>` : '');
  const specs = Object.entries(i.specs || {});
  const statusOptions = out ? STATUSES : STATUSES.filter(s => !isOut(s[0]));

  el.innerHTML = `
    <div class="page-head">
      <div><a href="#/items" class="muted">← Все вещи</a><h2>${esc(i.name)}</h2>
        <span class="muted">${esc(itemTitle(i))}</span></div>
      <div class="node-actions">
        ${i.status === 'ACTIVE' && i.category === 'CONSUMABLE_PART' ? '<button class="btn primary" data-act="swap">Заменить на запасную</button>' : ''}
        <button class="btn" data-act="copy">Дублировать</button>
        <a class="btn" href="#/item/${i.id}/edit">Изменить</a>
        ${out ? '' : '<button class="btn danger" data-act="retire">Сломался / Списать</button>'}
        <button class="btn danger" data-act="del">Удалить</button>
      </div>
    </div>
    ${i.detachedFromName ? `<div class="card notice">Осталось от: <b>${esc(i.detachedFromName)}</b></div>` : ''}
    <div class="card">
      <div class="status-row">${badge(i.status)}
        <label>Статус:
          <select data-act="status">${statusOptions.map(s => `<option value="${s[0]}"${s[0] === i.status ? ' selected' : ''}>${esc(s[1])}</option>`).join('')}</select>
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
    </div>
    <div class="card"><div class="room-head"><h3>Комплектные аксессуары</h3>
        <button class="btn" data-link-add="BUNDLE_ACCESSORY">+ Добавить</button></div>
      ${linkListHtml(links.accessories, 'Нет. Например, зарядный блок или док-станция этого устройства.', 'accessories', i.specs)}
      <p class="muted">При поломке, списании или удалении устройства аксессуары уйдут в «Свободный резерв».</p></div>
    <div class="card"><div class="room-head"><h3>Совместимые расходники и детали</h3>
        <button class="btn" data-link-add="COMPATIBLE_PART">+ Добавить</button></div>
      ${linkListHtml(links.parts, 'Нет. Например, картридж 35 мм для смесителя или фильтр для пылесоса.', 'parts', i.specs)}</div>
    ${links.usedBy.length ? `<div class="card"><h3>Привязано к устройствам</h3>${linkListHtml(links.usedBy, '', 'usedBy')}</div>` : ''}`;

  const refresh = () => renderItemCard(el, id);
  el.querySelector('[data-act="copy"]').onclick = () => duplicateItem(i).catch(err => toast(err.message, true));
  const swap = el.querySelector('[data-act="swap"]');
  if (swap) swap.onclick = () => replaceWithSpare(i, saved => (location.hash = '#/item/' + saved.id));

  if (i.powerUnitId && !out) {
    loadPlaces().then(async ({ units }) => {
      const unit = units.find(u => u.id === i.powerUnitId);
      if (!unit) return;
      const other = i.status === 'ACTIVE' ? await nodeOtherWatts(unit, id) : 0;
      el.querySelector('.page-head')?.insertAdjacentHTML('afterend',
        warningsHtml(nodeWarnings(i.specs, i.powerWatts, unit, i.category, other)));
    });
  }

  el.querySelector('[data-act="status"]').onchange = async e => {
    try {
      await api.post(`/items/${id}/status`, { status: e.target.value });
      toast('Статус изменён');
    } catch (err) { toast(err.message, true); }
    refresh();
  };

  const retireBtn = el.querySelector('[data-act="retire"]');
  if (retireBtn) retireBtn.onclick = async () => {
    let result = null;
    const done = await formModal({
      title: `«${i.name}»: сломался или списать?`,
      fields: [{ name: 'status', label: 'Новый статус', type: 'select', value: 'BROKEN',
        options: [{ value: 'BROKEN', label: 'Сломано (лежит, но не работает)' },
                  { value: 'ARCHIVED', label: 'Списано (выброшено или продано)' }] }],
      submitText: 'Подтвердить',
      onSubmit: async v => { result = await api.post(`/items/${id}/retire`, { status: v.status }); },
    });
    if (!done) return;
    await infoModal({ title: 'Готово', html: outcomeHtml(result, i.powerUnitName) });
    refresh();
  };

  el.querySelector('[data-act="del"]').onclick = async () => {
    const ok = await confirmModal({
      title: `Удалить «${i.name}»?`,
      html: '<p>Вещь будет удалена безвозвратно. Её комплектные аксессуары не удаляются, а попадают в свободный резерв. ' +
        'Если память о вещи полезна, лучше списать её кнопкой «Сломался / Списать».</p>',
    });
    if (!ok) return;
    try {
      const res = await api.del('/items/' + id);
      if (res && (res.releasedAccessories.length || res.spareParts.length)) {
        await infoModal({ title: 'Вещь удалена', html: outcomeHtml(res, i.powerUnitName) });
      } else {
        toast('Вещь удалена');
      }
      location.hash = '#/items';
    } catch (err) { toast(err.message, true); }
  };

  el.querySelectorAll('[data-link-del]').forEach(b => (b.onclick = async () => {
    try { await api.del('/item-links/' + b.dataset.linkDel); toast('Связь снята'); }
    catch (err) { toast(err.message, true); }
    refresh();
  }));

  el.querySelectorAll('[data-link-add]').forEach(b => (b.onclick = async () => {
    const type = b.dataset.linkAdd;
    const data = await api.get('/items?size=200');
    const found = x => compatCheck(i.specs, x.specs);
    const rank = x => (found(x).bad.length ? 2 : found(x).good.length ? 0 : 1);
    let warned = null;
    const options = data.content.filter(x => x.id !== id).sort((a, b) => rank(a) - rank(b)).map(x => ({
      value: x.id,
      label: `${['✓ ', '', '⚠ '][rank(x)]}${x.name}${itemTitle(x) ? ' (' + itemTitle(x) + ')' : ''} — ${statusInfo(x.status)[1]}`,
    }));
    if (!options.length) { toast('Нет других вещей для связи', true); return; }
    const done = await formModal({
      title: type === 'BUNDLE_ACCESSORY' ? 'Добавить комплектный аксессуар' : 'Добавить совместимый расходник или деталь',
      fields: [{ name: 'linkedItemId', label: 'Вещь', type: 'select', value: '', options }],
      submitText: 'Привязать',
      onSubmit: async v => {
        const bad = found(data.content.find(x => x.id === v.linkedItemId)).bad;
        if (bad.length && warned !== v.linkedItemId) {
          warned = v.linkedItemId;
          throw new Error(`Не совпадает: ${bad.join(', ')}. Нажмите «Привязать» ещё раз, если всё равно нужно.`);
        }
        await api.post(`/items/${id}/links`, { linkedItemId: v.linkedItemId, type });
      },
    });
    if (done) { toast('Связь добавлена'); refresh(); }
  }));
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

async function renderItemForm(el, id, draft = null, tabsHtml = '') {
  const [item, places] = await Promise.all([id ? api.get('/items/' + id) : null, loadPlaces()]);
  const i = item || (draft ? draftToItem(draft) : { category: 'OTHER', status: 'ACTIVE', specs: {} });
  const selOpts = (list, sel) => list.map(([v, l]) => `<option value="${esc(v)}"${v === sel ? ' selected' : ''}>${esc(l)}</option>`).join('');
  const powerUnits = places.units.filter(u => u.type === 'POWER_STRIP');
  const preset = !id && places.units.find(u => u.id === new URLSearchParams(location.hash.split('?')[1]).get('place'));
  if (preset) { i.storageUnitId = preset.id; i.roomId = preset.roomId; }
  const formStatuses = STATUSES.filter(s => !id || isOut(i.status) || !isOut(s[0])).map(s => [s[0], s[1]]);

  el.innerHTML = `
    <div class="page-head"><div><a href="#/items" class="muted">← Все вещи</a>
      <h2>${id ? 'Изменить вещь' : 'Новая вещь'}</h2></div></div>
    ${tabsHtml}${draft ? draftNoticeHtml(draft) : ''}
    <form id="item-form" class="card form-grid">
      <p class="form-error wide" hidden></p>
      ${fld('Название', 'name', inp('name', i.name, 'text', 'required'))}
      ${id ? '' : fld('Количество', 'quantity', inp('quantity', i.quantity || 1, 'number', 'min="1" max="50"'), 'Больше 1: первая с выбранным статусом, остальные в запас. Цена — за штуку.')}
      ${fld('Бренд', 'brand', inp('brand', i.brand))}
      ${fld('Модель', 'model', inp('model', i.model))}
      ${fld('Категория', 'category', `<select name="category">${selOpts(CATEGORIES, i.category)}</select>`)}
      ${fld('Статус', 'status', `<select name="status">${selOpts(formStatuses, i.status)}</select>`)}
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
      <div class="wide" id="compat"></div>
      <div class="actions wide">
        <a class="btn" href="${id ? '#/item/' + id : '#/items'}">Отмена</a>
        <button class="btn primary">${id ? 'Сохранить' : 'Добавить'}</button>
        ${id ? '' : '<button class="btn" name="again">Сохранить и добавить ещё</button>'}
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

  const others = new Map();
  const formWarnings = async () => {
    const specs = {};
    rows.querySelectorAll('.spec-row').forEach(r => (specs[r.querySelector('.spec-k').value] = r.querySelector('.spec-v').value));
    const unit = places.units.find(u => u.id === form.elements.powerUnitId.value);
    if (!unit || ['BROKEN', 'ARCHIVED'].includes(form.elements.status.value)) return [];
    if (!others.has(unit.id)) others.set(unit.id, await nodeOtherWatts(unit, id));
    const other = form.elements.status.value === 'ACTIVE' ? others.get(unit.id) : 0;
    return nodeWarnings(specs, Number(form.elements.powerWatts.value), unit, catSel.value, other);
  };
  const check = async () => { form.querySelector('#compat').innerHTML = warningsHtml(await formWarnings()); };
  form.oninput = form.onchange = check;
  check();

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
    others.clear();
    const warnings = await formWarnings();
    if (warnings.length && !(await confirmModal({ title: 'Возможна несовместимость', html: warningsHtml(warnings), confirmText: 'Всё равно сохранить' }))) return;
    try {
      let saved;
      if (id) saved = await api.put('/items/' + id, payload);
      else {
        const qty = Math.min(50, Math.max(1, Number(v('quantity')) || 1));
        for (let k = 0; k < qty; k++) {
          const one = form.dataset.created ? { ...payload, status: 'SPARE', powerUnitId: null } : payload;
          saved = await api.post('/items', one);
          form.dataset.created = '1';
          form.elements.quantity.value = qty - k - 1 || 1;   // при сбое повтор создаст только остаток
        }
      }
      toast(id ? 'Вещь сохранена' : 'Добавлено');
      if (e.submitter?.name === 'again') { delete form.dataset.created; form.elements.name.select(); }
      else location.hash = '#/item/' + saved.id;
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
