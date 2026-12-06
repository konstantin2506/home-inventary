package ru.homeinventory.item;

public enum ItemStatus {
    ACTIVE,    // используется / установлено
    SPARE,     // в запасе
    BROKEN,    // сломано
    ARCHIVED;  // выброшено / продано

    /** Вещь выведена из эксплуатации: не может быть подключена к питанию. */
    public boolean isOutOfService() {
        return this == BROKEN || this == ARCHIVED;
    }
}
