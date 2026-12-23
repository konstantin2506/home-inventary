package ru.homeinventory.item;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ReplaceRequest(@NotNull UUID spareId) {
}
