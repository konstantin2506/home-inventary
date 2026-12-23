package ru.homeinventory.link;

import java.util.UUID;

public interface ItemLinkService {

    ItemLinksResponse list(UUID itemId);

    LinkResponse add(UUID itemId, LinkRequest request);

    void remove(UUID linkId);
}
