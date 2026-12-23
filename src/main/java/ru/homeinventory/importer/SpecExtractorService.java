package ru.homeinventory.importer;

public interface SpecExtractorService {

    /** Разбирает скопированный текст со страницы товара в черновик вещи (без сохранения). */
    ParsedItem parse(String text);
}
