package ru.homeinventory.storage;

import java.util.UUID;

/** Новый родитель; null — перенести в корень комнаты. */
public record MoveRequest(UUID parentId) {
}
