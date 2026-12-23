package ru.homeinventory.search;

import ru.homeinventory.item.ItemResponse;

import java.util.List;

public record SearchResult(String query, List<ItemResponse> items, List<StorageHit> places) {
}
