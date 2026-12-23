package ru.homeinventory.item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.link.*;
import ru.homeinventory.room.RoomRequest;
import ru.homeinventory.room.RoomResponse;
import ru.homeinventory.room.RoomService;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnitRequest;
import ru.homeinventory.storage.StorageUnitResponse;
import ru.homeinventory.storage.StorageUnitService;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Интеграционный тест на реальной PostgreSQL 16 (пропускается, если Docker недоступен). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class RetirementIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired RoomService rooms;
    @Autowired StorageUnitService storage;
    @Autowired ItemService itemService;
    @Autowired ItemLinkService linkService;
    @Autowired ItemRepository itemRepo;
    @Autowired ItemLinkRepository linkRepo;
    @Autowired RetirementService retirement;
    @Autowired PlatformTransactionManager txManager;

    StorageUnitResponse shelf;
    StorageUnitResponse strip;
    ItemResponse device;
    ItemResponse charger;
    ItemResponse battery;

    @BeforeEach
    void fixtures() {
        RoomResponse room = rooms.create(new RoomRequest("Тест-" + UUID.randomUUID(), 3000));
        shelf = storage.create(room.id(), new StorageUnitRequest("Полка", StorageType.SHELF, null, null, null));
        strip = storage.create(room.id(), new StorageUnitRequest("Пилот", StorageType.POWER_STRIP, null, null, 3500));

        device = newItem("Шуруповёрт", ItemCategory.GADGET, ItemStatus.ACTIVE, strip.id(), 500);
        charger = newItem("Зарядка", ItemCategory.CHARGER_PSU, ItemStatus.ACTIVE, strip.id(), 30);
        battery = newItem("Аккумулятор", ItemCategory.CONSUMABLE_PART, ItemStatus.SPARE, null, null);

        linkService.add(device.id(), new LinkRequest(charger.id(), LinkType.BUNDLE_ACCESSORY));
        linkService.add(device.id(), new LinkRequest(battery.id(), LinkType.COMPATIBLE_PART));
    }

    private ItemResponse newItem(String name, ItemCategory category, ItemStatus status, UUID powerUnitId, Integer watts) {
        return itemService.create(new ItemRequest(name, null, null, category, status,
                null, shelf.id(), null,
                null, null, null,
                watts, powerUnitId,
                null, null, null, null, null,
                Map.of()));
    }

    @Test
    void retireMovesAccessoryToSpareDetachesPowerAndReportsSpareParts() {
        RetireResult res = itemService.retire(device.id(), ItemStatus.BROKEN);

        assertEquals(ItemStatus.BROKEN, res.item().status());
        assertNull(res.item().powerUnitId());

        ItemResponse c = itemService.get(charger.id());
        assertEquals(ItemStatus.SPARE, c.status());
        assertEquals("Шуруповёрт", c.detachedFromName());
        assertEquals(shelf.id(), c.storageUnitId(), "место хранения аксессуара сохраняется");
        assertNull(c.powerUnitId());

        assertEquals(1, res.releasedAccessories().size());
        assertEquals(1, res.spareParts().size());
        assertEquals(battery.id(), res.spareParts().get(0).id());
        assertTrue(linkRepo.findByItemId(device.id()).stream()
                .noneMatch(l -> l.getLinkType() == LinkType.BUNDLE_ACCESSORY));
        assertEquals(1, linkRepo.findByItemId(device.id()).size(), "связь с расходником сохраняется");
    }

    @Test
    void failureAfterReleaseRollsEverythingBack() {
        TransactionTemplate tx = new TransactionTemplate(txManager);

        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
            Item d = itemRepo.findById(device.id()).orElseThrow();
            retirement.releaseDependents(d);
            itemRepo.flush();
            throw new IllegalStateException("сбой посреди списания");
        }));

        ItemResponse c = itemService.get(charger.id());
        assertEquals(ItemStatus.ACTIVE, c.status());
        assertNull(c.detachedFromName());
        assertEquals(strip.id(), itemService.get(device.id()).powerUnitId());
        assertEquals(2, linkRepo.findByItemId(device.id()).size());
    }

    @Test
    void deleteReleasesAccessoriesToSpare() {
        ItemDeleteResult res = itemService.delete(device.id());

        assertEquals(1, res.releasedAccessories().size());
        assertEquals(1, res.spareParts().size());
        assertEquals(ItemStatus.SPARE, itemService.get(charger.id()).status());
        assertThrows(NotFoundException.class, () -> itemService.get(device.id()));
    }

    @Test
    void retiredAccessoryThatWasBrokenStaysBroken() {
        itemService.retire(charger.id(), ItemStatus.BROKEN);

        RetireResult res = itemService.retire(device.id(), ItemStatus.ARCHIVED);

        assertEquals(0, res.releasedAccessories().size());
        assertEquals(ItemStatus.BROKEN, itemService.get(charger.id()).status());
    }
}
