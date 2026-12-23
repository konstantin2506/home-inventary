package ru.homeinventory.importer;

import ru.homeinventory.item.ItemCategory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор текста характеристик, скопированного со страницы товара. Без внешних зависимостей.
 * Понимает строки «Ключ: значение», «Ключ[TAB]значение», «Ключ — значение», а также формат,
 * где ключ и значение стоят на соседних строках (для известных ключей).
 */
public class TextSpecParser {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;

    private static final String NUM = "\\d+(?:[.,]\\d+)?";
    /** Число, возможно с пробелами-разделителями тысяч: «12 990,50». */
    private static final String NUM_SP = "\\d{1,3}(?:[ \\u00A0]\\d{3})+(?:[.,]\\d+)?|\\d+(?:[.,]\\d+)?";
    private static final String UNIT = "(мм|mm|см|cm|м|m)(?![\\p{L}])";
    private static final String SEP = "\\s*[xх×*]\\s*";

    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"']+", FLAGS);
    private static final Pattern TRIPLE = Pattern.compile(
            "(" + NUM + ")(?:\\s*" + UNIT + ")?" + SEP + "(" + NUM + ")(?:\\s*" + UNIT + ")?" + SEP + "(" + NUM + ")(?:\\s*" + UNIT + ")?", FLAGS);
    private static final Pattern SINGLE = Pattern.compile("(" + NUM + ")\\s*" + UNIT, FLAGS);
    private static final Pattern POWER = Pattern.compile(
            "(" + NUM_SP + ")\\s*(кВт|kW|Вт|W|ватт[а-я]*)(?![\\p{L}·/])", FLAGS);
    private static final Pattern PRICE_AFTER = Pattern.compile(
            "(" + NUM_SP + ")\\s*(?:₽|руб[а-я]*\\.?|р\\.|RUB)", FLAGS);
    private static final Pattern PRICE_BEFORE = Pattern.compile("₽\\s*(" + NUM_SP + ")", FLAGS);
    private static final Pattern BARE_NUMBER = Pattern.compile("^(" + NUM_SP + ")$", FLAGS);
    private static final Pattern ORDER = Pattern.compile("([ШВГДТWHD])\\s*[xх×*]\\s*([ШВГДТWHD])\\s*[xх×*]\\s*([ШВГДТWHD])", FLAGS);
    private static final Pattern COLON_PAIR = Pattern.compile("^([^:：]{1,80}?)\\s*[:：]\\s*(.+)$");
    private static final Pattern DASH_PAIR = Pattern.compile("^(.{1,60}?)\\s+[—–]\\s+(.+)$");
    private static final Pattern SOCKET_IN_NAME = Pattern.compile(
            "(?<![\\p{L}\\d])(GU10|GU5\\.3|GU4|G9|G4|G13|E27|E14|E40|E26|B22|MR16)(?![\\p{L}\\d])", FLAGS);

    private static final Set<String> KNOWN_KEYS = Set.of(
            "бренд", "производитель", "марка", "модель", "наименование", "название", "цена", "стоимость",
            "мощность", "потребляемая мощность", "номинальная мощность", "габариты", "габаритные размеры",
            "размеры", "размер", "высота", "ширина", "глубина", "длина", "толщина", "цоколь", "тип цоколя",
            "цветовая температура", "картридж", "аэратор", "подводка", "резьба", "фильтр", "батарейки",
            "напряжение", "цвет", "материал", "вес", "артикул", "страна производства", "гарантия",
            "количество ламп", "число ламп", "тип", "температура света", "диаметр",
            "единиц в одном товаре", "напряжение питания", "тип колбы", "форма лампочки", "партномер",
            "страна-изготовитель", "класс энергопотребления");

    private static final Pattern UNIT_KEY = Pattern.compile("^(.+?),\\s*(Вт|мм|см|В|К|K|Лм|°|кг|г|л|Ra)$");

    private static final Set<String> MEASURE_KEYS = Set.of("высота", "ширина", "глубина", "длина", "толщина");
    private static final List<String> MEASURE_SUFFIXES = List.of(" предмета", " товара", " изделия");

    private record Pair(String key, String value) {
    }

    private record Rule(ItemCategory category, Pattern pattern) {
    }

    private static Pattern stems(String alternation) {
        return Pattern.compile("(?<![\\p{L}])(?:" + alternation + ")", FLAGS);
    }

    private static final List<Rule> RULES = List.of(
            new Rule(ItemCategory.CONSUMABLE_PART, stems("картридж|аэратор|фильтр|батарейк|лампочк|ламп|аккумулятор|фурнитур")),
            new Rule(ItemCategory.LIGHTING, stems("светильник|люстр|торшер|бра(?![\\p{L}])|спот|прожектор|светодиодн\\p{L}* лент")),
            new Rule(ItemCategory.PLUMBING_FIXTURE, stems("смесител|сифон|полотенцесуш|подводк|душев|унитаз|раковин|кран(?![\\p{L}])")),
            new Rule(ItemCategory.APPLIANCE, stems("пылесос|стиральн|холодильник|микроволнов|чайник|духов|посудомоечн|кофемашин|кофеварк|блендер|утюг|тостер|мультиварк|обогревател|вентилятор|кондиционер|фен(?![\\p{L}])|увлажнител")),
            new Rule(ItemCategory.FURNITURE, stems("стол(?![\\p{L}])|столик|шкаф|стеллаж|полк|комод|диван|кресл|кроват|тумб|стул")),
            new Rule(ItemCategory.CHARGER_PSU, stems("зарядн|блок[ -]питания|адаптер питания")),
            new Rule(ItemCategory.POWER_STRIP, stems("удлинител|сетевой фильтр|розетк|пилот|колодк")),
            new Rule(ItemCategory.GADGET, stems("роутер|маршрутизатор|монитор|смартфон|телефон|ноутбук|планшет|наушник|колонк|электрощ[её]тк|клавиатур|мышь|камер")));

    private static final Pattern TABLE_LAMP = stems("настольн|напольн|подвесн|потолочн|настенн");

    // ------------------------------------------------------------------ API

    public ParsedItem parse(String rawText) {
        List<String> warnings = new ArrayList<>();
        String text = normalize(rawText);
        List<String> lines = Arrays.stream(text.split("\n")).map(String::strip).filter(l -> !l.isEmpty()).toList();

        String name = null, brand = null, model = null;
        Integer width = null, height = null, depth = null, power = null;
        BigDecimal price = null;
        Map<String, String> specs = new LinkedHashMap<>();
        boolean assumedMm = false;
        Integer diameter = null, quantity = null;
        String type = null;

        // ссылка
        String url = null;
        Matcher um = URL.matcher(text);
        if (um.find()) {
            url = um.group().replaceAll("[.,;)]+$", "");
        }

        // пары «ключ — значение»
        Set<Integer> consumed = new HashSet<>();
        List<Pair> pairs = extractPairs(lines, consumed);

        for (Pair p : pairs) {
            String fullKey = normKey(p.key());
            String value = p.value().strip();
            Matcher uk = UNIT_KEY.matcher(fullKey);
            if (uk.matches()) {
                fullKey = uk.group(1);
                String u = uk.group(2);
                if (!u.equals("Ra") && value.matches("[\\d.,\\- ]+")) {
                    value += u.equals("К") || u.equals("K") ? "K" : u.equals("°") ? u : " " + u;
                }
            }
            fullKey = switch (fullKey) {
                case "Тип цоколя" -> "Цоколь";
                case "Температура света" -> "Цветовая температура";
                case "Напряжение питания" -> "Напряжение";
                default -> fullKey;
            };
            String base = fullKey.replaceAll("\\s*\\(.*?\\)", "").strip().toLowerCase(Locale.ROOT);

            if (base.equals("тип")) {
                type = value;
                continue;
            }
            if (base.equals("единиц в одном товаре") && value.matches("\\d{1,3}")) {
                quantity = Integer.valueOf(value);
                continue;
            }
            if (base.equals("диаметр")) {
                Matcher dm = SINGLE.matcher(value);
                if (dm.find()) diameter = toMm(dm.group(1), dm.group(2));
            }
            if (base.equals("бренд") || base.equals("производитель") || base.equals("марка")) {
                if (brand == null) brand = cut(value, 100);
                continue;
            }
            if (base.equals("модель")) {
                if (model == null) model = cut(value, 150);
                continue;
            }
            if (base.equals("наименование") || base.equals("название")) {
                if (name == null) name = cut(value, 200);
                continue;
            }
            if (base.equals("цена") || base.equals("стоимость")) {
                BigDecimal v = parsePrice(value, true);
                if (v != null) {
                    if (price == null) price = v;
                    continue;
                }
            }
            if (base.contains("габарит") || base.startsWith("размер")) {
                Dims d = parseTriple(value, fullKey);
                if (d != null) {
                    if (width == null) {
                        width = d.w;
                        height = d.h;
                        depth = d.d;
                        assumedMm |= d.assumedMm;
                    }
                    continue;
                }
            }
            String measure = measureKey(base);
            if (measure != null) {
                Matcher m = SINGLE.matcher(value);
                Integer mm = m.find() ? toMm(m.group(1), m.group(2)) : null;
                boolean noUnit = false;
                if (mm == null) {
                    Matcher bare = BARE_NUMBER.matcher(value);
                    if (bare.matches()) {
                        mm = toMm(bare.group(1), null);
                        noUnit = true;
                    }
                }
                if (mm != null) {
                    switch (measure) {
                        case "ширина" -> { if (width == null) width = mm; }
                        case "высота" -> { if (height == null) height = mm; }
                        default -> { if (depth == null) depth = mm; }
                    }
                    assumedMm |= noUnit;
                    continue;
                }
            }
            if (base.contains("мощност") && !base.contains("эквивалент")) {
                Integer w = parsePower(value);
                if (w != null) {
                    if (power == null) power = w;
                    continue;
                }
            }
            if (fullKey.length() <= 100 && value.length() <= 500) {
                specs.putIfAbsent(fullKey, value);
            } else {
                warnings.add("Пропущена слишком длинная характеристика «" + cut(fullKey, 40) + "»");
            }
        }

        // название: первая «нетабличная» строка
        if (name == null) {
            for (int i = 0; i < lines.size(); i++) {
                String l = lines.get(i);
                if (consumed.contains(i) || URL.matcher(l).matches() || !l.matches(".*\\p{L}.*")) continue;
                if (KNOWN_KEYS.contains(stripColon(l).toLowerCase(Locale.ROOT))) continue;
                if (PRICE_AFTER.matcher(l).matches() || PRICE_BEFORE.matcher(l).matches()) continue;
                name = cut(l, 200);
                break;
            }
        }

        if (diameter != null) {   // цилиндр: длина — это высота, диаметр — ширина и глубина
            if (height == null) height = depth;
            width = diameter;
            depth = diameter;
        }
        if (name == null && type != null) {
            name = cut(String.join(" ", java.util.stream.Stream.of(type, specs.get("Цоколь"),
                    power == null ? null : power + " Вт", specs.get("Цветовая температура"))
                    .filter(Objects::nonNull).toList()), 200);
        }

        // запасные способы: размеры, мощность, цена, цоколь прямо из текста
        if (width == null && height == null && depth == null) {
            Matcher m = TRIPLE.matcher(text);
            if (m.find()) {
                Dims d = dimsFrom(m, "");
                width = d.w;
                height = d.h;
                depth = d.d;
                assumedMm |= d.assumedMm;
            }
        }
        if (power == null) {
            power = parsePower(text);
        }
        if (price == null) {
            price = parsePrice(text, false);
        }
        if (name != null) {
            Matcher sm = SOCKET_IN_NAME.matcher(name);
            if (sm.find() && specs.keySet().stream().noneMatch(k -> k.equalsIgnoreCase("Цоколь"))) {
                specs.put("Цоколь", sm.group(1).toUpperCase(Locale.ROOT));
            }
        }

        if (assumedMm) {
            warnings.add("Единица измерения размеров не указана, считаю миллиметрами. Проверьте значения.");
        }
        ItemCategory category = guessCategory(name, brand, model, lines);
        if (name == null) {
            warnings.add("Название не найдено, введите его вручную.");
        }
        if (width == null && height == null && depth == null && power == null && price == null && specs.isEmpty()) {
            warnings.add("Не удалось распознать характеристики. Заполните поля вручную.");
        }
        return new ParsedItem(name, brand, model, category, width, height, depth, power, price, url, specs, warnings, quantity);
    }

    // ------------------------------------------------------------------ разбор строк

    private static String normalize(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("\\[([^\\]]*)]\\(https?://[^)]*\\)", "$1").replace('\u00A0', ' ').replace('\u2009', ' ').replace('\u202F', ' ')
                .replace("\r\n", "\n").replace('\r', '\n');
    }

    private List<Pair> extractPairs(List<String> lines, Set<Integer> consumed) {
        List<Pair> pairs = new ArrayList<>();
        // формат Ozon: строки чередуются «ключ / значение», без двоеточий
        long known = lines.stream().filter(TextSpecParser::isKnownKey).count();
        boolean alternating = known >= 4 && lines.stream().filter(l -> splitPair(l, false) != null).count() < known;
        boolean started = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (URL.matcher(line).matches()) continue;
            started |= alternating && isKnownKey(line);
            if (started && i + 1 < lines.size()) {
                consumed.add(i);
                if (!isKnownKey(lines.get(i + 1))) {   // иначе это ключ без значения
                    pairs.add(new Pair(stripColon(line), lines.get(i + 1)));
                    consumed.add(++i);
                }
                continue;
            }

            Pair p = splitPair(line, i == 0);
            if (p != null) {
                pairs.add(p);
                consumed.add(i);
                continue;
            }
            // формат «ключ на одной строке, значение на следующей» — только для известных ключей
            if (isKnownKey(line) && i + 1 < lines.size()) {
                String next = lines.get(i + 1);
                if (!URL.matcher(next).matches() && splitPair(next, false) == null && !isKnownKey(next)) {
                    pairs.add(new Pair(stripColon(line), next));
                    consumed.add(i);
                    consumed.add(i + 1);
                    i++;
                }
            }
        }
        return pairs;
    }

    private Pair splitPair(String line, boolean isFirstLine) {
        int tab = line.indexOf('\t');
        if (tab > 0) {
            String key = line.substring(0, tab).strip();
            String value = line.substring(tab + 1).replace('\t', ' ').strip();
            if (!key.isEmpty() && !value.isEmpty() && key.length() <= 80 && key.matches(".*\\p{L}.*")) {
                return new Pair(key, value);
            }
        }
        Matcher m = COLON_PAIR.matcher(line);
        if (m.matches() && m.group(1).matches(".*\\p{L}.*") && !m.group(2).startsWith("//")
                && wordCount(m.group(1)) <= 8) {
            // первая строка — обычно заголовок; пара только если ключ известен
            if (!isFirstLine || isKnownKey(m.group(1))) {
                return new Pair(m.group(1).strip(), m.group(2).strip());
            }
            return null;
        }
        if (!isFirstLine) {
            Matcher d = DASH_PAIR.matcher(line);
            if (d.matches() && wordCount(d.group(1)) <= 6 && d.group(1).matches(".*\\p{L}.*")) {
                return new Pair(d.group(1).strip(), d.group(2).strip());
            }
        }
        return null;
    }

    private static boolean isKnownKey(String s) {
        String k = stripColon(s).replaceAll("\\s*\\(.*?\\)", "").replaceAll(",\\s*[^,\\s]{1,3}$", "").strip().toLowerCase(Locale.ROOT);
        return KNOWN_KEYS.contains(k);
    }

    private static String stripColon(String s) {
        return s.strip().replaceAll("[:：\\s]+$", "");
    }

    private static int wordCount(String s) {
        return s.strip().split("\\s+").length;
    }

    private static String normKey(String key) {
        String k = stripColon(key).replaceAll("\\s+", " ");
        return k.isEmpty() ? k : k.substring(0, 1).toUpperCase(Locale.ROOT) + k.substring(1);
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String measureKey(String base) {
        String k = base;
        for (String suffix : MEASURE_SUFFIXES) {
            if (k.endsWith(suffix)) {
                k = k.substring(0, k.length() - suffix.length());
                break;
            }
        }
        if (!MEASURE_KEYS.contains(k)) return null;
        return k.equals("длина") || k.equals("толщина") ? "глубина" : k;
    }

    // ------------------------------------------------------------------ числа и единицы

    private record Dims(Integer w, Integer h, Integer d, boolean assumedMm) {
    }

    private Dims parseTriple(String value, String fullKey) {
        Matcher m = TRIPLE.matcher(value);
        return m.find() ? dimsFrom(m, fullKey) : null;
    }

    /** Порядок осей берётся из заголовка вида «(ВхШхГ)», по умолчанию Ш × В × Г. */
    private Dims dimsFrom(Matcher m, String keyForOrder) {
        String unit = null;
        for (int g : new int[]{2, 4, 6}) {
            if (m.group(g) != null) {
                unit = m.group(g);
                break;
            }
        }
        boolean assumed = unit == null;
        Integer a = toMm(m.group(1), unit), b = toMm(m.group(3), unit), c = toMm(m.group(5), unit);
        if (a == null || b == null || c == null) return null;

        char[] order = {'Ш', 'В', 'Г'};
        Matcher om = ORDER.matcher(keyForOrder);
        if (om.find()) {
            order = new char[]{axis(om.group(1)), axis(om.group(2)), axis(om.group(3))};
        }
        Integer[] values = {a, b, c};
        Integer w = null, h = null, d = null;
        for (int i = 0; i < 3; i++) {
            switch (order[i]) {
                case 'Ш' -> w = values[i];
                case 'В' -> h = values[i];
                default -> d = values[i];
            }
        }
        return new Dims(w, h, d, assumed);
    }

    private static char axis(String s) {
        return switch (s.toUpperCase(Locale.ROOT).charAt(0)) {
            case 'Ш', 'W' -> 'Ш';
            case 'В', 'H' -> 'В';
            default -> 'Г';   // Г, Д, Т, D
        };
    }

    /** Переводит значение в миллиметры; единица null — миллиметры. */
    static Integer toMm(String number, String unit) {
        try {
            BigDecimal v = new BigDecimal(number.replace(',', '.'));
            String u = unit == null ? "мм" : unit.toLowerCase(Locale.ROOT);
            BigDecimal factor = switch (u) {
                case "см", "cm" -> BigDecimal.TEN;
                case "м", "m" -> BigDecimal.valueOf(1000);
                default -> BigDecimal.ONE;
            };
            BigDecimal mm = v.multiply(factor).setScale(0, RoundingMode.HALF_UP);
            if (mm.signum() < 0 || mm.compareTo(BigDecimal.valueOf(100_000)) > 0) return null;
            return mm.intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    static Integer parsePower(String text) {
        Matcher m = POWER.matcher(text);
        while (m.find()) {
            BigDecimal v = parseNumber(m.group(1));
            if (v == null) continue;
            String unit = m.group(2).toLowerCase(Locale.ROOT);
            if (unit.equals("квт") || unit.equals("kw")) v = v.multiply(BigDecimal.valueOf(1000));
            BigDecimal w = v.setScale(0, RoundingMode.HALF_UP);
            if (w.signum() >= 0 && w.compareTo(BigDecimal.valueOf(1_000_000)) <= 0) return w.intValue();
        }
        return null;
    }

    static BigDecimal parsePrice(String text, boolean allowBare) {
        Matcher m = PRICE_AFTER.matcher(text);
        if (m.find()) return priceOf(m.group(1));
        m = PRICE_BEFORE.matcher(text);
        if (m.find()) return priceOf(m.group(1));
        if (allowBare) {
            m = BARE_NUMBER.matcher(text.strip());
            if (m.matches()) return priceOf(m.group(1));
        }
        return null;
    }

    private static BigDecimal priceOf(String s) {
        BigDecimal v = parseNumber(s);
        if (v == null || v.signum() < 0 || v.compareTo(new BigDecimal("9999999999.99")) > 0) return null;
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal parseNumber(String s) {
        try {
            return new BigDecimal(s.replace(" ", "").replace('\u00A0', ' ').replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ категория

    /** Побеждает категория, ключевое слово которой встречается в названии раньше всех. */
    static ItemCategory guessCategory(String name, String brand, String model, List<String> lines) {
        String head = String.join(" ", Arrays.asList(name, brand, model).stream().filter(Objects::nonNull).toList());
        ItemCategory byName = earliest(head);
        if (byName != null) {
            return byName;
        }
        ItemCategory byText = earliest(String.join(" ", lines.stream().limit(5).toList()));
        return byText != null ? byText : ItemCategory.OTHER;
    }

    private static ItemCategory earliest(String text) {
        if (text.isBlank()) return null;
        if (TABLE_LAMP.matcher(text).find() && stems("ламп").matcher(text).find()) {
            return ItemCategory.LIGHTING;   // настольная лампа — светильник, а не расходник
        }
        ItemCategory best = null;
        int bestPos = Integer.MAX_VALUE;
        for (Rule r : RULES) {
            Matcher m = r.pattern().matcher(text);
            if (m.find() && m.start() < bestPos) {
                bestPos = m.start();
                best = r.category();
            }
        }
        return best;
    }
}
