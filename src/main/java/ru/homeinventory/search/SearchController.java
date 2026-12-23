package ru.homeinventory.search;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService service;

    public SearchController(SearchService service) {
        this.service = service;
    }

    @GetMapping
    public SearchResult search(@RequestParam(name = "q", defaultValue = "") String q,
                               @RequestParam(name = "includeArchived", defaultValue = "false") boolean includeArchived) {
        return service.search(q, includeArchived);
    }
}
