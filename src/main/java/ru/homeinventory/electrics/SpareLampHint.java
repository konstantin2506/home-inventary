package ru.homeinventory.electrics;

import java.util.List;

/** Подсказка: для цоколя, который используется в комнате, есть запасные лампы в резерве. */
public record SpareLampHint(String socket, long usedInRoom, List<ElectricItem> spare) {
}
