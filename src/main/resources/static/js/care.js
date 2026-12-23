// «Что докупить», гарантии и замена расходника.
const STOCK_KEYS = ['Цоколь', 'Картридж', 'Аэратор', 'Фильтр', 'Батарейки'];

// Параметры, которые нужны используемым вещам и для которых нет запаса.
function shoppingList(items) {
  const spares = items.filter(i => i.status === 'SPARE' && ['CONSUMABLE_PART', 'LIGHTING'].includes(i.category));
  const need = new Map();
  for (const i of items.filter(x => x.status === 'ACTIVE')) {
    for (const key of STOCK_KEYS) {
      const value = specOf(i.specs, key);
      if (!value) continue;
      const id = key + normSpec(value);
      if (!need.has(id)) need.set(id, { key, value, users: [] });
      need.get(id).users.push(i);
    }
  }
  return [...need.values()].map(n => {
    // лампы и картриджи считаем поштучно, а светильник или смеситель с ними повторно не считаем
    const parts = n.users.filter(u => u.category === 'CONSUMABLE_PART');
    const users = parts.length ? parts : n.users;
    const have = spares.filter(s => specOf(s.specs, n.key) && normSpec(specOf(s.specs, n.key)) === normSpec(n.value)).length;
    return { ...n, users, have, buy: users.length - have };
  }).filter(n => n.buy > 0);
}

// Гарантия заканчивается в ближайшие days дней.
function expiring(items, today = new Date(), days = 60) {
  const from = today.toISOString().slice(0, 10);
  const to = new Date(today.getTime() + days * 864e5).toISOString().slice(0, 10);
  return items.filter(i => ['ACTIVE', 'SPARE'].includes(i.status) && i.warrantyUntil >= from && i.warrantyUntil <= to)
    .sort((a, b) => a.warrantyUntil.localeCompare(b.warrantyUntil));
}

async function allItems(extra = '') {
  const first = await api.get('/items?size=200' + extra);
  const list = [...first.content];
  for (let p = 1; p < first.totalPages; p++) list.push(...(await api.get(`/items?size=200&page=${p}${extra}`)).content);
  return list;
}

async function careHtml() {
  const items = await allItems();
  const link = i => `<a href="#/item/${i.id}">${esc(i.name)}</a>`;
  const buy = shoppingList(items), soon = expiring(items);
  return `<section class="card"><h3>Что докупить (${buy.length})</h3>
    ${buy.length ? `<ul class="plain">${buy.map(n => `<li class="node"><span><b>${esc(n.key)}: ${esc(n.value)}</b>
      — докупить ${n.buy} <span class="muted">(используется ${n.users.length}, в запасе ${n.have}):</span> ${n.users.map(link).join(', ')}</span></li>`).join('')}</ul>`
      : '<p class="muted">Запас есть для всего.</p>'}</section>
    ${soon.length ? `<section class="card"><h3>Заканчивается гарантия</h3><ul class="plain">${soon.map(i =>
      `<li class="node"><span>${link(i)}</span><span class="tag">до ${fmtDate(i.warrantyUntil)}</span></li>`).join('')}</ul></section>` : ''}`;
}

async function replaceWithSpare(item, done) {
  const fit = (await allItems()).filter(s => {
    if (s.status !== 'SPARE' || s.category !== item.category) return false;
    const c = compatCheck(item.specs, s.specs);
    return c.good.length && !c.bad.length;
  });
  if (!fit.length) { toast('В резерве нет подходящей замены', true); return; }
  let saved;
  const ok = await formModal({
    title: `Заменить «${item.name}»`,
    fields: [{ name: 'spareId', label: 'Из резерва (старая будет списана)', type: 'select', value: fit[0].id,
      options: fit.map(s => ({ value: s.id, label: `${s.name} — ${itemPlace(s) || 'без места'}` })) }],
    submitText: 'Заменить',
    onSubmit: async v => { saved = await api.post(`/items/${item.id}/replace`, v); },
  });
  if (ok) { toast('Заменено'); done(saved); }
}
