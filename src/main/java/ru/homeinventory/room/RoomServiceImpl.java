package ru.homeinventory.room;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.homeinventory.common.ConflictException;
import ru.homeinventory.common.DeleteImpact;
import ru.homeinventory.common.NotFoundException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RoomServiceImpl implements RoomService {

    private final RoomRepository rooms;

    public RoomServiceImpl(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAll() {
        return rooms.findAllSummaries().stream().map(RoomResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse get(UUID id) {
        return rooms.findSummaryById(id).map(RoomResponse::from)
                .orElseThrow(() -> new NotFoundException("Комната не найдена"));
    }

    @Override
    public RoomResponse create(RoomRequest request) {
        String name = request.name().trim();
        if (rooms.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Комната с таким названием уже есть");
        }
        Room room = new Room();
        room.setName(name);
        room.setRoomMaxPowerWatts(request.roomMaxPowerWatts());
        rooms.saveAndFlush(room);
        return get(room.getId());
    }

    @Override
    public RoomResponse update(UUID id, RoomRequest request) {
        Room room = rooms.findById(id).orElseThrow(() -> new NotFoundException("Комната не найдена"));
        String name = request.name().trim();
        if (rooms.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Комната с таким названием уже есть");
        }
        room.setName(name);
        room.setRoomMaxPowerWatts(request.roomMaxPowerWatts());
        rooms.saveAndFlush(room);
        return get(id);
    }

    @Override
    @Transactional(readOnly = true)
    public DeleteImpact deleteImpact(UUID id) {
        if (!rooms.existsById(id)) {
            throw new NotFoundException("Комната не найдена");
        }
        return new DeleteImpact(rooms.countStorageUnits(id), rooms.countItems(id), rooms.countPoweredItems(id));
    }

    @Override
    public void delete(UUID id) {
        Room room = rooms.findById(id).orElseThrow(() -> new NotFoundException("Комната не найдена"));
        // места удаляются каскадом, вещи остаются (ссылки обнуляются средствами БД)
        rooms.delete(room);
        rooms.flush();
    }
}
