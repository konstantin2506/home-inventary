// Общие UI-помощники: модальные окна на <dialog>.

function fieldHtml(f) {
  const val = f.value ?? '';
  const id = 'f_' + f.name;
  let control;
  if (f.type === 'select') {
    control = `<select id="${id}" name="${f.name}">` +
      f.options.map(o => `<option value="${esc(o.value)}"${String(o.value) === String(val) ? ' selected' : ''}>${esc(o.label)}</option>`).join('') +
      '</select>';
  } else if (f.type === 'textarea') {
    control = `<textarea id="${id}" name="${f.name}" rows="${f.rows || 3}">${esc(val)}</textarea>`;
  } else {
    control = `<input id="${id}" name="${f.name}" type="${f.type || 'text'}" value="${esc(val)}"${f.type === 'number' ? ' min="1"' : ''}${f.required ? ' required' : ''}>`;
  }
  return `<label class="field"><span>${esc(f.label)}</span>${control}` +
    (f.hint ? `<small class="muted">${esc(f.hint)}</small>` : '') +
    `<small class="field-error" data-error-for="${f.name}" hidden></small></label>`;
}

function collectValues(form, fields) {
  const values = {};
  for (const f of fields) {
    const raw = form.elements[f.name].value.trim();
    if (raw === '') values[f.name] = null;
    else values[f.name] = f.type === 'number' ? Number(raw) : raw;
  }
  return values;
}

// Форма в модальном окне. onSubmit(values) вызывает API; при ошибке окно остаётся открытым.
// Возвращает Promise<boolean>: true, если форма была успешно отправлена.
function formModal({ title, fields, submitText = 'Сохранить', onSubmit }) {
  return new Promise(resolve => {
    const d = document.getElementById('modal');
    const form = d.querySelector('form');
    let submitted = false;
    d.onclose = () => resolve(submitted);
    form.innerHTML = `<h3>${esc(title)}</h3>` + fields.map(fieldHtml).join('') +
      '<p class="form-error" hidden></p>' +
      `<div class="actions"><button type="button" class="btn" data-cancel>Отмена</button>` +
      `<button class="btn primary">${esc(submitText)}</button></div>`;
    form.querySelector('[data-cancel]').onclick = () => d.close();
    form.onsubmit = async e => {
      e.preventDefault();
      form.querySelectorAll('.field-error').forEach(x => (x.hidden = true));
      const general = form.querySelector('.form-error');
      general.hidden = true;
      try {
        await onSubmit(collectValues(form, fields));
        submitted = true;
        d.close();
      } catch (err) {
        let shown = false;
        for (const [name, msg] of Object.entries(err.fieldErrors || {})) {
          const el = form.querySelector(`[data-error-for="${name}"]`);
          if (el) { el.textContent = msg; el.hidden = false; shown = true; }
        }
        if (!shown) { general.textContent = err.message; general.hidden = false; }
      }
    };
    d.showModal();
    const first = form.querySelector('input, select, textarea');
    if (first) first.focus();
  });
}

// Подтверждение. Возвращает Promise<boolean>.
function confirmModal({ title, html, confirmText = 'Удалить', danger = true }) {
  return new Promise(resolve => {
    const d = document.getElementById('modal');
    const form = d.querySelector('form');
    let result = false;
    form.innerHTML = `<h3>${esc(title)}</h3><div class="confirm-body">${html}</div>` +
      `<div class="actions"><button type="button" class="btn" data-cancel>Отмена</button>` +
      `<button class="btn ${danger ? 'danger-fill' : 'primary'}">${esc(confirmText)}</button></div>`;
    form.querySelector('[data-cancel]').onclick = () => d.close();
    form.onsubmit = e => { e.preventDefault(); result = true; d.close(); };
    d.onclose = () => resolve(result);
    d.showModal();
  });
}

// Информационное окно с одной кнопкой. Ссылки внутри закрывают окно.
function infoModal({ title, html, okText = 'Понятно' }) {
  return new Promise(resolve => {
    const d = document.getElementById('modal');
    const form = d.querySelector('form');
    form.innerHTML = `<h3>${esc(title)}</h3><div class="confirm-body">${html}</div>` +
      `<div class="actions"><button class="btn primary">${esc(okText)}</button></div>`;
    form.querySelectorAll('a').forEach(a => a.addEventListener('click', () => d.close()));
    form.onsubmit = e => { e.preventDefault(); d.close(); };
    d.onclose = () => resolve();
    d.showModal();
  });
}
