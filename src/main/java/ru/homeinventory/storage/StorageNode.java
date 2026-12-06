package ru.homeinventory.storage;

import java.util.List;
import java.util.UUID;

/** Узел дерева мест хранения комнаты. */
public record StorageNode(
        UUID id,
        UUID parentId,
        String name,
        StorageType type,
        String note,
        Integer maxPowerWatts,
        long itemCount,
        List<StorageNode> children) {
}
