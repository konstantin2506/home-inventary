package ru.homeinventory.search;

import ru.homeinventory.storage.StorageType;

import java.util.UUID;

public record StorageHit(UUID id, UUID roomId, String roomName, String name, StorageType type, String path, String note) {
}
