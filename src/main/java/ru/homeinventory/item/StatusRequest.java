package ru.homeinventory.item;

import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull(message = "Статус обязателен") ItemStatus status) {
}
