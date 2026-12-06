package ru.homeinventory.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RoomRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 100, message = "Не более 100 символов")
        String name,

        @Positive(message = "Лимит должен быть больше 0")
        Integer roomMaxPowerWatts) {
}
