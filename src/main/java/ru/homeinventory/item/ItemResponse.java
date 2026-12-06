package ru.homeinventory.item;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public record ItemResponse(
        UUID id,
        String name,
        String brand,
        String model,
        ItemCategory category,
        ItemStatus status,
        UUID roomId,
        String roomName,
        UUID storageUnitId,
        String storagePath,
        String locationNote,
        Integer widthMm,
        Integer heightMm,
        Integer depthMm,
        Integer powerWatts,
        UUID powerUnitId,
        String powerUnitName,
        LocalDate purchaseDate,
        BigDecimal price,
        String store,
        LocalDate warrantyUntil,
        String productUrl,
        Map<String, String> specs,
        String detachedFromName) {
}
