// Страница добавления: вкладки «Вручную» и «Вставить текст» → предпросмотр с правкой.

let importDraft = null;

async function renderAddPage(el, q) {
  const mode = q.get('mode') || 'manual';
  const tabs = `<div class="tabs">
    <a class="tab${mode === 'manual' ? ' active' : ''}" href="#/add">Вручную</a>
    <a class="tab${mode !== 'manual' ? ' active' : ''}" href="#/add?mode=paste">Вставить текст</a></div>`;

  if (mode === 'preview' && importDraft) return renderItemForm(el, null, importDraft, tabs);
  if (mode === 'manual') return renderItemForm(el, null, null, tabs);

  el.innerHTML = `<div class="page-head"><h2>Новая вещь</h2></div>${tabs}
    <div class="card">
      <p class="muted">Скопируйте характеристики со страницы товара или из спецификации и вставьте сюда.
        Распознаются размеры (см и м переводятся в мм), мощность, цена и параметры «ключ: значение».
        Перед сохранением всё можно проверить и поправить.</p>
      <textarea id="paste" rows="14" placeholder="Смеситель Grohe Eurosmart&#10;Картридж: 35 мм&#10;Габариты: 27,5 x 20 x 6 см&#10;Цена: 8 490 ₽"></textarea>
      <div class="actions"><button class="btn primary" id="parse">Распознать</button></div>
    </div>`;
  el.querySelector('#paste').onpaste = () => setTimeout(() => el.querySelector('#parse').click());
  el.querySelector('#parse').onclick = async () => {
    const text = el.querySelector('#paste').value;
    if (!text.trim()) { toast('Вставьте текст', true); return; }
    try {
      importDraft = await api.post('/import/parse', { text });
      location.hash = '#/add?mode=preview';
    } catch (err) { toast(err.message, true); }
  };
}

function draftToItem(d) {
  return {
    name: d.name, brand: d.brand, model: d.model, category: d.category || 'OTHER', status: 'ACTIVE', quantity: d.quantity,
    widthMm: d.widthMm, heightMm: d.heightMm, depthMm: d.depthMm, powerWatts: d.powerWatts,
    price: d.price, productUrl: d.productUrl, specs: d.specs || {},
  };
}

function draftNoticeHtml(d) {
  const w = (d.warnings || []).map(x => `<li>${esc(x)}</li>`).join('');
  return `<div class="card notice"><b>Распознано из текста.</b> Проверьте поля и укажите, где вещь лежит, прежде чем сохранять.
    ${w ? `<ul>${w}</ul>` : ''}</div>`;
}
