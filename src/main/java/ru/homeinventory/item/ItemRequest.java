package ru.homeinventory.item;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Единицы: размеры в мм, мощность в Вт, цена в рублях.
 * status: при создании по умолчанию ACTIVE; при обновлении null — не менять.
 */
public record ItemRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 200, message = "Не более 200 символов")
        String name,

        @Size(max = 100, message = "Не более 100 символов")
        String brand,

        @Size(max = 150, message = "Не более 150 символов")
        String model,

        @NotNull(message = "Категория обязательна")
        ItemCategory category,

        ItemStatus status,

        UUID roomId,
        UUID storageUnitId,

        @Size(max = 2000, message = "Не более 2000 символов")
        String locationNote,

        @PositiveOrZero(message = "Не меньше 0") Integer widthMm,
        @PositiveOrZero(message = "Не меньше 0") Integer heightMm,
        @PositiveOrZero(message = "Не меньше 0") Integer depthMm,

        @PositiveOrZero(message = "Не меньше 0") Integer powerWatts,
        UUID powerUnitId,

        LocalDate purchaseDate,

        @PositiveOrZero(message = "Не меньше 0")
        @Digits(integer = 10, fraction = 2, message = "Не более 10 цифр до запятой и 2 после")
        BigDecimal price,

        @Size(max = 200, message = "Не более 200 символов")
        String store,

        LocalDate warrantyUntil,

        @Size(max = 2000, message = "Не более 2000 символов")
        @Pattern(regexp = "^https?://\\S+$", message = "Ссылка должна начинаться с http:// или https://")
        String productUrl,

        Map<String, String> specs) {
}
