package ru.homeinventory.importer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ImportRequest(
        @NotBlank(message = "Вставьте текст характеристик")
        @Size(max = 20000, message = "Не более 20 000 символов")
        String text) {
}
