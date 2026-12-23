// Главная: комнаты и дерево мест хранения.

const STORAGE_TYPES = [
  ['CABINET', 'Шкаф', '🗄️'],
  ['SHELF', 'Полка', '📚'],
  ['DRAWER', 'Выдвижной ящик', '🗃️'],
  ['DESK', 'Стол', '🪑'],
  ['APPLIANCE_TOP', 'Поверхность техники', '🧺'],
  ['SANITARY_ZONE', 'Сантехническая точка', '🚿'],
  ['POWER_STRIP', 'Узел питания (пилот, розетка, цоколь)', '🔌'],
  ['BOX', 'Коробка / органайзер', '📦'],
  ['OTHER', 'Другое', '📍'],
];
const typeLabel = t => (STORAGE_TYPES.find(x => x[0] === t) || [t, t])[1];
const typeIcon = t => (STORAGE_TYPES.find(x => x[0] === t) || [0, 0, '📍'])[2];

// состояние текущей страницы (для диалогов редактирования и переноса)
const home = { rooms: new Map(), units: new Map(), trees: new Map() };

async function renderHome(el) {
  const rooms = await api.get('/rooms');
  home.rooms = new Map(rooms.map(r => [r.id, r]));
  home.units.clear();
  home.trees.clear();

  el.innerHTML =
    '<div class="page-head"><h2>Квартира</h2><button class="btn primary" data-act="room-add">+ Комната</button></div>' +
    '<div id="dash" class="dash-grid"></div>' +
    (rooms.length ? rooms.map(roomCardHtml).join('')
      : '<div class="card muted">Комнат пока нет. Добавьте первую: Кухня, Ванная, Кабинет…</div>');

  await Promise.all(rooms.map(async r => {
    const nodes = await api.get(`/rooms/${r.id}/storage-tree`);
    home.trees.set(r.id, nodes);
    indexUnits(nodes, r.id);
    const box = el.querySelector(`[data-tree="${r.id}"]`);
    box.innerHTML = nodes.length ? `<ul class="tree">${nodes.map(n => nodeHtml(n, r.id)).join('')}</ul>`
      : '<p class="muted">Мест хранения пока нет.</p>';
  }));

  await renderUnplaced(el);
  await renderDashboard(el);
  bindElectrics(el);
  el.onclick = e => onHomeClick(e, el);
}

function indexUnits(nodes, roomId) {
  for (const n of nodes) {
    home.units.set(n.id, { ...n, roomId });
    indexUnits(n.children, roomId);
  }
}

function roomCardHtml(r) {
  return `<section class="card">
    <div class="room-head">
      <div>
        <h3>${esc(r.name)}</h3>
        <span class="muted">мест: ${r.storageUnitCount} · <a href="#/items?roomId=${r.id}">вещей: ${r.itemCount}</a>` +
        `${r.roomMaxPowerWatts ? ` · лимит сети: ${r.roomMaxPowerWatts} Вт` : ''}</span>
      </div>
      <div class="node-actions">
        <button class="btn" data-act="unit-add" data-room="${r.id}">+ Место</button>
        <button class="icon-btn" title="Изменить комнату" data-act="room-edit" data-id="${r.id}">✎</button>
        <button class="icon-btn" title="Удалить комнату" data-act="room-del" data-id="${r.id}">🗑</button>
      </div>
    </div>
    <div data-tree="${r.id}"><p class="muted">Загрузка…</p></div>
    <details class="electrics" data-electrics="${r.id}"><summary>⚡ Электрика</summary>
      <div class="electrics-body muted">Загрузка…</div></details>
  </section>`;
}

function nodeHtml(n, roomId) {
  const meta = [typeLabel(n.type)];
  if (n.maxPowerWatts) meta.push(`до ${n.maxPowerWatts} Вт`);
  if (n.itemCount) meta.push(`вещей: ${n.itemCount}`);
  return `<li><div class="node">
    <span>${typeIcon(n.type)} <a href="#/place/${n.id}"><b>${esc(n.name)}</b></a>
      <span class="muted">${esc(meta.join(' · '))}${n.note ? ' — ' + esc(n.note) : ''}</span></span>
    <span class="node-actions">
      ${n.type === 'POWER_STRIP' ? `<button class="btn primary" data-act="connect" data-id="${n.id}">Подключить</button>` : ''}
      <a class="btn" href="#/add?place=${n.id}">+ Вещь</a>
      <button class="icon-btn" title="Добавить вложенное место" data-act="unit-add" data-room="${roomId}" data-id="${n.id}">+</button>
      <button class="icon-btn" title="Изменить" data-act="unit-edit" data-id="${n.id}">✎</button>
      <button class="icon-btn" title="Переместить" data-act="unit-move" data-id="${n.id}">↔</button>
      <button class="icon-btn" title="Удалить" data-act="unit-del" data-id="${n.id}">🗑</button>
    </span></div>` +
    (n.children.length ? `<ul class="tree">${n.children.map(c => nodeHtml(c, roomId)).join('')}</ul>` : '') +
    '</li>';
}

async function onHomeClick(e, el) {
  const b = e.target.closest('[data-act]');
  if (!b) return;
  const reload = () => renderHome(el);
  const { act, id, room } = b.dataset;
  switch (act) {
    case 'room-add':  return roomForm(null, reload);
    case 'room-edit': return roomForm(home.rooms.get(id), reload);
    case 'room-del':  return deleteRoom(home.rooms.get(id), reload);
    case 'unit-add':  return unitForm({ roomId: room, parentId: id || null }, reload);
    case 'unit-edit': return unitForm({ unit: home.units.get(id) }, reload);
    case 'unit-move': return moveUnit(home.units.get(id), reload);
    case 'unit-del':  return deleteUnit(home.units.get(id), reload);
    case 'connect': return connectToNode(home.units.get(id), reload);
    case 'item-place': return placeItem(id, reload);
  }
}

function roomForm(room, reload) {
  formModal({
    title: room ? 'Изменить комнату' : 'Новая комната',
    fields: [
      { name: 'name', label: 'Название', required: true, value: room?.name, hint: 'Кухня, Ванная, Кабинет…' },
      { name: 'roomMaxPowerWatts', label: 'Лимит нагрузки, Вт', type: 'number', value: room?.roomMaxPowerWatts,
        hint: 'Необязательно. Нужен для индикатора перегруза в «Электрике».' },
    ],
    onSubmit: async v => {
      if (room) await api.put(`/rooms/${room.id}`, v); else await api.post('/rooms', v);
      toast(room ? 'Комната сохранена' : 'Комната добавлена');
      reload();
    },
  });
}

function unitForm({ roomId, parentId, unit }, reload) {
  formModal({
    title: unit ? 'Изменить место' : (parentId ? 'Новое вложенное место' : 'Новое место хранения'),
    fields: [
      { name: 'name', label: 'Название', required: true, value: unit?.name, hint: 'Например: Шкаф, Полка 2, Крышка стиральной машины' },
      { name: 'type', label: 'Тип', type: 'select', value: unit?.type || 'SHELF',
        options: STORAGE_TYPES.map(t => ({ value: t[0], label: t[1] })) },
      { name: 'note', label: 'Заметка', type: 'textarea', value: unit?.note },
      { name: 'maxPowerWatts', label: 'Макс. нагрузка, Вт', type: 'number', value: unit?.maxPowerWatts,
        hint: 'Только для узлов питания (пилот, розетка).' },
    ],
    onSubmit: async v => {
      if (unit) await api.put(`/storage-units/${unit.id}`, v);
      else await api.post(`/rooms/${roomId}/storage-units`, { ...v, parentId });
      toast(unit ? 'Место сохранено' : 'Место добавлено');
      reload();
    },
  });
}

function moveUnit(unit, reload) {
  // варианты: корень + все места комнаты, кроме самого места и его вложенных
  const options = [{ value: '', label: '— в корень комнаты —' }];
  const walk = (nodes, depth, skip) => {
    for (const n of nodes) {
      const skipped = skip || n.id === unit.id;
      if (!skipped) options.push({ value: n.id, label: '\u00A0\u00A0'.repeat(depth) + n.name });
      walk(n.children, depth + 1, skipped);
    }
  };
  walk(home.trees.get(unit.roomId) || [], 0, false);
  formModal({
    title: `Переместить «${unit.name}»`,
    fields: [{ name: 'parentId', label: 'Новое родительское место', type: 'select', value: unit.parentId || '', options }],
    submitText: 'Переместить',
    onSubmit: async v => {
      await api.post(`/storage-units/${unit.id}/move`, { parentId: v.parentId });
      toast('Место перемещено');
      reload();
    },
  });
}

async function deleteRoom(room, reload) {
  const impact = await api.get(`/rooms/${room.id}/delete-impact`);
  const ok = await confirmModal({
    title: `Удалить комнату «${room.name}»?`,
    html: `<p>Будет удалено мест хранения: <b>${impact.storageUnits}</b>.</p>` +
      `<p>Вещи <b>не удаляются</b>: ${impact.items} шт. останутся без комнаты и места.</p>` +
      (impact.poweredItems ? `<p>${impact.poweredItems} шт. потеряют привязку к питанию.</p>` : ''),
  });
  if (!ok) return;
  await api.del(`/rooms/${room.id}`);
  toast('Комната удалена');
  reload();
}

async function deleteUnit(unit, reload) {
  const impact = await api.get(`/storage-units/${unit.id}/delete-impact`);
  const ok = await confirmModal({
    title: `Удалить «${unit.name}»?`,
    html: (impact.storageUnits ? `<p>Вместе с ним будет удалено вложенных мест: <b>${impact.storageUnits}</b>.</p>` : '') +
      `<p>Вещи <b>не удаляются</b>: ${impact.items} шт. останутся без места.</p>` +
      (impact.poweredItems ? `<p>${impact.poweredItems} шт. потеряют привязку к питанию.</p>` : ''),
  });
  if (!ok) return;
  await api.del(`/storage-units/${unit.id}`);
  toast('Место удалено');
  reload();
}

// Раздел «Без места»: вещи, у которых нет места хранения.
async function renderUnplaced(el) {
  const data = await api.get('/items?unplaced=true&size=10');
  if (!data.totalElements) return;
  el.insertAdjacentHTML('beforeend', `<section class="card">
    <h3>Без места (${data.totalElements})</h3>
    <p class="muted">Эти вещи остались без места хранения. Разложите их заново.</p>
    <ul class="plain">${data.content.map(i => `<li class="node">
      <span><a href="#/item/${i.id}">${esc(i.name)}</a> <span class="muted">${esc(i.roomName || '')}</span></span>
      <button class="btn" data-act="item-place" data-id="${i.id}">Положить…</button></li>`).join('')}</ul>
    ${data.totalElements > data.content.length ? '<a href="#/items?unplaced=1">Показать все →</a>' : ''}
  </section>`);
}

async function placeItem(itemId, reload) {
  const places = await loadPlaces();
  if (!places.units.length) { toast('Сначала создайте место хранения', true); return; }
  formModal({
    title: 'Куда положить?',
    fields: [{ name: 'storageUnitId', label: 'Место хранения', type: 'select', value: '',
      options: places.units.map(u => ({ value: u.id, label: placeLabel(u) })) }],
    submitText: 'Положить',
    onSubmit: async v => {
      await api.post(`/items/${itemId}/place`, { storageUnitId: v.storageUnitId });
      toast('Вещь размещена');
      reload();
    },
  });
}
