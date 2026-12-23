package ru.homeinventory.electrics;

import java.util.List;
import java.util.UUID;

/** Узел питания (пилот, розетка, цоколь) с подключёнными активными вещами. */
public record PowerNode(
        UUID id,
        String name,
        String path,
        Integer maxPowerWatts,
        long totalWatts,
        Integer loadPercent,
        LoadStatus status,
        List<ElectricItem> items) {
}
