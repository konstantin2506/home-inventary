package ru.homeinventory.item;

import org.springframework.data.domain.Pageable;
import ru.homeinventory.common.PageResponse;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ItemService {

    PageResponse<ItemResponse> search(ItemFilter filter, Pageable pageable);

    ItemResponse get(UUID id);

    /** Вещи по списку id (с местом и комнатой), отсортированы по названию. Несуществующие пропускаются. */
    List<ItemResponse> getAll(Collection<UUID> ids);

    ItemResponse create(ItemRequest request);

    /** Обычное изменение. Перевод в BROKEN/ARCHIVED отсюда запрещён — для этого {@link #retire}. */
    ItemResponse update(UUID id, ItemRequest request);

    /** Смена статуса. Вывод из эксплуатации делегируется {@link #retire}. */
    ItemResponse changeStatus(UUID id, ItemStatus status);

    /**
     * «Сломался / Списать» в одной транзакции: статус, освобождение комплектных аксессуаров
     * в SPARE, снятие привязки к питанию, список запасных расходников для уведомления.
     */
    RetireResult retire(UUID id, ItemStatus target);

    /** Положить вещь в место хранения (комната подтягивается из места) или убрать из места. */
    ItemResponse place(UUID id, UUID storageUnitId);

    /** Удаление с тем же освобождением зависимых вещей, что и при списании. */
    ItemDeleteResult delete(UUID id);
}
