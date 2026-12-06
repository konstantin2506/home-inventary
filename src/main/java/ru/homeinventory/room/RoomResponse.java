package ru.homeinventory.room;

import java.util.UUID;

public record RoomResponse(
        UUID id,
        String name,
        Integer roomMaxPowerWatts,
        long storageUnitCount,
        long itemCount) {

    static RoomResponse from(RoomSummary s) {
        return new RoomResponse(s.getId(), s.getName(), s.getRoomMaxPowerWatts(),
                s.getStorageUnitCount() == null ? 0 : s.getStorageUnitCount(),
                s.getItemCount() == null ? 0 : s.getItemCount());
    }
}
