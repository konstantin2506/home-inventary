package ru.homeinventory.electrics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.homeinventory.item.*;
import ru.homeinventory.room.Room;
import ru.homeinventory.room.RoomRepository;
import ru.homeinventory.storage.StorageType;
import ru.homeinventory.storage.StorageUnit;
import ru.homeinventory.storage.StorageUnitRepository;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ElectricsServiceImplTest {

    @Mock RoomRepository rooms;
    @Mock StorageUnitRepository units;
    @Mock ItemRepository items;
    @Mock ItemService itemService;
    @InjectMocks ElectricsServiceImpl service;

    private static Item entity(UUID id, UUID roomId, UUID powerUnitId) {
        Item i = new Item();
        i.setId(id);
        i.setRoomId(roomId);
        i.setPowerUnitId(powerUnitId);
        return i;
    }

    private static ItemResponse resp(UUID id, String name, ItemCategory cat, ItemStatus st, Integer watts,
                                     UUID powerUnitId, Map<String, String> specs) {
        return new ItemResponse(id, name, null, null, cat, st, null, "Комната", null, null, null,
                null, null, null, watts, powerUnitId, null, null, null, null, null, null, specs, null);
    }

    @Test
    void calculatesRoomAndNodeLoadAndSpareLampHints() {
        UUID roomId = UUID.randomUUID(), stripId = UUID.randomUUID();
        UUID lampId = UUID.randomUUID(), heaterId = UUID.randomUUID(), kettleId = UUID.randomUUID(), spareId = UUID.randomUUID();

        Room room = new Room();
        room.setId(roomId);
        room.setName("Кухня");
        room.setRoomMaxPowerWatts(1000);
        StorageUnit strip = new StorageUnit();
        strip.setId(stripId);
        strip.setRoomId(roomId);
        strip.setName("Розетка");
        strip.setType(StorageType.POWER_STRIP);
        strip.setMaxPowerWatts(500);

        when(rooms.findById(roomId)).thenReturn(Optional.of(room));
        when(units.findByRoomIdOrderByNameAsc(roomId)).thenReturn(List.of(strip));
        when(items.findByRoomIdAndStatus(roomId, ItemStatus.ACTIVE)).thenReturn(List.of(
                entity(lampId, roomId, stripId), entity(heaterId, roomId, stripId), entity(kettleId, roomId, null)));
        when(items.findByPowerUnitIdInAndStatus(any(), org.mockito.ArgumentMatchers.eq(ItemStatus.ACTIVE)))
                .thenReturn(List.of(entity(lampId, roomId, stripId), entity(heaterId, roomId, stripId)));
        when(items.findByStatus(ItemStatus.SPARE)).thenReturn(List.of(entity(spareId, null, null)));
        when(itemService.getAll(any())).thenReturn(List.of(
                resp(lampId, "Лампа", ItemCategory.CONSUMABLE_PART, ItemStatus.ACTIVE, 60, stripId, Map.of("Цоколь", "E27")),
                resp(heaterId, "Обогреватель", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, 450, stripId, Map.of()),
                resp(kettleId, "Чайник", ItemCategory.APPLIANCE, ItemStatus.ACTIVE, 900, null, Map.of()),
                resp(spareId, "Запасная лампа", ItemCategory.CONSUMABLE_PART, ItemStatus.SPARE, 60, null, Map.of("цоколь", " e27 "))));

        RoomElectrics e = service.forRoom(roomId);

        assertEquals(1410, e.totalWatts());
        assertEquals(141, e.loadPercent());
        assertEquals(LoadStatus.OVERLOAD, e.status());

        assertEquals(1, e.nodes().size());
        PowerNode node = e.nodes().get(0);
        assertEquals(510, node.totalWatts());
        assertEquals(LoadStatus.OVERLOAD, node.status());
        assertEquals(2, node.items().size());

        assertEquals(1, e.unconnected().size());
        assertEquals("Чайник", e.unconnected().get(0).name());

        assertEquals(1, e.lighting().size());
        assertEquals(1, e.spareLampHints().size());
        assertEquals(1, e.spareLampHints().get(0).spare().size());
        assertEquals("Запасная лампа", e.spareLampHints().get(0).spare().get(0).name());
    }

    @Test
    void roomWithoutLimitHasNoLimitStatus() {
        UUID roomId = UUID.randomUUID();
        Room room = new Room();
        room.setId(roomId);
        room.setName("Кабинет");
        when(rooms.findById(roomId)).thenReturn(Optional.of(room));
        when(units.findByRoomIdOrderByNameAsc(roomId)).thenReturn(List.of());
        when(items.findByRoomIdAndStatus(roomId, ItemStatus.ACTIVE)).thenReturn(List.of());
        when(items.findByStatus(ItemStatus.SPARE)).thenReturn(List.of());
        when(itemService.getAll(any())).thenReturn(List.of());

        RoomElectrics e = service.forRoom(roomId);

        assertEquals(LoadStatus.NO_LIMIT, e.status());
        assertNull(e.loadPercent());
        assertEquals(0, e.totalWatts());
        assertTrue(e.nodes().isEmpty());
    }
}
