package ru.homeinventory.importer;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final SpecExtractorService extractor;

    public ImportController(SpecExtractorService extractor) {
        this.extractor = extractor;
    }

    /** Возвращает черновик для предпросмотра; в БД ничего не пишет. */
    @PostMapping("/parse")
    public ParsedItem parse(@Valid @RequestBody ImportRequest request) {
        return extractor.parse(request.text());
    }
}
