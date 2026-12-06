package ru.homeinventory.storage;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.homeinventory.common.DeleteImpact;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class StorageUnitController {

    private final StorageUnitService service;

    public StorageUnitController(StorageUnitService service) {
        this.service = service;
    }

    @GetMapping("/rooms/{roomId}/storage-tree")
    public List<StorageNode> tree(@PathVariable UUID roomId) {
        return service.tree(roomId);
    }

    @PostMapping("/rooms/{roomId}/storage-units")
    @ResponseStatus(HttpStatus.CREATED)
    public StorageUnitResponse create(@PathVariable UUID roomId, @Valid @RequestBody StorageUnitRequest request) {
        return service.create(roomId, request);
    }

    @GetMapping("/storage-units/{id}")
    public StorageUnitResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/storage-units/{id}")
    public StorageUnitResponse update(@PathVariable UUID id, @Valid @RequestBody StorageUnitRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/storage-units/{id}/move")
    public StorageUnitResponse move(@PathVariable UUID id, @RequestBody MoveRequest request) {
        return service.move(id, request.parentId());
    }

    @GetMapping("/storage-units/{id}/delete-impact")
    public DeleteImpact deleteImpact(@PathVariable UUID id) {
        return service.deleteImpact(id);
    }

    @DeleteMapping("/storage-units/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
