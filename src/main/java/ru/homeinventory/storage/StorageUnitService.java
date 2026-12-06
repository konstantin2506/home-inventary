package ru.homeinventory.storage;

import ru.homeinventory.common.DeleteImpact;

import java.util.List;
import java.util.UUID;

public interface StorageUnitService {

    StorageUnitResponse create(UUID roomId, StorageUnitRequest request);

    StorageUnitResponse get(UUID id);

    StorageUnitResponse update(UUID id, StorageUnitRequest request);

    /** Перенос внутри комнаты; parentId = null — в корень. */
    StorageUnitResponse move(UUID id, UUID newParentId);

    /** Дерево мест комнаты со счётчиками вещей. */
    List<StorageNode> tree(UUID roomId);

    DeleteImpact deleteImpact(UUID id);

    void delete(UUID id);
}
