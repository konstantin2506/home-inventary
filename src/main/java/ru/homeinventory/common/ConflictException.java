package ru.homeinventory.common;

/** Конфликт с текущим состоянием данных (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
