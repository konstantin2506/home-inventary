package ru.homeinventory.importer;

import org.junit.jupiter.api.Test;
import ru.homeinventory.item.ItemCategory;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TextSpecParserTest {

    private final TextSpecParser parser = new TextSpecParser();

    @Test
    void faucetFromColonPairs() {
        ParsedItem r = parser.parse("""
                Смеситель для кухни Grohe Eurosmart 33202003
                Бренд: Grohe
                Модель: Eurosmart
                Цена: 8 490 ₽
                Цвет: хром
                Картридж: 35 мм
                Аэратор: M24x1
                Подводка: гибкая 50 см
                Высота: 27,5 см
                https://example.ru/product/123
                """);
        assertEquals("Смеситель для кухни Grohe Eurosmart 33202003", r.name());
        assertEquals("Grohe", r.brand());
        assertEquals("Eurosmart", r.model());
        assertEquals(ItemCategory.PLUMBING_FIXTURE, r.category());
        assertEquals(0, new BigDecimal("8490.00").compareTo(r.price()));
        assertEquals(275, r.heightMm());
        assertNull(r.widthMm());
        assertEquals("35 мм", r.specs().get("Картридж"));
        assertEquals("M24x1", r.specs().get("Аэратор"));
        assertEquals("гибкая 50 см", r.specs().get("Подводка"), "подводка не должна стать размером");
        assertEquals("https://example.ru/product/123", r.productUrl());
        assertTrue(r.warnings().isEmpty());
    }

    @Test
    void washerFromTabSeparatedTable() {
        ParsedItem r = parser.parse("Стиральная машина Bosch WAN2427\nМощность\t2200 Вт\n"
                + "Габариты (ШхВхГ)\t60 x 84.5 x 59 см\nЗагрузка\t7 кг\nКласс энергопотребления\tA+++\n12 990,00 руб.");
        assertEquals(ItemCategory.APPLIANCE, r.category());
        assertEquals(2200, r.powerWatts());
        assertEquals(600, r.widthMm());
        assertEquals(845, r.heightMm());
        assertEquals(590, r.depthMm());
        assertEquals(0, new BigDecimal("12990.00").compareTo(r.price()));
        assertEquals("7 кг", r.specs().get("Загрузка"));
        assertEquals("A+++", r.specs().get("Класс энергопотребления"));
    }

    @Test
    void lampWithSocketAndColorTemperature() {
        ParsedItem r = parser.parse("Лампа светодиодная GU10 9 Вт 3000K\nЦоколь: GU10\nМощность: 9 Вт\n"
                + "Цветовая температура: 3000K\nЦена: 149 руб.");
        assertEquals(ItemCategory.CONSUMABLE_PART, r.category());
        assertEquals(9, r.powerWatts());
        assertEquals("GU10", r.specs().get("Цоколь"));
        assertEquals("3000K", r.specs().get("Цветовая температура"));
        assertEquals(0, new BigDecimal("149.00").compareTo(r.price()));
    }

    @Test
    void keyAndValueOnSeparateLines() {
        ParsedItem r = parser.parse("Пылесос Dyson V8\nМощность\n425 Вт\nРазмеры\n1250 х 250 х 230 мм\nФильтр\nHEPA H13");
        assertEquals(425, r.powerWatts());
        assertEquals(1250, r.widthMm());
        assertEquals(250, r.heightMm());
        assertEquals(230, r.depthMm());
        assertEquals("HEPA H13", r.specs().get("Фильтр"));
    }

    @Test
    void metersAndKilowattsAreConverted() {
        ParsedItem r = parser.parse("Стиральная машина\nГабариты: 0,6 x 0,85 x 0,45 м\nПотребляемая мощность: 1,2 кВт");
        assertEquals(600, r.widthMm());
        assertEquals(850, r.heightMm());
        assertEquals(450, r.depthMm());
        assertEquals(1200, r.powerWatts());
    }

    @Test
    void axisOrderTakenFromHeading() {
        ParsedItem r = parser.parse("Холодильник\nРазмеры (ВхШхГ): 185 x 60 x 65 см");
        assertEquals(600, r.widthMm());
        assertEquals(1850, r.heightMm());
        assertEquals(650, r.depthMm());
    }

    @Test
    void dimensionsAndPriceFromFreeText() {
        ParsedItem r = parser.parse("Шкаф-купе 120 x 220 x 60 см, цена 15 000 ₽");
        assertEquals(1200, r.widthMm());
        assertEquals(2200, r.heightMm());
        assertEquals(600, r.depthMm());
        assertEquals(0, new BigDecimal("15000.00").compareTo(r.price()));
        assertEquals(ItemCategory.FURNITURE, r.category());
    }

    @Test
    void missingUnitAssumesMillimetersAndWarns() {
        ParsedItem r = parser.parse("Тумба\nРазмеры: 60 x 85 x 45");
        assertEquals(60, r.widthMm());
        assertEquals(85, r.heightMm());
        assertEquals(1, r.warnings().size());
    }

    @Test
    void cableLengthIsNotADimension() {
        ParsedItem r = parser.parse("Светильник потолочный\nДлина шнура: 1,8 м\nЦоколь — E27\nМощность лампы: 60 Вт (эквивалент 100 Вт)");
        assertNull(r.depthMm());
        assertEquals("1,8 м", r.specs().get("Длина шнура"));
        assertEquals("E27", r.specs().get("Цоколь"));
        assertEquals(60, r.powerWatts(), "берётся первое значение, не «эквивалент»");
        assertEquals(ItemCategory.LIGHTING, r.category());
    }

    @Test
    void tableLampIsFixtureNotConsumable() {
        assertEquals(ItemCategory.LIGHTING, parser.parse("Настольная лампа IKEA\nМощность: 7 Вт").category());
    }

    @Test
    void powerStripCategoryWinsOverFilterWord() {
        ParsedItem r = parser.parse("Сетевой фильтр Pilot 5 розеток\nМаксимальная мощность: 2,2 кВт");
        assertEquals(ItemCategory.POWER_STRIP, r.category());
        assertEquals(2200, r.powerWatts());
    }

    @Test
    void junkInputGivesWarningsNotExceptions() {
        ParsedItem r = parser.parse("привет");
        assertEquals("привет", r.name());
        assertFalse(r.warnings().isEmpty());
        assertEquals(ItemCategory.OTHER, r.category());

        ParsedItem empty = parser.parse("   ");
        assertNull(empty.name());
        assertFalse(empty.warnings().isEmpty());
        assertNotNull(parser.parse(null));
    }

    @Test
    void toMmConversions() {
        assertEquals(600, TextSpecParser.toMm("60", "см"));
        assertEquals(1500, TextSpecParser.toMm("1,5", "м"));
        assertEquals(35, TextSpecParser.toMm("35", "мм"));
        assertEquals(35, TextSpecParser.toMm("35", null));
        assertNull(TextSpecParser.toMm("999999", "м"));
    }
}
