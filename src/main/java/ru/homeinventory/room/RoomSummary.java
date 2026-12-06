package ru.homeinventory.room;

import java.util.UUID;

/** Проекция для списка комнат со счётчиками. */
public interface RoomSummary {
    UUID getId();
    String getName();
    Integer getRoomMaxPowerWatts();
    Long getStorageUnitCount();
    Long getItemCount();
}
