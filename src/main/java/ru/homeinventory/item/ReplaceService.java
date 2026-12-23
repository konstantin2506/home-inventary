package ru.homeinventory.item;

import java.util.UUID;

public interface ReplaceService {
    /** Старая вещь списывается, запасная встаёт на её место. Одна транзакция. */
    ItemResponse replace(UUID oldId, UUID spareId);
}
