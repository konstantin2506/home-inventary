package ru.homeinventory.item;

import org.springframework.data.domain.Pageable;
import ru.homeinventory.common.PageResponse;

import java.util.UUID;

public interface ItemService {

    PageResponse<ItemResponse> search(ItemFilter filter, Pageable pageable);

    ItemResponse get(UUID id);

    ItemResponse create(ItemRequest request);

    ItemResponse update(UUID id, ItemRequest request);

    /**
     * Простая смена статуса. BROKEN/ARCHIVED снимают привязку к питанию.
     * Полный сценарий «Сломался / Списать» (комплектные аксессуары → SPARE) — Этап 4.
     */
    ItemResponse changeStatus(UUID id, ItemStatus status);

    /** Положить вещь в место хранения (комната подтягивается из места) или убрать из места. */
    ItemResponse place(UUID id, UUID storageUnitId);

    void delete(UUID id);
}
