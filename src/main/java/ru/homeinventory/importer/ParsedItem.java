package ru.homeinventory.importer;

import ru.homeinventory.item.ItemCategory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Черновик вещи, распознанный из вставленного текста. Ничего не сохраняется: пользователь
 * проверяет и правит поля в форме. Размеры в мм, мощность в Вт, цена в рублях.
 */
public record ParsedItem(
        String name,
        String brand,
        String model,
        ItemCategory category,
        Integer widthMm,
        Integer heightMm,
        Integer depthMm,
        Integer powerWatts,
        BigDecimal price,
        String productUrl,
        Map<String, String> specs,
        List<String> warnings,
        Integer quantity) {
}
