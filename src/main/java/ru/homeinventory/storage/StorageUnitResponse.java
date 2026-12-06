package ru.homeinventory.storage;

import java.util.UUID;

public record StorageUnitResponse(
        UUID id,
        UUID roomId,
        UUID parentId,
        String name,
        StorageType type,
        String note,
        Integer maxPowerWatts) {

    static StorageUnitResponse from(StorageUnit u) {
        return new StorageUnitResponse(u.getId(), u.getRoomId(), u.getParentId(),
                u.getName(), u.getType(), u.getNote(), u.getMaxPowerWatts());
    }
}
