package ru.homeinventory.storage;

import java.util.UUID;

/** Сколько вещей лежит непосредственно в месте хранения. */
public interface ItemCount {
    UUID getUnitId();
    Long getCnt();
}
