package ru.homeinventory.common;

/** Бизнес-ошибка во входных данных (HTTP 400). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
