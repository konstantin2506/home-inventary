// Виджеты главной: свободный резерв и финансовая сводка.

async function renderDashboard(root) {
  const box = root.querySelector('#dash');
  if (!box) return;
  const [spare, fin] = await Promise.all([api.get('/items?status=SPARE&size=50'), api.get('/summary/finance')]);
  box.innerHTML = reserveHtml(spare) + financeHtml(fin) + await careHtml();
}

function reserveHtml(page) {
  const rows = page.content.map(i => `<li class="node"><span><a href="#/item/${i.id}">${esc(i.name)}</a>
      <span class="muted">${esc(Object.entries(i.specs || {}).slice(0, 2).map(([k, v]) => k + ': ' + v).join(', '))}</span>
      ${i.detachedFromName ? `<span class="tag">осталось от: ${esc(i.detachedFromName)}</span>` : ''}</span>
      <span class="muted">${esc(itemPlace(i)) || 'без места'}</span></li>`).join('');
  return `<section class="card"><h3>Свободный резерв (${page.totalElements})</h3>
    ${page.content.length ? `<ul class="plain">${rows}</ul>` : '<p class="muted">Запасных вещей и расходников нет.</p>'}
    ${page.totalElements > page.content.length ? '<a href="#/items?status=SPARE">Показать все →</a>' : ''}</section>`;
}

function sliceTable(title, slices, labelFn = x => x) {
  if (!slices.length) return '';
  return `<div><h4>${esc(title)}</h4><table class="kv">${slices.map(s =>
    `<tr><th>${esc(labelFn(s.label))}</th><td>${esc(fmtMoney(s.total))} <span class="muted">· ${s.count} шт.</span></td></tr>`).join('')}</table></div>`;
}

function financeHtml(f) {
  return `<section class="card"><h3>Стоимость имущества</h3>
    <div class="big-number">${esc(fmtMoney(f.total))}</div>
    <p class="muted">Учтено вещей: ${f.itemCount}, с указанной ценой: ${f.pricedCount}. Списанные не входят.</p>
    <div class="finance-grid">
      ${sliceTable('По комнатам', f.byRoom)}
      ${sliceTable('По категориям', f.byCategory, catLabel)}
      ${sliceTable('По годам покупки', f.byYear)}
    </div></section>`;
}
