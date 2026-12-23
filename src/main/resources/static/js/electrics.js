// Раздел «Электрика» комнаты: нагрузка, узлы питания, освещение, запасные лампы.

const LOAD_LABELS = { NO_LIMIT: 'лимит не задан', NORMAL: 'норма', WARNING: 'предупреждение', OVERLOAD: 'перегруз' };

function meterHtml(total, max, percent, status) {
  if (!max) return `<div class="meter-label"><b>${total} Вт</b> <span class="muted">· ${LOAD_LABELS.NO_LIMIT}</span></div>`;
  return `<div class="meter"><div class="meter-fill ${status}" style="width:${Math.min(percent, 100)}%"></div></div>
    <div class="meter-label"><b>${total} / ${max} Вт</b> (${percent}%) <span class="load-tag ${status}">${LOAD_LABELS[status]}</span></div>`;
}

function electricItemHtml(e) {
  const meta = [];
  if (e.socket) meta.push('цоколь ' + e.socket);
  if (e.colorTemperature) meta.push(e.colorTemperature);
  if (e.lampCount) meta.push('ламп: ' + e.lampCount);
  return `<li class="node"><span><a href="#/item/${e.id}">${esc(e.name)}</a>
    <span class="muted">${esc([[e.brand, e.model].filter(Boolean).join(' '), meta.join(', ')].filter(Boolean).join(' · '))}</span></span>
    <span>${e.powerWatts != null ? e.powerWatts + ' Вт' : '<span class="muted">мощность не указана</span>'}</span></li>`;
}

function electricsHtml(e) {
  const nodes = e.nodes.length ? e.nodes.map(n => `<div class="power-node">
      <div class="power-head"><b>🔌 ${esc(n.path || n.name)}</b></div>
      ${meterHtml(n.totalWatts, n.maxPowerWatts, n.loadPercent, n.status)}
      ${n.items.length ? `<ul class="plain">${n.items.map(electricItemHtml).join('')}</ul>` : '<p class="muted">Ничего не подключено.</p>'}
    </div>`).join('') : '<p class="muted">Узлов питания нет. Создайте место типа «Узел питания» (пилот, розетка, цоколь) и подключите к нему вещи.</p>';

  const hints = e.spareLampHints.map(h => `<div class="hint-box">💡 Для цоколя <b>${esc(h.socket)}</b> (в комнате: ${h.usedInRoom}) есть запасные лампы в резерве:
      <ul class="plain">${h.spare.map(s => `<li><a href="#/item/${s.id}">${esc(s.name)}</a> <span class="muted">${esc(s.place)}${s.powerWatts != null ? ' · ' + s.powerWatts + ' Вт' : ''}</span></li>`).join('')}</ul></div>`).join('');

  return `<div class="electrics-total"><h4>Нагрузка комнаты</h4>${meterHtml(e.totalWatts, e.roomMaxPowerWatts, e.loadPercent, e.status)}</div>
    <h4>Узлы питания</h4>${nodes}
    ${e.unconnected.length ? `<h4>Не подключены к узлу питания</h4><ul class="plain">${e.unconnected.map(electricItemHtml).join('')}</ul>` : ''}
    <h4>Светильники и лампы</h4>
    ${e.lighting.length ? `<ul class="plain">${e.lighting.map(electricItemHtml).join('')}</ul>` : '<p class="muted">Освещение не добавлено. Лампам укажите параметр «Цоколь».</p>'}
    ${hints}`;
}

// Подключает ленивую загрузку «Электрики» к раскрывающимся блокам комнат.
function bindElectrics(root) {
  root.querySelectorAll('details[data-electrics]').forEach(d => {
    const load = async () => {
      const body = d.querySelector('.electrics-body');
      try { body.innerHTML = electricsHtml(await api.get(`/rooms/${d.dataset.electrics}/electrics`)); }
      catch (err) { body.textContent = 'Ошибка: ' + err.message; }
    };
    d.addEventListener('toggle', () => { if (d.open) load(); });
  });
}
