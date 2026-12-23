package ru.homeinventory.electrics;

import java.util.List;
import java.util.UUID;

public record RoomElectrics(
        UUID roomId,
        String roomName,
        Integer roomMaxPowerWatts,
        long totalWatts,
        Integer loadPercent,
        LoadStatus status,
        List<PowerNode> nodes,
        List<ElectricItem> unconnected,
        List<ElectricItem> lighting,
        List<SpareLampHint> spareLampHints) {
}
