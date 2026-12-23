package ru.homeinventory.backup;

public interface BackupService {
    /** Все данные одним JSON-документом. */
    String export();

    /** Заменяет все данные содержимым копии (одна транзакция). */
    void restore(String json);
}
