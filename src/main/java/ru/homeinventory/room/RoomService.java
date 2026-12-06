package ru.homeinventory.room;

import ru.homeinventory.common.DeleteImpact;

import java.util.List;
import java.util.UUID;

public interface RoomService {

    List<RoomResponse> findAll();

    RoomResponse get(UUID id);

    RoomResponse create(RoomRequest request);

    RoomResponse update(UUID id, RoomRequest request);

    /** Что будет затронуто удалением комнаты. */
    DeleteImpact deleteImpact(UUID id);

    void delete(UUID id);
}
