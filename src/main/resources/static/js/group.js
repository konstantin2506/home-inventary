// Одинаковые вещи одной карточкой, подключение к узлу, дубликат.
const groupKey = i => JSON.stringify([i.name, i.brand, i.model, i.category,
  Object.entries(i.specs || {}).sort()].map(x => x ?? ''));

function groupItems(items) {
  const map = new Map();
  for (const i of items) {
    const k = groupKey(i);
    if (!map.has(k)) map.set(k, []);
    map.get(k).push(i);
  }
  return [...map.values()];
}

const countsHtml = units => STATUSES.map(([s, label, cls]) => {
  const n = units.filter(u => u.status === s).length;
  return n ? `<span class="badge ${cls}">${label}: ${n}</span>` : '';
}).join(' ');

async function renderGroupPage(el, id) {
  const all = await allItems('&includeArchived=true');
  const first = all.find(i => i.id === id);
  if (!first) { el.innerHTML = '<div class="card">Вещь не найдена</div>'; return; }
  const units = all.filter(i => groupKey(i) === groupKey(first));
  const left = units.filter(u => ['ACTIVE', 'SPARE'].includes(u.status)).length;
  el.innerHTML = `<div class="page-head"><div><a href="#/items" class="muted">← Все вещи</a><h2>${esc(first.name)}</h2>
      <span class="muted">Всего ${units.length}, осталось ${left}</span></div></div>
    <div class="card"><p>${countsHtml(units)}</p><ul class="plain">${units.map((u, n) => `<li class="node">
      <span><a href="#/item/${u.id}">№ ${n + 1}</a> <span class="muted">${esc(itemPlace(u) || 'без места')}${u.powerUnitName ? ' · 🔌 ' + esc(u.powerUnitName) : ''}</span></span>
      ${badge(u.status)}</li>`).join('')}</ul></div>`;
}

async function connectToNode(node, done) {
  const unit = { ...node, max: node.max ?? node.maxPowerWatts };
  const list = (await allItems()).filter(i => ['ACTIVE', 'SPARE'].includes(i.status) && i.powerUnitId !== unit.id);
  if (!list.length) { toast('Нечего подключать', true); return; }
  let warned = null;
  const ok = await formModal({
    title: `Подключить к «${unit.name}»`,
    fields: [{ name: 'itemId', label: 'Вещь (запасная станет используемой)', type: 'select', value: list[0].id,
      options: list.map(i => ({ value: i.id, label: `${i.name} — ${statusInfo(i.status)[1]}, ${itemPlace(i) || 'без места'}` })) }],
    submitText: 'Подключить',
    onSubmit: async v => {
      const item = list.find(i => i.id === v.itemId);
      const w = nodeWarnings(item.specs, item.powerWatts, unit, item.category, await nodeOtherWatts(unit, item.id));
      if (w.length && warned !== item.id) {
        warned = item.id;
        throw new Error(`${w.join('. ')}. Нажмите ещё раз, если всё равно нужно.`);
      }
      await api.put('/items/' + item.id, { ...item, status: 'ACTIVE', powerUnitId: unit.id });
    },
  });
  if (ok) { toast('Подключено'); done(); }
}

async function duplicateItem(i) {
  const copy = await api.post('/items', { ...i, status: 'SPARE', powerUnitId: null });
  toast('Создана копия в запасе');
  location.hash = '#/item/' + copy.id;
}
