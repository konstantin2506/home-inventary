package ru.homeinventory.link;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ItemLinkController {

    private final ItemLinkService service;

    public ItemLinkController(ItemLinkService service) {
        this.service = service;
    }

    @GetMapping("/items/{id}/links")
    public ItemLinksResponse list(@PathVariable UUID id) {
        return service.list(id);
    }

    @PostMapping("/items/{id}/links")
    @ResponseStatus(HttpStatus.CREATED)
    public LinkResponse add(@PathVariable UUID id, @Valid @RequestBody LinkRequest request) {
        return service.add(id, request);
    }

    @DeleteMapping("/item-links/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID linkId) {
        service.remove(linkId);
    }
}
