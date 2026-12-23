package ru.homeinventory.link;

import ru.homeinventory.item.Item;
import ru.homeinventory.item.ItemCategory;
import ru.homeinventory.item.ItemStatus;

import java.util.Map;
import java.util.UUID;

/** Краткие данные вещи для списков связей. */
public record ItemBrief(
        UUID id,
        String name,
        String brand,
        String model,
        ItemCategory category,
        ItemStatus status,
        Map<String, String> specs) {

    public static ItemBrief from(Item i) {
        return new ItemBrief(i.getId(), i.getName(), i.getBrand(), i.getModel(),
                i.getCategory(), i.getStatus(), i.getSpecs());
    }
}
