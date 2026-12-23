package ru.homeinventory.item;

import java.util.List;

/** Что произошло с зависимыми вещами при удалении устройства. */
public record ItemDeleteResult(List<ItemResponse> releasedAccessories, List<ItemResponse> spareParts) {
}
