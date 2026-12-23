package ru.homeinventory.item;

import java.util.List;

/** Ответ на «Сломался / Списать». */
public record RetireResult(ItemResponse item, List<ItemResponse> releasedAccessories, List<ItemResponse> spareParts) {
}
