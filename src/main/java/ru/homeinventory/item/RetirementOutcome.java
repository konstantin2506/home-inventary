package ru.homeinventory.item;

import java.util.List;

/**
 * Результат освобождения зависимых вещей.
 * releasedAccessories — комплектные аксессуары, ставшие свободным резервом;
 * spareParts — запасные совместимые расходники (связь сохранена, решение за пользователем).
 */
public record RetirementOutcome(List<Item> releasedAccessories, List<Item> spareParts) {
}
