package ru.homeinventory.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** parentId используется только при создании; для переноса есть {@link MoveRequest}. */
public record StorageUnitRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 150, message = "Не более 150 символов")
        String name,

        @NotNull(message = "Тип обязателен")
        StorageType type,

        UUID parentId,

        @Size(max = 2000, message = "Не более 2000 символов")
        String note,

        @Positive(message = "Нагрузка должна быть больше 0")
        Integer maxPowerWatts) {
}
