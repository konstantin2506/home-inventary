// Проверки совместимости: только предупреждения, сохранить можно всегда.
const COMPAT_KEYS = ['Цоколь', 'Картридж', 'Аэратор', 'Резьба', 'Фильтр', 'Батарейки', 'Разъём'];
const specOf = (specs, key) => Object.entries(specs || {}).find(([k]) => k.trim().toLowerCase() === key.toLowerCase())?.[1];
// кириллические х, е, м приравниваются к латинским
const normSpec = v => String(v).toLowerCase().replace(/\s+/g, '').replace(/\u0445/g, 'x').replace(/\u0435/g, 'e').replace(/\u043c/g, 'm');

function compatCheck(a, b) {
  const good = [], bad = [];
  for (const key of COMPAT_KEYS) {
    const x = specOf(a, key), y = specOf(b, key);
    if (!x || !y) continue;
    if (normSpec(x) === normSpec(y)) good.push(`${key}: ${x}`);
    else bad.push(`${key}: ${x} ≠ ${y}`);
  }
  return { good, bad };
}

// Вещь и узел питания. Тип узла определяется по названию и заметке.
function nodeWarnings(specs, watts, unit, category, otherWatts = 0) {
  if (!unit) return [];
  const out = [];
  const text = `${unit.name} ${unit.note || ''}`;
  const socket = specOf(specs, 'Цоколь');
  const found = text.match(/GU10|GU5\.3|G9|G4|[EЕ]27|[EЕ]14|[EЕ]40|B22/i);
  const lampHolder = found || /цоколь|патрон/i.test(text);
  if (socket && found && normSpec(socket) !== normSpec(found[0])) out.push(`Цоколь лампы ${socket} не подходит к «${unit.name}»`);
  if (lampHolder && !socket && category && category !== 'LIGHTING') out.push(`«${unit.name}» — патрон для лампы, а у вещи не указан цоколь`);
  if (!lampHolder && socket && category === 'CONSUMABLE_PART' && /розетк|пилот|удлинител|сетевой фильтр/i.test(text)) {
    out.push(`Лампу с цоколем ${socket} нельзя включить прямо в «${unit.name}»`);
  }
  const volts = String(specOf(specs, 'Напряжение') || '').match(/\d+(?:[.,]\d+)?/g);
  if (volts && Math.max(...volts.map(v => Number(v.replace(',', '.')))) < 100) {
    out.push(`Низковольтная вещь (${specOf(specs, 'Напряжение')}): в сеть 220 В только через блок питания`);
  }
  const total = (watts || 0) + otherWatts;
  if (watts && unit.max && total > unit.max) out.push(`Перегруз узла «${unit.name}»: ${total} Вт при лимите ${unit.max} Вт`);
  return out;
}

// Мощность остальных активных вещей на узле.
async function nodeOtherWatts(unit, selfId) {
  const data = await api.get(`/rooms/${unit.roomId}/electrics`);
  const node = data.nodes.find(n => n.id === unit.id);
  return (node ? node.items : []).filter(x => x.id !== selfId).reduce((sum, x) => sum + (x.powerWatts || 0), 0);
}

const warningsHtml = list => list.map(w => `<div class="hint-box">⚠ ${esc(w)}</div>`).join('');
