package ru.homeinventory.common;

import java.util.List;

/** Страница результатов в стабильном JSON-формате. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
