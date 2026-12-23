// Карточка места хранения и страница резервной копии.

async function renderPlacePage(el, id) {
  const [{ units }, data] = await Promise.all([loadPlaces(), api.get(`/items?storageUnitId=${id}&size=200`)]);
  const unit = units.find(u => u.id === id);
  if (!unit) { el.innerHTML = '<div class="card">Место не найдено</div>'; return; }
  const nested = units.filter(u => u.roomId === unit.roomId && u.path === `${unit.path} › ${u.name}`);
  el.innerHTML = `<div class="page-head">
      <div><a href="#/" class="muted">← Квартира</a><h2>${typeIcon(unit.type)} ${esc(unit.name)}</h2>
        <span class="muted">${esc(placeLabel(unit))}${unit.note ? ' — ' + esc(unit.note) : ''}</span></div>
      <div class="node-actions"><button class="btn" data-move-here>Переместить сюда</button>
      <a class="btn primary" href="#/add?place=${id}">+ Новая вещь</a></div></div>
    ${nested.length ? `<div class="card"><h3>Внутри</h3><div class="chips">${nested.map(u =>
      `<a class="chip" href="#/place/${u.id}">${typeIcon(u.type)} ${esc(u.name)}</a>`).join('')}</div></div>` : ''}
    <div class="card"><h3>Вещи (${data.totalElements})</h3>
      ${data.content.length ? `<ul class="plain">${data.content.map(i => `<li class="node">
        <span><a href="#/item/${i.id}">${esc(i.name)}</a> <span class="muted">${esc(itemTitle(i))}</span></span><span class="node-actions">${badge(i.status)}<button class="btn" data-remove="${i.id}">Убрать</button></span></li>`).join('')}</ul>`
        : '<p class="muted">Прямо здесь пока ничего не лежит.</p>'}</div>`;

  const refresh = () => renderPlacePage(el, id);

  if (unit.type === 'POWER_STRIP') {
    const on = (await allItems()).filter(i => i.powerUnitId === id);
    el.querySelector('.page-head').insertAdjacentHTML('afterend', `<div class="card"><div class="room-head"><h3>🔌 Подключено (${on.length})</h3>
      <button class="btn primary" data-connect>Подключить вещь</button></div><ul class="plain">${on.map(i => `<li class="node">
      <a href="#/item/${i.id}">${esc(i.name)}</a><button class="btn" data-off="${i.id}">Отключить</button></li>`).join('')}</ul></div>`);
    el.querySelector('[data-connect]').onclick = () => connectToNode(unit, refresh);
    el.querySelectorAll('[data-off]').forEach(b => (b.onclick = async () => {
      try { await api.put('/items/' + b.dataset.off, { ...on.find(i => i.id === b.dataset.off), powerUnitId: null }); }
      catch (err) { toast(err.message, true); }
      refresh();
    }));
  }

  el.querySelectorAll('[data-remove]').forEach(b => (b.onclick = async () => {
    try {
      await api.post(`/items/${b.dataset.remove}/place`, { storageUnitId: null });
      toast('Убрано. Вещь теперь в разделе «Без места»');
    } catch (err) { toast(err.message, true); }
    refresh();
  }));

  el.querySelector('[data-move-here]').onclick = async () => {
    const others = (await allItems()).filter(i => i.storageUnitId !== id);
    if (!others.length) { toast('Нет других вещей', true); return; }
    const done = await formModal({
      title: `Переместить в «${unit.name}»`,
      fields: [{ name: 'itemId', label: 'Вещь', type: 'select', value: others[0].id,
        options: others.map(i => ({ value: i.id, label: `${i.name} — ${itemPlace(i) || 'без места'}` })) }],
      submitText: 'Переместить',
      onSubmit: async v => { await api.post(`/items/${v.itemId}/place`, { storageUnitId: id }); },
    });
    if (done) { toast('Перемещено'); refresh(); }
  };
}

async function renderBackupPage(el) {
  el.innerHTML = `<div class="page-head"><h2>Резервная копия</h2></div>
    <div class="card"><h3>Сохранить</h3><p class="muted">Комнаты, места, вещи и связи одним файлом.</p>
      <a class="btn primary" href="/api/backup" download>Скачать копию</a></div>
    <div class="card"><h3>Восстановить</h3><p class="muted">Все текущие данные будут заменены содержимым файла.</p>
      <input type="file" id="file" accept=".json,application/json"></div>`;
  el.querySelector('#file').onchange = async e => {
    const file = e.target.files[0];
    if (!file) return;
    const ok = await confirmModal({ title: 'Заменить все данные?', html: `<p>Текущие данные будут удалены и заменены файлом «${esc(file.name)}».</p>`, confirmText: 'Заменить' });
    e.target.value = '';
    if (!ok) return;
    try {
      await api.post('/backup', JSON.parse(await file.text()));
      toast('Данные восстановлены');
      location.hash = '#/';
    } catch (err) { toast(err.message, true); }
  };
}
