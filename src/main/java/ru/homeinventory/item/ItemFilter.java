package ru.homeinventory.item;

import java.util.UUID;

/**
 * Фильтры списка вещей (query-параметры). Булевы — обёртки, чтобы отсутствие параметра было null.
 * Без status и includeArchived списанные (ARCHIVED) не показываются.
 */
public record ItemFilter(
        UUID roomId,
        UUID storageUnitId,
        ItemCategory category,
        ItemStatus status,
        Boolean unplaced,
        Boolean includeArchived) {

    public boolean onlyUnplaced() {
        return Boolean.TRUE.equals(unplaced);
    }

    public boolean withArchived() {
        return Boolean.TRUE.equals(includeArchived);
    }
}
