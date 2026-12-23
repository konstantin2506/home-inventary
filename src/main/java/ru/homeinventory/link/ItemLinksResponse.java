package ru.homeinventory.link;

import java.util.List;

/**
 * accessories — комплектные аксессуары вещи, parts — совместимые расходники и детали,
 * usedBy — устройства, к которым привязана сама эта вещь (в item — устройство).
 */
public record ItemLinksResponse(List<LinkResponse> accessories, List<LinkResponse> parts, List<LinkResponse> usedBy) {
}
