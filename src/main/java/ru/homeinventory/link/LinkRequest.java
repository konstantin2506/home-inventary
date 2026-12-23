package ru.homeinventory.link;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LinkRequest(
        @NotNull(message = "Укажите вещь") UUID linkedItemId,
        @NotNull(message = "Укажите тип связи") LinkType type) {
}
