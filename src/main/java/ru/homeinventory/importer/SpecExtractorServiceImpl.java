package ru.homeinventory.importer;

import org.springframework.stereotype.Service;

@Service
public class SpecExtractorServiceImpl implements SpecExtractorService {

    private final TextSpecParser parser = new TextSpecParser();

    @Override
    public ParsedItem parse(String text) {
        return parser.parse(text);
    }
}
