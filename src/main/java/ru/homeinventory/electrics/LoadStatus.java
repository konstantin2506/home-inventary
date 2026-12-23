package ru.homeinventory.electrics;

public enum LoadStatus {
    NO_LIMIT,   // лимит не задан
    NORMAL,     // меньше 80%
    WARNING,    // от 80% до 100% включительно
    OVERLOAD    // больше 100%
}
