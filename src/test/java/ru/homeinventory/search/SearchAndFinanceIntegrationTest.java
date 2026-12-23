package ru.homeinventory.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.homeinventory.finance.FinanceService;
import ru.homeinventory.finance.FinanceSummary;
import ru.homeinventory.item.*;
import ru.homeinventory.room.RoomRequest;
import ru.homeinventory.room.RoomResponse;
import ru.homeinventory.room.RoomService;
import ru.homeinventory.storage.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Поиск и финансы на реальной PostgreSQL 16 (пропускается без Docker). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class SearchAndFinanceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired RoomService rooms;
    @Autowired StorageUnitService storage;
    @Autowired ItemService items;
    @Autowired SearchService search;
    @Autowired FinanceService finance;

    String tag;
    RoomResponse room;
    StorageUnitResponse cabinet;
    StorageUnitResponse shelf;

    @BeforeEach
    void fixtures() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        room = rooms.create(new RoomRequest("Ванная-" + tag, null));
        cabinet = storage.create(room.id(), new StorageUnitRequest("Шкаф-" + tag, StorageType.CABINET, null, null, null));
        shelf = storage.create(room.id(), new StorageUnitRequest("Полка-" + tag, StorageType.SHELF, cabinet.id(), "верхняя", null));
    }

    private ItemResponse item(String name, ItemCategory cat, ItemStatus status, String price, LocalDate bought,
                              Map<String, String> specs) {
        return items.create(new ItemRequest(name + "-" + tag, null, null, cat, status, null, shelf.id(), null,
                null, null, null, null, null, bought, price == null ? null : new BigDecimal(price),
                null, null, null, specs));
    }

    @Test
    void findsBySpecValueCaseInsensitiveAndByWordsInAnyOrder() {
        item("Смеситель", ItemCategory.PLUMBING_FIXTURE, ItemStatus.ACTIVE, null, null,
                Map.of("Картридж", "35 мм", "Аэратор", "M24x1"));
        item("Лампа", ItemCategory.CONSUMABLE_PART, ItemStatus.SPARE, null, null, Map.of("Цоколь", "GU10"));

        assertTrue(hasItem(search.search("35 мм", false), "Смеситель"));
        assertTrue(hasItem(search.search("gu10", false), "Лампа"));
        assertTrue(hasItem(search.search("m24", false), "Смеситель"));
        assertTrue(hasItem(search.search("мм картридж", false), "Смеситель"), "слова в любом порядке");
        assertFalse(hasItem(search.search("hepa", false), "Смеситель"));
    }

    @Test
    void findsItemByRoomAndAncestorStorageName() {
        item("Мыльница", ItemCategory.OTHER, ItemStatus.ACTIVE, null, null, Map.of());

        assertTrue(hasItem(search.search("Шкаф-" + tag, false), "Мыльница"), "по предку места");
        assertTrue(hasItem(search.search("Ванная-" + tag, false), "Мыльница"), "по комнате");
    }

    @Test
    void findsStorageUnitsByNameAndNote() {
        SearchResult byName = search.search("Полка-" + tag, false);
        assertTrue(byName.places().stream().anyMatch(p -> p.id().equals(shelf.id())));
        assertTrue(search.search("верхняя", false).places().stream().anyMatch(p -> p.id().equals(shelf.id())));
        assertEquals("Шкаф-" + tag + " › Полка-" + tag,
                byName.places().stream().filter(p -> p.id().equals(shelf.id())).findFirst().orElseThrow().path());
    }

    @Test
    void archivedHiddenUnlessRequested() {
        ItemResponse old = item("Старьё", ItemCategory.OTHER, ItemStatus.ACTIVE, null, null, Map.of());
        items.retire(old.id(), ItemStatus.ARCHIVED);

        assertFalse(hasItem(search.search("Старьё-" + tag, false), "Старьё"));
        assertTrue(hasItem(search.search("Старьё-" + tag, true), "Старьё"));
    }

    @Test
    void wildcardsInQueryAreLiteral() {
        item("Обычная", ItemCategory.OTHER, ItemStatus.ACTIVE, null, null, Map.of());
        assertTrue(search.search("%", false).items().stream().noneMatch(i -> i.name().equals("Обычная-" + tag)));
    }

    @Test
    void financeExcludesArchivedAndGroupsByRoomCategoryYear() {
        FinanceSummary before = finance.summary();

        item("Дорогое", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, "1000.50", LocalDate.of(2023, 5, 1), Map.of());
        item("Сломанное", ItemCategory.APPLIANCE, ItemStatus.BROKEN, "200.00", LocalDate.of(2023, 6, 1), Map.of());
        ItemResponse gone = item("Выброшенное", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, "5000.00", LocalDate.of(2022, 1, 1), Map.of());
        items.retire(gone.id(), ItemStatus.ARCHIVED);

        FinanceSummary after = finance.summary();

        assertEquals(0, new BigDecimal("1200.50").compareTo(after.total().subtract(before.total())), "ARCHIVED не входит");
        assertEquals(before.itemCount() + 2, after.itemCount());
        assertTrue(after.byRoom().stream().anyMatch(s -> s.label().equals("Ванная-" + tag)
                && s.total().compareTo(new BigDecimal("1200.50")) == 0 && s.count() == 2));
        assertTrue(after.byYear().stream().anyMatch(s -> s.label().equals("2023")));
        assertTrue(after.byCategory().stream().anyMatch(s -> s.label().equals("APPLIANCE")));
    }

    private static boolean hasItem(SearchResult r, String namePrefix) {
        return r.items().stream().anyMatch(i -> i.name().startsWith(namePrefix));
    }
}
