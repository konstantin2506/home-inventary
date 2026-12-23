package ru.homeinventory.item;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class ReplaceController {

    private final ReplaceService service;

    public ReplaceController(ReplaceService service) {
        this.service = service;
    }

    @PostMapping("/api/items/{id}/replace")
    public ItemResponse replace(@PathVariable UUID id, @Valid @RequestBody ReplaceRequest request) {
        return service.replace(id, request.spareId());
    }
}
