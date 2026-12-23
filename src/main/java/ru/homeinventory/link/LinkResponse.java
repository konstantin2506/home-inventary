package ru.homeinventory.link;

import java.util.UUID;

public record LinkResponse(UUID id, LinkType type, ItemBrief item) {
}
