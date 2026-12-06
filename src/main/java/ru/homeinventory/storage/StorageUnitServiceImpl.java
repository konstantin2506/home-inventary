package ru.homeinventory.storage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.BadRequestException;
import ru.homeinventory.common.DeleteImpact;
import ru.homeinventory.common.NotFoundException;
import ru.homeinventory.room.RoomRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class StorageUnitServiceImpl implements StorageUnitService {

    private final StorageUnitRepository units;
    private final RoomRepository rooms;

    public StorageUnitServiceImpl(StorageUnitRepository units, RoomRepository rooms) {
        this.units = units;
        this.rooms = rooms;
    }

    @Override
    public StorageUnitResponse create(UUID roomId, StorageUnitRequest request) {
        if (!rooms.existsById(roomId)) {
            throw new NotFoundException("Комната не найдена");
        }
        if (request.parentId() != null) {
            requireParentInRoom(request.parentId(), roomId);
        }
        StorageUnit unit = new StorageUnit();
        unit.setRoomId(roomId);
        unit.setParentId(request.parentId());
        apply(unit, request);
        return StorageUnitResponse.from(units.saveAndFlush(unit));
    }

    @Override
    @Transactional(readOnly = true)
    public StorageUnitResponse get(UUID id) {
        return StorageUnitResponse.from(find(id));
    }

    @Override
    public StorageUnitResponse update(UUID id, StorageUnitRequest request) {
        StorageUnit unit = find(id);
        apply(unit, request);
        return StorageUnitResponse.from(units.saveAndFlush(unit));
    }

    @Override
    public StorageUnitResponse move(UUID id, UUID newParentId) {
        StorageUnit unit = find(id);
        if (newParentId != null) {
            requireParentInRoom(newParentId, unit.getRoomId());
            if (units.findSubtreeIds(id).contains(newParentId)) {
                throw new BadRequestException("Нельзя переместить место внутрь самого себя или своего вложенного места");
            }
        }
        unit.setParentId(newParentId);
        return StorageUnitResponse.from(units.saveAndFlush(unit));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StorageNode> tree(UUID roomId) {
        if (!rooms.existsById(roomId)) {
            throw new NotFoundException("Комната не найдена");
        }
        Map<UUID, Long> counts = new HashMap<>();
        units.countItemsByUnit(roomId).forEach(c -> counts.put(c.getUnitId(), c.getCnt()));
        return StorageTreeBuilder.build(units.findByRoomIdOrderByNameAsc(roomId), counts);
    }

    @Override
    @Transactional(readOnly = true)
    public DeleteImpact deleteImpact(UUID id) {
        find(id);
        List<UUID> ids = units.findSubtreeIds(id);
        return new DeleteImpact(ids.size() - 1L, units.countItemsInUnits(ids), units.countItemsPoweredByUnits(ids));
    }

    @Override
    public void delete(UUID id) {
        StorageUnit unit = find(id);
        // вложенные места удаляются каскадом, вещи остаются без места (ON DELETE SET NULL)
        units.delete(unit);
        units.flush();
    }

    private StorageUnit find(UUID id) {
        return units.findById(id).orElseThrow(() -> new NotFoundException("Место хранения не найдено"));
    }

    private void requireParentInRoom(UUID parentId, UUID roomId) {
        StorageUnit parent = units.findById(parentId)
                .orElseThrow(() -> new NotFoundException("Родительское место не найдено"));
        if (!parent.getRoomId().equals(roomId)) {
            throw new BadRequestException("Родительское место находится в другой комнате");
        }
    }

    private static void apply(StorageUnit unit, StorageUnitRequest r) {
        unit.setName(r.name().trim());
        unit.setType(r.type());
        unit.setNote(r.note() == null || r.note().isBlank() ? null : r.note().trim());
        unit.setMaxPowerWatts(r.maxPowerWatts());
    }
}
