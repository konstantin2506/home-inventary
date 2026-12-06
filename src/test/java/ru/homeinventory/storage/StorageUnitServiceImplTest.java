package ru.homeinventory.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.room.RoomRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageUnitServiceImplTest {

    @Mock StorageUnitRepository units;
    @Mock RoomRepository rooms;
    @InjectMocks StorageUnitServiceImpl service;

    private static StorageUnit unit(UUID id, UUID roomId) {
        StorageUnit u = new StorageUnit();
        u.setId(id);
        u.setRoomId(roomId);
        u.setName("x");
        u.setType(StorageType.SHELF);
        return u;
    }

    @Test
    void createRejectsParentFromAnotherRoom() {
        UUID room = UUID.randomUUID(), parent = UUID.randomUUID();
        when(rooms.existsById(room)).thenReturn(true);
        when(units.findById(parent)).thenReturn(Optional.of(unit(parent, UUID.randomUUID())));

        var req = new StorageUnitRequest("Полка", StorageType.SHELF, parent, null, null);
        assertThrows(BadRequestException.class, () -> service.create(room, req));
    }

    @Test
    void createTrimsName() {
        UUID room = UUID.randomUUID();
        when(rooms.existsById(room)).thenReturn(true);
        when(units.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = service.create(room, new StorageUnitRequest("  Шкаф  ", StorageType.CABINET, null, "  ", null));
        assertEquals("Шкаф", res.name());
        assertEquals(null, res.note());
    }

    @Test
    void moveRejectsMovingIntoOwnSubtree() {
        UUID room = UUID.randomUUID(), id = UUID.randomUUID(), child = UUID.randomUUID();
        when(units.findById(id)).thenReturn(Optional.of(unit(id, room)));
        when(units.findById(child)).thenReturn(Optional.of(unit(child, room)));
        when(units.findSubtreeIds(id)).thenReturn(List.of(id, child));

        assertThrows(BadRequestException.class, () -> service.move(id, child));
    }
}
