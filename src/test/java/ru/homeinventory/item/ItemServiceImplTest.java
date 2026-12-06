package ru.homeinventory.item;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.room.RoomRepository;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnit;
import ru.homeinventory.storage.StorageUnitRepository;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {

    @Mock ItemRepository items;
    @Mock StorageUnitRepository units;
    @Mock RoomRepository rooms;
    @InjectMocks ItemServiceImpl service;

    private static StorageUnit unit(UUID id, UUID roomId, StorageType type) {
        StorageUnit u = new StorageUnit();
        u.setId(id);
        u.setRoomId(roomId);
        u.setName("u");
        u.setType(type);
        return u;
    }

    private static ItemRequest req(UUID roomId, UUID unitId, UUID powerId, ItemStatus status,
                                   LocalDate purchase, LocalDate warranty, Map<String, String> specs) {
        return new ItemRequest("  Смеситель  ", null, null, ItemCategory.PLUMBING_FIXTURE, status,
                roomId, unitId, null, null, null, null, null, powerId,
                purchase, null, null, warranty, null, specs);
    }

    @Test
    void createTakesRoomFromStorageUnitAndTrimsName() {
        UUID room = UUID.randomUUID(), unitId = UUID.randomUUID();
        when(units.findById(unitId)).thenReturn(Optional.of(unit(unitId, room, StorageType.SHELF)));
        when(items.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ItemResponse res = service.create(req(null, unitId, null, null, null, null, null));

        assertEquals(room, res.roomId());
        assertEquals("Смеситель", res.name());
        assertEquals(ItemStatus.ACTIVE, res.status());
    }

    @Test
    void createRejectsStorageUnitFromAnotherRoom() {
        UUID unitId = UUID.randomUUID();
        when(units.findById(unitId)).thenReturn(Optional.of(unit(unitId, UUID.randomUUID(), StorageType.SHELF)));

        assertThrows(BadRequestException.class,
                () -> service.create(req(UUID.randomUUID(), unitId, null, null, null, null, null)));
    }

    @Test
    void createRejectsPowerUnitThatIsNotPowerStrip() {
        UUID powerId = UUID.randomUUID();
        when(units.findById(powerId)).thenReturn(Optional.of(unit(powerId, UUID.randomUUID(), StorageType.SHELF)));

        assertThrows(BadRequestException.class,
                () -> service.create(req(null, null, powerId, null, null, null, null)));
    }

    @Test
    void brokenItemIsDetachedFromPower() {
        UUID powerId = UUID.randomUUID();
        when(units.findById(powerId)).thenReturn(Optional.of(unit(powerId, UUID.randomUUID(), StorageType.POWER_STRIP)));
        when(items.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ItemResponse res = service.create(req(null, null, powerId, ItemStatus.BROKEN, null, null, null));

        assertNull(res.powerUnitId());
    }

    @Test
    void warrantyBeforePurchaseIsRejected() {
        assertThrows(BadRequestException.class, () -> service.create(
                req(null, null, null, null, LocalDate.of(2024, 5, 1), LocalDate.of(2024, 4, 1), null)));
    }

    @Test
    void specsAreTrimmedAndBlankPairsDropped() {
        Map<String, String> raw = new LinkedHashMap<>();
        raw.put("  Цоколь ", " GU10 ");
        raw.put("", "x");
        raw.put("Пусто", "   ");
        raw.put(null, "y");

        Map<String, String> res = ItemServiceImpl.normalizeSpecs(raw);

        assertEquals(Map.of("Цоколь", "GU10"), res);
    }

    @Test
    void tooManySpecsRejected() {
        Map<String, String> raw = new LinkedHashMap<>();
        for (int i = 0; i <= ItemServiceImpl.MAX_SPECS; i++) raw.put("k" + i, "v");
        assertThrows(BadRequestException.class, () -> ItemServiceImpl.normalizeSpecs(raw));
    }
}
