package ru.homeinventory.item;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.homeinventory.common.PageResponse;

import java.util.UUID;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService service;

    public ItemController(ItemService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ItemResponse> list(ItemFilter filter,
                                           @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(@Valid @RequestBody ItemRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ItemResponse update(@PathVariable UUID id, @Valid @RequestBody ItemRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/status")
    public ItemResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return service.changeStatus(id, request.status());
    }

    /** «Сломался / Списать»: тело {"status": "BROKEN" | "ARCHIVED"}. */
    @PostMapping("/{id}/retire")
    public RetireResult retire(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return service.retire(id, request.status());
    }

    @PostMapping("/{id}/place")
    public ItemResponse place(@PathVariable UUID id, @RequestBody PlaceRequest request) {
        return service.place(id, request.storageUnitId());
    }

    /** 200 с описанием освобождённых аксессуаров и запасных расходников. */
    @DeleteMapping("/{id}")
    public ItemDeleteResult delete(@PathVariable UUID id) {
        return service.delete(id);
    }
}
