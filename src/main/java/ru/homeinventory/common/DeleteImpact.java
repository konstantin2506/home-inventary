package ru.homeinventory.common;

/**
 * Что произойдёт при удалении (для диалога подтверждения в UI).
 *
 * @param storageUnits  сколько мест хранения будет удалено (для места — только вложенные)
 * @param items         сколько вещей останутся без места
 * @param poweredItems  сколько вещей потеряют привязку к узлу питания
 */
public record DeleteImpact(long storageUnits, long items, long poweredItems) {
}
