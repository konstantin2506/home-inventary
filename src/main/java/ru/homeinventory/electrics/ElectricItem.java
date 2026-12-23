package ru.homeinventory.electrics;

import ru.homeinventory.item.ItemCategory;
import ru.homeinventory.item.ItemResponse;
import ru.homeinventory.item.ItemStatus;

import java.util.Map;
import java.util.UUID;

/** Вещь в разделе «Электрика»: мощность и световые параметры. */
public record ElectricItem(
        UUID id,
        String name,
        String brand,
        String model,
        ItemCategory category,
        ItemStatus status,
        Integer powerWatts,
        String socket,
        String colorTemperature,
        String lampCount,
        String place,
        String powerUnitName) {

    static final String SOCKET = "Цоколь";
    static final String COLOR_TEMP = "Цветовая температура";
    static final String LAMP_COUNT = "Число ламп";

    static ElectricItem from(ItemResponse i) {
        String place = i.roomName() == null ? "" : i.roomName();
        if (i.storagePath() != null) {
            place = place.isEmpty() ? i.storagePath() : place + " › " + i.storagePath();
        }
        return new ElectricItem(i.id(), i.name(), i.brand(), i.model(), i.category(), i.status(),
                i.powerWatts(), spec(i.specs(), SOCKET), spec(i.specs(), COLOR_TEMP), spec(i.specs(), LAMP_COUNT),
                place, i.powerUnitName());
    }

    /** Поиск параметра без учёта регистра и лишних пробелов в названии. */
    static String spec(Map<String, String> specs, String key) {
        if (specs == null) return null;
        String wanted = key.trim().toLowerCase();
        for (Map.Entry<String, String> e : specs.entrySet()) {
            if (e.getKey() != null && e.getKey().trim().toLowerCase().equals(wanted)) {
                String v = e.getValue();
                return v == null || v.isBlank() ? null : v.trim();
            }
        }
        return null;
    }
}
