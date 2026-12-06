package ru.homeinventory.item;

import java.util.UUID;

/** Куда положить вещь; null — убрать из места хранения. */
public record PlaceRequest(UUID storageUnitId) {
}
